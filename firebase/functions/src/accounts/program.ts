/**
 * `voiceProgram`: what the program beside the voice server asks the service (ADR 0059). It has one word of its own,
 * kept on the Mac and in Firebase's secret store, and with it asks three things:
 *
 * - `enter`: a short-lived sign-in, which the database's rules let do two things only: read the service's orders,
 *   and write an order's answer (`firestore.rules`, `voiceOrders`). It is Firebase's custom sign-in for one fixed
 *   name with two claims, and the rules hold it to its own end (`until`) whatever the program's library would renew.
 * - `alive`: that the program and the voice server are there. It is kept as one moment, and no live begins without
 *   it. It is asked here and not written to the database, so that the sign-in's two things stay two; and the word is
 *   checked each time, so that a word that was changed ends both at once.
 * - `place`: how the place of a live that runs stands, and with it the ayah its reciter was heard at, which everybody
 *   in the room was told already (docs/specs/realtime.md, "The Mac tells the service, and no phone moves for it").
 *
 * Whoever does not have the word is answered nothing. The program is not a person: `functions.ts` refuses its
 * sign-in in every function a person's is taken by.
 */
import { createHash, timingSafeEqual } from "node:crypto";
import { type Answer, type House, Failed, done } from "./house.js";
import { placeHeard } from "./onair.js";
import { heardFromTheProgram } from "./orders.js";
import { VOICE } from "./voice-rules.js";

/** The name the program's sign-in is made under. It is no account's: accounts are named by Firebase. */
export const PROGRAM = "voice-program";
/** A word shorter than this is none: a secret left empty lets nobody in. */
const SHORTEST_WORD = 32;

const digest = (text: string): Buffer => createHash("sha256").update(text).digest();

/** Whether [said] is the word that is [kept], in a time that says nothing of where they differ. */
export function isTheWord(said: unknown, kept: string | undefined): boolean {
  if (typeof said !== "string" || kept === undefined || kept.length < SHORTEST_WORD) return false;
  return timingSafeEqual(digest(said), digest(kept));
}

const NAME = /^[A-Za-z0-9][A-Za-z0-9_-]{0,99}$/;
const AYAH = /^[1-9][0-9]{0,2}:[1-9][0-9]{0,2}$/;

/** What was heard, as the program says it: `{"count":8,"ayah":"67:6"}`, or nothing. */
function heardAt(said: unknown): { count: number; ayah: string | null } {
  if (said === undefined || said === null) return { count: 0, ayah: null };
  const { count, ayah } = said as Record<string, unknown>;
  const whole = typeof count === "number" && Number.isInteger(count) && count >= 0 && count < 1_000_000_000;
  if (!whole || typeof ayah !== "string" || !AYAH.test(ayah)) throw new Failed("invalid-argument", "Heard");
  return { count, ayah };
}

/** One ask of the program's. Every answer carries the service's moment, by which the program tells an order's age. */
export async function program(
  house: House,
  asked: Record<string, unknown>,
  kept: string | undefined,
): Promise<Answer<{ asOf: number; signIn?: string; until?: number; set?: string | null }>> {
  if (!isTheWord(asked.word, kept)) throw new Failed("unauthenticated", "Word");
  const now = Date.now();
  if (asked.ask === "enter") {
    const until = now + VOICE.signInFor;
    const signIn = await house.auth.createCustomToken(PROGRAM, { voice: "orders", until });
    return done({ asOf: now, signIn, until });
  }
  if (asked.ask === "alive") {
    if (typeof asked.since !== "number" || !Number.isInteger(asked.since)) throw new Failed("invalid-argument", "Since");
    await heardFromTheProgram(house, asked.since);
    return done({ asOf: now });
  }
  if (asked.ask === "place") {
    const { live, heard } = asked;
    if (typeof live !== "string" || !NAME.test(live)) throw new Failed("invalid-argument", "Live");
    const place = heardAt(heard);
    return done({ asOf: now, set: await placeHeard(house, live, place.count, place.ayah, now) });
  }
  throw new Failed("invalid-argument", "Ask");
}
