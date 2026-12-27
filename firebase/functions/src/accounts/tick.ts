/**
 * `tick`, each minute: what the clock moves for the lives, with their reminders, and a claim that failed to set
 * (ADR 0054; part 4, steps 4 and 7). `sweep`, once a day: what is past its time. Nothing here knows a verse, and no
 * message type has a field for one.
 */
import { type AccountRecord, type House } from "./house.js";
import { claim, forgetPhone } from "./house.js";
import { type Told, passTime } from "./lives.js";
import { type PassedOnAir, passOnAir } from "./onair.js";
import { forgetOrders } from "./orders.js";
import { KEPT_AFTER_ANSWER_MS } from "./requests.js";

/** A phone that has not given its address for two months is taken off its account. */
export const PHONE_UNSEEN_MS = 60 * 24 * 60 * 60 * 1000;

export interface Ticked extends Told, PassedOnAir {
  claims: number;
}

/**
 * One tick: what the clock moves for the lives that have not begun (`lives.ts`, `passTime`) and for those that run
 * (`onair.ts`, `passOnAir`), and a claim that failed to set.
 */
export async function tick(house: House, at: number): Promise<Ticked> {
  const { db } = house;
  const ticked: Ticked = { ...(await passTime(house, at)), ...(await passOnAir(house, at)), claims: 0 };
  const owed = await db.collection("accounts").where("claimOwed", "==", true).get();
  for (const account of owed.docs) {
    await claim(house, account.id, (account.data() as AccountRecord).role);
    ticked.claims += 1;
  }
  // The orders to the voice server that nobody waits for any more (`orders.ts`).
  await forgetOrders(house);
  return ticked;
}

export interface Swept {
  requests: number;
  phones: number;
}

/** Once a day: requests thirty days past their answer, and phones unseen for two months. */
export async function sweep(house: House, at: number): Promise<Swept> {
  const { db } = house;
  const swept: Swept = { requests: 0, phones: 0 };
  const answered = await db.collection("requests").where("answeredAt", "<=", at - KEPT_AFTER_ANSWER_MS).get();
  for (const request of answered.docs) {
    await db.recursiveDelete(request.ref);
    swept.requests += 1;
  }
  const unseen = await db.collectionGroup("phones").where("seen", "<", at - PHONE_UNSEEN_MS).get();
  for (const phone of unseen.docs) {
    const account = phone.ref.parent.parent?.id;
    if (account === undefined) continue;
    await forgetPhone(house, account, phone.id);
    swept.phones += 1;
  }
  return swept;
}
