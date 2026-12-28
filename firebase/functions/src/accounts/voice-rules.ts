/**
 * The rules of the service's orders to the voice server (ADR 0059), asked from a function: `:core:live`
 * (`VoiceRules.kt`) through `:firebase:rules` (`Orders.kt`). Nothing of them is written again here; this file only
 * gives their answers a type.
 */
import * as kotlin from "../../rules/albayt-rules.mjs";

export type OrderKind = "MakeRoom" | "CloseRoom" | "GiveLeave" | "TakeLeave" | "Mute" | "Remove" | "SetWord" | "SetPlace";
export type OrderAnswer = "Done" | "TooOld" | "NotDone";

export interface KindOfOrder {
  /** Whether it names one person of the room. */
  person: boolean;
  /** Whether it carries the number of the live's state. */
  number: boolean;
  /** Whether it carries what the service says of the place, in the words of `:core:live` (`PlaceSet`). */
  place: boolean;
  /** What is ordered when one of this kind got no answer. */
  undoneBy: OrderKind | null;
}

/** The numbers of the orders, in milliseconds (`VoiceNumbers`). */
export interface VoiceNumbers {
  answeredWithin: number;
  carriedOutWithin: number;
  aliveEvery: number;
  silentAfter: number;
  signInFor: number;
  orderKeptFor: number;
}

export const ORDER_KINDS = JSON.parse(kotlin.voiceOrderKinds()) as Record<OrderKind, KindOfOrder>;
export const ORDER_ANSWERS = kotlin.voiceAnswers() as OrderAnswer[];
export const VOICE = JSON.parse(kotlin.voiceNumbers()) as VoiceNumbers;

/** Whether the program last heard from at [heard] (null: never) counts as there at [now]. */
export const isThere = (heard: number | null, now: number): boolean => kotlin.voiceIsThere(heard ?? undefined, now);
