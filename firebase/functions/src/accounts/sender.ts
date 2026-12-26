/**
 * A message as Cloud Messaging is handed it, and what its refusal means (ADR 0054). Apart from `functions.ts` so
 * that both can be read by a test with no emulator and no project.
 */
import type { Message } from "firebase-admin/messaging";
import type { Told } from "./house.js";

/**
 * A data message and nothing else: no `notification` part, so Android shows nothing by itself and the app writes the
 * words, in its own language. A word a phone shows is sent as urgent, so that a phone at rest is woken for it; one
 * it shows nothing for is not.
 */
export function asSent(message: Told): Message {
  const quiet = "quiet" in message && message.quiet === true;
  return {
    ...message.to,
    data: { ...message.data },
    android: { priority: quiet ? "normal" : "high", ttl: message.ttlMs },
  };
}

/**
 * Cloud Messaging's own fixed codes for an address that is no longer registered: the app was removed, its data was
 * cleared, or Firebase gave the install a new number. An address is an install's id, so the second code is the one
 * the service gives; the first is its code for the older kind of address, and means the same.
 */
const GONE: readonly unknown[] = [
  "messaging/installation-id-not-registered",
  "messaging/registration-token-not-registered",
];

/** What became of a message that was refused, by the refusal's code: the address is gone, or it failed this once. */
export const refusedAs = (code: unknown): "gone" | "failed" => (GONE.includes(code) ? "gone" : "failed");
