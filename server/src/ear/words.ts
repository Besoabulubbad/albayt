/**
 * The words of the place on a live's reciter, as the program that hears him reads and writes them (docs/specs/
 * realtime.md, "The wheel that follows him"): `:core:live` (`PlaceWords.kt`) through `:server:rules` (`Words.kt`).
 */
import * as kotlin from "../../tracking/albayt-tracking.mjs";

/** What the service says: how many times a person put the place, the ayah it is on, and whether he recites. */
export interface PlaceSet {
  count: number;
  ayah: [number, number] | null;
  reciting: boolean;
}

/** What this program says: the ayah it heard, or none yet, on the count it stands on, and what the wheel's head says. */
export interface Heard {
  count: number;
  ayah: [number, number] | null;
  head: string;
}

const read = <T>(said: string | null | undefined): T | null => (said === null || said === undefined ? null : (JSON.parse(said) as T));
export const placeSet = (word: string | undefined): PlaceSet | null => read(kotlin.readPlaceSet(word));
export const placeHeard = (word: string | undefined): Omit<Heard, "head"> | null => read(kotlin.readPlaceHeard(word));
export const heardWord = ({ count, ayah, head }: Heard, said: number): string => kotlin.writePlaceHeard(count, ayah ?? [], head, said);
/** The portion he announced, as a person at the Mac would type it; null when he carries none. */
export const portionTyped = (word: string | undefined): string | null => kotlin.readPortion(word) ?? null;
export const SAID_EVERY_MS = kotlin.heardSaidEvery();
