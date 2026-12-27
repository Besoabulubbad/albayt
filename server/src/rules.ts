/**
 * The rules of the service's orders, as the functions ask them: `:core:live` (`VoiceRules.kt`), compiled to
 * JavaScript by `./gradlew :firebase:rules:toFunctions`. Nothing of them is written again here.
 */
import * as kotlin from "../../firebase/functions/rules/albayt-rules.mjs";

export type OrderKind = "MakeRoom" | "CloseRoom" | "GiveLeave" | "TakeLeave" | "Mute" | "Remove" | "SetWord";
export type OrderAnswer = "Done" | "TooOld" | "NotDone";

/** An order as the service writes it (`firebase/functions/src/accounts/orders.ts`, `WrittenOrder`). */
export interface Order {
  kind: OrderKind;
  room: string;
  who: string | null;
  word: number | null;
  at: number;
}

const kinds = JSON.parse(kotlin.voiceOrderKinds()) as Record<string, { person: boolean; number: boolean }>;
export const NUMBERS = JSON.parse(kotlin.voiceNumbers()) as { aliveEvery: number; signInFor: number };
export const tooOld = (writtenAt: number, now: number): boolean => kotlin.orderTooOld(writtenAt, now);

/** [said] as an order, or null when it is not one: it has every part its kind needs, and nothing is guessed. */
export function orderOf(said: Record<string, unknown>): Order | null {
  const kind = typeof said.kind === "string" && Object.hasOwn(kinds, said.kind) ? kinds[said.kind] : undefined;
  if (kind === undefined || typeof said.room !== "string" || said.room === "" || typeof said.at !== "number") return null;
  if (kind.person && (typeof said.who !== "string" || said.who === "")) return null;
  if (kind.number && !Number.isInteger(said.word)) return null;
  return {
    kind: said.kind as OrderKind,
    room: said.room,
    who: kind.person ? (said.who as string) : null,
    word: kind.number ? (said.word as number) : null,
    at: said.at,
  };
}
