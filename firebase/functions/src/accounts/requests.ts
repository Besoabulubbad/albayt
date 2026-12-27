/**
 * The request to become a reciter, with its conversation and its answers (ADR 0054). Every step is judged by the
 * rules' `decideRequest`; this file keeps what the rules leave to the service: the texts, and for how long.
 */
import { type AccountRecord, type Answer, type House, type PhoneWord, Failed } from "./house.js";
import { accountOf, claim, done, refused, tellPhones } from "./house.js";
import { roleChanged } from "./onair.js";
import * as rules from "./rules.js";

/**
 * What the page asks, each in the person's own words. No phone number, no address, no document. And no riwayah: the
 * app names none (the owner, 26 December 2026). A request that still arrives with the old field `riwayah`, from a
 * phone that has not updated, is taken and the field is not kept; one kept before that day is never given
 * ([shown]) and goes with its request.
 */
const FORM = ["what", "seeking", "before", "times", "zone"] as const;

/** What is given of a kept form: the fields the page asks today, and nothing an older version kept beside them. */
function shown(kept: Record<string, string> | undefined): Record<string, string> {
  const given: Record<string, string> = {};
  for (const field of FORM) if (typeof kept?.[field] === "string") given[field] = kept[field];
  return given;
}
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
  /**
   * A name the phone made for one line of the conversation, so that a line sent twice (its answer was lost on the
   * way, and the person pressed again) is one line.
   */
  id?: unknown;
}

/** A line's name as a phone may make it: short, and nothing that could be a path. */
const LINE_ID = /^[A-Za-z0-9_-]{8,64}$/;

/** One line of a conversation as it is kept and given: which side wrote it, never who. */
interface SaidLine {
  side: "person" | "answer";
  text: string;
  at: number;
}

/**
 * A request as it is given to those who may read it: where it stands, whose it is as everyone may see them (the
 * name they chose and their picture's number), the day their account was made, and its texts.
 */
export interface RequestPage extends rules.KeptRequest {
  person: string;
  name: string | null;
  picture: number | null;
  /** The day the person's account was made. */
  memberSince: number;
  form: Record<string, string>;
  said: SaidLine[];
  sentence: string | null;
}

type Kept = rules.KeptRequest & { form?: Record<string, string>; sentence?: string };

/** The request of [whose] with its conversation, oldest line first; null when there is none, or its person is gone. */
async function pageOf(house: House, whose: string): Promise<RequestPage | null> {
  const { db } = house;
  const [kept, person, lines] = await Promise.all([
    db.doc(`requests/${whose}`).get(),
    db.doc(`accounts/${whose}`).get(),
    db.collection(`requests/${whose}/said`).orderBy("at").get(),
  ]);
  if (!kept.exists || !person.exists) return null;
  const request = kept.data() as Kept;
  const account = person.data() as AccountRecord;
  return {
    person: whose,
    name: account.name,
    picture: account.picture,
    memberSince: account.since,
    state: request.state,
    since: request.since,
    roomOpen: request.roomOpen,
    form: shown(request.form),
    said: lines.docs.map((line) => line.data() as SaidLine),
    sentence: request.sentence ?? null,
  };
}

/**
 * What whoever asks may read of the requests (the rules' "Read"): their own, with everything of it; and, for those
 * who may give the reciter's role, every request that was sent, newest first. `toAnswer` is null for anyone who
 * answers none. A phone asks this where it would have listened: no phone reads the database (ADR 0057).
 */
export async function requests(
  house: House,
  by: string,
  at: number,
): Promise<Answer<{ mine: RequestPage | null; toAnswer: RequestPage[] | null }>> {
  const asker = await accountOf(house, by);
  const me = { id: by, role: asker.role };
  const reads = (page: RequestPage): boolean =>
    "done" in
    rules.decideRequest(
      { state: page.state, since: page.since, roomOpen: page.roomOpen },
      // The rule is asked of the person as a member: reading does not depend on the role they hold now.
      { id: page.person, role: page.person === by ? asker.role : "Member" },
      me,
      "Read",
      at,
    );
  const own = await pageOf(house, by);
  const mine = own !== null && reads(own) ? own : null;
  if (!rules.answersRequests(asker.role)) return done({ mine, toAnswer: null });
  // Those that were sent: one still being written is its person's alone.
  const sent = await house.db.collection("requests").where("state", "in", SENT_STATES).get();
  const pages: RequestPage[] = [];
  for (const each of sent.docs) {
    if (each.id === by) continue;
    const page = await pageOf(house, each.id);
    if (page !== null && reads(page)) pages.push(page);
  }
  pages.sort((a, b) => b.since - a.since || a.person.localeCompare(b.person));
  return done({ mine, toAnswer: pages });
}

/** Every state of a request but "being written" and "taken back", which is deleted at once. */
const SENT_STATES = ["Sent", "InConversation", "Accepted", "Declined"];

/** One step of a request: begun, sent, written in, its room opened or closed, accepted, declined, taken back. */
export async function request(
  house: House,
  by: string,
  asked: RequestAsked,
  at: number,
  failClaim = false,
): Promise<Answer<{ state: string; page: RequestPage | null }>> {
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
  const lineId = step === "Write" && asked.id !== undefined ? asked.id : null;
  if (lineId !== null && (typeof lineId !== "string" || !LINE_ID.test(lineId))) throw new Failed("invalid-argument", "Id");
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
    // A line this phone already sent under the same name is one line: nothing is written or told a second time.
    if (lineId !== null && (await tx.get(kept.collection("said").doc(lineId))).exists) {
      return { done: before as rules.KeptRequest, tell: [], role: null } satisfies rules.RequestAnswer;
    }
    // Taken back, a request goes with its conversation; begun anew after an answer, the old one's lines go too.
    const ends = answer.done.state === "TakenBack" || (step === "Start" && was.exists);
    const conversation = ends ? await tx.get(kept.collection("said")) : null;

    const next = answer.done;
    if (conversation !== null) for (const each of conversation.docs) tx.delete(each.ref);
    if (next.state === "TakenBack") {
      // "Taking a request back deletes [it] at once", with its conversation.
      tx.delete(kept);
    } else if (step === "Start") {
      // "A new request begins with nothing of the last": the document is written whole.
      tx.set(kept, { ...next, form: written });
    } else {
      const change: Record<string, unknown> = { ...next };
      if (step === "Send" && Object.keys(written).length > 0) change.form = written;
      if (step === "Accept" || step === "Decline") change.answeredAt = at;
      if (sentence !== null) change.sentence = sentence;
      tx.update(kept, change);
    }
    if (said !== null) {
      const where = lineId === null ? kept.collection("said").doc() : kept.collection("said").doc(lineId);
      tx.create(where, { side: by === whose ? "person" : "answer", text: said, at });
    }
    if (answer.role !== null) {
      // "Accepting gives the role through the same function that gives any role, so it is written in the record."
      tx.update(person.ref, { role: answer.role.to, roleAt: at, claimOwed: true });
      tx.create(db.collection("record").doc(), { ...answer.role, quiet: false });
    }
    return answer;
  });
  if ("refused" in outcome) return refused(outcome.refused, outcome.role);

  // Accepting gave the role. Its person is told once, that the request was accepted, and not a second time that a
  // role was given.
  if (outcome.role !== null && !failClaim) await claim(house, whose, outcome.role.to);
  if (outcome.role !== null) await roleChanged(house, whose, outcome.role.to, at);
  for (const told of outcome.tell) {
    // A push "that says only that there is one": the kind, and nothing of the request or of who wrote.
    const word = (told.to === "ThePerson" ? TO_THE_PERSON : TO_THOSE_WHO_ANSWER)[told.what];
    if (word === undefined) continue;
    if (told.to === "ThePerson") await tellPhones(house, whose, word);
    else await tellThoseWhoAnswer(house, by, word);
  }
  // The request as it now is, for the phone that asked: it listens to nothing, and shows what it is answered.
  return done({ state: outcome.done.state, page: outcome.done.state === "TakenBack" ? null : await pageOf(house, whose) });
}

/**
 * What the rules say is told, as the word a phone is sent. The room's opening and closing are told to no phone yet:
 * no page asks for the room, and its word joins with it.
 */
const TO_THE_PERSON: Record<string, PhoneWord | undefined> = {
  NewMessage: { kind: "request-message" },
  Accepted: { kind: "request-accepted" },
  Declined: { kind: "request-declined" },
};
const TO_THOSE_WHO_ANSWER: Record<string, PhoneWord | undefined> = {
  Sent: { kind: "requests-new" },
  NewMessage: { kind: "requests-message" },
  TakenBack: { kind: "requests-taken-back" },
};

/** Every owner and «مشرف أول», but the one who is asking. */
async function tellThoseWhoAnswer(house: House, but: string, word: PhoneWord): Promise<void> {
  const roles = rules.ROLES.filter((role) => rules.answersRequests(role));
  const answering = await house.db.collection("accounts").where("role", "in", roles).get();
  for (const account of answering.docs) if (account.id !== but) await tellPhones(house, account.id, word);
}
