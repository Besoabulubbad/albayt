/**
 * The service's orders, carried out by the program on the Mac (ADR 0059, "Confirmation"): the Firebase emulator
 * suite, the voice server on this Mac, and between them the program itself, started as a process of its own with
 * its one word. Everything asked of the voice server here goes by an order a function writes; nothing is asked of
 * it by the test but what is in a room. The promises are those of `voice.test.ts`.
 *
 *   server/try.sh          starts the voice server alone, runs this in the emulator suite, and stops both
 *
 * The times it writes down are an emulator's on one Mac: they say what the program and the voice server add, and
 * nothing of Google's database.
 */
import assert from "node:assert/strict";
import { type ChildProcess, spawn } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { createServer } from "node:http";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, afterEach, before, test } from "node:test";
import { type Person, call, change, empty, everything, look, member, put } from "../../firebase/functions/emulator/world.ts";
import { ChangedApp, Phone, SOCKET, aRoom, askToPublish, identity, key, now, passFor, people, read, record, sleep, spread, until } from "./world.ts";

const RECITER = 400;
const MEMBER = 700;
const HERE = new URL(".", import.meta.url).pathname;
const VOICE = SOCKET.replace(/^ws/, "http");
const DOOR = 7990;

// What the program asks of the voice server passes through here, unchanged, so that it can be counted.
const asked: string[] = [];
const counts = (method: string): number => asked.filter((each) => each === method).length;
let deaf = false;
const door = createServer((request, response) => {
  let body = "";
  request.on("data", (chunk) => (body += chunk));
  request.on("end", () => {
    const method = (request.url ?? "").split("/").at(-1) as string;
    asked.push(method);
    if (deaf) return request.socket.destroy();
    const headers = { Authorization: request.headers.authorization ?? "", "Content-Type": "application/json" };
    void fetch(`${VOICE}${request.url}`, { method: "POST", headers, body }).then(async (answer) => {
      response.statusCode = answer.status;
      response.end(await answer.text());
    });
  });
});

// The program.

const kept = mkdtempSync(join(tmpdir(), "albayt-voice-"));
const word = /^VOICE_PROGRAM_WORD=(.+)$/m.exec(readFileSync(".secret.local", "utf8"))?.[1] as string;
let program: ChildProcess | null = null;
let output = "";

function start(more: Record<string, string> = {}): void {
  const env = {
    PATH: process.env.PATH,
    FIREBASE_PROJECT: "demo-albayt",
    FIREBASE_API_KEY: "made-up",
    VOICE_FUNCTIONS: "http://127.0.0.1:5101/demo-albayt/europe-west1",
    VOICE_EMULATORS: "yes",
    VOICE_PROGRAM_WORD: word,
    VOICE_SERVER: `http://127.0.0.1:${DOOR}`,
    VOICE_KEPT: kept,
    LIVEKIT_API_KEY: key().name,
    LIVEKIT_API_SECRET: key().secret,
    ...more,
  };
  program = spawn("node", ["--experimental-strip-types", "--disable-warning=ExperimentalWarning", join(HERE, "../../server/src/main.ts")], { env });
  for (const stream of [program.stdout, program.stderr]) stream?.on("data", (data) => (output += String(data)));
}

async function stop(): Promise<void> {
  const running = program;
  program = null;
  if (running === null || running.exitCode !== null) return;
  await new Promise((resolve) => {
    running.once("exit", resolve);
    running.kill("SIGTERM");
  });
}

const there = async (): Promise<boolean> =>
  ((await call("trialVoice", null, { ask: "there" })).result as unknown as { there: boolean }).there;

async function isThere(): Promise<void> {
  const began = now();
  while (!(await there())) {
    assert.ok(now() - began < 20_000, `the program did not say it is there:\n${output}`);
    await sleep(50);
  }
}

// An order, as a live's ask gives it.

type Order = { kind: string; person?: string; number?: number };
type Carried = { carried: boolean; ms?: number; why?: string };
const took: number[] = [];

async function carry(room: string, ...orders: Order[]): Promise<Carried> {
  const called = await call("trialVoice", null, { ask: "carryOut", room, orders });
  const carried = called.result as unknown as Carried;
  assert.ok(carried !== undefined, JSON.stringify(called));
  if (carried.carried) took.push(carried.ms as number);
  return carried;
}
async function done(room: string, ...orders: Order[]): Promise<void> {
  const carried = await carry(room, ...orders);
  assert.equal(carried.carried, true, `${JSON.stringify(orders)}: ${JSON.stringify(carried)}\n${output}`);
}

const phones: Phone[] = [];
const enter = async (pass: string): Promise<Phone> => {
  const phone = await Phone.join(pass);
  phones.push(phone);
  return phone;
};
const orders = async (): Promise<string[]> => [...(await everything()).keys()].filter((path) => path.startsWith("voiceOrders/"));

before(async () => {
  await empty();
  await new Promise<void>((resolve) => door.listen(DOOR, "127.0.0.1", resolve));
  start();
  await isThere();
});
afterEach(async () => {
  await Promise.all(phones.splice(0).map((phone) => phone.leave()));
});
after(async () => {
  await stop();
  door.close();
  rmSync(kept, { recursive: true, force: true });
  await empty();
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

/** A live in تلاوة whose room an order made: its reciter speaking, a listener, and a person of the stage. */
async function aLive(what: string) {
  const room = aRoom(what);
  await done(room, { kind: "MakeRoom", number: 3 });
  const reciter = await enter(passFor(room, "reciter", true));
  const listener = await enter(passFor(room, "listener", false));
  const member = await enter(passFor(room, "member", false));
  await reciter.speak(RECITER);
  const ids = { reciter: identity("reciter", room), member: identity("member", room) };
  await until("the reciter is heard", () => listener.lastHeard(ids.reciter, RECITER) !== undefined);
  return { room, reciter, listener, member, ids };
}

test("a room an order made carries the reciter to a listener, says the state's number, and is closed by an order", async () => {
  const room = aRoom("made");
  // Nobody opens a room of their own: until the order there is none.
  assert.equal((await askToPublish(passFor(room, "reciter", true), "MICROPHONE", 300)).status, 404);
  await done(room, { kind: "MakeRoom", number: 3 });
  const reciter = await enter(passFor(room, "reciter", true));
  const listener = await enter(passFor(room, "listener", false));
  await reciter.speak(RECITER);
  const who = identity("reciter", room);
  await until("the reciter is heard", () => listener.lastHeard(who, RECITER) !== undefined);
  assert.equal(listener.room.metadata, "3", "the room's word is the state's number, handed over on joining");
  await done(room, { kind: "SetWord", number: 4 });
  await until("the number rises on a phone in the room", () => listener.room.metadata === "4");
  // Nobody is heard without leave, and an order that names a person nobody knows is not done.
  await assert.rejects(listener.speak(MEMBER), /NOT_ALLOWED/);
  assert.deepEqual(await carry(room, { kind: "GiveLeave", person: "nobody" }), { carried: false, why: "NotDone" });
  await done(room, { kind: "CloseRoom" });
  await until("everyone is out", () => [reciter, listener].every((phone) => phone.events.some((e) => e.what.startsWith("disconnected"))));
  assert.equal((await askToPublish(passFor(room, "listener", false), "MICROPHONE", 300)).status, 404);
  await done(room, { kind: "CloseRoom" });
  // No order is kept once its answer was read. The one that took back a leave nobody got was waited for by nobody.
  const left = await Promise.all((await orders()).map(async (path) => (await look(path))?.kind));
  assert.deepEqual(left, ["TakeLeave"]);
});

test("leave given by an order is heard, and leave taken by one is silent within a second and closes every token that gave it", async () => {
  const { room, listener, member, ids } = await aLive("leave");
  // A changed app on the stage beside the honest one: it keeps every token the server hands it.
  const cheatsPass = passFor(room, "cheat", false);
  const cheat = await ChangedApp.join(cheatsPass);
  await done(room, { kind: "GiveLeave", person: "member" }, { kind: "GiveLeave", person: "cheat" });
  await member.speakOnceGiven(MEMBER);
  await until("the member is heard", () => listener.lastHeard(ids.member, MEMBER) !== undefined);
  await until("the changed app holds a token that may publish", () => cheat.tokens.some((token) => read(token).video.canPublish === true));
  const askedAt = now();
  await done(room, { kind: "TakeLeave", person: "member" }, { kind: "TakeLeave", person: "cheat" });
  await sleep(1500);
  const still = Math.max(0, (listener.lastHeard(ids.member, MEMBER) as number) - askedAt);
  record("milliseconds a person was still heard after the service asked for their leave to be taken, by an order", Math.round(still));
  assert.ok(still < 1000);
  assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] }, "the reciter alone");
  for (const old of cheat.tokens) {
    const tried = await askToPublish(old, "MICROPHONE", 300);
    assert.deepEqual([tried.opened, tried.status], [false, 401], "no token the server handed them opens the room");
  }
  // They come back with a fresh listener's pass, and only listen. So does the one with the pass they came by, which is
  // dated ahead and was never one to speak by.
  for (const pass of [passFor(room, "member", false), cheatsPass]) {
    const back = await askToPublish(pass);
    assert.deepEqual([back.opened, back.reason], [true, "NOT_ALLOWED"]);
  }
});

test("a mute by an order lands within a second, and its person opens the microphone again", async () => {
  const { room, listener, member, ids } = await aLive("mute");
  await done(room, { kind: "GiveLeave", person: "member" });
  await member.speakOnceGiven(MEMBER);
  await until("the member is heard", () => listener.lastHeard(ids.member, MEMBER) !== undefined);
  const landed: number[] = [];
  for (let round = 0; round < 5; round += 1) {
    await sleep(300);
    const askedAt = now();
    await done(room, { kind: "Mute", person: "member" });
    await sleep(1200);
    landed.push(Math.max(0, (listener.lastHeard(ids.member, MEMBER) as number) - askedAt));
    assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] });
    listener.clearEar();
    member.openAgain();
    await until("the member is heard again", () => listener.firstHeard(ids.member, MEMBER) !== undefined, 3000);
  }
  record("milliseconds a person was still heard after the service asked for a mute, by an order", spread(landed));
  assert.ok(Math.max(...landed) < 1000);
  // Someone who is not there, or has nothing open, is muted already.
  await done(room, { kind: "Mute", person: "listener" }, { kind: "Mute", person: "nobody" });
});

test("a removed person stays out: the old pass, one made in the same moment, and none is given after", async () => {
  const [reciter, removed]: Person[] = await Promise.all([member(), member()]);
  await change(`accounts/${reciter.id}`, { role: "Reciter" });
  const room = aRoom("removed").replace(/[^A-Za-z0-9_-]/g, "");
  const state = (gone: string[]) => ({
    phase: "Reciting",
    number: 1,
    reciter: reciter.id,
    reciterHolds: true,
    removed: gone,
    people: {
      [reciter.id]: { role: "Reciter", phones: { r: { way: "Inside", lost: false } } },
      [removed.id]: { role: "Member", phones: { x: { way: "Inside", lost: false } } },
    },
  });
  const pass = async (who: Person, phone: string) => (await call("voicePass", who.token, { ask: "live", live: room, phone })).result;
  await put(`liveStates/${room}`, state([]));
  await done(room, { kind: "MakeRoom", number: 1 });
  const first = ((await pass(removed, "x"))?.done as { pass: string }).pass;
  const phone = await enter(first);
  await done(room, { kind: "Remove", person: removed.id });
  await until("the phone is put out", () => phone.events.some((event) => event.what.startsWith("disconnected")));
  // Between the order and the state's being kept the function would still give a pass: the server takes it from nobody.
  const between = ((await pass(removed, "x"))?.done as { pass: string }).pass;
  await sleep(1500);
  for (const old of [first, between]) assert.equal((await askToPublish(old, "MICROPHONE", 300)).status, 401);
  await put(`liveStates/${room}`, state([removed.id]));
  assert.equal((await pass(removed, "x"))?.refused, "Removed");
  // The room is there for the others still.
  assert.equal((await askToPublish(((await pass(reciter, "r"))?.done as { pass: string }).pass)).opened, true);
});

test("an order fetched again is answered from what was written, also after the program was started again", async () => {
  const room = aRoom("once");
  await done(room, { kind: "MakeRoom", number: 1 });
  const at = Date.now();
  const number = `${String(at).padStart(15, "0")}00000001`;
  const before = counts("UpdateRoomMetadata");
  await put(`voiceOrders/${number}`, { kind: "SetWord", room, who: null, word: 2, at, answer: null });
  const answered = async (): Promise<void> => {
    const began = now();
    while ((await look(`voiceOrders/${number}`))?.answer !== "Done") {
      assert.ok(now() - began < 15_000, `not answered:\n${output}`);
      await sleep(20);
    }
  };
  await answered();
  assert.equal(counts("UpdateRoomMetadata"), before + 1);
  // The database forgets the answer, as if it had never arrived: the order is fetched a second time.
  await change(`voiceOrders/${number}`, { answer: null });
  await answered();
  assert.equal(counts("UpdateRoomMetadata"), before + 1, "carried out once");
  // And a third, by a program that has just begun.
  await stop();
  await change(`voiceOrders/${number}`, { answer: null });
  start();
  await answered();
  assert.equal(counts("UpdateRoomMetadata"), before + 1, "carried out once, after a restart too");
  await isThere();
});

test("an order that is too old, or is none, is refused and not carried out", async () => {
  const room = aRoom("old");
  await done(room, { kind: "MakeRoom", number: 1 });
  const before = asked.length;
  const cases: [Record<string, unknown>, number, string][] = [
    [{ kind: "SetWord", room, who: null, word: 9 }, -4500, "TooOld"],
    [{ kind: "GiveLeave", room, who: identity("member", room), word: null }, -60_000, "TooOld"],
    [{ kind: "Record", room, who: null, word: null }, 0, "NotDone"],
    [{ kind: "GiveLeave", room, who: null, word: null }, 0, "NotDone"],
    [{ kind: "SetWord", room, who: null, word: "x" }, 0, "NotDone"],
  ];
  for (const [index, [order, ago, expected]] of cases.entries()) {
    const at = Date.now() + ago;
    const path = `voiceOrders/${String(at).padStart(15, "0")}9${index}000000`;
    await put(path, { ...order, at, answer: null });
    const began = now();
    while ((await look(path))?.answer === null) {
      assert.ok(now() - began < 5000, `not answered: ${JSON.stringify(order)}`);
      await sleep(20);
    }
    assert.equal((await look(path))?.answer, expected, JSON.stringify(order));
  }
  assert.deepEqual(asked.slice(before).filter((method) => method !== "ListRooms"), [], "the voice server was asked nothing");
});

test("the time from an order written to its answer read, in the emulator", async () => {
  const room = aRoom("times");
  await done(room, { kind: "MakeRoom", number: 1 });
  took.length = 0;
  for (let number = 2; number < 52; number += 1) await done(room, { kind: "SetWord", number });
  const times = spread(took);
  record("milliseconds from an order written by a function to its answer read by it, the emulator's database", times);
  assert.ok(times.p90 < 1000);
});

test("a voice server that does not answer, and a program that is gone, are never said to be done", async () => {
  const room = aRoom("silent");
  deaf = true;
  assert.deepEqual(await carry(room, { kind: "MakeRoom", number: 1 }), { carried: false, why: "NotDone" });
  deaf = false;
  await stop();
  // It was heard from a moment ago, so it still counts as there: the order itself finds out, in a stated time.
  assert.equal(await there(), true);
  const began = now();
  assert.deepEqual(await carry(room, { kind: "MakeRoom", number: 1 }), { carried: false, why: "NotAnswered" });
  const waited = now() - began;
  assert.ok(waited > 4500 && waited < 7000, `${waited} ms`);
  // Not heard from for as long as the rules say, it is not there.
  await change("private/voice", { heard: Date.now() - 76_000 });
  assert.equal(await there(), false);
  // What nobody waits for goes with the clock's next minute, and a program that returns carries none of it out late.
  const before = counts("CreateRoom");
  start();
  await isThere();
  await sleep(500);
  assert.equal(counts("CreateRoom"), before);
  for (const path of await orders()) await change(path, { at: Date.now() - 61_000 });
  await call("trialClock", null, { ask: "tick", now: Date.now() });
  assert.deepEqual(await orders(), []);
});

test("a program that begins takes no order before the voice server took again whom it refuses", async () => {
  const room = aRoom("again");
  await done(room, { kind: "MakeRoom", number: 1 });
  await done(room, { kind: "Remove", person: "removed" });
  await stop();
  asked.length = 0;
  deaf = true;
  output = "";
  start();
  await until("it says why it does not listen", () => output.includes("did not take again whom it refuses"), 10_000);
  // It is there, and the database holds an order for it: nothing is asked for that order, whatever is asked again and again.
  const late = await carry(aRoom("not-yet"), { kind: "MakeRoom", number: 1 });
  assert.deepEqual(late, { carried: false, why: "NotAnswered" });
  assert.deepEqual([...new Set(asked)], ["RemoveParticipant"], "the refusals alone, and none of them was taken");
  assert.ok(!output.includes("Listening"), output);
  // As soon as the voice server answers it is told them, and only then is an order heard.
  asked.length = 0;
  deaf = false;
  const next = aRoom("then");
  const began = now();
  while (!(await carry(next, { kind: "MakeRoom", number: 1 })).carried) assert.ok(now() - began < 30_000, output);
  assert.ok(asked.includes("CreateRoom"));
  const told = asked.slice(0, asked.indexOf("CreateRoom")).filter((method) => method === "RemoveParticipant").length;
  assert.ok(told >= 1 && !asked.slice(asked.indexOf("CreateRoom")).includes("RemoveParticipant"), JSON.stringify(asked));
  for (const never of [room, next, identity("removed", room)]) assert.ok(!output.includes(never), "nothing of them is printed");
});

test("a wrong word lets no program in, and the program prints no room, person, key or word", async () => {
  await stop();
  await change("private/voice", { heard: 0 });
  output = "";
  start({ VOICE_PROGRAM_WORD: "0".repeat(64) });
  await until("it says so", () => output.includes("the service does not take this Mac's word"), 10_000);
  assert.equal(await there(), false);
  await stop();
  // A sign-in the database's rules do not take, as when they are not on the database yet: it says so, goes on trying,
  // and is never said to be there.
  const claims = { voice: "another", until: Date.now() + 60_000 };
  const part = (value: object) => Buffer.from(JSON.stringify(value)).toString("base64url");
  const unsigned = `${part({ alg: "none", typ: "JWT" })}.${part({ uid: "voice-program", claims, iss: "t", sub: "t", aud: "https://identitytoolkit.googleapis.com/google.identity.identitytoolkit.v1.IdentityToolkit", iat: 1, exp: 4_000_000_000 })}.`;
  let entered = 0;
  const functions = createServer((_, response) => {
    entered += 1;
    response.end(JSON.stringify({ result: { done: { asOf: Date.now(), signIn: unsigned, until: claims.until } } }));
  });
  await new Promise<void>((resolve) => functions.listen(7991, "127.0.0.1", resolve));
  output = "";
  start({ VOICE_FUNCTIONS: "http://127.0.0.1:7991" });
  await until("it says so", () => output.includes("the orders cannot be read (permission-denied)"), 10_000);
  await until("it tries again", () => entered >= 2, 10_000);
  assert.equal(program?.exitCode, null, output);
  assert.equal(await there(), false);
  await stop();
  await new Promise((resolve) => functions.close(resolve));
  output = "";
  start();
  await isThere();
  const room = aRoom("printed");
  await done(room, { kind: "MakeRoom", number: 1 });
  await until("it prints the order's kind", () => /MakeRoom: Done, \d+ ms/.test(output));
  for (const never of [room, word, key().name, key().secret]) assert.ok(!output.includes(never), "nothing of a live, a key or the word is printed");
});
