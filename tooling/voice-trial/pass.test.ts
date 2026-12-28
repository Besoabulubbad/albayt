/**
 * The pass, from the function to the voice server (the trial's question 2, and the third trial's step: "the pass
 * into the voice server: to listen only, to speak, and the leave to speak taken away in the middle").
 *
 * `voicePass` runs in the Firebase emulator suite, under the made-up project, and makes its token from a secret;
 * here that secret is the one this Mac's voice server holds, so the pass the function gives is shown to the real
 * server. Who is given one is the Kotlin rules' `voiceRefusal`, inside the function. Nothing is deployed.
 *
 *   tooling/voice-trial/server.sh --alone                      in another window
 *   VOICE_KEYS="$PWD/build/voice-trial/keys.env" firebase/emulator.sh \
 *       "node --experimental-strip-types --test --test-concurrency=1 ../../tooling/voice-trial/pass.test.ts"
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { type Person, call, change, empty, member, put } from "../../firebase/functions/emulator/world.ts";
import { Phone, REMOVED_AHEAD_S, askToPublish, identity, key, makeRoom, now, people, read, record, remove, setLeave, sleep, spread, until } from "./world.ts";

const RECITER = 400;
const MEMBER = 700;
let listener: Person;
let reciter: Person;
let onStage: Person;
let removed: Person;
let stranger: Person;
const phones: Phone[] = [];
const room = `live-${process.pid}`;
const before_ = `scheduled-${process.pid}`;

/** A live as the service keeps it (live-rules.md): the test writes it, since the live itself is not built yet. */
const live = (phase: string) => ({
  phase,
  number: 1,
  reciter: reciter.id,
  reciterHolds: true,
  removed: [removed.id],
  people: {
    [listener.id]: { role: "Member", phones: { "phone-a": { way: "Inside", lost: false } } },
    [onStage.id]: { role: "Member", phones: { "phone-s": { way: "Inside", lost: false } } },
    [reciter.id]: { role: "Reciter", phones: { "phone-r": { way: "Inside", lost: false } } },
    [removed.id]: { role: "Member", phones: { "phone-x": { way: "Inside", lost: false } } },
  },
});

interface Given {
  pass: string;
  room: string;
  until: number;
}
const times: number[] = [];
async function ask(who: Person, of: string, phone: string): Promise<{ given?: Given; refused?: string }> {
  const began = now();
  const called = await call("voicePass", who.token, { ask: "live", live: of, phone });
  times.push(now() - began);
  return { given: called.result?.done as Given | undefined, refused: called.result?.refused as string | undefined };
}

before(async () => {
  await empty();
  [listener, reciter, onStage, removed, stranger] = await Promise.all([member(), member(), member(), member(), member()]);
  await change(`accounts/${reciter.id}`, { role: "Reciter" });
  await put(`liveStates/${room}`, live("Reciting"));
  await put(`liveStates/${before_}`, live("Scheduled"));
  // The service makes the voice server's room when a live begins; the server makes none for the asking.
  await makeRoom(room);
  await makeRoom(before_);
});

after(async () => {
  await Promise.all(phones.map((phone) => phone.leave()));
  await empty();
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

test("the function's secret is the voice server's own", () => {
  assert.equal(process.env.VOICE_KEYS !== undefined, true, "run it as the head of this file says");
});

test("the reciter's pass opens the room and his microphone; a listener's opens the room and hears him, and no more", async () => {
  const forReciter = (await ask(reciter, room, "phone-r")).given!;
  const forListener = (await ask(listener, room, "phone-a")).given!;
  assert.ok(forReciter && forListener);
  assert.equal(forListener.room, room);
  assert.equal(read(forListener.pass).video.canPublish, false);
  assert.equal(read(forReciter.pass).video.canPublish, true);
  // The shape of the seam's `VoicePass` (core/realtime/VoiceDoor.kt): a room, a word, a moment it ends.
  assert.deepEqual(Object.keys(forListener).sort(), ["pass", "room", "until"]);
  assert.equal(forListener.until, read(forListener.pass).exp * 1000);

  const recites = await Phone.join(forReciter.pass);
  const listens = await Phone.join(forListener.pass);
  phones.push(recites, listens);
  await recites.speak(RECITER);
  const who = identity(reciter.id, room);
  await until("the listener hears the reciter", () => listens.lastHeard(who, RECITER) !== undefined);
  // The server's own answer to the listener's pass asking to publish.
  await assert.rejects(listens.speak(MEMBER), /NOT_ALLOWED/);
  await sleep(1000);
  assert.deepEqual(listens.hears(now() - 800), { [who]: [RECITER] });

  // What the voice server knows of the two, and so everyone in the room: a name that is not the account's, of the
  // reciter that he is the one, and nothing else of either.
  const inRoom = (await people(room)).body.participants as { identity: string; name?: string; metadata?: string }[];
  const said = JSON.stringify(inRoom);
  for (const person of [listener, reciter]) assert.ok(!said.includes(person.id), "no account's id reaches the voice server");
  assert.ok(inRoom.every((person) => !person.name));
  const words = Object.fromEntries(inRoom.map((person) => [person.identity, person.metadata ?? ""]));
  assert.deepEqual(words, { [who]: "reciter", [identity(listener.id, room)]: "" });

  // The same pass on a second connection, by a changed app: refused the microphone too. One person is one
  // connection to the server, so the second takes the first one's place; a listener is given another phone.
  const answer = await askToPublish(forListener.pass);
  assert.equal(answer.reason, "NOT_ALLOWED");
  await until("the first connection of that pass is put out", () => listens.events.some((event) => event.what.startsWith("disconnected")));
  const another = await Phone.join((await ask(listener, room, "phone-a")).given!.pass);
  phones[1] = another;
  await until("the listener hears the reciter again", () => another.lastHeard(who, RECITER) !== undefined);
});

test("a person of the stage speaks in the break by the service's word to the server, and is closed again at play", async () => {
  const given = (await ask(onStage, room, "phone-s")).given!;
  assert.equal(read(given.pass).video.canPublish, false, "the pass of a person on the stage is a listener's");
  const speaks = await Phone.join(given.pass);
  const hears = phones[1];
  phones.push(speaks);
  const who = identity(onStage.id, room);
  // The break: the function that decides "open the microphone" (not built yet) asks the server this.
  assert.equal((await setLeave(room, who, true)).status, 200);
  await speaks.speakOnceGiven(MEMBER);
  await until("the stage's person is heard", () => hears.lastHeard(who, MEMBER) !== undefined);
  // Play.
  const asked = now();
  assert.equal((await setLeave(room, who, false)).status, 200);
  await sleep(1500);
  const still = Math.max(0, hears.lastHeard(who, MEMBER)! - asked);
  record("milliseconds the stage's person was still heard after play", Math.round(still));
  assert.ok(still < 1000);
});

test("the rules refuse the pass before the server is ever shown one", async () => {
  assert.equal((await ask(listener, before_, "phone-a")).refused, "NotBegun");
  assert.equal((await ask(removed, room, "phone-x")).refused, "Removed");
  assert.equal((await ask(stranger, room, "phone-a")).refused, "NotInTheLive");
  assert.equal((await ask(listener, room, "another-phone")).refused, "NotInTheLive");
});

test("a person removed in the middle: the old pass is refused by the server and no new one is given by the function", async () => {
  // The person is in the live with a pass, and is then removed: the service writes it and tells the server.
  const state = live("Reciting");
  state.removed = [];
  await put(`liveStates/${room}`, state);
  const given = (await ask(removed, room, "phone-x")).given!;
  assert.ok(given, "while in the live, the person is given a pass");
  const phone = await Phone.join(given.pass);
  phones.push(phone);
  await put(`liveStates/${room}`, live("Reciting"));
  assert.equal((await remove(room, identity(removed.id, room), REMOVED_AHEAD_S)).status, 200);
  await until("the phone is put out", () => phone.events.some((event) => event.what.startsWith("disconnected")));
  const again = await askToPublish(given.pass, "MICROPHONE", 300);
  assert.equal(again.opened, false);
  assert.equal(again.status, 401);
  assert.equal((await ask(removed, room, "phone-x")).refused, "Removed");
});

test("the function's time to answer, in the emulator", () => {
  record("milliseconds for voicePass to answer, in the emulator", spread(times));
  assert.ok(!JSON.stringify(times).includes(key().secret));
});
