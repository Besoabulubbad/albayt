/**
 * The wheel that follows the reciter, whole (docs/specs/realtime.md, "The wheel that follows him"): the functions in the
 * Firebase emulator suite, the voice server on this Mac, the program of the service's orders and the program that hears
 * him, all four real, and phones that show what the page's table says ([Wheel]).
 *
 *   VOICE_PORT=17880 server/try.sh "node --experimental-strip-types --test ../../tooling/voice-trial/wheel.test.ts"
 *
 * In the engine's place stands `pitch-engine/`, so an ayah is a pitch: 400 Hz is الفاتحة ١, 700 Hz ٢, and so on. What
 * the engine itself makes of a recitation is scored elsewhere (docs/testing/verse-tracking.md).
 */
import assert from "node:assert/strict";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, afterEach, before, test } from "node:test";
import { type Person, did, member } from "../../firebase/functions/emulator/world.ts";
import { livesOf, recordFrom, toldIn } from "../../server/src/ear/record.ts";
import { Program, anEar } from "./follow-program.ts";
import { InLive, beside, closed, house } from "./in-live.ts";
import { ChangedApp, PITCHES, Phone, asService, now, people, read, record, sleep, spread, until } from "./world.ts";
import { Wheel } from "./wheels.ts";

/** The pitch of an ayah of الفاتحة. The fifth is one the engine is too slow for, and is not used. */
const ayah = (number: number): number => PITCHES[number - 1];
const { ear, gone } = anEar();
const written = mkdtempSync(join(tmpdir(), "albayt-record-"));
let top: Person;
let program: Program;
let records = 0;
let recordFile = "";
const inLives: InLive[] = [];
const wheels: Wheel[] = [];
let there: ReturnType<typeof setInterval>;

async function hearsHim(wheel = true): Promise<void> {
  recordFile = join(written, `${(records += 1)}.tsv`);
  program = new Program(ear, { wheel, record: recordFile });
  await program.tells("locked in and ready", 0, 15_000);
}

before(async () => {
  top = await house();
  // Each says that it is there, as the app does.
  there = setInterval(() => inLives.forEach((each) => void each.see().catch(() => {})), 3000);
  await hearsHim();
});
afterEach(async () => {
  wheels.splice(0).forEach((wheel) => wheel.stop());
  const all = inLives.splice(0);
  await all[0]?.tries({ ask: "End", keepChat: false });
  await Promise.all(all.map((each) => each.sound?.leave()));
});
after(async () => {
  clearInterval(there);
  await program.end();
  await closed();
  gone();
  rmSync(written, { recursive: true, force: true });
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

const shows = (wheel: Wheel, what: string, limitMs = 8000): Promise<number> =>
  until(what, () => wheel.wheel === what, limitMs).catch((error) => {
    throw new Error(`${String(error)}\nit shows ${wheel.wheel}; the program:\n${program.lines.slice(-8).join("\n")}`);
  });
const allShow = async (what: string, limitMs?: number): Promise<number> =>
  Math.max(...(await Promise.all(wheels.map((wheel) => shows(wheel, what, limitMs)))));

/** A live of الفاتحة that has begun: its reciter at the first ayah, and two who listen, each with a wheel. */
async function aLive() {
  const plan = { title: "تلاوة", portion: { kind: "Surah", number: 1 }, day: 20_000, minute: 900, repeat: "Once", days: [] };
  const live = (await did("house", top.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
  const [reciter, one, other] = [new InLive(top, live), new InLive(await member(), live), new InLive(await member(), live)];
  await reciter.ask("Begin");
  inLives.push(reciter, one, other);
  for (const each of [one, other]) await each.ask({ ask: "Enter", way: "Inside" });
  await reciter.ask({ ask: "MovePlace", ayah: { surah: 1, ayah: 1 } });
  for (const each of inLives) await each.hears();
  await reciter.sound.speak(ayah(1));
  wheels.push(...inLives.map((each) => new Wheel(each)));
  await allShow("1:1 Following", 15_000);
  return { live, reciter, one, other };
}
const press = (reciter: InLive, number: number) => reciter.ask({ ask: "MovePlace", ayah: { surah: 1, ayah: number } });

/** What the reciter carries, by the voice server itself. */
async function carried(him: InLive): Promise<{ attributes: Record<string, string>; metadata?: string; permission: { can_publish?: boolean } }> {
  const all = (await people(him.live)).body.participants as { identity: string; attributes: Record<string, string>; permission: { can_publish?: boolean } }[];
  return all.find(({ identity }) => identity === him.name)!;
}

test("every wheel goes from ayah to ayah with him and nobody presses, and the service learns of it with no phone asking", async () => {
  const { reciter, one } = await aLive();
  const number = wheels[1].number;
  const asked = wheels.map((wheel) => wheel.asked);
  const took: number[] = [];
  for (const next of [2, 3, 4, 6, 7]) {
    const from = now();
    reciter.sound.tone(ayah(next));
    await allShow(`1:${next} Following`);
    took.push(now() - from);
  }
  record("from the first sound of an ayah to the last of three wheels on it, with an engine that names it at once, ms", spread(took));
  await until("the service has the ayah", () => wheels[1].wheel === "1:7 Following");
  await sleep(2500);
  const seen = await one.see();
  assert.deepEqual([seen.view.place, seen.view.placeCount], [{ surah: 1, ayah: 7 }, 1], "the service has it, and nobody put it");
  assert.equal(seen.number, number, "the live's number does not rise for it");
  assert.deepEqual(wheels.map((wheel) => wheel.asked), asked, "so no phone asked");
  // Each ayah once and in its order: the wheel never went back and forth.
  for (const wheel of wheels) {
    const ayahs = wheel.shown.map((each) => each.ayah).filter((each, at, all) => each !== all[at - 1]);
    assert.deepEqual(ayahs, ["1:1", "1:2", "1:3", "1:4", "1:6", "1:7"]);
  }
});

test("a person's word is on every wheel at once and the Mac goes on from there, and not back", async () => {
  const { reciter, one } = await aLive();
  reciter.sound.tone(ayah(2));
  await allShow("1:2 Following");
  // He moves it by his finger while the engine goes on naming the second.
  const pressed = now();
  await press(reciter, 6);
  await until("every wheel is on the sixth", () => wheels.every((wheel) => wheel.now.ayah === "1:6"));
  record("from the reciter's press to the last of three wheels on it, ms", Math.round(now() - pressed));
  await sleep(6000);
  for (const wheel of wheels) assert.equal(wheel.now.ayah, "1:6", "what the engine names behind it moves nothing");
  // He recites it, and on: it follows as ever.
  reciter.sound.tone(ayah(6));
  await allShow("1:6 Following");
  reciter.sound.tone(ayah(7));
  await allShow("1:7 Following");
  // The ayah the service has already, pressed again: the Mac may have gone on in this very second.
  await press(reciter, 7);
  await press(reciter, 7);
  assert.equal((await one.see()).view.placeCount, 4);
  await until("the Mac has it", async () => ((await carried(reciter)).attributes.heard ?? "").startsWith("4 "));
  // Back three ayahs, by the person's own hand, and a moderator's would be the same.
  await press(reciter, 3);
  await until("back", () => wheels.every((wheel) => wheel.now.ayah === "1:3"));
  reciter.sound.tone(ayah(3));
  await allShow("1:3 Following");
  await sleep(1500);
  const [live] = livesOf(recordFrom(readFileSync(recordFile, "utf8")).rows).slice(-1);
  const sets = live.filter(({ what }) => what === "set").map(({ parts }) => parts.join(" "));
  // Two presses in one second may come to the Mac as one, the last.
  for (const each of ["1 1:1", "2 1:6", "4 1:7", "5 1:3"]) assert.ok(sets.some((set) => set.startsWith(`${each} reciting`)), `${each}: ${sets.join("; ")}`);
  const { ayah: last, head } = toldIn(live).at(-1)!;
  assert.deepEqual([last, head], [[1, 3], "Following"]);
});

test("in a break the ayah is the one he ended with, whoever speaks, and his play goes on from it", async () => {
  const { reciter, one } = await aLive();
  reciter.sound.tone(ayah(3));
  await allShow("1:3 Following");
  // Straight after the ayah was heard: the service may not have it yet.
  await reciter.ask("StartBreak");
  await allShow("1:3 ByHand");
  reciter.sound.tone(ayah(7));
  await sleep(6000);
  for (const wheel of wheels) assert.equal(wheel.wheel, "1:3 ByHand", "what he says in a break moves nothing");
  assert.deepEqual((await one.see()).view.place, { surah: 1, ayah: 3 });
  reciter.sound.tone(ayah(4));
  await reciter.ask("Resume");
  await allShow("1:4 Following");
  for (const wheel of wheels) assert.equal(wheel.shown.some((each) => each.ayah === "1:7"), false);
});

test("the program killed: the voice goes on, no wheel moves, its head says so in time, and a new one goes on by itself", async () => {
  const { reciter, one } = await aLive();
  reciter.sound.tone(ayah(2));
  await allShow("1:2 Following");
  await program.end("SIGKILL");
  const died = now();
  reciter.sound.tone(ayah(3));
  await allShow("1:2 Stopped", 30_000);
  record("from the program's death to «التتبّع متوقف» on the last of three wheels, s", Math.round((now() - died) / 100) / 10);
  for (const wheel of wheels) assert.equal(wheel.now.ayah, "1:2", "no phone shows another ayah");
  assert.ok(now() - (one.sound.lastHeard(reciter.name, ayah(3)) as number) < 500, "the voice goes on");
  // A hand moves it as today.
  await press(reciter, 3);
  await allShow("1:3 ByHand");
  // Started again in the middle of the live, it needs nobody to say who recites.
  await hearsHim();
  await allShow("1:3 Following", 15_000);
  assert.equal(program.says("Press Enter while he recites"), false);
  reciter.sound.tone(ayah(4));
  await allShow("1:4 Following");
  // Killed and started again while nobody pressed: it goes on from the ayah it had heard itself.
  await program.end("SIGKILL");
  await hearsHim();
  await sleep(1500);
  for (const wheel of wheels) assert.equal(wheel.now.ayah, "1:4");
});

test("the ear frozen, or the engine too slow for him: the head says it, the ayah stays, and it comes back to the present one", async () => {
  const { reciter } = await aLive();
  const it = program.ear();
  process.kill(it, "SIGSTOP");
  try {
    reciter.sound.tone(ayah(2));
    await allShow("1:1 Stopped", 27_000);
  } finally {
    process.kill(it, "SIGCONT");
  }
  await allShow("1:2 Following", 15_000);
  reciter.sound.tone(ayah(5));
  await sleep(6000);
  reciter.sound.tone(ayah(7));
  await allShow("1:7 Following", 20_000);
});

test("ended by its own hand, every wheel is by hand at once, on the ayah it is on", async () => {
  const { reciter } = await aLive();
  reciter.sound.tone(ayah(2));
  await allShow("1:2 Following");
  await program.end();
  await allShow("1:2 ByHand", 2000);
  await hearsHim();
});

test("a press whose order the Mac gets late or not at all is on every wheel all the same, and the two come together again", async () => {
  const { reciter } = await aLive();
  reciter.sound.tone(ayah(2));
  await allShow("1:2 Following");
  // The program of the orders stands still for longer than an order for the place may be old.
  const orders = beside().pid as number;
  process.kill(orders, "SIGSTOP");
  try {
    await press(reciter, 6);
    await sleep(6000);
  } finally {
    process.kill(orders, "SIGCONT");
  }
  await until("every wheel is on the sixth", () => wheels.every((wheel) => wheel.now.ayah === "1:6"), 15_000);
  await until("the Mac has it too", () => wheels.every((wheel) => wheel.now.head !== "ByHand"), 15_000);
  const [count] = (await carried(reciter)).attributes.set.split(" ");
  assert.equal(count, "2");
  reciter.sound.tone(ayah(7));
  await allShow("1:7 Following");
});

test("his phone goes and comes back, with an old word on him, and no wheel goes back with it", async () => {
  const { live, reciter, one } = await aLive();
  reciter.sound.tone(ayah(2));
  await allShow("1:2 Following");
  // What the voice server hands his phone at each change of what he carries: a token that has all of it. A second
  // connection of his takes the first one's place, as his phone does when it comes back.
  const other = await ChangedApp.join(await reciter.pass());
  await until("a token with an old `heard` on it", () => other.tokens.some((token) => "heard" in carriedBy(token)), 15_000);
  const old = other.tokens.find((token) => "heard" in carriedBy(token)) as string;
  other.close();
  await reciter.hears();
  await reciter.sound.speak(ayah(3));
  wheels.splice(0, 1).forEach((wheel) => wheel.stop());
  await allShow("1:3 Following", 20_000);
  await reciter.sound.leave();
  const marks = wheels.map((wheel) => wheel.shown.length);
  reciter.sound = await Phone.join(old);
  await sleep(300);
  await reciter.sound.speak(ayah(4));
  await allShow("1:4 Following", 20_000);
  wheels.forEach((wheel, at) => assert.equal(wheel.shown.slice(marks[at]).some((each) => ["1:1", "1:2"].includes(each.ayah)), false, JSON.stringify(wheel.shown.slice(marks[at]))));
  assert.equal((await one.see()).view.phase, "Reciting", live);
});
const carriedBy = (token: string): Record<string, string> => (read(token) as unknown as { attributes?: Record<string, string> }).attributes ?? {};

test("the words of the place, his leave to speak and what his pass says of him do not touch one another", async () => {
  const { live, reciter } = await aLive();
  const first = await carried(reciter);
  assert.equal(first.attributes.portion, "Surah 1");
  assert.equal(first.permission.can_publish, true);
  await press(reciter, 2);
  await until("the set is on him", () => wheels[0].wheel.startsWith("1:2"));
  const him = { room: live, identity: reciter.name };
  await asService("UpdateParticipant", { ...him, permission: { can_subscribe: true, can_publish: true, can_publish_sources: ["MICROPHONE"], can_publish_data: false } }, { roomAdmin: true, room: live });
  const then = await carried(reciter);
  assert.deepEqual([then.attributes.portion, then.permission.can_publish, then.metadata], ["Surah 1", true, first.metadata]);
  assert.match(then.attributes.set, /^2 1:2 reciting \d+$/);
  assert.match(then.attributes.heard, /^\d+ 1:\d Following|Unsure \d+$/);
  // No phone can write any of the three: not even his.
  await reciter.sound.room.localParticipant!.setAttributes({ heard: "9 1:7 Following 99999999999999" }).catch(() => {});
  await sleep(500);
  assert.notEqual((await carried(reciter)).attributes.heard, "9 1:7 Following 99999999999999");
});

test("an app of today beside a new one learns of every press as fast as before, and of nothing else", async () => {
  const { live, reciter } = await aLive();
  const today = new InLive(await member(), live);
  await today.ask({ ask: "Enter", way: "Inside" });
  await today.hears();
  inLives.push(today);
  const old = new Wheel(today, { old: true });
  wheels.push(old);
  await until("it has the live", () => old.now.ayah !== "-");
  const took: Record<"old" | "new", number[]> = { old: [], new: [] };
  for (const next of [2, 3, 4, 6]) {
    const from = now();
    await Promise.all([
      press(reciter, next),
      until(`the old one is on ${next}`, () => old.now.ayah === `1:${next}`).then(() => took.old.push(now() - from)),
      until(`the new one is on ${next}`, () => wheels[1].now.ayah === `1:${next}`).then(() => took.new.push(now() - from)),
    ]);
    reciter.sound.tone(ayah(next));
    await sleep(1500);
  }
  record("a press on an app of today, ms", spread(took.old));
  record("a press on a new app beside it, ms", spread(took.new));
  const asked = old.asked;
  reciter.sound.tone(ayah(7));
  await shows(wheels[1], "1:7 Following");
  assert.deepEqual([old.now.ayah, old.asked], ["1:6", asked], "the Mac's ayah is not told to it, and costs it nothing");
});
