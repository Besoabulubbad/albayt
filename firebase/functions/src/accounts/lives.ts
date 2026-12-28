/**
 * The lives' schedule (ADR 0054, amended; docs/specs/realtime.md, "The schedule, on Firebase"): a live is set,
 * changed and cancelled, and read; «ذكّرني» is kept for a person and a live, and "tell me of every live" with the
 * account. All of it is asked through `house`. A live that runs, from its beginning to its end, is `onair.ts`'s.
 *
 * - **Nothing is decided here.** Who may set a live, change it and cancel it, what the passing of time does to it,
 *   what a plan may be and who may be reminded are the rules of `:core:live`, asked through `rules.ts`. This file
 *   keeps what they answer and sends what they say must be told.
 * - **A live's line in the schedule is kept once,** in `plans/{id}`: what its card is drawn from, with its reciter's
 *   time zone, and under it who asked to be reminded (`reminded/{account}`). No rule of the database names `plans`,
 *   so no phone reads it: the app asks `schedule`, which answers whoever is signed in.
 * - **Nothing is written to `lives/`,** the collection that anyone could once read, signed out too, until the
 *   database's rules closed it with ADR 0059's: the schedule is for a person who is signed in. A test holds it empty
 *   (`emulator/lives.test.ts`).
 * - **A live that is over is not kept:** its card, its state and its reminders go together, and one that repeats is
 *   set again for its next time, with a new id.
 * - **A change is one transaction for a live,** and what must be told leaves after it, so a word is sent at most
 *   once: one that then fails to leave is not sent again.
 * - **A word names nothing:** its kind and the live's id. The phone asks the schedule and writes the words itself.
 *   Nothing here has a field for a verse.
 * - **When the schedule moved, every phone that listens is told so, and nothing else** ([scheduleMoved], [after]).
 */
import { isDeepStrictEqual } from "node:util";
import { FieldValue, type Firestore, type Transaction } from "firebase-admin/firestore";
import { type AccountRecord, type Answer, type House, type PhoneWord, Failed } from "./house.js";
import { accountOf, done, refused, tellMoved, tellPhones } from "./house.js";
import { onceMore } from "./once-more.js";
import * as rules from "./rules.js";

/** A reminder is of no use once the live has begun; "it has begun", and "it is off", are of little use an hour on. */
export const SOON_LIVES_MS = 10 * 60 * 1000;
export const BEGAN_LIVES_MS = 60 * 60 * 1000;

const DAY_MS = 86_400_000;
const MINUTE_MS = 60_000;
const NAME = /^[A-Za-z0-9_-]{1,100}$/;
const TO_COME = ["Scheduled", "AboutToBegin"];

/** A live as the schedule keeps it: what its card is drawn from (`firebase/rules`, `Lives.kt`), and where its reciter is. */
export interface KeptLive extends rules.RuledLive {
  /** The reciter's time zone, by its name ("Asia/Amman"): a live that repeats keeps his own hour when clocks change. */
  zone: string;
}

const state = (db: Firestore, live: string) => db.doc(`plans/${live}`);

// A moment where its reciter is.

/** How far [zone]'s clock is ahead of the world's at [at], in milliseconds. */
function ahead(at: number, zone: string): number {
  const said = new Intl.DateTimeFormat("en-US", {
    timeZone: zone,
    hourCycle: "h23",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).formatToParts(new Date(at));
  const part = (type: string): number => Number(said.find((each) => each.type === type)?.value);
  const there = Date.UTC(part("year"), part("month") - 1, part("day"), part("hour"), part("minute"), part("second"));
  return there - Math.floor(at / 1000) * 1000;
}

/**
 * The moment of [minute] of [day] in [zone]: "the hour is the reciter's local hour and stays the same hour for him
 * when clocks change". An hour the clocks skip that night is read as the hour after it.
 */
export function momentOf(day: number, minute: number, zone: string): number {
  const written = day * DAY_MS + minute * MINUTE_MS;
  const first = written - ahead(written, zone);
  return written - ahead(first, zone);
}

function zoneOf(value: unknown): string {
  if (typeof value !== "string" || value.length > 64) throw new Failed("invalid-argument", "Zone");
  try {
    new Intl.DateTimeFormat("en-US", { timeZone: value });
  } catch {
    throw new Failed("invalid-argument", "Zone");
  }
  return value;
}

// What is read of a request.

const whole = (value: unknown): value is number => typeof value === "number" && Number.isInteger(value);

function portionOf(value: unknown): rules.Portion {
  const said = (typeof value === "object" && value !== null ? value : {}) as Record<string, unknown>;
  if ((said.kind === "Hizb" || said.kind === "Juz" || said.kind === "Surah") && whole(said.number)) {
    return { kind: said.kind, number: said.number };
  }
  const end = (ayah: unknown): { surah: number; ayah: number } | null => {
    const at = (typeof ayah === "object" && ayah !== null ? ayah : {}) as Record<string, unknown>;
    return whole(at.surah) && whole(at.ayah) ? { surah: at.surah, ayah: at.ayah } : null;
  };
  const [from, to] = [end(said.from), end(said.to)];
  if (said.kind === "Range" && from !== null && to !== null) return { kind: "Range", from, to };
  throw new Failed("invalid-argument", "Plan");
}

/**
 * A plan as it was sent, held to its shape here and to the rules' own `planFault` after: a plan that has a fault is
 * a request the app should never have sent, and is answered as one.
 */
function planOf(value: unknown): rules.Plan {
  const said = (typeof value === "object" && value !== null ? value : {}) as Record<string, unknown>;
  const days = Array.isArray(said.days) ? said.days : [];
  const shaped =
    typeof said.title === "string" &&
    said.title.length <= 500 &&
    whole(said.day) &&
    whole(said.minute) &&
    (said.repeat === "Once" || said.repeat === "Daily" || said.repeat === "OnDays") &&
    days.every((day) => typeof day === "string" && rules.WEEKDAYS.includes(day));
  if (!shaped) throw new Failed("invalid-argument", "Plan");
  const plan: rules.Plan = {
    title: said.title as string,
    portion: portionOf(said.portion),
    day: said.day as number,
    minute: said.minute as number,
    repeat: said.repeat as rules.Plan["repeat"],
    days: said.repeat === "OnDays" ? (days as string[]) : [],
  };
  if (rules.planFault(plan) !== null) throw new Failed("invalid-argument", "Plan");
  return plan;
}

function liveOf(value: unknown): string {
  if (typeof value !== "string" || !NAME.test(value)) throw new Failed("invalid-argument", "Live");
  return value;
}

// What is kept.

/** [live] as the schedule answers it to whoever is signed in: nothing of it but what a card shows. */
function cardOf(live: KeptLive, reciter: AccountRecord | undefined) {
  return {
    title: live.title,
    portion: live.portion,
    reciter: { id: live.reciter, name: reciter?.name ?? null, picture: reciter?.picture ?? null },
    at: live.at,
    repeat: live.repeat,
    days: live.days,
    phase: live.phase,
    listeners: live.listeners,
  };
}

/** Keeps [live] as the rules left it; one that is over is not kept. */
function keep(tx: Transaction, db: Firestore, live: KeptLive): void {
  if (live.phase === "Ended") tx.delete(state(db, live.id));
  else tx.set(state(db, live.id), live);
}

// What is told.

/**
 * What a page of the schedule draws of [live], or null for one it lists nowhere: one that ended, and one whose chat
 * alone is left. Every live that runs is on air to a card, whether it is recited, in a break or waiting for its
 * reciter. The count of its listeners is on the card too and is not here ([scheduleMoved]).
 */
function drawn(live: rules.RuledLive | null) {
  if (live === null) return null;
  const { title, portion, reciter, at, repeat, days, phase } = live;
  if (rules.RUNNING.includes(phase)) return { title, portion, reciter, at, repeat, days, is: "OnAir" };
  return TO_COME.includes(phase) ? { title, portion, reciter, at, repeat, days, is: phase } : null;
}

/**
 * Whether the schedule moved, from [was] to [now]: this is when the word leaves that every phone listening is sent
 * (`house.ts`, [tellMoved]). **It is sent when** a live is set, changed or cancelled; is about to begin; begins, early
 * or late; ends, however it ended, or was never begun; and is set again for its next time.
 *
 * **It is not sent for** a pause and a play, or a reciter whose connection drops or returns: the card says «مباشر
 * الآن» through all of them. **Nor for a listener who comes or goes,** though the card does count them: a word to a
 * subject anyone may join would then tell the hours of what happens inside a live, and a full one would have every
 * phone asking all the while. The count is brought by the minute's asking, as before. Seats, hands, questions and
 * messages are on no card. A reciter's new name or picture is their account's, and comes with the next asking.
 */
export const scheduleMoved = (was: rules.RuledLive | null, now: rules.RuledLive | null): boolean =>
  !isDeepStrictEqual(drawn(was), drawn(now));

export interface Left {
  /** What the rules said must be told. */
  tell: rules.LiveTell[];
  /** Who had asked to be reminded of the live, as it stood before the change. */
  reminded: string[];
  /** The live as it was kept before, for the next time of one that repeats. */
  was: KeptLive;
  /** What the change did to the live is something a page of the schedule draws ([scheduleMoved]). */
  moved: boolean;
}

/** Who asked to be reminded of [live]. Read twice, it is read. */
export async function remindedOf(db: Firestore, live: string): Promise<string[]> {
  return (await onceMore(() => state(db, live).collection("reminded").get())).docs.map((each) => each.id);
}

async function tellEach(house: House, people: Iterable<string>, word: PhoneWord, ttlMs: number): Promise<number> {
  let sent = 0;
  for (const person of new Set(people)) sent += await tellPhones(house, person, word, ttlMs);
  return sent;
}

export interface Told {
  soon: number;
  began: number;
  off: number;
  again: number;
}

/**
 * Sends what the rules said must be told after a change to one live, and does what they left to the service: the
 * next time of a live that repeats, and letting go of the reminders of one that is over. Of two words for the
 * people who asked, the later alone is sent: a live begun before anyone looked at it is told of as begun.
 *
 * The next time comes first, and then the word that the schedule moved, so that whoever asks at that word is given
 * both. The people who asked are told beside it: neither waits for the other, and neither is lost with the other.
 */
export async function after(house: House, left: Left, gone: boolean, at: number, told: Told): Promise<void> {
  const parts = await Promise.allSettled([onTheSchedule(house, left, at, told), toThePeople(house, left, gone, told)]);
  for (const part of parts) if (part.status === "rejected") throw part.reason;
}

/** The next time of a live that repeats, and the word to every phone that listens: also when no next time could be set. */
async function onTheSchedule(house: House, left: Left, at: number, told: Told): Promise<void> {
  const next = left.tell.find((each) => each.to === "TheService" && each.what === "NextTimeIs");
  let setAgain = false;
  try {
    setAgain = next !== undefined && (await again(house, left.was, next, at));
    if (setAgain) told.again += 1;
  } finally {
    if (left.moved || setAgain) await tellMoved(house);
  }
}

/** The words to those who asked, and then nothing is kept of who they were where the live is over. */
async function toThePeople(house: House, left: Left, gone: boolean, told: Told): Promise<void> {
  const { db } = house;
  const live = left.was.id;
  const to = (what: string): boolean => left.tell.some((each) => each.to === "Reminded" && each.what === what);
  if (to("Began")) {
    // Read twice, it is read; and nobody has been told yet.
    const every = await onceMore(() => db.collection("accounts").where("everyLive", "==", true).get());
    const people = [...left.reminded, ...every.docs.map((each) => each.id)].filter((id) => id !== left.was.reciter);
    told.began += await tellEach(house, people, { kind: "live-began", live }, BEGAN_LIVES_MS);
  } else if (to("CalledOff")) {
    told.off += await tellEach(house, left.reminded, { kind: "live-off", live }, BEGAN_LIVES_MS);
  } else if (to("AboutToBegin")) {
    told.soon += await tellEach(house, left.reminded, { kind: "live-soon", live }, SOON_LIVES_MS);
  }
  // Deleted twice, its reminders are gone.
  if (gone) await onceMore(() => db.recursiveDelete(state(db, live)));
}

/**
 * A live that repeats is set for its next time, as its reciter would set it: by the same rule, so a reciter who no
 * longer may recite has no next time. A portion the rules could not name without the Quran's data stays the one it
 * was. False when the rules did not set it.
 */
async function again(house: House, was: KeptLive, next: rules.LiveTell, at: number): Promise<boolean> {
  const { db } = house;
  // Read twice, it is read.
  const reciter = (await onceMore(() => db.doc(`accounts/${was.reciter}`).get())).data() as AccountRecord | undefined;
  if (reciter === undefined) return false;
  const plan: rules.Plan = {
    title: was.title,
    portion: next.portion ?? was.portion,
    day: next.day as number,
    minute: next.minute as number,
    repeat: was.repeat,
    days: was.days,
  };
  const id = db.collection("plans").doc().id;
  const hour = momentOf(plan.day, plan.minute, was.zone);
  const opened = rules.setLive(id, { id: was.reciter, role: reciter.role }, plan, hour, at);
  if ("refused" in opened) return false;
  // Under the id that was drawn for it: written twice, it is one live.
  await onceMore(() => state(db, id).set({ ...opened.live, zone: was.zone }));
  return true;
}

// The asks.

/** The schedule as whoever asks is given it: the lives on air first, then those to come by their hour. */
export async function schedule(house: House, by: string, at: number): Promise<Answer> {
  const { db } = house;
  const asker = await accountOf(house, by);
  const kept = (await db.collection("plans").get()).docs.map((each) => each.data() as KeptLive);
  const running = (live: KeptLive): boolean => !TO_COME.includes(live.phase);
  kept.sort(
    (a, b) =>
      Number(running(b)) - Number(running(a)) || (a.at ?? a.openedAt) - (b.at ?? b.openedAt) || a.id.localeCompare(b.id),
  );
  const reciters = [...new Set(kept.map((live) => live.reciter))];
  const [faces, asked] = await Promise.all([
    reciters.length === 0 ? [] : db.getAll(...reciters.map((id) => db.doc(`accounts/${id}`))),
    kept.length === 0 ? [] : db.getAll(...kept.map((live) => state(db, live.id).collection("reminded").doc(by))),
  ]);
  const face = new Map(faces.map((each) => [each.id, each.data() as AccountRecord | undefined]));
  return done({
    lives: kept.map((live, index) => ({
      id: live.id,
      ...cardOf(live, face.get(live.reciter)),
      reminded: asked[index].exists,
    })),
    everyLive: asker.everyLive === true,
    asOf: at,
  });
}

/** A «قارئ» or an owner sets a live, for the minute of a day where he is, or to begin now. */
export async function setLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const { db } = house;
  const plan = planOf(asked.plan);
  const zone = zoneOf(asked.zone);
  const asker = await accountOf(house, by);
  const id = db.collection("plans").doc().id;
  const hour = asked.now === true ? null : momentOf(plan.day, plan.minute, zone);
  const opened = rules.setLive(id, { id: by, role: asker.role }, plan, hour, at);
  if ("refused" in opened) return refused(opened.refused);
  const live: KeptLive = { ...opened.live, zone };
  await state(db, id).set(live);
  await tellMoved(house);
  return done({ live: id });
}

/**
 * One change to one live, judged on it as it is kept at that moment. [judge] is the rules' answer; what they say
 * must be told leaves once the change is kept.
 */
async function change(
  house: House,
  by: string,
  asked: unknown,
  at: number,
  judge: (live: KeptLive, asker: rules.Holder) => rules.LiveAnswer,
  zone?: string,
): Promise<Answer> {
  const { db } = house;
  const id = liveOf(asked);
  const asker = await accountOf(house, by);
  const reminded = await remindedOf(db, id);
  const outcome = await db.runTransaction(async (tx) => {
    const kept = (await tx.get(state(db, id))).data() as KeptLive | undefined;
    if (kept === undefined) return null;
    const answer = judge(kept, { id: by, role: asker.role });
    const live = "live" in answer && answer.live !== undefined ? { ...answer.live, zone: zone ?? kept.zone } : null;
    const gone = "cancelled" in answer || live?.phase === "Ended";
    if (live !== null) {
      keep(tx, db, live);
    } else if (gone) {
      tx.delete(state(db, id));
    }
    // Refused, nothing was kept, and the schedule is what it was.
    const moved = scheduleMoved(kept, live ?? (gone ? null : kept));
    return { answer, gone, left: { tell: answer.tell ?? [], reminded, was: kept, moved } };
  });
  // A live that is not there has ended: nothing of one that is over is kept.
  if (outcome === null) return refused("LiveEnded");
  const told: Told = { soon: 0, began: 0, off: 0, again: 0 };
  await after(house, outcome.left, outcome.gone, at, told);
  return "refused" in outcome.answer ? refused(outcome.answer.refused) : done({});
}

/** Its setter, or an owner, gives a live that has not begun another plan and hour. */
export function changeLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const plan = planOf(asked.plan);
  const zone = zoneOf(asked.zone);
  const hour = momentOf(plan.day, plan.minute, zone);
  return change(house, by, asked.live, at, (live, asker) => rules.replanLive(live, asker, plan, hour, at), zone);
}

/** Its setter, or an owner, takes a live that has not begun off the schedule. */
export function cancelLive(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  return change(house, by, asked.live, at, (live, asker) => rules.replanLive(live, asker, null, null, at));
}

/** «ذكّرني» on one live, for whoever asks, or taking it back. Asked twice, it is kept once. */
export async function remind(house: House, by: string, asked: Record<string, unknown>, at: number): Promise<Answer> {
  const { db } = house;
  const id = liveOf(asked.live);
  if (typeof asked.on !== "boolean") throw new Failed("invalid-argument", "On");
  const on = asked.on;
  const asker = await accountOf(house, by);
  const refusal = await db.runTransaction(async (tx) => {
    const kept = (await tx.get(state(db, id))).data() as KeptLive | undefined;
    const no = rules.reminderRefusal(asker.role, kept?.phase ?? null, on);
    if (no !== null) return no;
    const mine = state(db, id).collection("reminded").doc(by);
    if (on) tx.set(mine, { at });
    else tx.delete(mine);
    return null;
  });
  return refusal === null ? done({}) : refused(refusal);
}

/** "Tell me of every live as it begins", for whoever asks. Off until asked. */
export async function everyLive(house: House, by: string, asked: Record<string, unknown>): Promise<Answer> {
  if (typeof asked.on !== "boolean") throw new Failed("invalid-argument", "On");
  const asker = await accountOf(house, by);
  const refusal = rules.reminderRefusal(asker.role, "Scheduled", asked.on);
  if (refusal !== null) return refused(refusal);
  await house.db.doc(`accounts/${by}`).update({ everyLive: asked.on ? true : FieldValue.delete() });
  return done({});
}

/**
 * What the clock moves, for every live that has not begun: one that is ten minutes from its hour is about to begin,
 * and those who asked are reminded; one nobody began an hour after its hour is over, and one that repeats is set
 * for its next time.
 */
export async function passTime(house: House, at: number): Promise<Told> {
  const { db } = house;
  const told: Told = { soon: 0, began: 0, off: 0, again: 0 };
  const waiting = await db.collection("plans").where("phase", "in", TO_COME).get();
  for (const each of waiting.docs) {
    const reminded = await remindedOf(db, each.id);
    const outcome = await db.runTransaction(async (tx) => {
      const kept = (await tx.get(each.ref)).data() as KeptLive | undefined;
      if (kept === undefined) return null;
      const answer = rules.liveAt(kept, at);
      const live: KeptLive = { ...answer.live, zone: kept.zone };
      // A live time did nothing to is not written again.
      if (live.revision === kept.revision) return null;
      keep(tx, db, live);
      const moved = scheduleMoved(kept, live);
      return { gone: live.phase === "Ended", left: { tell: answer.tell, reminded, was: kept, moved } };
    });
    if (outcome !== null) await after(house, outcome.left, outcome.gone, at, told);
  }
  return told;
}

/**
 * With an account: the lives its person set and never began, and their reminders; and its person's own reminders,
 * under every live.
 */
export async function forgetPerson(house: House, id: string): Promise<void> {
  const { db } = house;
  const kept = await db.collection("plans").get();
  let moved = false;
  for (const each of kept.docs) {
    const live = each.data() as KeptLive;
    if (live.reciter === id && TO_COME.includes(live.phase)) {
      await db.recursiveDelete(each.ref);
      moved = true;
    } else {
      await each.ref.collection("reminded").doc(id).delete();
    }
  }
  if (moved) await tellMoved(house);
}
