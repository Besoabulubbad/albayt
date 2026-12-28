/**
 * Whether the program that hears the reciter slows the voice (docs/testing/verse-tracking.md, layer 4): one live with
 * a reciter and fifty listeners, looked at in turns with the program (`server/follow.sh`, the real engine) and without.
 *
 *   VOICE_PORT=… server.sh --alone                                  in another window
 *   ALBAYT_VOICE_HOME=… VOICE_PORT=… node --experimental-strip-types tooling/voice-trial/follow-load.ts [turns] [seconds]
 *
 * The reciter is a made voice, the Mac's own, saying ordinary sentences into a file: nothing is played and nobody is
 * recorded. In it a short high beep marks every second, so that the way from his microphone to a listener's ear can be
 * timed. The beeps take four pitches in turn, so that one that is seconds late is not taken for the next. The listeners are LiveKit's own load tool (`lk`), and one more of ours, at whose ear all of it is measured.
 */
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { mkdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { AudioFrame, AudioSource, AudioStream, LocalAudioTrack, type RemoteTrack, RoomEvent, TrackPublishOptions, TrackSource } from "@livekit/rtc-node";
import { KEPT, PORT, Phone, aRoom, asService, key, makeRoom, now, passFor, sleep } from "./world.ts";

const REPO = join(dirname(fileURLToPath(import.meta.url)), "../..");
const turns = Number(process.argv[2] ?? 3);
const seconds = Number(process.argv[3] ?? 60);
const LISTENERS = 50;
const [RATE, FRAME, BEEP_FRAMES] = [48_000, 480, 5];
/** One after another, a second apart: a beep is known for up to four seconds. */
const BEEPS_HZ = [4800, 5300, 5800, 6300];
/** A beep is sent at 0.3. The voice's own hissing sounds have a little of its pitch, far below this. */
const BEEP_IS_OVER = 0.15;
const SAYS = "هذه غرفة صغيرة فيها نافذة واحدة تطل على الشارع. على الطاولة كوب من الشاي وبعض الأوراق وقلم أزرق. في الصباح يدخل الضوء من جهة الشرق ، فنفتح الستارة قليلا. أمس نزل المطر ساعة كاملة ، ثم صفا الجو في المساء.";

/** The made voice, as the microphone's frames: said into a file, read, and the file deleted. */
function madeVoice(): Int16Array {
  const at = join(KEPT, `made-${process.pid}`);
  mkdirSync(at, { recursive: true });
  writeFileSync(join(at, "says.txt"), SAYS);
  execFileSync("/usr/bin/say", ["-v", "Majed", "-o", join(at, "made.aiff"), "-f", join(at, "says.txt")]);
  const pcm = execFileSync("ffmpeg", ["-v", "error", "-i", join(at, "made.aiff"), "-f", "s16le", "-ar", String(RATE), "-ac", "1", "-"], { maxBuffer: 1 << 28 });
  rmSync(at, { recursive: true });
  return new Int16Array(pcm.buffer.slice(pcm.byteOffset, pcm.byteOffset + pcm.length));
}

const level = (samples: Int16Array, hz: number): number => {
  const c = 2 * Math.cos((2 * Math.PI * hz) / RATE);
  let a = 0;
  let b = 0;
  for (const sample of samples) [a, b] = [sample / 32768 + c * a - b, a];
  return (Math.sqrt(a * a + b * b - c * a * b) * 2) / samples.length;
};

const voice = madeVoice();
const room = aRoom("follow-load");
await makeRoom(room, { metadata: "1" });
const reciter = await Phone.join(passFor(room, "reciter", true), { listen: false });
const source = new AudioSource(RATE, 1, 40);
const track = LocalAudioTrack.createAudioTrack("microphone", source);
const options = new TrackPublishOptions();
options.source = TrackSource.SOURCE_MICROPHONE;
await reciter.room.localParticipant!.publishTrack(track, options);

/** When each beep was handed to his microphone, and when each was heard; and when each frame reached the ear. */
interface Beep {
  at: number;
  hz: number;
}
const sent: Beep[] = [];
let heard: Beep[] = [];
let frames: number[] = [];
const listener = new Phone();
listener.room.on(RoomEvent.TrackSubscribed, (remote: RemoteTrack) => {
  void (async () => {
    let inBeep: number | null = null;
    for await (const frame of new AudioStream(remote, RATE, 1)) {
      const at = now();
      frames.push(at);
      const beep = BEEPS_HZ.find((hz) => level(frame.data, hz) > BEEP_IS_OVER) ?? null;
      if (beep !== null && beep !== inBeep) heard.push({ at, hz: beep });
      inBeep = beep;
    }
  })();
});
await listener.room.connect(`ws://127.0.0.1:${PORT}`, passFor(room, "listener", false), { autoSubscribe: true, dynacast: false });

let speaking = true;
void (async () => {
  for (let count = 0; speaking; count += 1) {
    const from = (count * FRAME) % (voice.length - FRAME);
    const samples = voice.slice(from, from + FRAME);
    if (count % 100 < BEEP_FRAMES) {
      const hz = BEEPS_HZ[Math.floor(count / 100) % BEEPS_HZ.length];
      if (count % 100 === 0) sent.push({ at: now(), hz });
      for (let i = 0; i < FRAME; i += 1) samples[i] = Math.round(Math.sin((2 * Math.PI * hz * i) / RATE) * 0.3 * 32767);
    }
    await source.captureFrame(new AudioFrame(samples, RATE, 1, FRAME));
  }
})();

const { name, secret } = key();
const load = spawn(
  "lk",
  ["perf", "load-test", "--legacy-auth", "--room", room, "--audio-publishers", "0", "--subscribers", String(LISTENERS), "--duration", "2h", "--num-per-second", "10"],
  { env: { ...process.env, LIVEKIT_URL: `ws://127.0.0.1:${PORT}`, LIVEKIT_API_KEY: name, LIVEKIT_API_SECRET: secret, LIVEKIT_LEGACY_AUTH: "1", LK_NO_SKILLS_PROMPT: "1" }, stdio: "ignore" },
);
await sleep(12_000);

const server = execFileSync("/usr/sbin/lsof", ["-nP", "-t", `-iTCP:${PORT}`, "-sTCP:LISTEN"], { encoding: "utf8" }).trim().split("\n")[0];
/** The processor's time a process has used, in seconds, and its memory in MB. */
const used = (pid: string): { cpu: number; mb: number } => {
  const [time, rss] = execFileSync("/bin/ps", ["-o", "time=,rss=", "-p", pid], { encoding: "utf8" }).trim().split(/\s+/);
  return { cpu: time.split(":").reduce((sum, part) => sum * 60 + Number(part), 0), mb: Math.round(Number(rss) / 1024) };
};
const load1 = (): string => execFileSync("/usr/sbin/sysctl", ["-n", "vm.loadavg"], { encoding: "utf8" }).split(" ")[1];
const share = (values: number[], part: number): number => [...values].sort((a, b) => a - b)[Math.min(values.length - 1, Math.floor(values.length * part))] ?? NaN;

async function turn(withIt: boolean): Promise<void> {
  let program: ChildProcess | null = null;
  let ear = "";
  let says = "";
  if (withIt) {
    program = spawn(join(REPO, "server/follow.sh"), [], { env: { ...process.env, VOICE_PORT: String(PORT) }, stdio: ["pipe", "pipe", "pipe"] });
    program.stdout?.on("data", (part: Buffer) => (says += String(part)));
    await sleep(6000);
    // The live began before it did: it asks for Enter while he recites, which he does.
    program.stdin?.write("\n");
    ear = execFileSync("/usr/bin/pgrep", ["-P", String(program.pid)], { encoding: "utf8" }).trim();
  }
  await sleep(2000);
  sent.length = 0;
  heard = [];
  frames = [];
  const began = now();
  const before = { server: used(server), ear: ear === "" ? null : used(ear) };
  await sleep(seconds * 1000);
  const wall = (now() - began) / 1000;
  const after = { server: used(server), ear: ear === "" ? null : used(ear) };
  const gaps = frames.slice(1).map((at, i) => at - frames[i]);
  const ways = heard.map(({ at, hz }) => at - (sent.findLast((beep) => beep.hz === hz && beep.at <= at)?.at ?? NaN)).filter((ms) => !Number.isNaN(ms));
  const cells = [
    withIt ? "with" : "without",
    (frames.length / wall).toFixed(1),
    Math.max(...gaps).toFixed(0),
    share(ways, 0.5).toFixed(0),
    share(ways, 0.9).toFixed(0),
    `${ways.length} of ${sent.length}`,
    (((after.server.cpu - before.server.cpu) / wall) * 100).toFixed(1),
    after.ear === null ? "" : (((after.ear.cpu - before.ear!.cpu) / wall) * 100).toFixed(1),
    after.ear === null ? "" : String(after.ear.mb),
    load1(),
  ];
  console.log(`| ${cells.join(" | ")} |`);
  if (withIt && !says.includes("His voice arrives.")) console.log(`# it did not hear him:\n${says}`);
  program?.kill("SIGINT");
  await sleep(1500);
}

console.log(`# ${LISTENERS} listeners and one of ours, ${turns} times ${seconds} seconds of each`);
console.log("| The program | Frames a second at the ear | Longest gap, ms | His microphone to the ear: half, ms | nine in ten, ms | Beeps heard | Voice server, % of a core | The ear, % of a core | The ear, MB | The Mac's load |");
console.log("|---|---|---|---|---|---|---|---|---|---|");
for (let count = 0; count < turns; count += 1) {
  await turn(false);
  await turn(true);
}
speaking = false;
load.kill("SIGINT");
await asService("DeleteRoom", { room }, { roomCreate: true });
process.exit(0);
