/**
 * What every function of accounts and roles is handed (ADR 0054): the database, the sign-ins, and the way a message
 * leaves. Nothing here knows whether it runs in the emulator; the sender and the clock are handed in, as
 * `announce.ts` is handed its own.
 */
import type { Auth } from "firebase-admin/auth";
import type { Firestore } from "firebase-admin/firestore";
import type { Role } from "./rules.js";

/**
 * A message to phones (Cloud Messaging). It carries its kind and, for a live, the live's id. No kind has a field for
 * a verse, a name or a text: the words of a notification are the phone's own.
 */
export type Told =
  | {
      to: { topic: string } | { condition: string };
      data: { kind: "live-soon" | "live-began"; live: string };
      ttlMs: number;
    }
  | { to: { fid: string }; data: { kind: "role" | "request" }; ttlMs: number };

/** `gone`: the phone's address is no longer registered, and is taken off its account. */
export type Tell = (message: Told) => Promise<"sent" | "gone" | "failed">;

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

const ROLE_WORD_LIVES_MS = 60 * 60 * 1000;

/** Tells each phone of one account, one by one. A phone whose address died is taken off the account. */
export async function tellPhones(house: House, id: string, kind: "role" | "request"): Promise<number> {
  const phones = await house.db.collection(`accounts/${id}/phones`).get();
  let sent = 0;
  for (const phone of phones.docs) {
    const result = await house.tell({ to: { fid: phone.id }, data: { kind }, ttlMs: ROLE_WORD_LIVES_MS });
    if (result === "sent") sent += 1;
    if (result === "gone") await phone.ref.delete();
  }
  return sent;
}
