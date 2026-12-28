/**
 * A voice server that is stopped and started in the middle of a live (docs/specs/realtime.md, "The room made again"):
 * the functions in the Firebase emulator suite, a voice server and the program beside it, all real, and both of the
 * last ended without a word and begun again, as they are together (`server/start.sh`). Every pass is `voicePass`'s and
 * every order is written by a live's own ask.
 *
 *   server/try.sh "node --experimental-strip-types --test ../../tooling/voice-trial/again.test.ts"
 *
 * **The voice server is this test's own,** at a port of its own, started and ended by it: the one that `try.sh` started
 * is left alone, and so is any other on this Mac.
 */
import assert from "node:assert/strict";
import { type ChildProcess, spawn } from "node:child_process";
import { copyFileSync, mkdtempSync, openSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, before, test } from "node:test";
import type { InLive } from "./in-live.ts";

const HERE = new URL(".", import.meta.url).pathname;
process.env.VOICE_PORT = String(Number(process.env.VOICE_PORT ?? 7880) + 20);
// Read once, as they are loaded: so only now that the port is this test's own.
const world = await import("./world.ts");
const { closed, house, programBegins, programEnds, InLive: OneInLive } = await import("./in-live.ts");
const { did, everything, member, refusal } = await import("../../firebase/functions/emulator/world.ts");
const { ChangedApp, KEPT, PORT, asService, askToPublish, now, people, read, record, sleep, until } = world;

const [RECITER, SPEAKER] = [400, 700];
/** How long after a try that found no room the app makes the next (`VoiceLiveSound`). */
const AGAIN = 2000;

const kept = mkdtempSync(join(tmpdir(), "albayt-again-"));
for (const file of ["keys.env", "keys.yaml"]) copyFileSync(join(KEPT, file), join(kept, file));
let server: ChildProcess | null = null;

async function serverBegins(): Promise<void> {
  const log = openSync(join(KEPT, "again.log"), "a");
  const env = { PATH: process.env.PATH, HOME: process.env.HOME, VOICE_PORT: String(PORT), VOICE_KEPT: kept };
  server = spawn(join(HERE, "server.sh"), ["--alone"], { env, stdio: ["ignore", log, log] });
  const began = now();
  while (!(await fetch(`http://127.0.0.1:${PORT}`).then(() => true, () => false))) {
    assert.ok(now() - began < 10_000 && server?.exitCode === null, "the voice server did not start (build/voice-trial/again.log)");
    await sleep(50);
  }
}
/** As if the Mac had lost its power: nobody is told anything. One that has ended already is not waited for. */
async function serverEnds(): Promise<void> {
  const running = server;
  server = null;
  if (running === null || running.exitCode !== null) return;
  await new Promise((resolve) => {
    running.once("exit", resolve);
    running.kill("SIGKILL");
  });
}

/** Both are stopped, are gone for a while, and are started again. */
async function startedAgain(meanwhile: () => Promise<unknown> = () => sleep(3000)): Promise<void> {
  await serverEnds();
  programEnds();
  for (const each of [reciter, listener, moderator]) void each.sound.leave();
  await meanwhile();
  await serverBegins();
  await programBegins();
}

/** The way back of a phone, as the app's is: a pass and a joining, and the next try two seconds after one that failed. */
async function wayBack(one: InLive, from: number): Promise<{ tries: number; ms: number }> {
  for (let tries = 1; ; tries += 1) {
    const tried = await ChangedApp.join(await one.pass());
    tried.close();
    if (tried.answer.opened) {
      const ms = Math.round(now() - from);
      await one.hears();
      return { tries, ms };
    }
    assert.ok(now() - from < 30_000, "nobody comes back in thirty seconds");
    await sleep(AGAIN);
  }
}

let live: string;
let reciter: InLive;
let listener: InLive;
let speaker: InLive;
let moderator: InLive;
let removed: InLive;
/** What two people held who may not use it any more: the pass of the one removed, and the leave the voice server gave the other. */
const saved = { removed: "", leave: "" };
let there: ReturnType<typeof setInterval>;

type Kept = { sid: string; metadata: string };
const rooms = async (): Promise<Kept[]> =>
  ((await asService("ListRooms", { names: [live] }, { roomList: true })).body.rooms as Kept[]).map(({ sid, metadata }) => ({ sid, metadata }));
/** Everybody in the room as the voice server has them: their connection, their leave, and their open microphones. */
const inIt = async (): Promise<object[]> => {
  type One = { identity: string; sid: string; permission: object; tracks: { sid: string; muted?: boolean }[] };
  const all = (await people(live)).body.participants as One[];
  return all.map(({ identity, sid, permission, tracks }) => ({ identity, sid, permission, tracks: tracks.map((each) => [each.sid, each.muted === true]) }))
    .sort((one, other) => one.identity.localeCompare(other.identity));
};
const roomOrders = async (): Promise<(string | null)[]> =>
  [...(await everything())].filter(([path, order]) => path.startsWith("voiceOrders/") && order.kind === "MakeRoom").map(([, order]) => order.answer as string | null);
const met = async (pass: string): Promise<string> => {
  const tried = await askToPublish(pass, "MICROPHONE", 600);
  return tried.opened ? (tried.published ? "in, and may speak" : "in, and only listens") : `refused ${tried.status}`;
};

before(async () => {
  await serverBegins();
  const top = await house();
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_000, minute: 900, repeat: "Once", days: [] };
  live = (await did("house", top.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
  const some = await Promise.all([member(), member(), member(), member()]);
  await did("house", top.token, { ask: "give", of: some[2].id, to: "Moderator" });
  reciter = new OneInLive(top, live);
  [listener, speaker, moderator, removed] = some.map((who) => new OneInLive(who, live));
  await reciter.ask("Begin");
  for (const each of [listener, speaker, moderator, removed]) await each.ask({ ask: "Enter", way: "Inside" });
  there = setInterval(() => void reciter.see().catch(() => {}), 3000);
  await reciter.hears();
  await reciter.sound.speak(RECITER);
  for (const each of [listener, moderator]) await each.hears();
});

after(async () => {
  clearInterval(there);
  await closed();
  await serverEnds();
  rmSync(kept, { recursive: true, force: true });
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

test("a room that is there stays as it is, with everybody in it, however often its reciter asks for his pass", async () => {
  await reciter.ask("StartBreak");
  await speaker.ask("RaiseHand");
  await reciter.ask({ ask: "Accept", person: speaker.who.id });
  await speaker.hears();
  await speaker.ask("OpenMic");
  await speaker.sound.speakOnceGiven(SPEAKER);
  await until("both are heard", () => listener.sound.lastHeard(speaker.name, SPEAKER) !== undefined && listener.sound.lastHeard(reciter.name, RECITER) !== undefined);
  const events = () => [reciter, listener, speaker, moderator].map((each) => each.sound.events.length);
  const before = [await rooms(), await inIt(), events()];
  assert.equal((before[0] as Kept[]).length, 1);
  const already = (await roomOrders()).length;
  // Two presses at once, and one more.
  await Promise.all([reciter.pass(), reciter.pass()]);
  await reciter.pass();
  const began = now();
  while ((await roomOrders()).filter((answer) => answer === "Done").length < already + 3) {
    assert.ok(now() - began < 5000, `not carried out: ${JSON.stringify(await roomOrders())}`);
    await sleep(20);
  }
  const from = now();
  await sleep(700);
  assert.deepEqual([await rooms(), await inIt(), events()], before, "the same room, the same people, the same leave, and nothing happened to a phone");
  assert.deepEqual(listener.sound.hears(from + 300), { [reciter.name]: [RECITER], [speaker.name]: [SPEAKER] });
});

test("a voice server that was stopped and started has the room again by its reciter's pass, and by nobody else's", async () => {
  // One is removed, and one is on the stage no more: each has an app that kept what it was given. The first's is made
  // in the last moment, and is dated past the one in which they are removed.
  await removed.hears();
  saved.removed = await removed.pass();
  await reciter.ask({ ask: "Remove", person: removed.who.id });
  assert.ok(read(saved.removed).nbf > Date.now() / 1000, "dated ahead still, now that they are removed");
  await speaker.sound.leave();
  const cheat = await ChangedApp.join(await speaker.pass());
  await speaker.ask("CloseMic");
  await speaker.ask("OpenMic");
  await until("the voice server hands the app a token that may publish", () => cheat.tokens.some((token) => read(token).video.canPublish === true));
  saved.leave = cheat.tokens.filter((token) => read(token).video.canPublish === true).at(-1) as string;
  await reciter.ask("Resume");
  assert.deepEqual([await met(saved.removed), await met(saved.leave)], ["refused 401", "refused 401"], "neither is worth anything");
  cheat.close();

  await startedAgain();
  const started = now();
  // It has forgotten the room, and whoever else asks for a pass is given one that opens nothing.
  const before = (await roomOrders()).length;
  for (const each of [listener, speaker, moderator]) assert.equal(await met(await each.pass()), "refused 404");
  assert.deepEqual(await rooms(), []);
  assert.equal((await roomOrders()).length, before, "nothing was ordered for them");

  const [his, theirs, hers] = await Promise.all([reciter, listener, moderator].map((each) => wayBack(each, started)));
  record("he, one who listens and one who moderates are back: tries, and ms since the voice server was there again", [his, theirs, hers]);
  assert.ok(his.tries <= 2, "in with the pass that had the room made, or with the next");
  assert.ok(theirs.ms <= his.ms + AGAIN + 1000 && hers.ms <= his.ms + AGAIN + 1000, "and the others with the next try after it");
  assert.equal((await rooms()).length, 1);
  await reciter.sound.speak(RECITER);
  await until("he is heard again", () => [listener, moderator].every((each) => each.sound.lastHeard(reciter.name, RECITER) !== undefined));
  const { number } = await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: 7 } });
  await until("a change of the live is the new room's word", () => Number(listener.sound.room.metadata) === number);
});

test("what the voice server was told to refuse before it was stopped, it refuses after", async () => {
  assert.equal((await rooms()).length, 1);
  assert.equal((await reciter.see()).view.phase, "Reciting", "he recites, and nobody but him may be heard");
  assert.deepEqual([await met(saved.removed), await met(saved.leave)], ["refused 401", "refused 401"]);
  // Whoever only gave their leave back is let in with a pass of their own, to listen.
  assert.equal(await met(await speaker.pass()), "in, and only listens");
});

test("nor does it let them in when the room is made because its reciter, who was away, enters again", async () => {
  clearInterval(there);
  await startedAgain(async () => {
    // By the rules he is away ten seconds after his phone was next due.
    const began = now();
    while ((await listener.see()).view.phase !== "ReciterAway") {
      assert.ok(now() - began < 30_000);
      await sleep(500);
    }
  });
  const started = now();
  assert.deepEqual(await rooms(), []);
  assert.equal((await reciter.ask({ ask: "Enter", way: "Inside" })).view.phase, "Break");
  assert.equal((await rooms()).length, 1, "it is there before he is told that he is back");
  assert.deepEqual([await met(saved.removed), await met(saved.leave)], ["refused 401", "refused 401"]);
  // His leave was taken while he was away, and that could be carried out only now: his first pass may be refused with it.
  for (const each of [reciter, listener, moderator]) await wayBack(each, started);
});

test("a live that is over has no room made", async () => {
  const last = await reciter.pass();
  await reciter.ask({ ask: "End", keepChat: false });
  await until("everyone is out", () => [reciter, listener, moderator].every((each) => each.sound.events.some((event) => event.what.startsWith("disconnected"))));
  assert.equal(await refusal("voicePass", reciter.who.token, { ask: "live", live, phone: `phone-${reciter.who.id}` }), "LiveEnded");
  await sleep(1000);
  assert.deepEqual(await rooms(), []);
  assert.equal(await met(last), "refused 404");
});
