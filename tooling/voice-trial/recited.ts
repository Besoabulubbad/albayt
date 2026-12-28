/**
 * A recitation recited in a trial's live, and what three phones' wheels showed of it, moment by moment: everything
 * is real but the phones and the reciter (`wheel.test.ts`), the engine too. The recording and its times are brought by
 * hand and stay outside the repository (`tooling/tracking-check/fetch.py`); so does all that this writes.
 *
 *   ENGINE=<the engine's folder> server/try.sh "node --experimental-strip-types ../../tooling/voice-trial/recited.ts WAV TRUTH OUT [HANDS]"
 *   ./gradlew :tooling:tracking-check:run --args="phones TRUTH OUT/listener-1.tsv OUT/listener-2.tsv OUT/reciter.tsv"
 *   server/record.sh OUT/record.tsv
 *
 * The wheel begins at the ayah he begins with, which he puts by hand. With HANDS, so many times more somebody puts
 * the wheel, at moments drawn by lot (SEED): by turns on the ayah that is being recited, two ayahs before it, and two
 * after it. OUT/hands.tsv has each: the moment, the ayah, and what was being recited.
 */
import { appendFileSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { did, member } from "../../firebase/functions/emulator/world.ts";
import { Program } from "./follow-program.ts";
import { InLive, closed, house } from "./in-live.ts";
import { now, sleep, until } from "./world.ts";
import { Wheel } from "./wheels.ts";

const [wav, truth, out, hands = "0"] = process.argv.slice(2);
const engine = process.env.ENGINE;
if (engine === undefined || out === undefined) throw new Error("ENGINE, and then WAV TRUTH OUT");
mkdirSync(out, { recursive: true });

/** The ayahs of the recitation with their times; ayah 0 is the basmala, which no Mushaf numbers. */
const ayahs = readFileSync(truth, "utf8").split("\n").filter((line) => line !== "" && !line.startsWith("#"))
  .map((line) => line.split("\t").map(Number)).filter(([, ayah]) => ayah > 0)
  .map(([surah, ayah, from, to]) => ({ surah, ayah, from, to }));
const portion = { kind: "Range", from: { surah: ayahs[0].surah, ayah: ayahs[0].ayah }, to: { surah: ayahs.at(-1)!.surah, ayah: ayahs.at(-1)!.ayah } };

/** One channel of 16-bit samples, as `fetch.py` has ffmpeg write it. */
function soundOf(file: string): { rate: number; samples: Int16Array } {
  const all = readFileSync(file);
  let at = 12;
  let rate = 0;
  for (;;) {
    const [name, size] = [all.toString("latin1", at, at + 4), all.readUInt32LE(at + 4)];
    if (name === "fmt ") {
      if (all.readUInt16LE(at + 10) !== 1 || all.readUInt16LE(at + 22) !== 16) throw new Error("not one channel of 16 bits");
      rate = all.readUInt32LE(at + 12);
    }
    if (name === "data") return { rate, samples: new Int16Array(all.buffer.slice(all.byteOffset + at + 8, all.byteOffset + Math.min(all.length, at + 8 + size - (size % 2)))) };
    at += 8 + size + (size % 2);
  }
}

/** The same draw for the same seed. */
let seed = Number(process.env.SEED ?? 1);
const drawn = (): number => {
  seed = (seed * 1_103_515_245 + 12_345) % 2_147_483_648;
  return seed / 2_147_483_648;
};

const kept = mkdtempSync(join(tmpdir(), "albayt-kept-"));
const top = await house();
const program = new Program(engine, { wheel: true, run: process.env.RUN === "yes", record: join(out, "record.tsv"), kept });
const phones: InLive[] = [];
let there: ReturnType<typeof setInterval> | undefined;
try {
  await program.tells("locked in and ready", 0, 60_000);
  const plan = { title: "تلاوة", portion, day: 20_000, minute: 900, repeat: "Once", days: [] };
  const live = (await did("house", top.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
  const reciter = new InLive(top, live);
  phones.push(reciter, new InLive(await member(), live), new InLive(await member(), live));
  await reciter.ask("Begin");
  for (const each of phones.slice(1)) await each.ask({ ask: "Enter", way: "Inside" });
  there = setInterval(() => phones.forEach((each) => void each.see().catch(() => {})), 3000);
  for (const each of phones) await each.hears();
  await reciter.ask({ ask: "MovePlace", ayah: { surah: ayahs[0].surah, ayah: ayahs[0].ayah } });
  const wheels = phones.map((each) => new Wheel(each));
  await until("every wheel is on his first ayah", () => wheels.every((wheel) => wheel.now.ayah === `${ayahs[0].surah}:${ayahs[0].ayah}`));

  const { rate, samples } = soundOf(wav);
  const { began, over } = await reciter.sound.plays(samples, rate);
  console.log(`# he recites ${(samples.length / rate / 60).toFixed(1)} minutes`);
  const length = ayahs.at(-1)!.to - ayahs[0].from;
  const moments = Array.from({ length: Number(hands) }, (_, at) => ayahs[0].from + ((at + 0.15 + 0.7 * drawn()) * length) / Number(hands));
  writeFileSync(join(out, "hands.tsv"), "");
  const putting = (async () => {
    for (const [turn, moment] of moments.entries()) {
      await sleep(Math.max(0, began + moment - now()));
      const index = ayahs.findLastIndex(({ from }) => from <= now() - began);
      const to = ayahs[Math.min(ayahs.length - 1, Math.max(0, index + [0, -2, 2][turn % 3]))];
      const at = now() - began;
      await reciter.ask({ ask: "MovePlace", ayah: { surah: to.surah, ayah: to.ayah } });
      appendFileSync(join(out, "hands.tsv"), `${Math.round(at)}\t${to.surah}:${to.ayah}\t${ayahs[index].surah}:${ayahs[index].ayah}\n`);
    }
  })();
  await Promise.all([over, putting]);
  await sleep(4000);
  ["reciter", "listener-1", "listener-2"].forEach((name, at) => {
    const lines = wheels[at].shown.map((shown) => `${Math.round(shown.at - began)}\t${shown.ayah}\t${shown.head}`);
    writeFileSync(join(out, `${name}.tsv`), `${lines.join("\n")}\n`);
    wheels[at].stop();
  });
  console.log(`# the phones asked the service ${wheels.map(({ asked }) => asked).join(", ")} times for the place`);
  await reciter.ask({ ask: "End", keepChat: false });
} finally {
  clearInterval(there);
  await Promise.all(phones.map((each) => each.sound?.leave()));
  await program.end();
  await closed();
  rmSync(kept, { recursive: true, force: true });
}
process.exit(0);
