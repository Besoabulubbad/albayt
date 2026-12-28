/**
 * A live that runs, from outside (docs/specs/realtime.md, "A live, on Firebase"): one ask for every request of the
 * rules and one reading, over plain HTTP, with several phones at once; what each is sent, what the voice server is
 * ordered, what time does, and what is left of a live when it is over. The program beside the voice server stands
 * in for itself (`mac.ts`).
 */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, beforeEach, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { type Ordered, Mac } from "./mac.ts";
import { type Called, type Kind, type Person, Wire, address, allText, call, cast, clock, did, empty, everything } from "./world.ts";
import { look, member, personal, phoneReads, put, refusal, remove } from "./world.ts";

const wire = new Wire();
const mac = new Mac();
const SECOND = 1000;
const MINUTE = 60 * SECOND;
const HOUR = 60 * MINUTE;
/** Friday, 1 January 2027, at 15:00 on the world's clock. */
const NOW = Date.UTC(2027, 0, 1, 15, 0);
const AYAH = { surah: 2, ayah: 255 };
/** The word of the program beside the voice server, in the emulator. */
const WORD = /^VOICE_PROGRAM_WORD=(.+)$/m.exec(readFileSync(".secret.local", "utf8"))?.[1] as string;

let people: Record<Kind, Person | null>;
const as = (kind: Kind): Person => people[kind] as Person;

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  await mac.start();
  wire.take();
});

beforeEach(async () => {
  await mac.alive();
  mac.answer = () => "Done";
  await mac.settled();
  mac.take();
});

after(async () => {
  await mac.stop();
  await wire.close();
  await empty();
});

interface View {
  phase: string;
  number: number;
  listeners: number;
  endReason: string | null;
  stage: { person: string; phone: string; micOpen: boolean }[];
  messages: { text: string; by: string }[];
  moderators: string[];
  place: object | null;
  chatOpen: boolean;
  me: { way: string | null; moderates: boolean; isReciter: boolean; removed: boolean; handUp: boolean; role: string };
  running: { hands: { person: string }[]; reportedMessages: { reports: number; hidden: boolean }[] } | null;
}
interface Seen {
  number: number;
  view: View;
  subjects: { id: string; name: string; about?: string }[];
  faces: Record<string, { name: string | null; picture: number | null }>;
  voices: Record<string, string>;
  told: { what: string; person?: string }[];
  every: number;
  apartEvery: number;
  same?: boolean;
  place?: { surah: number; ayah: number } | null;
  placeCount?: number;
  over?: { reason: string; at: number };
}

/** One phone of one person in one live. */
class Phone {
  readonly who: Person;
  readonly live: string;
  readonly name: string;
  constructor(who: Person, live: string, name = `phone-of-${who.id}`) {
    this.who = who;
    this.live = live;
    this.name = name;
  }

  private asked(what: object | string, at: number, newer?: number): Record<string, unknown> {
    const said = typeof what === "string" ? { ask: what } : what;
    return { ask: "live", live: this.live, phone: this.name, what: said, ...(newer === undefined ? {} : { newer }), trial: { now: at } };
  }
  ask = async (what: object | string, at: number, newer?: number): Promise<Seen> =>
    (await did("house", this.who.token, this.asked(what, at, newer))) as unknown as Seen;
  no = (what: object | string, at: number): Promise<string> => refusal("house", this.who.token, this.asked(what, at));
  tries = (what: object | string, at: number): Promise<Called> => call("house", this.who.token, this.asked(what, at));
  private looked = (at: number, newer?: number) => ({ ask: "seeLive", live: this.live, phone: this.name, ...(newer === undefined ? {} : { newer }), trial: { now: at } });
  see = async (at: number, newer?: number): Promise<Seen> => (await did("house", this.who.token, this.looked(at, newer))) as unknown as Seen;
  notSeen = (at: number): Promise<string> => refusal("house", this.who.token, this.looked(at));
}

const enter = (way = "Inside") => ({ ask: "Enter", way });
const END = { ask: "End", keepChat: false };

/** A live [who] set to begin now. */
async function set(who: Person, at: number, more: Record<string, unknown> = {}): Promise<string> {
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: Math.floor(at / 86_400_000), minute: 900, repeat: "Once", days: [], ...more };
  return (await did("house", who.token, { ask: "setLive", plan, zone: "UTC", now: true, trial: { now: at } })).live as string;
}

/** A live that runs, with [listeners] inside it; its orders are looked at and forgotten. */
async function begun(at: number, listeners: Person[] = [], by = as("Reciter"), more: Record<string, unknown> = {}) {
  const live = await set(by, at, more);
  const reciter = new Phone(by, live);
  await reciter.ask("Begin", at);
  const phones = listeners.map((who) => new Phone(who, live));
  for (const phone of phones) await phone.ask(enter(), at);
  mac.take();
  return { live, reciter, phones };
}

const cardOf = async (live: string, at: number) =>
  ((await did("house", as("Member").token, { ask: "schedule", trial: { now: at } })).lives as { id: string; phase: string; listeners: number }[]).find((each) => each.id === live);

/** A change of the live in the number of its state, beside which its chat's changes are counted (`numberOf`, `onair.ts`). */
const A_CHANGE = 1_000_000;
const words = (orders: Ordered[]): number[] => orders.filter((order) => order.kind === "SetWord").map((order) => order.word as number);
/** What is ordered and waited for: not the two words that follow a state that was kept. */
const FOLLOWS = ["SetWord", "SetPlace"];
const acted = (orders: Ordered[]): Ordered[] => orders.filter((order) => !FOLLOWS.includes(order.kind));
const acts = (orders: Ordered[]): string[] => acted(orders).map((order) => order.kind);

/** What [phone]'s pass into the sound says of it: whether it may speak from its first moment. */
const maySpeak = async (phone: Phone): Promise<boolean> => {
  const { pass } = (await did("voicePass", phone.who.token, { ask: "live", live: phone.live, phone: phone.name })) as { pass: string };
  return (JSON.parse(Buffer.from(pass.split(".")[1], "base64url").toString()).video as { canPublish: boolean }).canPublish;
};
/** Who a pass says its person is, to the voice server. */
const named = ({ pass }: { pass: string }): string => JSON.parse(Buffer.from(pass.split(".")[1], "base64url").toString()).sub as string;

/** Waits until the program has met all that was ordered by now. What it does not hold then was never ordered. */
const settled = () => mac.settled();

test("no live begins while the program beside the voice server is not heard from, and its reciter is told so", async () => {
  const live = await set(as("Reciter"), NOW);
  const reciter = new Phone(as("Reciter"), live);
  const before = await look(`plans/${live}`);
  await mac.alive(Date.now() - 2 * MINUTE);
  assert.equal(await reciter.no("Begin", NOW), "VoiceNotThere");
  // It is there but does not do it: the ordinary failure of a service that could not be asked.
  await mac.alive();
  mac.answer = () => "NotDone";
  assert.deepEqual((await reciter.tries("Begin", NOW)).error, { message: "VoiceNotDone", status: "UNAVAILABLE" });
  assert.deepEqual(await look(`plans/${live}`), before, "it is as it was");
  assert.equal(await look(`liveStates/${live}`), null);
  await settled();
  assert.deepEqual(acts(mac.take()), ["MakeRoom", "CloseRoom"], "a room that may have been made is closed");
  // Who may not begin it is told that first, and nothing is ordered for them.
  await mac.alive(1);
  assert.equal(await new Phone(as("Member"), live).no("Begin", NOW), "NotTheReciter");
  await did("house", as("Reciter").token, { ask: "cancelLive", live, trial: { now: NOW } });
});

test("a live from its beginning to its end: each phone is sent its own cut, and the room's word is each state's number", async (t) => {
  const reciter = new Phone(as("Reciter"), await set(as("Reciter"), NOW));
  const { live } = reciter;
  const pass = (phone: Phone) => call("voicePass", phone.who.token, { ask: "live", live, phone: phone.name });
  assert.equal((await pass(reciter)).result?.refused, "NotBegun", "no pass before it begins");
  const [listener, moderator, card] = [new Phone(as("Member"), live), new Phone(as("Moderator"), live), new Phone(await member(), live)];
  assert.equal(await listener.no(enter(), NOW), "NotBegun");
  assert.equal(await listener.notSeen(NOW), "NotBegun");

  const begins = await reciter.ask("Begin", NOW + SECOND);
  assert.deepEqual([begins.view.phase, begins.view.me.isReciter, begins.view.listeners], ["Reciting", true, 0]);
  assert.deepEqual([begins.every, begins.apartEvery], [3000, 3000], "how often the reciter's phone says it is there");
  await settled();
  const made = mac.take();
  assert.deepEqual([made[0].kind, made[0].room, made[0].who], ["MakeRoom", live, null]);
  assert.deepEqual(words(made), [begins.number]);
  assert.equal(made[0].word, begins.number, "the room is made with the number as its word");

  const inside = await listener.ask(enter(), NOW + 2 * SECOND);
  assert.deepEqual([inside.view.phase, inside.view.me.way, inside.view.listeners], ["Reciting", "Inside", 1]);
  assert.deepEqual([inside.every, inside.apartEvery], [30_000, 10_000]);
  assert.ok(inside.number > begins.number);
  // The pass is given to the phone the live holds, by the name it entered with, and to no other.
  assert.ok((await pass(reciter)).result?.done && (await pass(listener)).result?.done);
  assert.equal((await pass(new Phone(as("Member"), live, "another-phone"))).result?.refused, "NotInTheLive");
  await moderator.ask(enter(), NOW + 2 * SECOND);
  await card.ask(enter("Card"), NOW + 2 * SECOND);
  assert.deepEqual(await cardOf(live, NOW + 2 * SECOND).then((each) => [each?.phase, each?.listeners]), ["Reciting", 3]);

  // Listeners see a place only once the reciter or a moderator set one.
  assert.equal((await listener.see(NOW + 3 * SECOND)).view.place, null);
  assert.equal(await listener.no({ ask: "MovePlace", ayah: AYAH }, NOW + 3 * SECOND), "NotAModerator");
  const moved = await reciter.ask({ ask: "MovePlace", ayah: AYAH }, NOW + 4 * SECOND);
  assert.deepEqual((await listener.see(NOW + 4 * SECOND, inside.number)).view.place, AYAH);
  assert.deepEqual((await card.see(NOW + 4 * SECOND)).view.place, AYAH);
  // The number a phone holds: nothing is sent again, and the phone is still there.
  const same = { number: moved.number, same: true, place: AYAH, placeCount: 1, every: 30_000, apartEvery: 10_000 };
  assert.deepEqual(await listener.see(NOW + 5 * SECOND, moved.number), same);

  // A break, the chat, a hand: those who run the live are sent what they run, and nobody else is.
  const paused = await reciter.ask("StartBreak", NOW + 6 * SECOND);
  assert.equal(paused.view.phase, "Break");
  await reciter.ask("OpenChat", NOW + 6 * SECOND);
  await listener.ask({ ask: "Write", message: "m1", text: "السلام عليكم" }, NOW + 7 * SECOND);
  await listener.ask("RaiseHand", NOW + 7 * SECOND);
  const [ofModerator, ofListener, ofCard] = [await moderator.see(NOW + 8 * SECOND), await listener.see(NOW + 8 * SECOND), await card.see(NOW + 8 * SECOND)];
  assert.deepEqual(ofModerator.view.running?.hands.map((hand) => hand.person), [as("Member").id]);
  assert.deepEqual([ofListener.view.running, ofCard.view.running], [null, null]);
  assert.deepEqual([ofModerator, ofListener, ofCard].map((each) => each.view.messages.length), [1, 1, 0]);
  assert.ok(as("Member").id in ofModerator.faces && as("Reciter").id in ofListener.faces);
  // Whose a voice is: the stage's people by the names their own passes carry, for whoever is in the live, and nobody
  // who only listens.
  const inRoom = named((await pass(reciter)).result?.done as { pass: string });
  for (const seen of [ofModerator, ofListener, ofCard]) assert.deepEqual(seen.voices, { [as("Reciter").id]: inRoom });
  assert.notEqual(inRoom, as("Reciter").id, "never the account's id");
  assert.ok(!Object.keys(ofCard.faces).includes(as("Moderator").id), "a face the cut does not name is not sent");

  // Play closes the chat; and the end leaves nothing of it.
  const plays = await reciter.ask("Resume", NOW + 9 * SECOND);
  assert.deepEqual([plays.view.phase, plays.view.chatOpen], ["Reciting", false]);
  await settled();
  const spoken = mac.take();
  // Each of the reciter's two passes had its room made, where it is not there any more; the listener's had none.
  assert.deepEqual(acts(spoken), ["MakeRoom", "MakeRoom"], "nobody but the reciter ever held a microphone, and nothing was asked for one");
  assert.deepEqual(words(spoken), [...words(spoken)].sort((a, b) => a - b), "the word only rises");
  // The word of a press says nothing of the chat; the state a phone is sent counts its one message too.
  assert.equal(words(spoken).at(-1), plays.number - 1);

  const ended = await reciter.ask(END, NOW + 10 * SECOND);
  assert.deepEqual([ended.view.phase, ended.view.endReason, ended.view.messages.length], ["Ended", "ByTheReciter", 0]);
  assert.deepEqual(acts(mac.take()), ["CloseRoom"]);
  assert.deepEqual(await listener.see(NOW + 11 * SECOND, plays.number), { number: ended.number, over: { reason: "ByTheReciter", at: NOW + 10 * SECOND } });
  assert.equal(await listener.no(enter(), NOW + 11 * SECOND), "LiveEnded");
  assert.equal((await pass(listener)).result?.refused, "LiveEnded");
  assert.equal(await listener.no("Leave", NOW + 11 * SECOND), "LiveEnded");
  assert.equal(await cardOf(live, NOW + 11 * SECOND), undefined);
  // What is kept is that it ended, with nobody in it and no word of it; ten minutes later that is gone too.
  const kept = [...(await everything()).entries()].filter(([path]) => path.includes(live));
  assert.deepEqual(kept.map(([path]) => path), [`liveStates/${live}`]);
  assert.deepEqual(kept[0][1], { over: true, phase: "Ended", number: ended.number / A_CHANGE, endReason: "ByTheReciter", endedAt: NOW + 10 * SECOND, roomClosed: true, reciter: "", people: {}, removed: [] });
  assert.ok(!(await allText()).includes("السلام عليكم"));
  assert.equal((await clock("tick", NOW + 10 * MINUTE)).forgotten, 0);
  assert.equal((await clock("tick", NOW + 10 * MINUTE + 10 * SECOND)).forgotten, 1);
  // The orders of its room go with the minute after they were written, on the clock they go by (`forgetOrders`).
  const left = [...(await everything()).entries()].filter(([path]) => !path.startsWith("voiceOrders/"));
  assert.ok(!JSON.stringify(left).includes(live), "nothing at all is left of it");
  assert.equal(await listener.notSeen(NOW + 11 * MINUTE), "LiveEnded");
  t.diagnostic(`${ended.number / A_CHANGE} states in ten seconds`);
});

test("a live has the question subjects as they are when it begins, and keeps them whatever the owner sets", async () => {
  type Subject = { id: string | null; name: string; about: string };
  const owner = as("Owner").token;
  const kept = async (): Promise<Subject[]> => (await did("house", owner, { ask: "settings" })).subjects as Subject[];
  // As a phone is sent them: each with its line, and with no such field where the owner wrote none.
  const sent = (subjects: Subject[]) => subjects.map(({ id, name, about }) => (about === "" ? { id, name } : { id, name, about }));
  // Set before the owner's change, and begun after it: "a change shows from the next live".
  const live = await set(as("Reciter"), NOW);
  const read = await kept();
  const now = (await did("house", owner, { ask: "setSubjects", read, to: [...read, { id: null, name: "موضوع جديد", about: "" }] })).subjects as Subject[];
  const reciter = new Phone(as("Reciter"), live);
  assert.deepEqual((await reciter.ask("Begin", NOW)).subjects, sent(now));
  assert.ok(now.some((one) => one.about !== "") && now.some((one) => one.about === ""), "one with a line and one without");
  const listener = new Phone(as("Member"), live);
  assert.deepEqual((await listener.ask(enter(), NOW + SECOND)).subjects, sent(now));
  // Renamed and removed while it runs: the live keeps what it began with, for whoever enters it later too.
  await did("house", owner, { ask: "setSubjects", read: now, to: now.slice(0, 2).map((one) => ({ ...one, name: `${one.name} آخر`, about: "سطر آخر" })) });
  await reciter.ask("StartBreak", NOW + 2 * SECOND);
  await clock("tick", NOW + 2 * SECOND);
  assert.deepEqual((await listener.see(NOW + 3 * SECOND)).subjects, sent(now));
  assert.deepEqual((await new Phone(as("Moderator"), live).ask(enter(), NOW + 3 * SECOND)).subjects, sent(now));
  // A live that began under a service which kept no lines, or was written back by one: the names alone, and no more is said.
  const { subjectLines, ...older } = (await look(`liveStates/${live}`)) as { subjectLines: Record<string, string> };
  assert.deepEqual(Object.keys(subjectLines).sort(), now.map((one) => one.id).sort());
  await put(`liveStates/${live}`, older);
  assert.deepEqual((await listener.see(NOW + 3 * SECOND)).subjects, now.map(({ id, name }) => ({ id, name })));
  // A question is taken under one of them, the one removed since among them, and under no other.
  await listener.ask({ ask: "AskAbout", ayah: AYAH, subject: now[now.length - 1].id }, NOW + 4 * SECOND);
  assert.equal(await listener.no({ ask: "AskAbout", ayah: AYAH, subject: "no-such-subject" }, NOW + 4 * SECOND), "NoSuchSubject");
  await reciter.ask(END, NOW + 5 * SECOND);
  // The next live has them as they are now.
  const next = await begun(NOW + MINUTE);
  assert.deepEqual((await next.reciter.see(NOW + MINUTE)).subjects, sent(await kept()));
  await next.reciter.ask(END, NOW + MINUTE + SECOND);
  await remove("house/subjects");
  mac.take();
});

/** Whose microphone is open, as this phone is shown it. */
const speaking = (seen: { view: { stage: { person: string; micOpen: boolean }[] } }) =>
  seen.view.stage.filter((seat) => seat.micOpen).map((seat) => seat.person);

test("the reciter's own microphone is his to close and to open, and whoever listens is shown it", async () => {
  const { reciter, phones: [listener] } = await begun(NOW, [as("Member")]);
  const his = [as("Reciter").id];
  assert.deepEqual(speaking(await listener.see(NOW + SECOND)), his);
  await settled();
  mac.take();
  // While he recites, with no break.
  const closed = await reciter.ask("CloseMic", NOW + 2 * SECOND);
  assert.equal(closed.view.phase, "Reciting");
  assert.deepEqual(speaking(await listener.see(NOW + 2 * SECOND)), []);
  await reciter.ask("OpenMic", NOW + 3 * SECOND);
  assert.deepEqual(speaking(await listener.see(NOW + 3 * SECOND)), his);
  // A break finds it closed, he may open it there, and play opens it.
  await reciter.ask("StartBreak", NOW + 4 * SECOND);
  assert.deepEqual(speaking(await listener.see(NOW + 4 * SECOND)), []);
  await reciter.ask("OpenMic", NOW + 5 * SECOND);
  assert.deepEqual(speaking(await listener.see(NOW + 5 * SECOND)), his);
  await reciter.ask("CloseMic", NOW + 6 * SECOND);
  await reciter.ask("Resume", NOW + 7 * SECOND);
  assert.deepEqual(speaking(await listener.see(NOW + 7 * SECOND)), his);
  // His leave came with his pass, so the voice server is asked for nothing about it in all of this.
  await settled();
  assert.deepEqual(acts(mac.take()), []);
  assert.equal(await listener.no("CloseMic", NOW + 8 * SECOND), "NotOnTheStage");
  await reciter.ask(END, NOW + 9 * SECOND);
});

test("a person of the stage speaks by the voice server's leave, and at play it is taken before anyone is told", async () => {
  const { live, reciter, phones: [speaker, moderator] } = await begun(NOW, [as("Member"), as("Moderator")]);
  await speaker.ask("RaiseHand", NOW + SECOND);
  assert.equal(await moderator.no({ ask: "Accept", person: speaker.who.id }, NOW + SECOND), "NotDuringRecitation");
  await reciter.ask("StartBreak", NOW + 2 * SECOND);
  const accepted = await moderator.ask({ ask: "Accept", person: speaker.who.id }, NOW + 3 * SECOND);
  assert.equal(accepted.view.stage.length, 2);
  assert.deepEqual((await speaker.see(NOW + 3 * SECOND, accepted.number - 1)).told.map((each) => each.what), ["Accepted", "StageChanged"]);
  mac.take();
  // The microphone the voice server did not open is not said to be open.
  mac.answer = (order) => (order.kind === "GiveLeave" ? "NotDone" : "Done");
  assert.equal((await speaker.tries("OpenMic", NOW + 4 * SECOND)).error?.status, "UNAVAILABLE");
  assert.deepEqual(speaking(await speaker.see(NOW + 4 * SECOND)), [], "the reciter's own is closed by the break");
  await settled();
  assert.deepEqual(acts(mac.take()), ["GiveLeave", "TakeLeave"]);
  mac.answer = () => "Done";
  const open = await speaker.ask("OpenMic", NOW + 5 * SECOND);
  assert.deepEqual(speaking(open), [speaker.who.id]);
  const given = mac.take();
  assert.deepEqual(acts(given), ["GiveLeave"]);
  // The order names them as the voice server does, and never by their account.
  assert.ok(given[0].who !== null && !given[0].who.includes(speaker.who.id));
  // Muted by a moderator, they hold the leave still; at play it is taken all the same.
  await moderator.ask({ ask: "Mute", person: speaker.who.id }, NOW + 6 * SECOND);
  assert.deepEqual(acts(mac.take()), ["Mute"]);
  mac.answer = (order) => (order.kind === "TakeLeave" ? "NotDone" : "Done");
  assert.equal((await reciter.tries("Resume", NOW + 7 * SECOND)).error?.message, "VoiceNotDone");
  assert.equal((await reciter.see(NOW + 7 * SECOND)).view.phase, "Break", "it is a break until the microphone is taken");
  mac.answer = () => "Done";
  mac.take();
  const plays = await reciter.ask("Resume", NOW + 8 * SECOND);
  assert.equal(plays.view.phase, "Reciting");
  const taken = mac.take();
  assert.deepEqual(acted(taken).map((order) => [order.kind, order.who]), [["TakeLeave", given[0].who]]);
  assert.equal(await speaker.no("OpenMic", NOW + 9 * SECOND), "OnlyTheReciterIsHeard");
  assert.deepEqual(((await look(`liveStates/${live}`)) as { holders: string[] }).holders, [as("Reciter").id]);
  await reciter.ask(END, NOW + 10 * SECOND);
});

test("the ayah the Mac heard moves the place and no number, and a person's word stands before what was heard", async () => {
  const { live, reciter, phones: [listener] } = await begun(NOW, [as("Member")]);
  const heard = async (count: number, ayah: string, at: number): Promise<string | null> => {
    const { result } = await call("voiceProgram", null, { ask: "place", word: WORD, live, heard: { count, ayah }, trial: { now: at } });
    return (result?.done as { set: string | null }).set;
  };
  const placed = async (): Promise<Ordered[]> => {
    await settled();
    return mac.take().filter((order) => order.kind === "SetPlace");
  };
  const seat = named((await call("voicePass", reciter.who.token, { ask: "live", live, phone: reciter.name })).result?.done as { pass: string });

  // Before anybody put a place, the Mac's is the place.
  const inside = await listener.see(NOW + SECOND);
  assert.match((await heard(0, "2:255", NOW + 2 * SECOND)) as string, /^0 2:255 reciting \d+$/);
  const same = await listener.see(NOW + 3 * SECOND, inside.number);
  assert.deepEqual([same.same, same.place, same.placeCount], [true, AYAH, 0], "told with the answer that nothing is newer");
  assert.deepEqual((await listener.see(NOW + 3 * SECOND)).view.place, AYAH);
  assert.deepEqual(await placed(), [], "the Mac told the room itself");

  // A person puts another: the reciter carries it at once, and what was heard before it counts no more.
  const put = await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: 257 } }, NOW + 4 * SECOND);
  assert.ok(put.number > inside.number);
  const orders = await placed();
  assert.deepEqual(orders.map((order) => [order.room, order.who, order.word]), [[live, seat, null]]);
  assert.match(orders[0].place as string, /^1 2:257 reciting \d+$/);
  assert.equal(await heard(0, "2:256", NOW + 5 * SECOND), orders[0].place, "it is answered how the live stands");
  assert.deepEqual((await listener.see(NOW + 5 * SECOND)).view.place, { surah: 2, ayah: 257 });
  // The same ayah put again is a person's word too.
  await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: 257 } }, NOW + 6 * SECOND);
  assert.match((await placed())[0].place as string, /^2 2:257 reciting \d+$/);

  // A break: its ayah is fixed, and the reciter carries that it is one.
  assert.match((await heard(2, "2:258", NOW + 7 * SECOND)) as string, /^2 2:258 /);
  await reciter.ask("StartBreak", NOW + 8 * SECOND);
  assert.match((await placed())[0].place as string, /^2 2:258 break \d+$/);
  // His pass brings the same to a room that has nothing of it.
  const pass = (await call("voicePass", reciter.who.token, { ask: "live", live, phone: reciter.name })).result?.done as { pass: string };
  const carried = JSON.parse(Buffer.from(pass.pass.split(".")[1], "base64url").toString()).attributes as Record<string, string>;
  assert.equal(carried.portion, "Hizb 3");
  assert.match(carried.set, /^2 2:258 break \d+$/);

  await reciter.ask(END, NOW + 9 * SECOND);
  assert.equal(await heard(2, "2:259", NOW + 10 * SECOND), null, "a live that is over has no place");
  for (const wrong of [{ count: 1 }, { count: -1, ayah: "2:255" }, { count: 1, ayah: "2-255" }, { count: 1.5, ayah: "2:255" }]) {
    assert.equal((await call("voiceProgram", null, { ask: "place", word: WORD, live, heard: wrong })).error?.status, "INVALID_ARGUMENT");
  }
  assert.equal((await call("voiceProgram", null, { ask: "place", word: "x", live })).error?.message, "Word");
});

test("a leave given again between its taking and the play is taken again, before anyone is told", async () => {
  const { live, reciter, phones: [speaker, moderator] } = await begun(NOW, [as("Member"), as("Moderator")]);
  await speaker.ask("RaiseHand", NOW + SECOND);
  await reciter.ask("StartBreak", NOW + 2 * SECOND);
  await moderator.ask({ ask: "Accept", person: speaker.who.id }, NOW + 3 * SECOND);
  await speaker.ask("OpenMic", NOW + 4 * SECOND);
  await settled();
  mac.take();
  // The voice server puts them out, and its answer is a moment on its way. They are back by then, and ask anew.
  mac.answer = (order) => (order.kind === "TakeLeave" ? null : "Done");
  const playing = reciter.ask("Resume", NOW + 5 * SECOND);
  while (!acts(mac.orders).includes("TakeLeave")) await new Promise((resolve) => setTimeout(resolve, 5));
  await speaker.ask("CloseMic", NOW + 5 * SECOND);
  assert.deepEqual(speaking(await speaker.ask("OpenMic", NOW + 5 * SECOND)), [speaker.who.id]);
  mac.answer = () => "Done";
  await mac.answersLate();
  assert.equal((await playing).view.phase, "Reciting");
  await settled();
  const leave = acts(mac.take()).filter((kind) => kind === "GiveLeave" || kind === "TakeLeave");
  assert.deepEqual(leave, ["TakeLeave", "GiveLeave", "TakeLeave"], "the last word is that they are not heard");
  assert.deepEqual(((await look(`liveStates/${live}`)) as { holders: string[] }).holders, [as("Reciter").id]);
  // Nor is a leave taken twice that was not given again.
  await reciter.ask("StartBreak", NOW + 6 * SECOND);
  await speaker.ask("OpenMic", NOW + 7 * SECOND);
  mac.take();
  await reciter.ask("Resume", NOW + 8 * SECOND);
  await settled();
  assert.deepEqual(acts(mac.take()).filter((kind) => kind === "TakeLeave"), ["TakeLeave"]);
  await reciter.ask(END, NOW + 9 * SECOND);
});

test("a removed person is put out of the room, told so, and does not come back", async () => {
  const { reciter, phones: [person, moderator, other] } = await begun(NOW, [await member(), as("Moderator"), as("Member")]);
  const held = await person.see(NOW + SECOND);
  await moderator.ask({ ask: "Remove", person: person.who.id }, NOW + 2 * SECOND);
  assert.deepEqual(acts(mac.take()), ["Remove"]);
  const seen = await person.see(NOW + 3 * SECOND, held.number);
  assert.deepEqual([seen.view.me.removed, seen.view.me.way], [true, null]);
  assert.deepEqual(seen.told.map((each) => each.what), ["RemovedFromTheLive"]);
  assert.ok(!(await other.see(NOW + 3 * SECOND, held.number)).told?.some((each) => each.what === "RemovedFromTheLive"));
  assert.equal(await person.no(enter(), NOW + 4 * SECOND), "Removed");
  assert.equal(await person.no("RaiseHand", NOW + 4 * SECOND), "Removed");
  await reciter.ask(END, NOW + 5 * SECOND);
});

test("a reciter back within ten seconds of a cut finds his live as he left it, whenever he was last heard", async () => {
  const { reciter, phones: [listener] } = await begun(NOW, [as("Member")]);
  // He was due at three seconds, was cut off just before, and is back nine and a half after that.
  assert.equal((await listener.see(NOW + 12.4 * SECOND)).view.phase, "Reciting");
  assert.equal((await reciter.see(NOW + 12.4 * SECOND)).view.phase, "Reciting");
  assert.deepEqual(acts(mac.take()), [], "nobody took his leave");
  await reciter.ask(END, NOW + 13 * SECOND);
});

test("a reciter who is not there for ten seconds is away, and returns to a break", async () => {
  const listeners = [as("Member"), as("Moderator"), await member()];
  const { reciter, phones } = await begun(NOW, listeners);
  const [listener, moderator] = phones;
  for (let at = 3; at <= 30; at += 3) assert.equal((await reciter.see(NOW + at * SECOND)).view.phase, "Reciting");
  for (const phone of phones) await phone.see(NOW + 30 * SECOND);
  assert.equal((await listener.see(NOW + 42 * SECOND)).view.phase, "Reciting", "he was due at thirty-three");
  const away = await listener.see(NOW + 43 * SECOND);
  assert.equal(away.view.phase, "ReciterAway");
  assert.equal(await moderator.see(NOW + 43 * SECOND, away.number - 1).then((each) => each.told.some((told) => told.what === "ReciterIsAway")), true);
  assert.deepEqual(acts(mac.take()), ["TakeLeave"], "he is not heard");
  // His phone is out until it enters again, and the live is his as it was.
  assert.equal(await reciter.notSeen(NOW + 44 * SECOND), "NotInTheLive");
  assert.equal(await reciter.no("Resume", NOW + 44 * SECOND), "NotInTheLive");
  const back = await reciter.ask(enter(), NOW + 45 * SECOND, away.number);
  assert.deepEqual([back.view.phase, back.view.me.isReciter], ["Break", true]);
  assert.deepEqual(back.told.map((each) => each.what), ["ReciterIsBack", "PhaseIs"]);
  assert.equal((await reciter.ask("Resume", NOW + 46 * SECOND)).view.phase, "Reciting");
  assert.deepEqual(acts(mac.take()), ["MakeRoom"], "the room is there for him, and his leave comes with his new pass");
  await reciter.ask(END, NOW + 47 * SECOND);
});

test("a listener's phone that is not heard from is out, and one that asks stays", async () => {
  const { live, reciter, phones: [quiet, there] } = await begun(NOW, [as("Member"), as("Moderator")]);
  for (let at = 3; at <= 30; at += 3) await reciter.see(NOW + at * SECOND);
  await there.see(NOW + 30 * SECOND);
  for (let at = 33; at <= 57; at += 3) await reciter.see(NOW + at * SECOND);
  assert.equal((await reciter.see(NOW + 59 * SECOND)).view.listeners, 2);
  assert.equal((await reciter.see(NOW + 60 * SECOND)).view.listeners, 1, "it was due at thirty, and the rules wait thirty more");
  assert.equal(await cardOf(live, NOW + 60 * SECOND).then((each) => each?.listeners), 1);
  assert.equal(await quiet.notSeen(NOW + 61 * SECOND), "NotInTheLive");
  assert.equal((await quiet.ask(enter(), NOW + 61 * SECOND)).view.listeners, 2, "it enters again as it was");
  // Asked every thirty seconds, the live has them for as long as they are there.
  for (let at = 63; at <= 150; at += 3) await reciter.see(NOW + at * SECOND);
  await reciter.ask(END, NOW + 151 * SECOND);
});

/** A phone in the live's sound is heard from every thirty seconds, so a cut may begin that long after it last was. */
test("a phone cut off for less than thirty seconds comes back to its hand and its seat, whenever it was last heard", async () => {
  const { reciter, phones: [asks, speaks] } = await begun(NOW, [as("Member"), await member()]);
  await speaks.ask("RaiseHand", NOW);
  await reciter.ask("StartBreak", NOW);
  await reciter.ask({ ask: "Accept", person: speaks.who.id }, NOW);
  await asks.ask("RaiseHand", NOW);
  const holds = (seen: { view: { stage: { person: string }[]; running?: { hands: { person: string }[] } | null } }) => [
    seen.view.running?.hands.some((hand) => hand.person === asks.who.id),
    seen.view.stage.some((seat) => seat.person === speaks.who.id),
  ];
  // Cut off just before they were due, and gone for twenty-nine seconds: he asks all the while, which tells the time.
  for (let at = 3; at <= 57; at += 3) {
    assert.deepEqual(holds(await reciter.see(NOW + at * SECOND)), [true, true], `after ${at} seconds`);
  }
  for (const phone of [asks, speaks]) {
    // Lost to the live meanwhile, so it enters again by itself, as the app does.
    assert.equal(await phone.notSeen(NOW + 58 * SECOND), "NotInTheLive");
    await phone.ask(enter(), NOW + 58 * SECOND);
  }
  assert.deepEqual(holds(await reciter.see(NOW + 59 * SECOND)), [true, true], "they are back, and nothing was lost");
  // Gone for good, they are out with both.
  for (let at = 60; at <= 117; at += 3) await reciter.see(NOW + at * SECOND);
  assert.deepEqual(holds(await reciter.see(NOW + 118 * SECOND)), [false, false]);
  await reciter.ask(END, NOW + 119 * SECOND);
});

test("a phone whose entering was dated before the live's last change is let go like any other", async () => {
  const { live, reciter } = await begun(NOW);
  await reciter.ask({ ask: "MovePlace", ayah: AYAH }, NOW + 5 * SECOND);
  // Two servers, or two asks at once: this one was dated two seconds before what the live had already seen.
  const late = new Phone(as("Member"), live);
  await late.ask(enter(), NOW + 3 * SECOND);
  for (let at = 8; at <= 62; at += 3) await reciter.see(NOW + at * SECOND);
  assert.equal((await reciter.see(NOW + 64 * SECOND)).view.listeners, 1);
  assert.equal((await reciter.see(NOW + 66 * SECOND)).view.listeners, 0);
  await reciter.ask(END, NOW + 67 * SECOND);
});

test("what the clock moves happens though no phone asks: the reciter away, then a live nobody attends", async () => {
  const listeners = [await member(), await member(), await member(), await member()];
  const { live, reciter, phones } = await begun(NOW, listeners);
  assert.deepEqual(await clock("tick", NOW + 9 * SECOND).then((ticked) => ticked.onAir), 0);
  await clock("tick", NOW + 20 * SECOND);
  assert.equal((await cardOf(live, NOW + 20 * SECOND))?.phase, "ReciterAway");
  // With no moderator it waits ten minutes from when his phone was next due.
  for (let at = 30; at <= 9 * 60 + 30; at += 30) for (const phone of phones) await phone.see(NOW + at * SECOND);
  await clock("tick", NOW + 9 * MINUTE + 50 * SECOND);
  assert.equal((await cardOf(live, NOW + 9 * MINUTE + 50 * SECOND))?.phase, "ReciterAway");
  const over = NOW + 10 * MINUTE + 3 * SECOND;
  await clock("tick", over);
  assert.equal(await cardOf(live, over), undefined);
  assert.deepEqual((await phones[0].see(over)).over, { reason: "ReciterAway", at: over });
  assert.equal(await reciter.no(enter(), over), "LiveEnded");
  assert.ok(acts(mac.take()).includes("CloseRoom"));

  // However few listen (the owner, 27 December 2026): one, as with two phones in one house. He comes back to a break.
  const one = await begun(NOW, listeners.slice(0, 1));
  await clock("tick", NOW + 20 * SECOND);
  assert.equal((await cardOf(one.live, NOW + 20 * SECOND))?.phase, "ReciterAway");
  for (let at = 30; at <= 5 * 60; at += 30) await one.phones[0].see(NOW + at * SECOND);
  await clock("tick", NOW + 5 * MINUTE);
  assert.equal((await one.reciter.ask(enter(), NOW + 5 * MINUTE + SECOND)).view.phase, "Break");
});

test("a live whose voice server is gone is its reciter away, and it ends or waits for him and never stays on air", async () => {
  const listeners = [await member(), await member(), await member()];
  const { live, reciter, phones } = await begun(NOW, listeners);
  await reciter.see(NOW + 9 * SECOND);
  // The program has not been heard from for a minute and a half: the clock's next minute says so to the live.
  await mac.alive(Date.now() - 90 * SECOND);
  await clock("tick", NOW + 10 * SECOND);
  assert.equal(await reciter.notSeen(NOW + 12 * SECOND), "NotInTheLive");
  assert.equal(await reciter.no(enter(), NOW + 12 * SECOND), "VoiceNotThere", "his phone is there, and nobody would hear him");
  for (const phone of phones) await phone.see(NOW + 20 * SECOND);
  assert.equal((await cardOf(live, NOW + 20 * SECOND))?.phase, "ReciterAway");
  // The Mac returns: he enters to a break, and its room is made again.
  await mac.alive();
  mac.take();
  assert.equal((await reciter.ask(enter(), NOW + 30 * SECOND)).view.phase, "Break");
  assert.ok(acts(mac.take()).includes("MakeRoom"));
  await reciter.ask("Resume", NOW + 31 * SECOND);
  // Gone again and for good: nobody attends it, and it is over by the rules' own ten minutes.
  await mac.alive(1);
  await clock("tick", NOW + 32 * SECOND);
  for (let at = 50; at <= 10 * 60 + 20; at += 30) for (const phone of phones) await phone.see(NOW + at * SECOND);
  await clock("tick", NOW + 10 * MINUTE + 32 * SECOND);
  assert.equal(await cardOf(live, NOW + 11 * MINUTE), undefined);
  assert.equal((await phones[0].see(NOW + 11 * MINUTE)).over?.reason, "ReciterAway");
});

test("two asks at once are judged one after the other: nobody is lost, and a live begins once", async (t) => {
  const reciter = new Phone(as("Reciter"), await set(as("Reciter"), NOW));
  const both = await Promise.all([reciter.tries("Begin", NOW), reciter.tries("Begin", NOW)]);
  assert.deepEqual(both.map((each) => each.result?.refused ?? "done").sort(), ["AlreadySo", "done"]);
  await settled();
  assert.ok(!acts(mac.take()).includes("CloseRoom"), "the room of the one that began it stays");
  const phones = await Promise.all(Array.from({ length: 12 }, async () => new Phone(await member(), reciter.live)));
  const began = performance.now();
  const seen = await Promise.all(phones.map((phone) => phone.ask(enter(), NOW + SECOND)));
  t.diagnostic(`12 phones entered at once in ${Math.round(performance.now() - began)} ms`);
  assert.equal(new Set(seen.map((each) => each.number)).size, 12, "each entering is a state of its own");
  assert.equal((await reciter.see(NOW + SECOND)).view.listeners, 12);
  // A microphone opened as the reciter presses play: whichever came first, nobody but him may speak after it.
  const [speaker] = phones;
  await reciter.ask("StartBreak", NOW + 2 * SECOND);
  await speaker.ask("RaiseHand", NOW + 2 * SECOND);
  await reciter.ask({ ask: "Accept", person: speaker.who.id }, NOW + 2 * SECOND);
  for (let round = 0; round < 6; round += 1) {
    mac.take();
    const [, plays] = await Promise.all([speaker.tries("OpenMic", NOW + 3 * SECOND), reciter.tries("Resume", NOW + 3 * SECOND)]);
    await settled();
    assert.ok(plays.result?.done, JSON.stringify(plays));
    const kept = (await look(`liveStates/${reciter.live}`)) as { phase: string; holders: string[]; stage: { micOpen: boolean }[] };
    assert.deepEqual([kept.phase, kept.holders], ["Reciting", [as("Reciter").id]]);
    assert.equal(kept.stage.filter((seat) => seat.micOpen).length, 1);
    const last = acts(mac.take()).filter((kind) => kind === "GiveLeave" || kind === "TakeLeave").at(-1);
    assert.notEqual(last, "GiveLeave", "a microphone that was given is taken");
    await reciter.ask("StartBreak", NOW + 3 * SECOND);
  }
  await reciter.ask(END, NOW + 4 * SECOND);
});

test("what is told reaches whom it is for, once, by the number the phone holds", async () => {
  const { reciter, phones: [listener, moderator, other] } = await begun(NOW, [as("Member"), as("Moderator"), await member()]);
  const held = (await listener.see(NOW)).number;
  const nudge = { ask: "Nudge", ayah: AYAH, word: null };
  await reciter.ask({ ask: "MovePlace", ayah: AYAH }, NOW + SECOND);
  const nudged = await moderator.ask(nudge, NOW + SECOND, held);
  assert.deepEqual(nudged.told.map((each) => each.what), ["PlaceIs"], "the nudge is not said to who sent it");
  const hisOwn = await reciter.see(NOW + 2 * SECOND, held);
  assert.deepEqual(hisOwn.told.map((each) => each.what), ["PlaceIs", "Nudged"]);
  // He is told who nudged, and is sent their name with it. A moderator who only listens is given away to nobody else.
  const who = as("Moderator").id;
  assert.equal(hisOwn.told[1].person, who);
  assert.ok(who in hisOwn.faces && !hisOwn.view.moderators.includes(who));
  for (const phone of [listener, other]) {
    const theirs = await phone.see(NOW + 2 * SECOND, held);
    assert.deepEqual(theirs.told.map((each) => each.what), ["PlaceIs"]);
    assert.ok(!JSON.stringify(theirs).includes(who));
  }
  assert.ok(!(who in (await reciter.see(NOW + 3 * SECOND)).faces), "his name comes with the nudge, and not after it");
  // With the number it now holds, nothing is told again; with an old one, only what is less than a minute old.
  assert.equal((await listener.see(NOW + 3 * SECOND, nudged.number)).same, true);
  assert.equal(await moderator.no(nudge, NOW + 3 * SECOND), "TooSoon");
  for (const at of [9, 18, 27, 36, 45, 54, 63]) {
    await reciter.see(NOW + at * SECOND);
    if (at === 27) await listener.see(NOW + at * SECOND);
  }
  await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: 256 } }, NOW + 63 * SECOND);
  assert.deepEqual((await listener.see(NOW + 65 * SECOND, held)).told.map((each) => each.what), ["PlaceIs"]);
  await reciter.ask(END, NOW + 66 * SECOND);
});

test("every request the rules refuse is refused from outside with their reason, whoever asks and in whatever state, and changes nothing", async (t) => {
  const [speaker, stopped, outsider, listensOnly] = [await member(), await member(), await member(), await member()];
  const { live, reciter, phones: [onStage, moderator, silenced] } = await begun(NOW, [speaker, as("Moderator"), stopped]);
  const card = new Phone(listensOnly, live);
  await card.ask(enter("Card"), NOW);
  await reciter.ask({ ask: "MovePlace", ayah: AYAH }, NOW);
  await reciter.ask("StartBreak", NOW);
  await reciter.ask("OpenChat", NOW);
  await onStage.ask("RaiseHand", NOW);
  await moderator.ask({ ask: "Accept", person: speaker.id }, NOW);
  await onStage.ask({ ask: "Write", message: "m1", text: "سلام" }, NOW);
  await moderator.ask({ ask: "StopWriting", person: stopped.id }, NOW);
  const about = ["Accept", "Decline", "Mute", "TakeDown", "Remove", "StopWriting", "Block"];
  const asks: Record<string, unknown>[] = [
    ...["Begin", "StartBreak", "Resume", "Leave", "RaiseHand", "TakeBackHand", "ComeDown", "OpenMic", "CloseMic", "OpenChat", "CloseChat", "TakeBackNudge"].map((ask) => ({ ask })),
    ...about.flatMap((ask) => [speaker.id, as("Reciter").id, "nobody"].map((person) => ({ ask, person }))),
    END,
    enter(),
    enter("Card"),
    { ask: "Write", message: "m2", text: "س".repeat(301) },
    { ask: "Write", message: "m2", text: "   " },
    { ask: "Write", message: "m1", text: "مرة أخرى" },
    { ask: "DeleteMessage", message: "m1" },
    ...["Report", "TakeBackReport", "Keep"].flatMap((ask) => [{ ask, message: "m1" }, { ask, message: "none" }, { ask, person: speaker.id }]),
    { ask: "MovePlace", ayah: AYAH },
    { ask: "ShowAyah", ayah: AYAH },
    { ask: "AskAbout", ayah: AYAH, subject: "no-such-subject" },
    { ask: "TakeBackQuestion", ayah: AYAH, subject: "no-such-subject" },
    { ask: "Nudge", ayah: AYAH, word: null },
  ];
  const kinds: [string, Phone][] = [
    ["Reciter", reciter],
    ["Moderator", moderator],
    ["Member", onStage],
    ["Member", silenced],
    ["Member", card],
    ["Member", new Phone(outsider, live)],
    ["TopOwner", new Phone(as("TopOwner"), live)],
    ["Member", new Phone(speaker, live, "another-phone")],
  ];
  // The live and its chat put together, as the service hands them to the rules: each message is a record of its own.
  const kept = async () => {
    const now = (await look(`liveStates/${live}`)) as { number: number; holders: string[]; phase: string; chat: object };
    const said = [...(await everything())].filter(([path, each]) => path.startsWith(`liveStates/${live}/chat/`) && (each as { gone?: true }).gone !== true);
    const messages = said.map(([path, each]) => ({ message: path.split("/")[3], ...(each as { by: string; text: string; at: number; reports: object }) }));
    return { ...now, chat: { ...now.chat, messages } };
  };
  let refusedOnes = 0;
  const walk = async (at: number): Promise<void> => {
    const before = await kept();
    for (const [role, phone] of kinds) {
      for (const what of asks) {
        const said = JSON.parse(rules.onAirAsk(JSON.stringify(before), before.holders, "[]", phone.who.id, role, phone.name, JSON.stringify(what), at)) as { refused?: string };
        if (said.refused === undefined) continue;
        assert.equal(await phone.no(what, at), said.refused, `${role}, ${before.phase}: ${JSON.stringify(what)}`);
        refusedOnes += 1;
      }
    }
    const after = await kept();
    assert.deepEqual([after.number, after.chat], [before.number, before.chat], `nothing changed in ${before.phase}`);
    assert.equal(before.chat.messages.length, 1);
  };
  await walk(NOW + SECOND);
  await reciter.ask("Resume", NOW + 2 * SECOND);
  await walk(NOW + 2 * SECOND);
  await reciter.ask({ ask: "End", keepChat: true }, NOW + 3 * SECOND);
  await walk(NOW + 3 * SECOND);
  await reciter.ask("CloseChat", NOW + 4 * SECOND);
  for (const [, phone] of kinds) for (const what of asks) assert.equal(await phone.no(what, NOW + 5 * SECOND), "LiveEnded");
  t.diagnostic(`${refusedOnes} refusals in three states, and ${kinds.length * asks.length} of a live that is over`);
});

test("a role taken in the middle of a live takes its tools at once, and a reciter who loses his is away", async () => {
  const [reciting, moderating] = [await member(), await member()];
  const give = (of: Person, to: string, at: number) => did("house", as("TopOwner").token, { ask: "give", of: of.id, to, trial: { now: at } });
  await give(reciting, "Reciter", NOW);
  await give(moderating, "Moderator", NOW);
  const extra = [await member(), await member(), await member()];
  const { reciter, phones: [moderator, watcher] } = await begun(NOW, [moderating, ...extra], reciting);
  assert.equal((await moderator.see(NOW + SECOND)).view.me.moderates, true);
  await give(moderating, "Member", NOW + 2 * SECOND);
  const after = await moderator.see(NOW + 3 * SECOND);
  assert.deepEqual([after.view.me.moderates, after.view.me.role, after.view.running], [false, "Member", null]);
  assert.equal(await moderator.no({ ask: "MovePlace", ayah: AYAH }, NOW + 3 * SECOND), "NotAModerator");
  assert.equal(await maySpeak(reciter), true, "the reciter of a live as the service keeps it");
  // By the time he holds his pass the order for his room is written, so that his phone's next try can find it.
  await settled();
  assert.deepEqual(acts(mac.take()), ["MakeRoom"], "the pass of the live's reciter has its room made");
  await give(reciting, "Member", NOW + 4 * SECOND);
  assert.equal((await watcher.see(NOW + 5 * SECOND)).view.phase, "ReciterAway");
  assert.equal((await reciter.see(NOW + 5 * SECOND)).view.me.isReciter, false);
  assert.deepEqual(acts(mac.take()), ["TakeLeave"]);
  // The voice server put his phone out with that, and it comes back with a new pass: to listen, as everybody else, and
  // with no room made for him.
  assert.equal(await maySpeak(reciter), false);
  await settled();
  assert.deepEqual(acts(mac.take()), []);
  // Nor when the role comes back: this live is his no more.
  await give(reciting, "Reciter", NOW + 6 * SECOND);
  assert.equal(await maySpeak(reciter), false);
  await clock("tick", NOW + 20 * MINUTE);
  wire.take();
});

test("an account deleted in a live leaves nothing in it, and a live whose reciter deleted his is over", async () => {
  const [reciting, leaving, blocker] = [await member(), await member(), await member()];
  await did("house", as("TopOwner").token, { ask: "give", of: reciting.id, to: "Reciter" });
  const { live, reciter, phones: [person, other, moderator] } = await begun(NOW, [leaving, blocker, as("Moderator")], reciting);
  await reciter.ask("StartBreak", NOW + SECOND);
  await reciter.ask("OpenChat", NOW + SECOND);
  personal("كلمة من سيحذف حسابه");
  await person.ask({ ask: "Write", message: "m1", text: "كلمة من سيحذف حسابه" }, NOW + 2 * SECOND);
  await other.ask({ ask: "Write", message: "m2", text: "كلمة أخرى" }, NOW + 2 * SECOND);
  await person.ask({ ask: "Report", message: "m2" }, NOW + 2 * SECOND);
  await person.ask("RaiseHand", NOW + 2 * SECOND);
  await other.ask({ ask: "Block", person: leaving.id }, NOW + 2 * SECOND);
  const held = await moderator.see(NOW + 2 * SECOND);
  assert.deepEqual([held.view.messages.length, held.view.running?.hands.length, held.view.running?.reportedMessages.length], [2, 1, 1]);
  await did("account", leaving.token, { ask: "delete", trial: { now: NOW + 3 * SECOND } });
  const seen = await moderator.see(NOW + 4 * SECOND, held.number);
  assert.deepEqual([seen.view.messages.length, seen.view.running?.hands.length, seen.view.running?.reportedMessages.length, seen.view.listeners], [1, 0, 0, 2]);
  const holding = [...(await everything()).entries()].filter((each) => JSON.stringify(each).includes(leaving.id));
  assert.deepEqual(holding, [], "nothing of theirs is anywhere");
  assert.ok(!(await allText()).includes("كلمة من سيحذف حسابه"));
  // The reciter's own: he cannot return to it, and nobody else becomes its reciter.
  await did("account", reciting.token, { ask: "delete", trial: { now: NOW + 5 * SECOND } });
  assert.deepEqual((await moderator.see(NOW + 6 * SECOND)).over, { reason: "ReciterAway", at: NOW + 5 * SECOND });
  assert.ok(!(await allText()).includes(reciting.id));
  assert.equal(await cardOf(live, NOW + 6 * SECOND), undefined);
});

test("a chat kept after a live is with those who were inside, and goes with its words after two hours", async () => {
  const card = await member();
  const { live, reciter, phones: [listener, moderator] } = await begun(NOW, [as("Member"), as("Moderator")], as("Reciter"), { repeat: "Daily" });
  const listens = new Phone(card, live);
  await listens.ask(enter("Card"), NOW);
  await reciter.ask("StartBreak", NOW + SECOND);
  await reciter.ask("OpenChat", NOW + SECOND);
  await listener.ask({ ask: "Write", message: "m1", text: "كلمة في البث" }, NOW + SECOND);
  await reciter.ask({ ask: "End", keepChat: true }, NOW + 2 * SECOND);
  assert.deepEqual(acts(mac.take()), ["CloseRoom"]);
  const kept = await listener.see(NOW + 3 * SECOND);
  assert.deepEqual([kept.view.phase, kept.view.messages.length, kept.view.stage.length], ["AfterChat", 1, 0]);
  assert.equal((await listens.see(NOW + 3 * SECOND)).over?.reason, "ByTheReciter", "for a phone that listened from the card it is over");
  await listener.ask({ ask: "Write", message: "m2", text: "بعد البث" }, NOW + 4 * SECOND);
  // A live that repeats is set for its next time at its end, and not again when its chat closes.
  const next = async (at: number) => ((await did("house", moderator.who.token, { ask: "schedule", trial: { now: at } })).lives as { id: string; phase: string }[]).filter((each) => each.phase === "Scheduled");
  assert.equal((await next(NOW + 5 * SECOND)).length, 1);
  for (let at = 30; at < 2 * 60 * 60; at += 30) await moderator.see(NOW + at * SECOND);
  assert.ok((await allText()).includes("كلمة في البث"));
  await clock("tick", NOW + 2 * SECOND + 2 * HOUR);
  assert.ok(!(await allText()).includes("كلمة في البث") && !(await allText()).includes("بعد البث"));
  const [again, ...more] = await next(NOW + 2 * HOUR + MINUTE);
  assert.equal(more.length, 0);
  await did("house", as("TopOwner").token, { ask: "cancelLive", live: again.id, trial: { now: NOW + 2 * HOUR + MINUTE } });
});

test("the people an account blocked are kept with it, across lives, until it takes them off", async () => {
  const [mine, theirs] = [await member(), await member()];
  const { reciter, phones: [me, them, other] } = await begun(NOW, [mine, theirs, as("Member")]);
  await reciter.ask("StartBreak", NOW + SECOND);
  await reciter.ask("OpenChat", NOW + SECOND);
  await them.ask({ ask: "Write", message: "m1", text: "سلام" }, NOW + SECOND);
  const held = await me.see(NOW + SECOND);
  const blocked = await me.ask({ ask: "Block", person: theirs.id }, NOW + 2 * SECOND);
  assert.ok(blocked.number > held.number, "their own cut changed, so its number did");
  assert.deepEqual([blocked.view.messages.length, (await other.see(NOW + 3 * SECOND)).view.messages.length], [0, 1]);
  assert.equal((await them.see(NOW + 3 * SECOND)).view.messages.length, 1, "nobody is shown that they were blocked");
  const listed = async () => (await did("account", mine.token, { ask: "enter" })).blocked;
  assert.deepEqual(await listed(), [{ id: theirs.id, name: null, picture: null }]);
  await reciter.ask(END, NOW + 4 * SECOND);
  assert.equal(await refusal("account", mine.token, { ask: "unblock", person: as("Member").id }), "AlreadySo");
  await did("account", mine.token, { ask: "unblock", person: theirs.id });
  assert.deepEqual(await listed(), []);
});

test("whoever is in a live is told who runs it, of the people they are shown, and cannot block them", async () => {
  const { reciter, phones: [listener, moderator, owner] } = await begun(NOW, [as("Member"), as("Moderator"), as("Owner")]);
  await reciter.ask("StartBreak", NOW + SECOND);
  await reciter.ask("OpenChat", NOW + SECOND);
  await listener.ask({ ask: "Write", message: "m1", text: "سلام" }, NOW + SECOND);
  assert.deepEqual((await listener.see(NOW + SECOND)).view.moderators, [], "one who only listens is not given away");
  await moderator.ask({ ask: "Write", message: "m2", text: "بدأت الاستراحة" }, NOW + 2 * SECOND);
  const seen = await listener.see(NOW + 3 * SECOND);
  assert.deepEqual(seen.view.moderators, [as("Moderator").id]);
  assert.ok(!JSON.stringify(seen).includes(as("Owner").id), "the other who runs it wrote nothing");
  // It says that they run the live, and nothing of what their role is called.
  assert.ok(!JSON.stringify(seen).includes("Moderator\"") || seen.view.me.role === "Moderator");
  assert.equal(await listener.no({ ask: "Block", person: as("Moderator").id }, NOW + 4 * SECOND), "RunsTheLive");
  assert.equal(await listener.no({ ask: "Block", person: as("Owner").id }, NOW + 4 * SECOND), "RunsTheLive");
  assert.equal(await listener.no({ ask: "Block", person: as("Reciter").id }, NOW + 4 * SECOND), "NotTheReciterEver");
  // Whoever leaves runs it no more; their words stay.
  await moderator.ask("Leave", NOW + 5 * SECOND);
  const after = (await listener.see(NOW + 6 * SECOND)).view;
  assert.deepEqual([after.moderators, after.messages.length], [[], 2]);
  await owner.ask("Leave", NOW + 6 * SECOND);
  await reciter.ask(END, NOW + 7 * SECOND);
});

test("what the app should never have sent is answered as its fault, and nobody else is answered at all", async () => {
  const { live, reciter } = await begun(NOW);
  const good = { ask: "live", live, phone: "p", what: { ask: "Enter", way: "Inside" }, trial: { now: NOW } };
  const bad: Record<string, unknown>[] = [
    { live: "a/b" },
    { live: undefined },
    { phone: "" },
    { phone: "__p__" },
    { phone: 5 },
    { what: "Enter" },
    { what: null },
    { what: [] },
    { what: { ask: "Enter" } },
    { what: { ask: "EnterByForce", way: "Inside" } },
    { what: { ask: "MovePlace", ayah: { surah: 115, ayah: 1 } } },
    { newer: -1 },
    { newer: "1" },
  ];
  for (const each of bad) {
    assert.equal((await call("house", as("Member").token, { ...good, ...each })).error?.status, "INVALID_ARGUMENT", JSON.stringify(each));
  }
  for (const ask of ["live", "seeLive"]) {
    assert.deepEqual((await call("house", null, { ...good, ask })).error, { message: "NeedsAccount", status: "UNAUTHENTICATED" });
  }
  assert.equal(await new Phone(as("Member"), "no-such-live").no(enter(), NOW), "LiveEnded");
  // A role is granted, never claimed: what a request says of its asker is not read.
  const claims = { ...good, what: { ask: "MovePlace", ayah: AYAH, role: "TopOwner" }, role: "TopOwner", by: as("Reciter").id };
  assert.equal(await refusal("house", as("Member").token, claims), "NotInTheLive");
  // The live is read by no phone, whoever holds it.
  for (const who of [as("Reciter"), as("TopOwner"), as("Member")]) {
    assert.equal(await phoneReads(`liveStates/${live}`, who.token), 403);
    assert.equal(await phoneReads(`liveStates/${live}/heard/${reciter.who.id}:${reciter.name}`, who.token), 403);
  }
  await reciter.ask(END, NOW + SECOND);
});

test("how long each ask takes, in the emulator on this Mac", async (t) => {
  const { reciter, phones: [listener] } = await begun(NOW, [as("Member")]);
  const middle = async (what: string, times: number, run: (round: number) => Promise<unknown>): Promise<void> => {
    const took: number[] = [];
    for (let round = 0; round < times; round += 1) {
      const from = performance.now();
      await run(round);
      took.push(performance.now() - from);
    }
    took.sort((a, b) => a - b);
    t.diagnostic(`${what}: middle ${Math.round(took[Math.floor(times / 2)])} ms, longest ${Math.round(took.at(-1) as number)} ms, of ${times}`);
  };
  let number = 0;
  await middle("the reciter moves the place", 30, async (round) => {
    number = (await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: round + 1 } }, NOW + SECOND)).number;
  });
  await middle("a listener asks for what is newer", 30, () => listener.see(NOW + SECOND, 1));
  await middle("a listener says it is there, with nothing newer", 30, () => listener.see(NOW + SECOND, number));
  await middle("from the reciter's press to the listener's phone holding it, both asks", 30, async (round) => {
    const moved = await reciter.ask({ ask: "MovePlace", ayah: { surah: 3, ayah: round + 1 } }, NOW + SECOND);
    assert.deepEqual((await listener.see(NOW + SECOND, moved.number - 1)).view.place, { surah: 3, ayah: round + 1 });
  });
  await reciter.ask(END, NOW + 2 * SECOND);
  await middle("a live begins, its room made by the stand-in of the Mac's program", 5, async () => {
    const live = await set(as("Owner"), NOW);
    await new Phone(as("Owner"), live).ask("Begin", NOW);
    await new Phone(as("Owner"), live).ask(END, NOW + SECOND);
  });
});

test("those who asked for every live are told when one begins, and the word names only the live", async () => {
  const [asker, fid] = [await member(), address()];
  await did("account", asker.token, { ask: "phone", address: fid });
  await did("house", asker.token, { ask: "everyLive", on: true });
  wire.take();
  const { live, reciter } = await begun(NOW);
  assert.deepEqual(wire.take().map((message) => [message.to.fid, message.data]), [[fid, { kind: "live-began", live }]]);
  await reciter.ask(END, NOW + SECOND);
});
