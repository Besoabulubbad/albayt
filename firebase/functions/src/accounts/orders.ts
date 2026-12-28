/**
 * The service's orders to the voice server (ADR 0059; docs/specs/realtime.md, "The service's orders"). The service
 * cannot reach the voice server, which is on a Mac at home, so it writes an order down, a program beside that server
 * carries it out (`server/`), and what the server answered is written on the order.
 *
 * **To have something done,** from another file of the functions:
 *
 *     await mustCarryOut(house, live, [{ kind: "MakeRoom", number: state.revision }]);   // before the state is kept
 *     await say(house, live, state.revision);                                            // after it is kept
 *
 * - [carryOut] writes the orders, waits for their answers at most `answeredWithin`, and says whether every one was
 *   carried out. [mustCarryOut] is the same and throws the app's ordinary failure otherwise, so that nothing after
 *   it is kept or told. Never keep or tell what an order was for before it was answered.
 * - [say] sets the room's word to the state's number and waits for nobody: it is itself the telling.
 * - [makeAgain] has the room of a live that runs made where it is not there any more, and waits for nobody either.
 * - [voiceIsThere] is whether the program was heard from: no live begins when it was not (`VoiceNotThere`).
 *
 * **What an order holds:** its kind, the room and the person by the names the pass uses (`token.ts`, `identity`),
 * the state's number where it has one, the ayah of the place where it has one, and the moment it was written. Never an
 * account, a name, or anything said in a live. A caller names a person by their account's id, and it is turned into the
 * room's name for them here.
 *
 * **What is kept:** nothing. An order is deleted as soon as its answer was read, or given up; one a function left
 * behind, or could not delete, goes with the next minute's `tick` ([forgetOrders]). That an order's note could not
 * be deleted never fails what was ordered: the voice server has done it.
 *
 * Which kinds there are, how long is waited, and what is ordered when an answer never came are the rules' own
 * (`voice-rules.ts`). The moments here are this clock's own and never a test's: an order is carried out now or not.
 */
import { randomInt } from "node:crypto";
import type { DocumentReference, DocumentSnapshot, Transaction } from "firebase-admin/firestore";
import { logger } from "firebase-functions/v2";
import { type House, Failed } from "./house.js";
import { madeOnce, onceMore } from "./once-more.js";
import { identity } from "./token.js";
import { type OrderAnswer, type OrderKind, ORDER_ANSWERS, ORDER_KINDS, VOICE, isThere } from "./voice-rules.js";

/** What is asked of the voice server. [person] is an account's id; [number] is the live's state's (`revision`). */
export type Order =
  | { kind: "MakeRoom" | "SetWord"; number: number }
  | { kind: "CloseRoom" }
  | { kind: "GiveLeave" | "TakeLeave" | "Mute" | "Remove"; person: string }
  /** [place]: the word `set` (`rules.placeWords`). [person]: the live's reciter, who carries it in the room. */
  | { kind: "SetPlace"; person: string; place: string };

/** An order as it is written, and as the program reads it: `voiceOrders/{its number}`. */
export interface WrittenOrder {
  kind: OrderKind;
  /** The room, by the name the pass gives it. */
  room: string;
  /** The person, by the name the pass gives them in that room; null for an order about the room. */
  who: string | null;
  /** The number of the live's state, where the order carries one. */
  word: number | null;
  /** What the service says of the place, where the order carries it. */
  place?: string;
  /** When it was written, on the service's clock. */
  at: number;
  /** What the program answered; null until it has. It is the one field the program may write. */
  answer: OrderAnswer | null;
}

/** Every order was carried out, in [ms]; or one was not, and the first reason met. */
export type Carried = { carried: true; ms: number } | { carried: false; why: "NotAnswered" | Exclude<OrderAnswer, "Done"> };

const COLLECTION = "voiceOrders";
/** Where the program's word that it is there is kept: when it was last heard, and since when it has run. */
const HEARD = "private/voice";

/**
 * An order's own number: the moment it was written, its place among those written together, and a part drawn at
 * random, so that no two are the same and those of one room are in the order they were asked in.
 */
const numberOf = (at: number, place: number): string =>
  `${String(at).padStart(15, "0")}${String(place).padStart(2, "0")}${String(randomInt(1_000_000)).padStart(6, "0")}`;

function written(room: string, order: Order, at: number): WrittenOrder {
  const kind = ORDER_KINDS[order.kind];
  return {
    kind: order.kind,
    room,
    who: kind.person && "person" in order ? identity(order.person, room) : null,
    word: kind.number && "number" in order ? order.number : null,
    ...(kind.place && "place" in order ? { place: order.place } : {}),
    at,
    answer: null,
  };
}

/**
 * Writes [orders] about [room], all or none, in the order they are given. Tried twice, they are the same orders and
 * not two: each keeps the number it was given, and is only ever made. It is never written over, since the program may
 * have answered it already.
 */
async function write(house: House, orders: WrittenOrder[], at: number): Promise<DocumentReference[]> {
  const refs = orders.map((_, place) => house.db.collection(COLLECTION).doc(numberOf(at, place)));
  await madeOnce(() => {
    const batch = house.db.batch();
    orders.forEach((order, place) => batch.create(refs[place], order));
    return batch.commit();
  });
  return refs;
}

const answerOf = (order: DocumentSnapshot): OrderAnswer | null => {
  const said = order.get("answer") as unknown;
  if (said === null || said === undefined) return null;
  // A word the rules do not know is not "done".
  return (ORDER_ANSWERS as unknown[]).includes(said) ? (said as OrderAnswer) : "NotDone";
};

/** The answer to one order as it is written, or "NotAnswered" when none came by [until]. */
function answered(ref: DocumentReference, until: number): Promise<OrderAnswer | "NotAnswered"> {
  return new Promise((resolve) => {
    let stop = (): void => {};
    const end = (said: OrderAnswer | "NotAnswered"): void => {
      clearTimeout(limit);
      stop();
      resolve(said);
    };
    const limit = setTimeout(() => end("NotAnswered"), Math.max(0, until - Date.now()));
    stop = ref.onSnapshot(
      (order) => {
        const said = order.exists ? answerOf(order) : null;
        if (said !== null) end(said);
      },
      () => end("NotAnswered"),
    );
  });
}

/**
 * Has [orders] about [room] carried out on the voice server, and waits for their answers for at most the rules'
 * `answeredWithin`. Those that were not answered are taken back, and what might stand all the same is undone (a
 * microphone given, a room made), so that what the service says was not done is not left done.
 */
export async function carryOut(house: House, room: string, orders: Order[]): Promise<Carried> {
  if (orders.length === 0) return { carried: true, ms: 0 };
  const at = Date.now();
  const refs = await write(house, orders.map((order) => written(room, order, at)), at);
  const until = at + VOICE.answeredWithin;
  const answers = await Promise.all(refs.map((ref) => answered(ref, until)));
  const ms = Date.now() - at;
  await forget(house, refs);
  const failed = answers.find((answer) => answer !== "Done");
  if (failed === undefined) return { carried: true, ms };
  // One refused for its age was certainly not carried out; any other may have been.
  const undoing = orders.flatMap((order, place) => {
    const kind = answers[place] === "TooOld" ? null : ORDER_KINDS[order.kind].undoneBy;
    return kind === null ? [] : [{ ...written(room, order, 0), kind, word: null }];
  });
  if (undoing.length > 0) {
    const now = Date.now();
    await write(house, undoing.map((order) => ({ ...order, at: now })), now);
  }
  return { carried: false, why: failed };
}

/**
 * [carryOut], for an ask that cannot go on without it: it returns only when every order was carried out, and
 * otherwise throws the ordinary failure of a service that could not be asked, which the app says as one.
 */
export async function mustCarryOut(house: House, room: string, orders: Order[]): Promise<void> {
  const carried = await carryOut(house, room, orders);
  if (!carried.carried) throw new Failed("unavailable", `Voice${carried.why}`);
}

/**
 * Sets the room's word to the live's state's [number], after that state was kept. It waits for no answer. [place]: what
 * the live's reciter is to carry of the place from now, when that changed; it goes first, with the same writing.
 */
export async function say(house: House, room: string, number: number, place?: { person: string; place: string }): Promise<void> {
  const at = Date.now();
  const orders: Order[] = [...(place === undefined ? [] : [{ kind: "SetPlace" as const, ...place }]), { kind: "SetWord", number }];
  await write(house, orders.map((order) => written(room, order, at)), at);
}

/**
 * Orders the room of a live that runs made, with the state's [number] as its word, in the transaction [tx] that read
 * that live: so none is made for one that is over, and whatever is ordered of the room later comes after this. A room
 * that is there stays as it is, with everybody in it. Unlike [carryOut] it is never undone, since that would put them
 * out.
 */
export function makeAgain(tx: Transaction, house: House, room: string, number: number): void {
  const at = Date.now();
  tx.create(house.db.collection(COLLECTION).doc(numberOf(at, 0)), written(room, { kind: "MakeRoom", number }, at));
}

/** Whether the program beside the voice server was heard from lately enough for a live to begin. Read twice, it is read. */
export async function voiceIsThere(house: House): Promise<boolean> {
  const heard = (await onceMore(() => house.db.doc(HEARD).get())).get("heard") as number | undefined;
  return isThere(heard ?? null, Date.now());
}

/** The program said that it is there, and that it and the voice server have run [since] a moment. */
export async function heardFromTheProgram(house: House, since: number): Promise<void> {
  await house.db.doc(HEARD).set({ heard: Date.now(), since });
}

/**
 * Deletes the orders nobody waits for any more; deleted twice, they are gone. It never fails: what they asked for was
 * answered or given up before this, and an order that stays is deleted by `tick`. Whether they were deleted.
 */
async function forget(house: House, refs: DocumentReference[]): Promise<boolean> {
  try {
    await onceMore(() => {
      const batch = house.db.batch();
      for (const ref of refs) batch.delete(ref);
      return batch.commit();
    });
    return true;
  } catch {
    // A fixed word: no room, no order's number, nothing the database said.
    logger.warn("orders", { ask: "forget", failed: "NotDeleted" });
    return false;
  }
}

/** With each minute's `tick`: the orders nobody waits for any more, answered or not. */
export async function forgetOrders(house: House): Promise<number> {
  const old = await house.db.collection(COLLECTION).where("at", "<", Date.now() - VOICE.orderKeptFor).get();
  if (old.empty || !(await forget(house, old.docs.map((order) => order.ref)))) return 0;
  return old.size;
}
