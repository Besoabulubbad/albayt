/**
 * What every function of accounts and roles is handed (ADR 0054): the database, the sign-ins, and the way a message
 * leaves. Nothing here knows whether it runs in the emulator; the sender and the clock are handed in, as
 * `announce.ts` is handed its own.
 */
import type { Auth } from "firebase-admin/auth";
import type { Firestore } from "firebase-admin/firestore";
import type { Role } from "./rules.js";

/**
 * What one phone is told of its person's account (ADR 0054). It is the kind of what happened and, for a role given,
 * which role; never whose request, who answered, or a word of a message. The words of the notification are the
 * phone's own, in the app's language.
 *
 * | Kind | To | When |
 * |---|---|---|
 * | `role-given`, with the role | the person | they were given a role by an owner or a «مشرف أول» |
 * | `role-taken` | the person | their role was taken: "one quiet line and no notification", so it is quiet |
 * | `request-accepted`, `request-declined` | the request's person | their request to recite was answered |
 * | `request-message` | the request's person | the house wrote in their request's conversation |
 * | `requests-new` | those who answer | a request to recite was sent |
 * | `requests-message` | those who answer | a request's person wrote in its conversation |
 * | `requests-taken-back` | those who answer | a request was taken back: quiet, so that a list on screen follows |
 * | `live-soon`, with the live | whoever asked to be reminded of it | ten minutes before its hour |
 * | `live-began`, with the live | whoever asked for it, or for every live | its reciter began it, early or late |
 * | `live-off`, with the live | whoever was told it is near | it was cancelled, moved away or never begun: quiet |
 */
export type PhoneWord =
  | { kind: "role-given"; role: Role }
  | { kind: "role-taken" | "request-accepted" | "request-declined" | "request-message" }
  | { kind: "requests-new" | "requests-message" | "requests-taken-back" }
  | { kind: "live-soon" | "live-began" | "live-off"; live: string };

/**
 * A message to one phone (Cloud Messaging). It carries its kind and, for a live, the live's id. No kind has a field
 * for a verse, a name or a text: the words of a notification are the phone's own. [quiet]: the phone shows nothing
 * for it, so it is not sent as urgent.
 *
 * A live's words go to the phones of each person who asked, one by one, as an account's do: nothing that says
 * anything of a live is sent to a subject any phone could join (ADR 0054, amended). What is sent to one is [Moved].
 */
export interface Told {
  to: { fid: string };
  data: PhoneWord;
  ttlMs: number;
  quiet?: true;
}

/** The subject the phones of people who are signed in listen to, for the two words that are sent to it. */
export const LIVES = "lives";

/**
 * The one message that goes to a subject: the lives' schedule moved (ADR 0054, amended a third time). Any phone that
 * holds the project's settings can join a subject, with no account, so it says that and nothing else: no live, no
 * title, no person, no time, not whether something was added or taken away. A phone that hears it asks for the
 * schedule as whoever is signed in on it, and one nobody is signed in on is answered nothing. It is quiet, and one
 * takes the place of another that has not arrived.
 */
export interface Moved {
  to: { topic: typeof LIVES };
  data: { kind: "lives-moved" };
  ttlMs: number;
  quiet: true;
}

/**
 * The other message that goes to the subject: an owner sent the announcement line to the phones (ADR 0054, amended a
 * fourth time). It says that and not the line, since any phone can join: a phone that hears it asks for the line as
 * whoever is signed in on it. It wakes no phone, waits a day for one that is off, and a later one takes its place.
 */
export interface LineTold {
  to: { topic: typeof LIVES };
  data: { kind: "line-told" };
  ttlMs: number;
  quiet: true;
}

/** `gone`: the phone's address is no longer registered, and is taken off its account. */
export type Tell = (message: Told | Moved | LineTold) => Promise<"sent" | "gone" | "failed">;

export interface House {
  db: Firestore;
  auth: Auth;
  tell: Tell;
}

/** A request that was asked and judged: done, with what it gives, or refused with the rules' own word. */
export type Answer<T = Record<string, unknown>> = { done: T } | { refused: string; why?: string | null };

export const done = <T>(given: T): Answer<T> => ({ done: given });
export const refused = (why: string, more: string | null = null): Answer<never> =>
  more === null ? { refused: why } : { refused: why, why: more };

/** A request that could not be judged at all. Its word is fixed, and nothing of a person is in it. */
export class Failed extends Error {
  readonly code: "unauthenticated" | "invalid-argument" | "unavailable" | "not-found";

  constructor(code: Failed["code"], word: string) {
    super(word);
    this.code = code;
  }
}

/** An account's record, `accounts/{id}`, which its person alone reads. The email is not here: it stays with the sign-in. */
export interface AccountRecord {
  /** The name people see, or null until it is chosen. */
  name: string | null;
  /** 1 to 36, or null. */
  picture: number | null;
  /**
   * The full name as the provider gave it, or null when it gave none (the owner, 26 December 2026: kept, and copied
   * here so that a search finds it). Shown to the roles the rules name, by `house`; the app shows a person their own.
   */
  fullName: string | null;
  /** [fullName] as a search looks for it: spaces as the rules keep a name, letters without their case. */
  fullNameKey: string | null;
  /** Eight digits. */
  number: string;
  role: Role;
  /** The day it was made, as days from 1 January 1970 on the service's clock. */
  since: number;
  /** When the role last changed. */
  roleAt: number;
  /** True from a change of role until the claim on the sign-in says the same; `tick` mends what stays true. */
  claimOwed: boolean;
  /**
   * The provider's own lasting id for the person (Google's and Apple's "subject"), by provider. With it a server
   * of our own recognises the same person with no help from Firebase.
   */
  subject: Record<string, string>;
  /** The parts of the app that are open for this person by name. */
  open: string[];
  /** "Tell me of every live as it begins" (ADR 0054). There only while it is asked for. */
  everyLive?: boolean;
}

/** In a record's line, in place of a person whose account was deleted. */
export const GONE = "(deleted)";
/** In a record's line, in place of the one who gave: the service itself made an owner from the owners' list. */
export const SERVER = "(server)";

/** A full name as a search looks for it. */
export const nameKey = (kept: string): string => kept.normalize("NFKC").toLowerCase();

const DAY_MS = 86_400_000;
export const dayOf = (at: number): number => Math.floor(at / DAY_MS);

/** The account of whoever asks. Its absence refuses: a sign-in whose account was deleted still verifies. */
export async function accountOf(house: House, id: string): Promise<AccountRecord> {
  const kept = await house.db.doc(`accounts/${id}`).get();
  if (!kept.exists) throw new Failed("unauthenticated", "NoAccount");
  return kept.data() as AccountRecord;
}

/** Sets the claim to the record's role, then says in the record that nothing is owed. */
export async function claim(house: House, id: string, role: Role): Promise<void> {
  await house.auth.setCustomUserClaims(id, { role });
  await house.db.doc(`accounts/${id}`).update({ claimOwed: false });
}

/**
 * How long a word to a phone waits for a phone that cannot be reached. A day: a person whose phone was off for the
 * evening still reads in the morning that their request was answered.
 */
export const WORD_LIVES_MS = 24 * 60 * 60 * 1000;

/** The kinds a phone shows nothing for. */
const QUIET: readonly string[] = ["role-taken", "requests-taken-back", "live-off"];

/**
 * Tells each phone of one account, one by one, and no other phone. A phone whose address died is taken off the
 * account, with the note of whose it was.
 */
export async function tellPhones(house: House, id: string, word: PhoneWord, ttlMs = WORD_LIVES_MS): Promise<number> {
  const phones = await house.db.collection(`accounts/${id}/phones`).get();
  let sent = 0;
  for (const phone of phones.docs) {
    const message: Told = { to: { fid: phone.id }, data: word, ttlMs };
    const result = await house.tell(QUIET.includes(word.kind) ? { ...message, quiet: true } : message);
    if (result === "sent") sent += 1;
    if (result === "gone") await forgetPhone(house, id, phone.id);
  }
  return sent;
}

/** Later than this the minute's asking has told an open page already, and a return to the app asks by itself. */
export const MOVED_LIVES_MS = 60_000;

/**
 * How long whoever pressed waits, at most, for the word to be taken. Most often it has left by then, and what is not
 * waited for is Cloud Messaging's answer, which changes nothing. It is waited for at all because a function may do no
 * work once it has answered.
 */
export const MOVED_WAITS_MS = 500;

/**
 * Says to every phone that listens that the lives' schedule moved. Asked once what moved is kept, so that the phone
 * that asks at the word finds it. It never fails, and holds nobody longer than [MOVED_WAITS_MS]: a word that did not
 * leave is what the minute's asking of an open page is for.
 */
export async function tellMoved(house: House): Promise<void> {
  const word = house.tell({ to: { topic: LIVES }, data: { kind: "lives-moved" }, ttlMs: MOVED_LIVES_MS, quiet: true });
  let limit: NodeJS.Timeout | undefined;
  const enough = new Promise<void>((resolve) => {
    limit = setTimeout(resolve, MOVED_WAITS_MS);
  });
  await Promise.race([word.catch(() => {}), enough]);
  clearTimeout(limit);
}

/**
 * A phone's address is one account's at a time: `addresses/{address}` notes whose, so that a phone another person
 * signs in on is taken off the account before. No phone reads either document.
 */
export const noteOf = (house: House, address: string) => house.db.doc(`addresses/${address}`);

/** Takes [address] off the account of [id], and the note with it when the note says that account. */
export async function forgetPhone(house: House, id: string, address: string): Promise<void> {
  const note = noteOf(house, address);
  await house.db.runTransaction(async (tx) => {
    const noted = await tx.get(note);
    tx.delete(house.db.doc(`accounts/${id}/phones/${address}`));
    if (noted.exists && noted.get("account") === id) tx.delete(note);
  });
}
