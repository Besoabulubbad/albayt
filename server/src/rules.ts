/**
 * The rules of the service's orders, as the functions ask them: `:core:live` (`VoiceRules.kt`), compiled to
 * JavaScript by `./gradlew :firebase:rules:toFunctions`. Nothing of them is written again here.
 */
import * as kotlin from "../../firebase/functions/rules/albayt-rules.mjs";

export type OrderKind = "MakeRoom" | "CloseRoom" | "GiveLeave" | "TakeLeave" | "Mute" | "Remove" | "SetWord" | "SetPlace";
export type OrderAnswer = "Done" | "TooOld" | "NotDone";

/** An order as the service writes it (`firebase/functions/src/accounts/orders.ts`, `WrittenOrder`). */
export interface Order {
  kind: OrderKind;
  room: string;
  who: string | null;
  word: number | null;
  /** The word `set`, for the one kind that carries it; null for the others. */
  place: string | null;
  at: number;
}

const kinds = JSON.parse(kotlin.voiceOrderKinds()) as Record<string, { person: boolean; number: boolean; place: boolean }>;
export const NUMBERS = JSON.parse(kotlin.voiceNumbers()) as { aliveEvery: number; signInFor: number };
export const tooOld = (writtenAt: number, now: number): boolean => kotlin.orderTooOld(writtenAt, now);

/** [said] as an order, or null when it is not one: it has every part its kind needs, and nothing is guessed. */
export function orderOf(said: Record<string, unknown>): Order | null {
  const kind = typeof said.kind === "string" && Object.hasOwn(kinds, said.kind) ? kinds[said.kind] : undefined;
  if (kind === undefined || typeof said.room !== "string" || said.room === "" || typeof said.at !== "number") return null;
  if (kind.person && (typeof said.who !== "string" || said.who === "")) return null;
  if (kind.number && !Number.isInteger(said.word)) return null;
  if (kind.place && (typeof said.place !== "string" || placeSet(said.place) === null)) return null;
  return {
    kind: said.kind as OrderKind,
    room: said.room,
    who: kind.person ? (said.who as string) : null,
    word: kind.number ? (said.word as number) : null,
    place: kind.place ? (said.place as string) : null,
    at: said.at,
  };
}

/** What the service says of a live's place, in the word `set` on its reciter (`:core:live`, `PlaceSet`). */
export interface PlaceSet {
  /** How many times a person has put it. */
  count: number;
  ayah: string | null;
  reciting: boolean;
  /** The live's own number, by which the later of two is told. */
  number: number;
}

/** Of what the program that hears him says, in the word `heard`: the ayah, and the count it stands on (`PlaceHeard`). */
export interface PlaceHeard {
  count: number;
  ayah: string | null;
}

const read = <T>(said: string | null | undefined): T | null => (said === null || said === undefined ? null : (JSON.parse(said) as T));
export const placeSet = (word: string | undefined): PlaceSet | null => read(kotlin.readPlaceSet(word));
export const placeHeard = (word: string | undefined): PlaceHeard | null => read(kotlin.readPlaceHeard(word));
