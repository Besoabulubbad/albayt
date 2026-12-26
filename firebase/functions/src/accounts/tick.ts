/**
 * `tick`, each minute: the live's reminders, and a claim that failed to set (ADR 0054; part 4, steps 4 and 7).
 * `sweep`, once a day: what is past its time. Nothing here knows a verse, and no message type has a field for one.
 */
import { type AccountRecord, type House, type Told } from "./house.js";
import { claim, forgetPhone } from "./house.js";
import { KEPT_AFTER_ANSWER_MS } from "./requests.js";
import * as rules from "./rules.js";

/** A reminder is of no use once the live has begun; "it has begun" is of little use an hour on. */
export const SOON_LIVES_MS = 10 * 60 * 1000;
export const BEGAN_LIVES_MS = 60 * 60 * 1000;
/** A phone that has not given its address for two months is taken off its account. */
export const PHONE_UNSEEN_MS = 60 * 24 * 60 * 60 * 1000;

/** The subject a phone joins by «ذكّرني» on one live, and the one for "tell me of every live". */
export const subjectOf = (live: string): string => `live-${live}`;
export const EVERY_LIVE = "lives";

/** What is told of a live that is about to begin: to the phones that asked for that live. */
export const soon = (live: string): Told => ({
  to: { topic: subjectOf(live) },
  data: { kind: "live-soon", live },
  ttlMs: SOON_LIVES_MS,
});

/**
 * What is told of a live that has begun: to the phones that asked for that live or for every live. One message
 * with a condition, so that a phone that asked for both is told once.
 */
export const began = (live: string): Told => ({
  to: { condition: `'${subjectOf(live)}' in topics || '${EVERY_LIVE}' in topics` },
  data: { kind: "live-began", live },
  ttlMs: BEGAN_LIVES_MS,
});

/** A live's id goes into a subject's name, so it is held to what a subject's name may be. */
const SUBJECT_SAFE = /^[A-Za-z0-9_-]{1,100}$/;

export interface Ticked {
  soon: number;
  began: number;
  claims: number;
}

/**
 * One tick. A live is told of once for each kind: the mark is written first, by a writing that fails when the mark
 * is already there, and the message leaves after it. A message that then fails to leave is not sent again: a
 * reminder that comes twice or late is worse than one that is missed.
 */
export async function tick(house: House, at: number): Promise<Ticked> {
  const { db } = house;
  const ticked: Ticked = { soon: 0, began: 0, claims: 0 };
  const lives = await db.collection("lives").where("phase", "in", ["Scheduled", "Reciting"]).get();
  for (const live of lives.docs) {
    if (!SUBJECT_SAFE.test(live.id)) continue;
    const phase = live.get("phase") as string;
    const hour = live.get("at") as number | null;
    const due = phase === "Reciting" || (typeof hour === "number" && at >= rules.remindAt(hour));
    if (!due) continue;
    const kind = phase === "Reciting" ? "began" : "soon";
    const first = await db
      .doc(`told/${live.id}-${kind}`)
      .create({ live: live.id, kind, at })
      .then(() => true, () => false);
    if (!first) continue;
    await house.tell(kind === "began" ? began(live.id) : soon(live.id));
    ticked[kind] += 1;
  }
  const owed = await db.collection("accounts").where("claimOwed", "==", true).get();
  for (const account of owed.docs) {
    await claim(house, account.id, (account.data() as AccountRecord).role);
    ticked.claims += 1;
  }
  return ticked;
}

export interface Swept {
  requests: number;
  phones: number;
  marks: number;
}

/** Once a day: requests thirty days past their answer, phones unseen for two months, marks of lives that are gone. */
export async function sweep(house: House, at: number): Promise<Swept> {
  const { db } = house;
  const swept: Swept = { requests: 0, phones: 0, marks: 0 };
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
  const marks = await db.collection("told").get();
  for (const mark of marks.docs) {
    if ((await db.doc(`lives/${mark.get("live") as string}`).get()).exists) continue;
    await mark.ref.delete();
    swept.marks += 1;
  }
  return swept;
}
