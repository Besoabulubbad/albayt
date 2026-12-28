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
 * - **Every state has a number,** the rules' own count of its changes. A phone takes a state only when its number is
 *   higher than the one it holds, and the number is set as the voice room's word after each change (`orders.ts`), so
 *   that a phone in the room knows at once that there is something newer to ask for.
 * - **A phone that is not heard from has dropped.** Each phone of a live has one small document of its own under it
 *   (`heard/{…}`), written again each time it asks. One that was silent too long has dropped, at the moment it was
 *   next due; the rules do the rest. So a renewal writes nothing to the live, and fifty phones do not wait for
 *   each other.
 * - **Time is told to a live by whoever asks of it,** before anything else, and by `tick` when nobody does.
 * - **The voice server follows the live.** What the rules say must be done there before a request is granted (a room
 *   made, a microphone given, taken or closed, a person put out) is ordered and answered first, and the request
 *   fails if it was not done; what time alone brings is ordered after it is kept, and owed again until it is done.
 * - **A live whose voice is gone does not stay on air.** When the program beside the voice server is not heard from,
 *   nobody hears the reciter, so he has dropped (ADR 0059: "handled by the rules of the reciter away"): the live is
 *   in a break that waits for him, ends by the rules' own time when nobody attends it, and is his again only once
 *   the voice server is there, which makes its room again.
 */
import { FieldValue } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import type { DocumentReference, DocumentSnapshot, Firestore, QueryDocumentSnapshot, Transaction } from "firebase-admin/firestore";
import { type Answer, type House, Failed, accountOf, done, refused } from "./house.js";
import { type KeptLive, type Told, after, remindedOf } from "./lives.js";
import { onceMore } from "./once-more.js";
import { type Order, carryOut, mustCarryOut, say, voiceIsThere } from "./orders.js";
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
  /** That a listener's phone was heard is not written again this soon: it is told to be back by when it was ([stillHere]). */
  heardAgainAfter: 20_000,
  /** How a live ended is kept this long after it, for the phones that were in it. */
  endKeptFor: 10 * 60_000,
  /** What was told inside a live is kept this long for a phone that asks a little later, and then not said again. */
  toldKeptFor: 60_000,
} as const;

const MOST_TOLD = 50;
/** The newest messages of a chat that are kept: a live is one document, and a document has a size (1 MiB). */
const MOST_MESSAGES = 400;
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
}

/**
 * Has [judge] move the live [id], and keeps what it became. What the rules say must be done on the voice server
 * first is ordered between two transactions, and the live is judged again after it: what was ordered and then not
 * wanted, because something else happened meanwhile, is undone. Null for a live nobody has heard of.
 */
async function move(house: House, id: string, at: number, judge: Judge, by?: Asker): Promise<Happened | Over | null> {
  const { db } = house;
  const phones = await silentIn(db, id, at);
  const carried: Order[] = [];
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
      await prepared(house, id, step.needs);
      carried.push(...step.needs);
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

const same = (one: Order, other: Order): boolean =>
  one.kind === other.kind && (!("person" in one) || ("person" in other && one.person === other.person));

async function judged(
  tx: Transaction,
  db: Firestore,
  id: string,
  at: number,
  judge: Judge,
  phones: DocumentReference[],
  carried: Order[],
  by?: Asker,
): Promise<Happened | Over | { needs: Order[] } | null> {
  const before = await beforeOf(tx, db, id);
  if (before === null || isOver(before)) return before;
  const silent = await stillSilent(tx, phones, at);
  const moved = judge(before.live, before.kept?.holders ?? [], silent.map(asSilent(before.live)));
  const wanted: Order[] = [
    ...(moved.room === "MakeRoom" ? [{ kind: "MakeRoom" as const, number: moved.live.number }] : []),
    ...(moved.needs ?? []),
  ];
  const needs = wanted.filter((order) => !carried.some((each) => same(each, order)));
  if (needs.length > 0) return { needs };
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
    ...live.chat.messages.map((message) => message.by),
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
  now.chat.messages = now.chat.messages.slice(-MOST_MESSAGES);
  const changed = now.number !== before.live.number;
  const people = speaksOf(now);
  const known = { ...before.kept?.faces, ...(by === undefined ? {} : { [by.id]: by.face }) };
  const faces = Object.fromEntries(Object.entries(known).filter(([person]) => people.has(person)));
  const inside = moved.tell.filter((each) => INSIDE.includes(each.to)).map((each) => ({ ...each, n: now.number, at }));
  const lately = (before.kept?.told ?? []).filter((each) => each.at > at - WAITS.toldKeptFor && stillThere(each, people));
  const told = [...lately, ...inside].slice(-MOST_TOLD);
  const subjects = subjectsOf(before);
  const happened: Happened = { before, moved, now, faces, told, ...subjects, changed };
  if (!changed) return happened;
  if (now.phase === "Ended") {
    tx.delete(planned(db, id));
    // One that was never begun was in nobody's hands: there is nobody to say its end to.
    if (before.kept !== null) tx.set(onAir(db, id), overOf(now));
    return happened;
  }
  if (running(now.phase) || now.phase === "AfterChat") {
    // Who time alone took the leave from holds it still, until the voice server says otherwise (`followed`).
    const holders = [...new Set([...(moved.holders ?? moved.held), ...taken(moved.owed)])];
    tx.set(onAir(db, id), { ...now, zone: before.zone, holders, faces, told, ...subjects } satisfies OnAir);
  }
  const [card, was] = [rules.planOfLive(now), rules.planOfLive(before.live)];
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

const taken = (needs: rules.VoiceNeed[]): string[] =>
  needs.filter((need) => need.kind === "TakeLeave" || need.kind === "Remove").map((need) => need.person);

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
async function undo(house: House, id: string, carried: Order[], ended: Happened | null): Promise<void> {
  const back = carried.flatMap((order): Order[] => {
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
  if (step.changed && running(now.phase)) work.push(say(house, id, now.number));
  // The end is kept by now. Deleted twice, its phones are gone.
  if (now.phase === "Ended" && before.kept !== null) work.push(onceMore(() => db.recursiveDelete(heardOf(db, id))));
  if (step.changed) work.push(outside(house, step, at));
  await Promise.all(work);
}

async function closeRoom(house: House, id: string, over: boolean): Promise<void> {
  const closed = (await carryOut(house, id, [{ kind: "CloseRoom" }])).carried;
  if (closed && over) await onAir(house.db, id).update({ roomClosed: true }).catch(() => {});
}

/** What the rules told the service itself, and those who asked to be reminded: the schedule's own work (`lives.ts`). */
async function outside(house: House, step: Happened, at: number): Promise<void> {
  const { before, moved, now } = step;
  const gone = now.phase === "Ended";
  const tell = moved.tell.filter((each) => each.to === "Reminded" || each.what === "NextTimeIs");
  if (tell.length === 0 && !gone) return;
  const told: Told = { soon: 0, began: 0, off: 0, again: 0 };
  const reminded = tell.some((each) => each.to === "Reminded") ? await remindedOf(house.db, now.id) : [];
  await after(house, { tell, reminded, was: { ...rules.planOfLive(before.live), zone: before.zone } }, gone, at, told);
}

// What a phone is answered.

/** The accounts [by] blocked, whose messages they are not sent. Asked for only when there is a message to keep back. */
async function blockedBy(db: Firestore, by: string, live: rules.WholeLive): Promise<string[]> {
  if (!live.chat.messages.some((message) => message.by !== by)) return [];
  return (await db.collection(`accounts/${by}/blocked`).get()).docs.map((each) => each.id);
}

/** How soon a phone is to ask again: in the voice room, where [due] is what is left until it is next due, and out of it. */
const every = (live: rules.WholeLive, by: string, due: number = WAITS.every) =>
  recites(live, by)
    ? { every: WAITS.reciterEvery, apartEvery: WAITS.reciterEvery }
    : { every: due, apartEvery: Math.min(due, WAITS.apartEvery) };

/** What of a live a phone's answer is made of. One that began before the subjects were an owner's to set has no names. */
type Sent = { now: rules.WholeLive; faces: Record<string, Face>; told: ToldInside[] } & Partial<Subjects>;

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
  due: number = WAITS.every,
): Promise<Answer> {
  const since = live.told.filter((each) => newer !== null && each.n > newer);
  const blocked = await blockedBy(house.db, by.id, live.now);
  const seen = rules.onAirSeen(live.now, by, by.phone, blocked, since, at);
  return done({
    number: live.now.number,
    view: seen.view,
    faces: Object.fromEntries(seen.named.filter((id) => id in live.faces).map((id) => [id, live.faces[id]])),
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
  done({ number: over.number, over: { reason: over.endReason, at: over.endedAt } });

const newerOf = (value: unknown): number | null => {
  if (value === undefined || value === null) return null;
  if (typeof value !== "number" || !Number.isInteger(value) || value < 0) throw new Failed("invalid-argument", "Newer");
  return value;
};

// The two asks.

/**
 * One request of a live (`what`, by its name in the rules), from one phone of whoever asks: judged by the rules, and
 * answered with their refusal, or with the live as it now is for this person. With `newer`, the number the phone
 * holds, it is also told what was told since.
 */
export async function askLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const id = named(asked.live, "Live");
  const newer = newerOf(asked.newer);
  const what = asked.what;
  if (typeof what !== "object" || what === null || !rules.isAsk(what)) throw new Failed("invalid-argument", "What");
  const asker = await askerOf(house, by, asked.phone);
  let step: Happened | Over | null;
  try {
    step = await move(house, id, at, (live, holders, silent) => rules.onAirAsk(live, holders, silent, asker, asker.phone, what, at), asker);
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
  await blocks(house, by, what as Record<string, unknown>);
  // What this request brought is told to its asker, whatever number their phone held.
  return cut(house, asker, step, newer ?? step.before.live.number, at);
}

/** «احجب»: the list is the account's own, kept across lives (the rules' `Notice.Blocked`, for the service). */
async function blocks(house: House, by: string, what: Record<string, unknown>): Promise<void> {
  if (what.ask !== "Block" || typeof what.person !== "string" || !NAME.test(what.person)) return;
  const { db } = house;
  if ((await db.doc(`accounts/${what.person}`).get()).exists) await db.doc(`accounts/${by}/blocked/${what.person}`).set({ at: Date.now() });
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
  const [found, silent] = await Promise.all([onceMore(() => onAir(db, id).get()), silentIn(db, id, at)]);
  const kept = found.data() as OnAir | Over | undefined;
  if (isOver(kept)) return overAnswer(kept);
  if (kept === undefined) {
    const plan = (await planned(db, id).get()).get("phase") as string | undefined;
    return refused(plan !== undefined && !running(plan) ? "NotBegun" : "LiveEnded");
  }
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
  const link = linkOf(live, by, phone);
  let backIn: number = WAITS.every;
  if (link !== undefined && !link.lost) {
    const same = newer === live.number;
    backIn = await stillHere(db, id, live, by, phone, at, !same);
    if (same) return done({ number: live.number, same: true, ...every(live, by) });
  } else if (!live.removed.includes(by)) {
    // Whoever only listened from the card is in no chat that is kept after a live: for them it is over.
    return live.phase === "AfterChat" ? overAnswer(live) : refused("NotInTheLive");
  }
  const role = live.people[by]?.role ?? (await accountOf(house, by)).role;
  return cut(house, { id: by, role, phone, face: { name: null, picture: null } }, now, newer, at, backIn);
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
