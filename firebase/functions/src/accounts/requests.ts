/**
 * The request to become a reciter, with its conversation and its answers (ADR 0054). Every step is judged by the
 * rules' `decideRequest`; this file keeps what the rules leave to the service: the texts, and for how long.
 */
import { type AccountRecord, type Answer, type House, Failed } from "./house.js";
import { claim, done, refused, tellPhones } from "./house.js";
import * as rules from "./rules.js";

/** What the page asks, each in the person's own words. No phone number, no address, no document. */
const FORM = ["what", "seeking", "riwayah", "before", "times", "zone"] as const;
/** The function's own guards against a flood. What a text may hold is not decided in the documents. */
const LONGEST_ANSWER = 2000;
const LONGEST_LINE = 1000;
export const KEPT_AFTER_ANSWER_MS = 30 * 24 * 60 * 60 * 1000;

function form(given: unknown): Record<string, string> {
  if (given === undefined) return {};
  if (typeof given !== "object" || given === null) throw new Failed("invalid-argument", "Form");
  const kept: Record<string, string> = {};
  for (const field of FORM) {
    const value = (given as Record<string, unknown>)[field];
    if (value === undefined) continue;
    if (typeof value !== "string" || value.length > LONGEST_ANSWER) throw new Failed("invalid-argument", "Form");
    kept[field] = value;
  }
  return kept;
}

function line(given: unknown, longest: number, word: string): string {
  if (typeof given !== "string") throw new Failed("invalid-argument", word);
  const text = given.trim();
  if (text.length === 0 || text.length > longest) throw new Failed("invalid-argument", word);
  return text;
}

export interface RequestAsked {
  /** Whose request. Left out, it is the asker's own. */
  person?: unknown;
  step?: unknown;
  form?: unknown;
  text?: unknown;
}

/** One step of a request: begun, sent, written in, its room opened or closed, accepted, declined, taken back. */
export async function request(
  house: House,
  by: string,
  asked: RequestAsked,
  at: number,
  failClaim = false,
): Promise<Answer<{ state: string }>> {
  const step = asked.step;
  // Reading is the database's own, under its rules; it is not asked of a function.
  if (typeof step !== "string" || !rules.REQUEST_ASKS.includes(step) || step === "Read") {
    throw new Failed("invalid-argument", "Step");
  }
  const whose = asked.person === undefined ? by : asked.person;
  if (typeof whose !== "string" || whose.length === 0 || whose.includes("/")) throw new Failed("invalid-argument", "Person");
  const written = step === "Start" || step === "Send" ? form(asked.form) : {};
  const said = step === "Write" ? line(asked.text, LONGEST_LINE, "Text") : null;
  const sentence = step === "Decline" && asked.text !== undefined ? line(asked.text, LONGEST_LINE, "Text") : null;
  const { db } = house;

  const outcome = await db.runTransaction(async (tx) => {
    const kept = db.doc(`requests/${whose}`);
    const [asker, person, was] = await tx.getAll(db.doc(`accounts/${by}`), db.doc(`accounts/${whose}`), kept);
    if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
    const byRole = (asker.data() as AccountRecord).role;
    // Someone with no account has no request; the rule is asked as of a member, so that it answers nothing more
    // to a stranger than it would of any person.
    const personRole = person.exists ? (person.data() as AccountRecord).role : "Member";
    const before = was.exists ? (was.data() as rules.KeptRequest) : null;
    const answer = rules.decideRequest(
      before === null ? null : { state: before.state, since: before.since, roomOpen: before.roomOpen },
      { id: whose, role: personRole },
      { id: by, role: byRole },
      step,
      at,
    );
    if ("refused" in answer) return answer;
    const conversation = answer.done.state === "TakenBack" ? await tx.get(kept.collection("said")) : null;

    const next = answer.done;
    if (conversation !== null) {
      // "Taking a request back deletes [it] at once", with its conversation.
      for (const each of conversation.docs) tx.delete(each.ref);
      tx.delete(kept);
    } else if (step === "Start") {
      tx.set(kept, { ...next, form: written });
    } else {
      const change: Record<string, unknown> = { ...next };
      if (step === "Send" && Object.keys(written).length > 0) change.form = written;
      if (step === "Accept" || step === "Decline") change.answeredAt = at;
      if (sentence !== null) change.sentence = sentence;
      tx.update(kept, change);
    }
    if (said !== null) tx.create(kept.collection("said").doc(), { side: by === whose ? "person" : "answer", text: said, at });
    if (answer.role !== null) {
      // "Accepting gives the role through the same function that gives any role, so it is written in the record."
      tx.update(person.ref, { role: answer.role.to, roleAt: at, claimOwed: true });
      tx.create(db.collection("record").doc(), { ...answer.role, quiet: false });
    }
    return answer;
  });
  if ("refused" in outcome) return refused(outcome.refused, outcome.role);

  if (outcome.role !== null) {
    if (!failClaim) await claim(house, whose, outcome.role.to);
    await tellPhones(house, whose, "role");
  }
  for (const told of outcome.tell) {
    // A push "that says only that there is one": the kind, and nothing of the request.
    if (told.to === "ThePerson") await tellPhones(house, whose, "request");
    else await tellThoseWhoAnswer(house, by);
  }
  return done({ state: outcome.done.state });
}

/** Every owner and «مشرف أول», but the one who is asking. */
async function tellThoseWhoAnswer(house: House, but: string): Promise<void> {
  const roles = rules.ROLES.filter((role) => rules.answersRequests(role));
  const answering = await house.db.collection("accounts").where("role", "in", roles).get();
  for (const account of answering.docs) if (account.id !== but) await tellPhones(house, account.id, "request");
}
