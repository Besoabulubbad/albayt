/**
 * A live that runs (ADR 0054, ADR 0059; docs/specs/realtime.md, "A live, on Firebase"): one ask for every request of
 * the rules, and one reading, "what is this live for me, newer than the number I hold". Both are asked of `house`.
 *
 * - **Nothing is decided here.** Every request is judged by the rules of `:core:live` on the live as it is kept at
 *   that moment, with who asks read from the checked sign-in and their role from their account's record, in one
 *   transaction. What a phone is sent is the rules' own cut for that person on that phone, and what each person is
 *   told is told by the rules' own word for whom it is.
 * - **A live is kept whole in one place,** `liveStates/{id}`, from its beginning to its end. No rule of the
 *   database names it, so no phone reads it. Its line in the schedule (`plans/{id}`) is written with it whenever
 *   what the card shows has changed.
 * - **When it is over nothing of it stays but its end:** how it ended, when, and its last number, with no title, no
 *   person and no word of the chat, for ten minutes, so that a phone that was in it can say that it ended.
 * - **Its chat is kept apart** (`chat.ts`; docs/specs/live-chat-apart.md): a message never touches the live's record,
 *   and no press of the reciter's asks how the chat stands.
 * - **Every state has a number:** the rules' own count of the live's changes, a million times, with the count of its
 *   chat's changes added ([numberOf]). A phone takes a state only when its number is higher than the one it holds, and
 *   the number is set as the voice room's word after each change (`orders.ts`), so that a phone in the room knows at
 *   once that there is something newer to ask for. A change of the live is always higher than any message before it.
 * - **A phone that is not heard from has dropped.** Each phone of a live has one small document of its own under it
 *   (`heard/{…}`), written again each time it asks. One that was silent too long has dropped, at the moment it was
 *   next due; the rules do the rest. So a renewal writes nothing to the live, and fifty phones do not wait for
 *   each other.
 * - **The ayah that was heard is kept without a number.** The Mac that hears the reciter tells every phone of the room
 *   itself, and this service beside them ([placeHeard]): the live's place moves, its number does not, and nobody asks
 *   for it. A phone that is in no room is given it with the answer that nothing is newer.
 * - **Time is told to a live by whoever asks of it,** before anything else, and by `tick` when nobody does.
 * - **The voice server follows the live.** What the rules say must be done there before a request is granted (a room
 *   made, a microphone given, taken or closed, a person put out) is ordered and answered first, and the request
 *   fails if it was not done; what time alone brings is ordered after it is kept, and owed again until it is done.
 * - **A live whose voice is gone does not stay on air.** When the program beside the voice server is not heard from,
 *   nobody hears the reciter, so he has dropped (ADR 0059: "handled by the rules of the reciter away"): the live is
 *   in a break that waits for him, ends by the rules' own time when nobody attends it, and is his again only once
 *   the voice server is there, which makes its room again.
 */
import { isDeepStrictEqual } from "node:util";
import { FieldValue } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import type { DocumentReference, DocumentSnapshot, Firestore, QueryDocumentSnapshot, Transaction } from "firebase-admin/firestore";
import * as chats from "./chat.js";
import { type Answer, type House, Failed, accountOf, done, refused } from "./house.js";
import { type KeptLive, type Told, after, remindedOf, scheduleMoved } from "./lives.js";
import { onceMore } from "./once-more.js";
import { type Order, carryOut, makeAgain, mustCarryOut, say, voiceIsThere } from "./orders.js";
import * as rules from "./rules.js";
import { subjectsKept } from "./subjects.js";
import { identity } from "./token.js";

/** The service's own numbers of a live, in milliseconds (docs/specs/realtime.md, "What it costs, and how late"). */
export const WAITS = {
  /** The reciter's phone says that it is there this often, so that the rules' ten seconds can be told. */
  reciterEvery: 3_000,
  /** Every other phone that is in the voice room, where a change is known at once by the room's word. */
  every: 30_000,
  /** A phone that is in no room: it learns of a change by asking, and by nothing else. */
  apartEvery: 10_000,
  /**
   * A phone other than the reciter's that was silent this long has dropped, at the moment it was next due ([asSilent]).
   * His is known to have dropped once the rules' ten seconds from that moment are over, and he is away with it.
   */
  silentAfter: 40_000,
  /** The room is told of messages at most this often by one server: those who write wait for it, and nobody else. */
  chatWordEvery: 500,
  /** That a listener's phone was heard is not written again this soon: it is told to be back by when it was ([stillHere]). */
  heardAgainAfter: 20_000,
  /** How a live ended is kept this long after it, for the phones that were in it. */
  endKeptFor: 10 * 60_000,
  /** What was told inside a live is kept this long for a phone that asks a little later, and then not said again. */
  toldKeptFor: 60_000,
} as const;

const MOST_TOLD = 50;
/** The newest messages of a chat that a phone is sent. */
const MOST_MESSAGES = 400;
const A_CHANGE_OF_THE_LIVE = 1_000_000;

/**
 * The number of a live's state: one whole number that only rises, which is all that the program beside the voice
 * server and an app of any age know of it. Two parts of it are read here and nowhere else.
 */
const numberOf = (live: number, chat = 0): number => live * A_CHANGE_OF_THE_LIVE + chat;
const ofTheLive = (number: number): number => Math.floor(number / A_CHANGE_OF_THE_LIVE);
const ofTheChat = (number: number): number => number % A_CHANGE_OF_THE_LIVE;
const TRIES = 4;
const NAME = /^[A-Za-z0-9][A-Za-z0-9_-]{0,99}$/;

/** A person as others in the live see them: the name and the picture they chose, as they were when they last asked. */
interface Face {
  name: string | null;
  picture: number | null;
}

/** Something told inside the live, with the number of the state it came with. */
interface ToldInside extends rules.LiveTell {
  n: number;
  at: number;
}

/** A live as it is kept while it runs, and while its chat is kept after it. */
export interface OnAir extends rules.WholeLive {
  /** The reciter's time zone, for the next time of a live that repeats. */
  zone: string;
  /** Who holds the voice server's leave to speak. */
  holders: string[];
  /** The number of the live at which each of its people was last given that leave ([stillDone]). */
  given?: Record<string, number>;
  faces: Record<string, Face>;
  told: ToldInside[];
  /** The names its question subjects had when it began, by their ids (O7): a live that runs keeps its subjects. */
  subjectNames: Record<string, string>;
  /** The line under each name («معنى كلمة في الآية»), kept the same way. One that began before they were kept has none. */
  subjectLines?: Record<string, string>;
}

/** What stays of a live that is over. The last three are what the pass into the voice reads of any live. */
interface Over {
  over: true;
  phase: "Ended";
  number: number;
  endReason: string;
  endedAt: number;
  /** The voice server closed its room. False until it said so, and it is then asked again. */
  roomClosed: boolean;
  reciter: "";
  people: Record<string, never>;
  removed: never[];
}

const onAir = (db: Firestore, live: string) => db.doc(`liveStates/${live}`);
const planned = (db: Firestore, live: string) => db.doc(`plans/${live}`);
const heardOf = (db: Firestore, live: string) => onAir(db, live).collection("heard");
const heard = (db: Firestore, live: string, person: string, phone: string) => heardOf(db, live).doc(`${person}:${phone}`);

const isOver = (kept: object | undefined): kept is Over => kept !== undefined && "over" in kept;
const running = (phase: string): boolean => rules.RUNNING.includes(phase);
/** What takes the voice server's leave from a person. */
const takes = (kind: string): boolean => kind === "TakeLeave" || kind === "Remove";
const recites = (live: rules.WholeLive, person: string): boolean => live.reciterHolds && live.reciter === person;

function named(value: unknown, what: string): string {
  if (typeof value !== "string" || !NAME.test(value)) throw new Failed("invalid-argument", what);
  return value;
}

// Who asks, and what the service has not heard.

interface Asker extends rules.Holder {
  phone: string;
  face: Face;
}

async function askerOf(house: House, by: string, phone: unknown): Promise<Asker> {
  const from = named(phone, "Phone");
  // Read twice, it is read.
  const account = await onceMore(() => accountOf(house, by));
  return { id: by, role: account.role, phone: from, face: { name: account.name, picture: account.picture } };
}

/**
 * The phones of [live] that were silent for longer than they may be. Read twice, it is only read; and each phone is
 * read again with the live held ([stillSilent]).
 */
async function silentIn(db: Firestore, live: string, at: number): Promise<DocumentReference[]> {
  return (await onceMore(() => heardOf(db, live).where("until", "<=", at).get())).docs.map((each) => each.ref);
}

/** Of [phones], those that are silent still, now that the live is held: one that asked meanwhile is not. */
async function stillSilent(tx: Transaction, phones: DocumentReference[], at: number): Promise<DocumentSnapshot[]> {
  if (phones.length === 0) return [];
  return (await tx.getAll(...phones)).filter((each) => each.exists && (each.get("until") as number) <= at);
}

/** How long after its last word a phone in the voice room is due to be heard from again. */
const dueAgain = (live: rules.WholeLive, person: string): number => (recites(live, person) ? WAITS.reciterEvery : WAITS.every);

/**
 * What the rules are told of a phone that is silent, and when it dropped. That is not when it was last heard: until it
 * was next due nothing was missed, and a cut may have begun at any moment of it. Dated from the last word, a
 * listener's thirty seconds were over before a cut of eleven was, and the reciter's ten before one of eight.
 */
const asSilent = (live: rules.WholeLive) => (each: DocumentSnapshot): rules.Silent => {
  const person = each.get("person") as string;
  return { person, phone: each.get("phone") as string, at: (each.get("at") as number) + dueAgain(live, person) };
};

/**
 * Notes that [phone] of [person] was heard from at [asked], in the words a write takes: never before the moment it
 * entered, which is the live's own and may be a little later when two asked at once. A drop is told to the rules
 * with this moment, and they take none from before the phone was there.
 */
function hearing(live: rules.WholeLive, person: string, phone: string, asked: number) {
  const at = Math.max(asked, linkOf(live, person, phone)?.since ?? 0);
  const mayBeSilent = recites(live, person) ? WAITS.reciterEvery + rules.ON_AIR.reciterAwayAfter : WAITS.silentAfter;
  return { person, phone, at, until: at + mayBeSilent };
}

const linkOf = (live: rules.WholeLive, person: string, phone: string) => live.people[person]?.phones[phone];

/** What this server last wrote of each phone it hears: by the live, the person and the phone. Lost with the server. */
const heardHere = new Map<string, { at: number; until: number }>();
const MOST_HEARD_HERE = 2_000;

function noteHeard(live: string, person: string, phone: string, wrote: { at: number; until: number }): void {
  const name = `${live}/${person}:${phone}`;
  // Again at the end of the list, so that what is dropped from its head was heard longest ago.
  heardHere.delete(name);
  heardHere.set(name, { at: wrote.at, until: wrote.until });
  if (heardHere.size > MOST_HEARD_HERE) heardHere.delete(heardHere.keys().next().value as string);
}

/**
 * Notes that [phone] is still there, and says when the service counts on hearing from it again. Every change of a
 * live has every phone ask, so writing it each time was most of what a live wrote (docs/specs/realtime.md, "What it
 * costs, and how late"). A listener's phone this server wrote of a moment ago is therefore not written of again, and
 * is told to be back when *that* writing says it is due: the date the rules are given for one that falls silent
 * ([asSilent]) is then the moment it was told, to the second, as before.
 *
 * [obeyed]: the answer carries the live, whose timing the app takes. It takes none from "there is nothing newer", so
 * with that answer it is always written. The reciter's phone is always written of: seconds count for him.
 */
async function stillHere(
  db: Firestore,
  id: string,
  live: rules.WholeLive,
  person: string,
  phone: string,
  at: number,
  obeyed: boolean,
): Promise<number> {
  const last = heardHere.get(`${id}/${person}:${phone}`);
  const since = last === undefined ? Infinity : at - last.at;
  const asAListener = last !== undefined && last.until === last.at + WAITS.silentAfter;
  const lately = asAListener && since >= 0 && since < WAITS.heardAgainAfter;
  if (obeyed && lately && !recites(live, person)) return WAITS.every - since;
  const now = hearing(live, person, phone, at);
  await heard(db, id, person, phone).set(now);
  noteHeard(id, person, phone, now);
  return WAITS.every;
}

// One change to one live.

type Judge = (live: rules.WholeLive, holders: string[], silent: rules.Silent[]) => rules.MovedLive;

/** What a live keeps of its question subjects from when it began: their names, and the line under each. */
type Subjects = Pick<OnAir, "subjectNames" | "subjectLines">;

/** A live before a change, from whichever of its two places holds it. */
type Before = { live: rules.WholeLive; kept: OnAir | null; zone: string } & Subjects;

interface Happened {
  before: Before;
  moved: rules.MovedLive;
  /** The live as it is now kept; one that is over, as the rules left it. */
  now: rules.WholeLive;
  faces: Record<string, Face>;
  told: ToldInside[];
  subjectNames: Record<string, string>;
  subjectLines?: Record<string, string>;
  changed: boolean;
  /** Of a change: the live's line in the schedule as it was, and whether a page of the schedule draws it otherwise. */
  line: { was: rules.RuledLive; moved: boolean } | null;
}

/**
 * Has [judge] move the live [id], and keeps what it became. What the rules say must be done on the voice server
 * first is ordered between two transactions, and the live is judged again after it: what was ordered and then not
 * wanted, because something else happened meanwhile, is undone. Null for a live nobody has heard of.
 */
async function move(house: House, id: string, at: number, judge: Judge, by?: Asker): Promise<Happened | Over | null> {
  const { db } = house;
  const phones = await silentIn(db, id, at);
  const carried: Carried[] = [];
  try {
    for (let tries = 0; tries < TRIES; tries += 1) {
      const step = await inTurn(id, () =>
        db.runTransaction((tx) => judged(tx, db, id, at, judge, phones, carried, by), { maxAttempts: 10 }),
      );
      if (step === null || isOver(step)) return step;
      if (!("needs" in step)) {
        await undo(house, id, carried, step);
        await followed(house, id, step, at);
        return step;
      }
      const { needs, number } = step;
      await prepared(house, id, needs);
      carried.push(...needs.map((order) => ({ order, number })));
    }
  } catch (error) {
    await undo(house, id, carried, null);
    throw error;
  }
  await undo(house, id, carried, null);
  throw new Failed("unavailable", "Busy");
}

const turns = new Map<string, Promise<unknown>>();

/**
 * The changes to one live asked of this instance are made one after another, and not all at once against each
 * other: a live is one document, and a transaction that loses the document to another waits longer than its turn.
 * It is not what keeps them right, which the transaction does whatever other instances do.
 */
function inTurn<T>(id: string, work: () => Promise<T>): Promise<T> {
  const turn = (turns.get(id) ?? Promise.resolve()).then(work, work);
  const over = turn.catch(() => {}).then(() => {
    if (turns.get(id) === over) turns.delete(id);
  });
  turns.set(id, over);
  return turn;
}

/** An order that was done for a request, and the number the live had when it was judged to need it. */
interface Carried {
  order: Order;
  number: number;
}

const same = (one: Order, other: Order): boolean =>
  one.kind === other.kind && (!("person" in one) || ("person" in other && one.person === other.person));

/**
 * Whether [order] is done already. A leave that was taken is not taken any more once it was [given] again: whoever was
 * put out of the room for a play may be back in it, and ask to speak, before the play is kept.
 */
const stillDone = (order: Order, carried: Carried[], given: Record<string, number> = {}): boolean =>
  carried.some((each) => same(each.order, order) && !("person" in order && takes(order.kind) && (given[order.person] ?? 0) > each.number));

async function judged(
  tx: Transaction,
  db: Firestore,
  id: string,
  at: number,
  judge: Judge,
  phones: DocumentReference[],
  carried: Carried[],
  by?: Asker,
): Promise<Happened | Over | { needs: Order[]; number: number } | null> {
  const before = await beforeOf(tx, db, id);
  if (before === null || isOver(before)) return before;
  const silent = await stillSilent(tx, phones, at);
  const moved = judge(before.live, before.kept?.holders ?? [], silent.map(asSilent(before.live)));
  const wanted: Order[] = [
    ...(moved.room === "MakeRoom" ? [{ kind: "MakeRoom" as const, number: numberOf(moved.live.number) }] : []),
    ...(moved.needs ?? []),
  ];
  const needs = wanted.filter((order) => !stillDone(order, carried, before.kept?.given));
  if (needs.length > 0) return { needs, number: before.live.number };
  const happened = keep(tx, db, id, at, before, moved, by);
  for (const each of silent) if (each.id !== `${by?.id}:${by?.phone}`) tx.delete(each.ref);
  if (by !== undefined) {
    const mine = heard(db, id, by.id, by.phone);
    const link = linkOf(happened.now, by.id, by.phone);
    if (link !== undefined && !link.lost) tx.set(mine, hearing(happened.now, by.id, by.phone, at));
    else tx.delete(mine);
  }
  return happened;
}

async function beforeOf(tx: Transaction, db: Firestore, id: string): Promise<Before | Over | null> {
  const kept = (await tx.get(onAir(db, id))).data() as OnAir | Over | undefined;
  if (isOver(kept)) return kept;
  // One that began before the subjects were an owner's to set has none.
  if (kept !== undefined) return { live: kept, kept, zone: kept.zone, ...subjectsOf(kept) };
  const plan = (await tx.get(planned(db, id))).data() as KeptLive | undefined;
  // A line of the schedule that says its live runs, with no such live: nothing is known of it any more.
  if (plan === undefined || running(plan.phase)) return null;
  // Until it begins a live follows the subjects as an owner has them; then it is kept with those (O7).
  const subjects = subjectsKept(await tx.get(db.doc("house/subjects")));
  return {
    live: rules.wholeLive(plan, subjects.map((each) => each.id)),
    kept: null,
    zone: plan.zone,
    subjectNames: Object.fromEntries(subjects.map((each) => [each.id, each.name])),
    subjectLines: Object.fromEntries(subjects.map((each) => [each.id, each.about])),
  };
}

/** The subjects a live has kept, so far as it kept any: Firestore takes no field that is not there. */
const subjectsOf = (kept: Partial<Subjects>): Subjects => ({
  subjectNames: kept.subjectNames ?? {},
  ...(kept.subjectLines === undefined ? {} : { subjectLines: kept.subjectLines }),
});

/** Everyone a live still speaks of: the faces of nobody else are kept with it. */
function speaksOf(live: rules.WholeLive): Set<string> {
  return new Set([
    live.reciter,
    ...Object.keys(live.people),
    ...live.stage.map((seat) => seat.person),
    ...live.hands.map((hand) => hand.person),
    ...live.removed,
    ...live.chat.stopped,
    ...Object.keys(live.chat.reportedPeople),
  ]);
}

const INSIDE = ["Everyone", "ThoseWhoRun", "TheReciter", "OnlyTo"];

/** Keeps the live as [moved] left it, in the places that hold it. */
function keep(
  tx: Transaction,
  db: Firestore,
  id: string,
  at: number,
  before: Before,
  moved: rules.MovedLive,
  by?: Asker,
): Happened {
  const now = moved.live;
  // Put in where a rule needed them, and kept apart.
  now.chat.messages = [];
  delete now.chat.lately;
  const changed = now.number !== before.live.number;
  const people = speaksOf(now);
  const known = { ...before.kept?.faces, ...(by === undefined ? {} : { [by.id]: by.face }) };
  const faces = Object.fromEntries(Object.entries(known).filter(([person]) => people.has(person)));
  const inside = moved.tell.filter((each) => INSIDE.includes(each.to)).map((each) => ({ ...each, n: now.number, at }));
  const lately = (before.kept?.told ?? []).filter((each) => each.at > at - WAITS.toldKeptFor && stillThere(each, people));
  const told = [...lately, ...inside].slice(-MOST_TOLD);
  const subjects = subjectsOf(before);
  const kept = { before, moved, now, faces, told, ...subjects, changed };
  if (!changed) {
    // An ayah that was heard moves the place alone, and the live's number not with it.
    if (before.kept !== null && !isDeepStrictEqual(now.place, before.live.place)) tx.update(onAir(db, id), { place: now.place });
    return { ...kept, line: null };
  }
  const [card, was] = [rules.planOfLive(now), rules.planOfLive(before.live)];
  const happened: Happened = { ...kept, line: { was, moved: scheduleMoved(was, card) } };
  if (now.phase === "Ended") {
    tx.delete(planned(db, id));
    // One that was never begun was in nobody's hands: there is nobody to say its end to.
    if (before.kept !== null) tx.set(onAir(db, id), overOf(now));
    return happened;
  }
  if (running(now.phase) || now.phase === "AfterChat") {
    // Who time alone took the leave from holds it still, until the voice server says otherwise (`followed`).
    const holders = [...new Set([...(moved.holders ?? moved.held), ...taken(moved.owed)])];
    const gives = (moved.needs ?? []).filter((need) => need.kind === "GiveLeave").map((need) => need.person);
    const lastGiven = { ...before.kept?.given, ...Object.fromEntries(gives.map((person) => [person, now.number])) };
    const given = Object.fromEntries(Object.entries(lastGiven).filter(([person]) => people.has(person)));
    tx.set(onAir(db, id), { ...now, zone: before.zone, holders, given, faces, told, ...subjects } satisfies OnAir);
  }
  if (!running(now.phase) || card.phase !== was.phase || card.listeners !== was.listeners) {
    tx.set(planned(db, id), { ...card, zone: before.zone } satisfies KeptLive);
  }
  return happened;
}

/** What was told of a person whose account is gone since is told to nobody. */
const stillThere = (told: ToldInside, people: Set<string>): boolean =>
  (told.person === undefined || people.has(told.person)) && (told.who === undefined || people.has(told.who));

const overOf = (live: rules.WholeLive): Over => ({
  over: true,
  phase: "Ended",
  number: live.number,
  endReason: live.endReason ?? "ReciterAway",
  endedAt: live.endedAt ?? live.asOf,
  roomClosed: false,
  reciter: "",
  people: {},
  removed: [],
});

// The voice server.

const taken = (needs: rules.VoiceNeed[]): string[] => needs.filter((need) => takes(need.kind)).map((need) => need.person);

/**
 * Has [needs] done on the voice server before what they are for is granted. A live begins, and its reciter returns
 * to it, only when that server is there.
 */
async function prepared(house: House, id: string, needs: Order[]): Promise<void> {
  if (needs.some((order) => order.kind === "MakeRoom") && !(await voiceIsThere(house))) throw new NoVoice();
  await mustCarryOut(house, id, needs);
}

/** The program beside the voice server was not heard from: no live begins, and its reciter is told why. */
class NoVoice extends Error {}

/** What was ordered for a request that was then not granted, or granted otherwise, is taken back. */
async function undo(house: House, id: string, carried: Carried[], ended: Happened | null): Promise<void> {
  const back = carried.flatMap(({ order }): Order[] => {
    if (order.kind === "GiveLeave") {
      const holds = ended !== null && (ended.moved.holders ?? ended.moved.held).includes(order.person);
      return holds ? [] : [{ kind: "TakeLeave", person: order.person }];
    }
    if (order.kind === "MakeRoom") return ended !== null && running(ended.now.phase) ? [] : [{ kind: "CloseRoom" }];
    return [];
  });
  if (back.length > 0) await carryOut(house, id, back);
}

/** After a change is kept: the voice server is told what it is owed, the room its number, and the people their news. */
async function followed(house: House, id: string, step: Happened, at: number): Promise<void> {
  const { db } = house;
  const { moved, now, before } = step;
  const work: Promise<unknown>[] = [];
  if (moved.room === "CloseRoom") {
    work.push(closeRoom(house, id, now.phase === "Ended"));
  } else if (moved.owed.length > 0 && running(now.phase)) {
    work.push(
      carryOut(house, id, moved.owed).then(async (all) => {
        // Not done: it stays owed, and is asked for again with the next thing that moves the live.
        if (all.carried) await onAir(db, id).update({ holders: FieldValue.arrayRemove(...taken(moved.owed)) }).catch(() => {});
      }),
    );
  }
  if (step.changed && running(now.phase)) {
    const { set } = rules.placeWords(now);
    // What he carries of the place is told when a person put it, and when the break begins and ends.
    // One that begins has nobody in its room yet: he brings it with his pass.
    const put = (now.placeCount ?? 0) !== (before.live.placeCount ?? 0);
    const turns = (now.phase === "Reciting") !== (before.live.phase === "Reciting");
    const moves = before.kept !== null && (put || turns);
    work.push(say(house, id, numberOf(now.number), moves ? { person: now.reciter, place: set } : undefined));
  }
  // The end is kept by now. Deleted twice, its phones are gone.
  if (now.phase === "Ended") liveHere.delete(id);
  if (now.phase === "Ended" && before.kept !== null) {
    work.push(onceMore(() => db.recursiveDelete(heardOf(db, id))), chats.clearChat(db, id));
  }
  if (step.line !== null) work.push(outside(house, step, step.line, at));
  await Promise.all(work);
}

async function closeRoom(house: House, id: string, over: boolean): Promise<void> {
  const closed = (await carryOut(house, id, [{ kind: "CloseRoom" }])).carried;
  if (closed && over) await onAir(house.db, id).update({ roomClosed: true }).catch(() => {});
}

/**
 * The reciter of the live [id] is given a pass into its sound: its room is ordered made, since the voice server may have
 * forgotten it (docs/specs/realtime.md, "The room made again"). That the live runs, and that [by] recites it, is asked of
 * it as it is in that very moment. It never fails: nearly always the room is there, and the pass is what he needs.
 */
export async function roomForItsReciter(house: House, id: string, by: rules.Holder): Promise<void> {
  try {
    await house.db.runTransaction(async (tx) => {
      const live = (await tx.get(onAir(house.db, id))).data() as OnAir | Over | undefined;
      if (live === undefined || !running(live.phase) || !rules.isReciter({ ...live, id }, by)) return;
      makeAgain(tx, house, id, numberOf(live.number));
    });
  } catch {
    // A fixed word: no room, no person, nothing the database said.
    logger.warn("orders", { ask: "makeAgain", failed: "NotWritten" });
  }
}

/**
 * What the rules told the service itself, those who asked to be reminded, and every phone that listens for the
 * schedule: the schedule's own work (`lives.ts`).
 */
async function outside(house: House, step: Happened, line: NonNullable<Happened["line"]>, at: number): Promise<void> {
  const { before, moved, now } = step;
  const gone = now.phase === "Ended";
  const tell = moved.tell.filter((each) => each.to === "Reminded" || each.what === "NextTimeIs");
  if (tell.length === 0 && !gone && !line.moved) return;
  const told: Told = { soon: 0, began: 0, off: 0, again: 0 };
  const reminded = tell.some((each) => each.to === "Reminded") ? await remindedOf(house.db, now.id) : [];
  await after(house, { tell, reminded, was: { ...line.was, zone: before.zone }, moved: line.moved }, gone, at, told);
}

// What a phone is answered.

/** Who blocked nobody, by this server's last look: for a phone that says so itself, and for a while. */
const blockedNobody = new Map<string, number>();
const TRUSTED_FOR = 5 * 60_000;

/**
 * The accounts [by] blocked, whose messages they are not sent. Asked for only when there is a message to keep back;
 * and not each time of a phone that says its person blocked nobody ([nobody]), which only they lose by if it is not so.
 */
async function blockedBy(db: Firestore, by: string, messages: chats.Message[], nobody: boolean): Promise<string[]> {
  if (!messages.some((message) => message.by !== by)) return [];
  if (nobody && Date.now() - (blockedNobody.get(by) ?? 0) < TRUSTED_FOR) return [];
  const blocked = (await db.collection(`accounts/${by}/blocked`).get()).docs.map((each) => each.id);
  if (blocked.length > 0) blockedNobody.delete(by);
  else blockedNobody.set(by, Date.now());
  return blocked;
}

/** How soon a phone is to ask again: in the voice room, where [due] is what is left until it is next due, and out of it. */
const every = (live: rules.WholeLive, by: string, due: number = WAITS.every) =>
  recites(live, by)
    ? { every: WAITS.reciterEvery, apartEvery: WAITS.reciterEvery }
    : { every: due, apartEvery: Math.min(due, WAITS.apartEvery) };

/** What of a live a phone's answer is made of. One that began before the subjects were an owner's to set has no names. */
type Sent = { now: rules.WholeLive; faces: Record<string, Face>; told: ToldInside[] } & Partial<Subjects>;

/**
 * What a phone says of the chat it holds. One that says nothing ([apart] false) is an app from before the chat was
 * kept apart, and is sent the whole of it in the live's cut, as it always was.
 */
interface Reading {
  apart: boolean;
  /** How far it has read, as it was last told, or null for one that holds nothing of it. */
  upTo: number | null;
  /** Its person blocked nobody, as the phone knows it. */
  blockedNobody: boolean;
}

function readingOf(asked: Record<string, unknown>): Reading {
  const upTo = asked.chat ?? null;
  if (upTo !== null && (typeof upTo !== "number" || !Number.isInteger(upTo) || upTo < 0)) throw new Failed("invalid-argument", "Chat");
  return { apart: asked.chat !== undefined, upTo, blockedNobody: asked.blocked === 0 };
}

/**
 * The messages [by] is sent of [chat], by the rules: they are put into the live and cut with it. Those who run the
 * live are sent every reported one each time, which are few; everyone, what changed since their phone last read.
 */
function messagesFor(chat: chats.Chat, reading: Reading): chats.Message[] {
  if (!reading.apart || reading.upTo === null) return chat.newest(MOST_MESSAGES);
  const changed = chat.since(reading.upTo);
  const names = new Set(changed.map((each) => each.message));
  return [...changed, ...chat.reported().filter((each) => !names.has(each.message))];
}

/**
 * [sent], with one message more of every writer whose words the phone shows and who is not among them: the rules say
 * of the people a cut names who they are and which of them run the live, and a phone that is sent only what changed
 * shows the older words still. They are named by it and not sent again.
 */
function withEveryWriter(chat: chats.Chat, reading: Reading, sent: chats.Message[]): chats.Message[] {
  if (!reading.apart || reading.upTo === null) return sent;
  const least = new Map<string, chats.Message>();
  const reports = (each: chats.Message): number => Object.keys(each.reports).length;
  for (const each of chat.newest(MOST_MESSAGES)) {
    const other = least.get(each.by);
    if (other === undefined || reports(each) < reports(other)) least.set(each.by, each);
  }
  const there = new Set(sent.map((each) => each.message));
  return [...sent, ...[...least.values()].filter((each) => !there.has(each.message))];
}

/** What of the chat goes with an answer to a phone that reads it apart: what it now shows, and what it shows no more. */
function chatPart(chat: chats.Chat, reading: Reading, sent: chats.Message[], view: Record<string, unknown>) {
  const inside = (view.me as { way: string | null }).way === "Inside";
  const shown = new Map((view.messages as { message: string }[]).map((each) => [each.message, each]));
  return {
    // Whoever is not inside is sent none, and has read nothing when they come in.
    upTo: inside ? chat.last : null,
    whole: reading.upTo === null || !inside,
    messages: sent.flatMap((each) => {
      const seen = shown.get(each.message);
      return seen === undefined ? [] : [{ ...seen, order: each.order }];
    }),
    gone: sent.filter((each) => !shown.has(each.message)).map((each) => each.message),
    reported: (view.running as { reportedMessages: unknown[] } | null)?.reportedMessages ?? null,
  };
}

const withoutTheGone = (messages: chats.Message[]): rules.WholeLive["chat"]["messages"] =>
  messages.filter((each) => !each.gone).map(chats.ruled);

const facesOf = (messages: chats.Message[]): Record<string, Face> =>
  Object.fromEntries(messages.filter((each) => !each.gone).map((each) => [each.by, each.face]));

/** A subject as a phone is sent it: with the line under its name where the live kept one. */
function sentSubject(id: string, kept: Partial<Subjects>): { id: string; name: string; about?: string } {
  const [name, about] = [kept.subjectNames?.[id] ?? "", kept.subjectLines?.[id] ?? ""];
  return about === "" ? { id, name } : { id, name, about };
}

/** The live as [by] is sent it on this phone, with what they were told since the state numbered [newer]. */
async function cut(
  house: House,
  by: Asker,
  live: Sent,
  newer: number | null,
  at: number,
  reading: Reading,
  chat: chats.Chat | null,
  due: number = WAITS.every,
  own: rules.LiveTell[] = [],
): Promise<Answer> {
  const messages = chat === null ? [] : messagesFor(chat, reading);
  const blocked = await blockedBy(house.db, by.id, messages, reading.blockedNobody);
  const cuts = chat === null ? [] : withEveryWriter(chat, reading, messages);
  const whole = { ...live.now, chat: { ...live.now.chat, messages: withoutTheGone(cuts) } };
  // With nothing read of the chat the phone must not think that it has all of it: a message may have come in the very
  // moment of the press. Its number is one below the room's word for this change, so it asks once more by itself.
  const number = chat === null ? numberOf(live.now.number) - 1 : numberOf(live.now.number, chat.count);
  const since = live.told.map((each) => ({ ...each, n: numberOf(each.n) })).filter((each) => newer !== null && each.n > newer);
  const said = [...since, ...own.map((each) => ({ ...each, n: number, at }))];
  const seen = rules.onAirSeen(whole, by, by.phone, blocked, said, at);
  const faces = { ...facesOf(cuts), ...live.faces };
  return done({
    number,
    view: { ...seen.view, number, ...(reading.apart ? { messages: [] } : {}) },
    ...(reading.apart ? { chat: chat === null ? null : chatPart(chat, reading, messages, seen.view) } : {}),
    faces: Object.fromEntries(seen.named.filter((id) => id in faces).map((id) => [id, faces[id]])),
    voices: voicesOf(seen.view, live.now.id),
    // The subjects a question is asked under, as they were when the live began («مواضيع الأسئلة», O7).
    subjects: (live.now.subjects ?? []).map((id) => sentSubject(id, live)).filter((each) => each.name !== ""),
    told: seen.told,
    ...every(live.now, by.id, due),
  });
}

/**
 * What each person on the stage is called in the live's voice room, so that a phone can show whose voice it hears. The
 * name is made for that room alone (`identity`), and every phone in the room is told it by the voice server already.
 */
const voicesOf = (view: Record<string, unknown>, live: string): Record<string, string> =>
  Object.fromEntries((view.stage as { person: string }[]).map(({ person }) => [person, identity(person, live)]));

/** A live that is over, to a phone that was in it: how it ended, when, and the number of its end. */
const overAnswer = (over: { number: number; endReason: string | null; endedAt: number | null }): Answer =>
  done({ number: numberOf(over.number), over: { reason: over.endReason, at: over.endedAt } });

const newerOf = (value: unknown): number | null => {
  if (value === undefined || value === null) return null;
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) throw new Failed("invalid-argument", "Newer");
  return value;
};

// A message: the chat's own requests, which never touch the live's record.

/** The rules' requests about one message, which name it. A report of a person names none, and is the live's. */
const OF_A_MESSAGE = ["Write", "DeleteMessage", "Report", "TakeBackReport", "Keep", "React"];

function messageOf(what: Record<string, unknown>): string | null {
  if (!OF_A_MESSAGE.includes(what.ask as string) || what.message === undefined || what.message === null) return null;
  return named(what.message, "Message");
}

/** The words of a live's messages that wait to be told to its room, so that a burst of them is told of together. */
const chatWords = new Map<string, { number: number; saidAt: number; waits: Promise<void> | null }>();

/** Tells the room that there is something newer in the chat: twice a second at most, and whoever wrote waits for it. */
async function sayOfTheChat(house: House, id: string, number: number): Promise<void> {
  for (const [each, was] of chatWords) if (was.waits === null && Date.now() - was.saidAt > 60_000) chatWords.delete(each);
  const word = chatWords.get(id) ?? { number: 0, saidAt: 0, waits: null };
  chatWords.set(id, word);
  word.number = Math.max(word.number, number);
  word.waits ??= new Promise((over) => setTimeout(over, Math.max(0, word.saidAt + WAITS.chatWordEvery - Date.now()))).then(() => {
    [word.waits, word.saidAt] = [null, Date.now()];
    return say(house, id, word.number);
  });
  await word.waits;
}

/** The live as it is kept at this moment. Read twice, it is read. */
const keptNow = async (db: Firestore, id: string) =>
  (await onceMore(() => onAir(db, id).get())).data() as OnAir | Over | undefined;

/** Why nothing can be asked of a live that no record is kept of. */
async function noSuchLive(db: Firestore, id: string): Promise<Answer> {
  const plan = (await planned(db, id).get()).get("phase") as string | undefined;
  return refused(plan !== undefined && !running(plan) ? "NotBegun" : "LiveEnded");
}

/**
 * A request about one message. The rules judge it on the live and the chat put together, as they judge everything;
 * what is kept is the message's own record. The live is read and never held, so nobody waits for a message and no
 * message waits for the reciter.
 */
async function askOfAMessage(
  house: House,
  asker: Asker,
  id: string,
  message: string,
  what: object,
  newer: number | null,
  reading: Reading,
  at: number,
): Promise<Answer> {
  const { db } = house;
  const writes = (what as { ask: string }).ask === "Write";
  const [kept, before, lately] = await Promise.all([
    keptNow(db, id),
    writes ? chats.chatOf(db, id) : null,
    writes ? chats.latelyOf(db, id, asker.id) : [],
  ]);
  if (kept === undefined) return noSuchLive(db, id);
  if (isOver(kept)) return refused("LiveEnded");
  const judge = (messages: chats.RuledMessage[]) => {
    const whole = { ...kept, chat: { ...kept.chat, messages, lately: { [asker.id]: lately } } };
    return rules.onAirAsk(whole, kept.holders, [], asker, asker.phone, what, at);
  };
  let moved: rules.MovedLive;
  if (writes) {
    // One under this name is there already, also when it was deleted since: it says no more whose it was, and the
    // rules take no message of nobody's.
    const same = before?.messages.get(message);
    moved = judge(same === undefined ? [] : [{ ...chats.ruled(same), by: same.gone ? asker.id : same.by }]);
    const written = moved.live.chat.messages.find((each) => each.message === message);
    if (moved.refused !== undefined || written === undefined) return refused(moved.refused ?? "AlreadySo");
    const wrote = moved.live.chat.lately?.[asker.id] ?? [];
    if (!(await chats.made(db, id, written, asker.face, wrote))) return refused("AlreadySo");
  } else {
    moved = await chats.changed(db, id, message, (now) => {
      const said = judge(now === null ? [] : [now]);
      if (said.refused !== undefined) return { said, becomes: undefined };
      return { said, becomes: said.live.chat.messages.find((each) => each.message === message) ?? null };
    });
    if (moved.refused !== undefined) return refused(moved.refused);
  }
  // The live once more, now that the message is kept. It may have ended meanwhile, and its chat been cleared: then
  // the message goes too, so that nothing of a live that is over is left.
  const now = await keptNow(db, id);
  if (now === undefined || isOver(now)) {
    if (writes) await chats.takenBack(db, id, message, asker.id);
    return refused("LiveEnded");
  }
  const [chat, backIn] = await Promise.all([
    chats.chatOf(db, id),
    stillHere(db, id, now, asker.id, asker.phone, at, true),
  ]);
  // A chat that is kept after its live has no room to tell.
  if (running(now.phase)) await sayOfTheChat(house, id, numberOf(now.number, chat.count));
  const live: Sent = { now, faces: now.faces, told: now.told, ...subjectsOf(now) };
  // What the rules told of it is for its asker's own phone: everyone else sees it in the chat itself.
  const own = moved.tell.filter((each) => INSIDE.includes(each.to));
  return cut(house, asker, live, newer, at, reading, chat, backIn, own);
}

// The asks.

/**
 * One request of a live (`what`, by its name in the rules), from one phone of whoever asks: judged by the rules, and
 * answered with their refusal, or with the live as it now is for this person. With `newer`, the number the phone
 * holds, it is also told what was told since; with `chat`, how far it has read there, it is sent what came after.
 */
export async function askLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const id = named(asked.live, "Live");
  const newer = newerOf(asked.newer);
  const what = asked.what;
  if (typeof what !== "object" || what === null || !rules.isAsk(what)) throw new Failed("invalid-argument", "What");
  const reading = readingOf(asked);
  const asker = await askerOf(house, by, asked.phone);
  const message = messageOf(what as Record<string, unknown>);
  if (message !== null) return askOfAMessage(house, asker, id, message, what, newer, reading, at);
  const wrote = await wordsOf(house.db, id, what as Record<string, unknown>);
  const judge: Judge = (live, holders, silent) =>
    rules.onAirAsk({ ...live, chat: { ...live.chat, messages: wrote } }, holders, silent, asker, asker.phone, what, at);
  let step: Happened | Over | null;
  try {
    step = await move(house, id, at, judge, asker);
  } catch (error) {
    if (error instanceof NoVoice) return refused("VoiceNotThere");
    throw error;
  }
  // A live nobody has heard of is one that is over.
  if (step === null || isOver(step)) return refused("LiveEnded");
  // Written with the change itself, and its answer tells the phone the whole time until it is due.
  const link = linkOf(step.now, by, asker.phone);
  if (link !== undefined && !link.lost) noteHeard(id, by, asker.phone, hearing(step.now, by, asker.phone, at));
  if (step.moved.refused !== undefined) return refused(step.moved.refused);
  const blocked = await blocks(house, by, what as Record<string, unknown>);
  // A press asks nothing of the chat where the phone holds it by itself; one that comes in, or that blocked somebody,
  // is sent all of it.
  const comes = ["Enter", "Begin"].includes((what as { ask: string }).ask);
  const chat = reading.apart && newer !== null && !blocked && !comes ? null : await chats.chatOf(house.db, id);
  // What this request brought is told to its asker, whatever number their phone held.
  return cut(house, asker, step, newer ?? numberOf(step.before.live.number), at, blocked ? { ...reading, upTo: null, blockedNobody: false } : reading, chat);
}

/**
 * A person who left can still be stopped from writing if they wrote: the one request of the live's own whose rule
 * asks what is in the chat.
 */
async function wordsOf(db: Firestore, id: string, what: Record<string, unknown>): Promise<chats.RuledMessage[]> {
  if (what.ask !== "StopWriting") return [];
  const theirs = [...(await chats.chatOf(db, id)).messages.values()].find((each) => !each.gone && each.by === what.person);
  return theirs === undefined ? [] : [chats.ruled(theirs)];
}

/** «احجب»: the list is the account's own, kept across lives (the rules' `Notice.Blocked`, for the service). */
async function blocks(house: House, by: string, what: Record<string, unknown>): Promise<boolean> {
  if (what.ask !== "Block" || typeof what.person !== "string" || !NAME.test(what.person)) return false;
  const { db } = house;
  if ((await db.doc(`accounts/${what.person}`).get()).exists) await db.doc(`accounts/${by}/blocked/${what.person}`).set({ at: Date.now() });
  blockedNobody.delete(by);
  return true;
}

/**
 * What a live is for whoever asks, newer than the state they hold (`newer`), and with it the word that this phone is
 * still there. Refused to a phone the live does not hold, which enters again; a person who was removed is told so.
 */
export async function seeLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const { db } = house;
  const id = named(asked.live, "Live");
  const phone = named(asked.phone, "Phone");
  const newer = newerOf(asked.newer);
  const reading = readingOf(asked);
  const [kept, silent] = await Promise.all([keptNow(db, id), silentIn(db, id, at)]);
  if (isOver(kept)) {
    // Over somewhere else: this server remembers nothing of it any more.
    chats.forgetChatHere(id);
    liveHere.delete(id);
    return overAnswer(kept);
  }
  if (kept === undefined) return noSuchLive(db, id);
  let now: Sent = { now: kept, faces: kept.faces, told: kept.told, ...subjectsOf(kept) };
  const due = silent.length > 0 || rules.onAirAt(kept, kept.holders, [], at).live.number !== kept.number;
  if (due) {
    const step = await move(house, id, at, (live, holders, gone) => rules.onAirAt(live, holders, gone, at));
    if (step === null) return refused("LiveEnded");
    if (isOver(step)) return overAnswer(step);
    if (step.now.phase === "Ended") return overAnswer(step.now);
    now = step;
  }
  const live = now.now;
  liveHere.set(id, now);
  const link = linkOf(live, by, phone);
  let backIn: number = WAITS.every;
  let chat: chats.Chat | null = null;
  if (link !== undefined && !link.lost) {
    chat = await chats.chatOf(db, id);
    const number = numberOf(live.number, chat.count);
    const same = newer === number;
    backIn = await stillHere(db, id, live, by, phone, at, !same);
    // The ayah that was heard since goes with it: the number does not rise for one.
    if (same) return done({ number, same: true, ...rules.placeShown(live), ...every(live, by) });
  } else if (!live.removed.includes(by)) {
    // Whoever only listened from the card is in no chat that is kept after a live: for them it is over.
    return live.phase === "AfterChat" ? overAnswer(live) : refused("NotInTheLive");
  }
  const role = live.people[by]?.role ?? (await accountOf(house, by)).role;
  return cut(house, { id: by, role, phone, face: { name: null, picture: null } }, now, newer, at, reading, chat, backIn);
}

/**
 * The Mac that hears the reciter of [id] took [ayah] for his place, standing on [count] places put by a person; or,
 * with no ayah, asks how the live stands. It is answered with what the reciter is to carry of the place, by which it
 * puts right what an order that was lost left in the room; or with null for a live that does not run.
 */
export async function placeHeard(house: House, id: string, count: number, ayah: string | null, at: number): Promise<string | null> {
  const step = await move(house, id, at, (live, holders, silent) => rules.onAirHeard(live, holders, silent, count, ayah, at));
  return step === null || isOver(step) || !running(step.now.phase) ? null : rules.placeWords(step.now).set;
}

/** The lives as this server last read them, for the phones that ask of the chat alone. */
const liveHere = new Map<string, Sent>();
const MOST_LIVES_HERE = 50;

/**
 * What came into the chat since this phone last read, for one whose live is as the room's word (`word`) says it is:
 * only the chat moved. A server that has read as far as the word says answers from its memory. It is no word that
 * the phone is still there, which its own time is for (`seeLive`). Whatever is not so simple is answered as `seeLive`
 * answers it, with the live.
 */
export async function seeChat(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const { db } = house;
  const id = named(asked.live, "Live");
  const phone = named(asked.phone, "Phone");
  const [newer, word] = [newerOf(asked.newer) ?? 0, newerOf(asked.word) ?? 0];
  const reading = readingOf(asked);
  let live = liveHere.get(id);
  if (live === undefined || live.now.number < ofTheLive(word)) {
    const kept = await keptNow(db, id);
    if (kept === undefined || isOver(kept)) return seeLive(house, by, asked, at);
    live = { now: kept, faces: kept.faces, told: kept.told, ...subjectsOf(kept) };
    if (liveHere.size >= MOST_LIVES_HERE) liveHere.delete(liveHere.keys().next().value as string);
    liveHere.set(id, live);
  }
  const link = linkOf(live.now, by, phone);
  const simple = reading.apart && live.now.number === ofTheLive(newer) && link !== undefined && !link.lost && link.way === "Inside";
  if (!simple) return seeLive(house, by, asked, at);
  const chat = await chats.chatOf(db, id, ofTheChat(word));
  const messages = messagesFor(chat, reading);
  const blocked = await blockedBy(db, by, messages, reading.blockedNobody);
  const role = live.now.people[by].role;
  const cuts = withEveryWriter(chat, reading, messages);
  const whole = { ...live.now, chat: { ...live.now.chat, messages: withoutTheGone(cuts) } };
  const seen = rules.onAirSeen(whole, { id: by, role }, phone, blocked, [], at);
  const faces = { ...facesOf(cuts), ...live.faces };
  return done({
    number: numberOf(live.now.number, chat.count),
    chat: chatPart(chat, reading, messages, seen.view),
    moderators: seen.view.moderators,
    faces: Object.fromEntries(seen.named.filter((who) => who in faces).map((who) => [who, faces[who]])),
  });
}

// What happens to a live though nobody asks it.

/** The lives that are kept, by their ids, with their phase and when they ended. */
async function keptLives(db: Firestore): Promise<QueryDocumentSnapshot[]> {
  return (await db.collection("liveStates").select("over", "phase", "endedAt", "roomClosed").get()).docs;
}

/**
 * A role was given to [person] or taken: "a change takes effect at once, also in the middle of a live" (ADR 0040).
 * The role is kept already, so a live that could not be told now does not undo it: the rules learn of it at the
 * person's next request, which carries it.
 */
export async function roleChanged(house: House, person: string, role: rules.Role, at: number): Promise<void> {
  for (const live of await keptLives(house.db)) {
    if (live.get("over") === true) continue;
    await move(house, live.id, at, (now, holders, silent) => rules.onAirRole(now, holders, silent, person, role, at)).catch(
      () => logger.warn("onair", { ask: "role", failed: "NotTold" }),
    );
  }
}

/** [person]'s account is deleted: nothing of them stays in any live, nor on the list of whoever blocked them. */
export async function forgetInLives(house: House, person: string, at: number): Promise<void> {
  const { db } = house;
  for (const live of await keptLives(db)) {
    if (live.get("over") === true) continue;
    const step = await move(house, live.id, at, (now, holders, silent) => rules.onAirForget(now, holders, silent, person, at));
    if (step === null || isOver(step) || step.now.phase === "Ended") continue;
    if (await chats.forgetWriter(db, live.id, person)) {
      const chat = await chats.chatOf(db, live.id);
      if (running(step.now.phase)) await sayOfTheChat(house, live.id, numberOf(step.now.number, chat.count));
    }
    const phones = await heardOf(db, live.id).where("person", "==", person).get();
    for (const phone of phones.docs) await phone.ref.delete();
  }
  try {
    const lists = await db.collectionGroup("blocked").get();
    for (const each of lists.docs) if (each.id === person) await each.ref.delete();
  } catch {
    // An id that stays on another person's list names nobody any more, and goes when that list is next read
    // (`account.ts`, `blockedBy`). It is no reason to leave an account undeleted.
    logger.warn("onair", { ask: "forget", failed: "Lists" });
  }
}

/** The reciter's phones, dropped now: with no voice server nobody hears him, wherever his phone is. */
const unheard = (live: rules.WholeLive, at: number): rules.Silent[] =>
  Object.entries(live.people[live.reciter]?.phones ?? {})
    .filter(([, link]) => running(live.phase) && !link.lost)
    .map(([phone]) => ({ person: live.reciter, phone, at }));

export interface PassedOnAir {
  /** Lives that run and that time moved, and lives that were over whose end was forgotten. */
  onAir: number;
  forgotten: number;
}

/**
 * What the clock moves for the lives that run, though no phone asks: a reciter who is away, a phone that stopped
 * trying, a live nobody attends, a kept chat whose two hours are over. And what a live left ten minutes ago goes.
 */
export async function passOnAir(house: House, at: number): Promise<PassedOnAir> {
  const { db } = house;
  const passed: PassedOnAir = { onAir: 0, forgotten: 0 };
  const lives = await keptLives(db);
  const voice = lives.some((live) => running(live.get("phase") as string)) ? await voiceIsThere(house) : true;
  for (const live of lives) {
    if (live.get("over") !== true) {
      try {
        const step = await move(house, live.id, at, (now, holders, silent) =>
          rules.onAirAt(now, holders, voice ? silent : [...silent, ...unheard(now, at)], at),
        );
        if (step !== null && !isOver(step) && step.changed) passed.onAir += 1;
      } catch {
        // One live that could not be told the time does not keep the others from it. It is told again in a minute.
        logger.warn("onair", { ask: "time", failed: "NotTold" });
      }
    } else if ((live.get("endedAt") as number) <= at - WAITS.endKeptFor) {
      if (live.get("roomClosed") !== true) await closeRoom(house, live.id, false);
      await db.recursiveDelete(live.ref);
      passed.forgotten += 1;
    }
  }
  return passed;
}
