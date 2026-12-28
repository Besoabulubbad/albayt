import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { after, before, test } from "node:test";
import { pathToFileURL } from "node:url";
import type * as Lives from "../src/accounts/lives.ts";
import type * as Onair from "../src/accounts/onair.ts";
import type * as Voice from "../src/accounts/voice.ts";
import { type Doc, Store, anotherLive } from "./store.ts";

/**
 * The room made again (docs/specs/realtime.md, of that name): the pass of a live's own reciter has its room made. The
 * live is the real one, judged by the real rules; the database is a few lines in memory, in which something else can
 * happen in the very moment between two readings. What a voice server makes of the order is
 * `tooling/voice-trial/again.test.ts`. The functions are read as they are built for a deploy.
 */
const out = "lib-room";
let onair: typeof Onair;
let lives: typeof Lives;
let voice: typeof Voice;

before(async () => {
  rmSync(out, { recursive: true, force: true });
  execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
  const built = async (name: string) => import(pathToFileURL(`${process.cwd()}/${out}/accounts/${name}.js`).href);
  onair = (await built("onair")) as typeof Onair;
  lives = (await built("lives")) as typeof Lives;
  voice = (await built("voice")) as typeof Voice;
});
after(() => rmSync(out, { recursive: true, force: true }));

const NOW = Date.UTC(2027, 0, 1, 15, 0);
const KEY = { name: "a-name", secret: "a-word-of-this-test" };
type Given = { done?: { pass: string; room: string }; refused?: string };

/** A live «أحمد» recites, in a break: «سارة» listens, «عمر» moderates, and «هدى» speaks on the stage. */
async function live() {
  const store = new Store();
  store.docs.set("private/voice", { heard: Date.now() });
  for (const [id, role] of [["ahmad", "Reciter"], ["sara", "Member"], ["omar", "Moderator"], ["huda", "Member"]]) {
    store.docs.set(`accounts/${id}`, { role, name: null, picture: null });
  }
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_819, minute: 900, repeat: "Once", days: [] };
  anotherLive(store);
  const id = ((await lives.setLive(store.house, "ahmad", { plan, zone: "UTC", now: true }, NOW)) as { done: { live: string } }).done.live;
  const ask = async (by: string, what: object): Promise<void> => {
    const said = (await onair.askLive(store.house, by, { live: id, phone: "p", what }, NOW)) as { done?: object };
    assert.ok(said.done, `${by} ${JSON.stringify(what)}: ${JSON.stringify(said)}`);
  };
  await ask("ahmad", { ask: "Begin" });
  for (const who of ["sara", "omar", "huda"]) await ask(who, { ask: "Enter", way: "Inside" });
  await ask("ahmad", { ask: "StartBreak" });
  await ask("huda", { ask: "RaiseHand" });
  await ask("ahmad", { ask: "Accept", person: "huda" });
  await ask("huda", { ask: "OpenMic" });
  const pass = async (by: string): Promise<Given> => (await voice.pass(store.house, by, id, "p", NOW, () => KEY)) as Given;
  /**
   * What is ordered of the room and stands: an order somebody waited for is deleted once it was answered. The state's
   * number and the word of the place are waited for by nobody, and make no room.
   */
  const ordered = (): Doc[] =>
    store.held("voiceOrders/").map((path) => store.docs.get(path) as Doc).filter(({ kind }) => kind !== "SetWord" && kind !== "SetPlace");
  assert.deepEqual(ordered(), [], "what was ordered until now was waited for");
  return { store, id, ask, pass, ordered };
}

test("the pass of a live's own reciter has its room made, with the state's number, and nobody waits for it", async () => {
  const { store, id, pass, ordered } = await live();
  const { done } = await pass("ahmad");
  assert.equal(done?.room, id);
  const [order, ...more] = ordered();
  assert.deepEqual(more, []);
  const { at, ...said } = order;
  assert.deepEqual(said, { kind: "MakeRoom", room: id, who: null, word: store.words.at(-1), answer: null });
  assert.ok(Date.now() - (at as number) < 5000, "dated by the clock an order's age is told by");
  // Two presses at once are two orders, each of its own number: neither is lost, and none is written over.
  await Promise.all([pass("ahmad"), pass("ahmad")]);
  assert.equal(ordered().length, 3);
});

test("no other person's pass has a room made: who listens, who moderates, who speaks on the stage", async () => {
  const { store, pass, ordered } = await live();
  const from = store.log.length;
  for (const who of ["sara", "omar", "huda"]) assert.ok((await pass(who)).done, who);
  assert.deepEqual(ordered(), []);
  assert.deepEqual(store.log.slice(from).filter((line) => !line.startsWith("read ")), [], "nor is it looked whether to");
});

test("a live that is over has no room made, even one that ends in the very moment he asks", async () => {
  for (const [keepChat, phase] of [[false, "Ended"], [true, "AfterChat"]]) {
    const { store, id, ask, pass, ordered } = await live();
    // It ran when his pass was judged, and is over when his room is about to be ordered.
    store.before = { line: `hold liveStates/${id}`, does: () => ask("ahmad", { ask: "End", keepChat }) };
    await pass("ahmad");
    assert.equal((store.docs.get(`liveStates/${id}`) as Doc).phase, phase, "it did end in between");
    assert.deepEqual(ordered(), []);
    assert.equal((await pass("ahmad")).refused, "LiveEnded");
    assert.deepEqual(ordered(), []);
  }
});

test("one whose role was taken has no room made and may not speak, also where his live could not be told of it", async () => {
  const { store, id, pass, ordered } = await live();
  const maySpeak = ({ done }: Given): unknown =>
    (JSON.parse(Buffer.from((done as { pass: string }).pass.split(".")[1], "base64url").toString()) as { video: { canPublish: boolean } }).video.canPublish;
  // It is taken in the very moment he asks: his pass was judged before it, and is taken back with his leave.
  store.before = { line: `hold liveStates/${id}`, does: () => onair.roleChanged(store.house, "ahmad", "Member", NOW) };
  await pass("ahmad");
  assert.equal((store.docs.get(`liveStates/${id}`) as Doc).reciterHolds, false, "it was taken in between");
  assert.deepEqual(ordered(), []);
  assert.equal(maySpeak(await pass("ahmad")), false);

  const other = await live();
  assert.equal(maySpeak(await other.pass("ahmad")), true);
  const already = other.ordered().length;
  other.store.docs.set("accounts/ahmad", { role: "Member", name: null, picture: null });
  assert.equal((other.store.docs.get(`liveStates/${other.id}`) as Doc).reciterHolds, true, "his live does not know it");
  assert.equal(maySpeak(await other.pass("ahmad")), false);
  assert.equal(other.ordered().length, already);
});

test("an order that could not be written keeps his pass from nobody, and the log says so in fixed words", async () => {
  const { store, id, pass, ordered } = await live();
  store.before = { line: `hold liveStates/${id}`, does: () => Promise.reject(new Error("words nobody may read")) };
  const kept = [process.stdout.write, process.stderr.write] as const;
  let log = "";
  const catching = ((chunk: string | Uint8Array) => ((log += String(chunk)), true)) as typeof process.stdout.write;
  [process.stdout.write, process.stderr.write] = [catching, catching];
  let given: Given;
  try {
    given = await pass("ahmad");
  } finally {
    [process.stdout.write, process.stderr.write] = kept;
  }
  assert.ok(given.done);
  assert.deepEqual(ordered(), []);
  assert.ok(log.includes("NotWritten"), log);
  for (const word of [id, "ahmad", "words nobody"]) assert.ok(!log.includes(word), log);
});
