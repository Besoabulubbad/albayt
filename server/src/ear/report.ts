/**
 * What the ear may say. The ear (`ear.ts`) holds the reciter's voice, so what leaves it is bounded here, by the one
 * who reads it: a line that is none of these is dropped unread. Every one is a word of a short list or a number, and
 * the only text is the engine's own version.
 */

/** The engine's four words. */
const STATES = ["acquiring", "locked", "ambiguous", "lost"] as const;
export type EngineWord = (typeof STATES)[number];

export type Said =
  /** The system refuses the ear every file and every connection but the voice server, and the engine is loaded. */
  | { kind: "ready"; engine: string }
  /** It is not locked in, so it loaded nothing and ends. */
  | { kind: "unlocked" }
  /** In the room, or out of it: `taken` when another program came in by the same name. */
  | { kind: "in" }
  | { kind: "out"; taken: boolean }
  /** His sound arrives, or it stopped arriving. */
  | { kind: "sound"; arrives: boolean }
  /** The engine began anew: it was so many milliseconds behind that it let go of what waited; 0 at a beginning. */
  | { kind: "began"; behind: number }
  /** A report: the sound it had been given, how far behind it is, its word, and its places, four numbers to each. */
  | { kind: "heard"; sound: number; behind: number; state: EngineWord; places: number[] }
  /** Something of it failed: which part, and no more. */
  | { kind: "failed"; part: "engine" | "room" };

/** The engine names a handful of places at most. A longer list is no report of it. */
const MOST_PLACES = 16;
const LONGEST_LINE = 4000;
const VERSION = /^[0-9.]{1,12}$/;

const isNumber = (value: unknown): value is number => typeof value === "number" && Number.isFinite(value);

/** [line] as one of the things the ear may say, or null. Nothing of a line that is none of them is kept or shown. */
export function saidBy(line: string): Said | null {
  if (line.length > LONGEST_LINE) return null;
  let read: Record<string, unknown>;
  try {
    const whole = JSON.parse(line) as unknown;
    if (typeof whole !== "object" || whole === null) return null;
    read = whole as Record<string, unknown>;
  } catch {
    return null;
  }
  switch (read.kind) {
    case "ready":
      return typeof read.engine === "string" && VERSION.test(read.engine) ? { kind: "ready", engine: read.engine } : null;
    case "unlocked":
    case "in":
      return { kind: read.kind };
    case "out":
      return typeof read.taken === "boolean" ? { kind: "out", taken: read.taken } : null;
    case "sound":
      return typeof read.arrives === "boolean" ? { kind: "sound", arrives: read.arrives } : null;
    case "began":
      return isNumber(read.behind) ? { kind: "began", behind: read.behind } : null;
    case "failed":
      return read.part === "engine" || read.part === "room" ? { kind: "failed", part: read.part } : null;
    case "heard":
      return reportOf(read);
    default:
      return null;
  }
}

function reportOf(read: Record<string, unknown>): Said | null {
  const { sound, behind, state, places } = read;
  if (!isNumber(sound) || !isNumber(behind) || !(STATES as readonly unknown[]).includes(state)) return null;
  if (!Array.isArray(places) || places.length % 4 !== 0 || places.length > MOST_PLACES * 4 || !places.every(isNumber)) return null;
  return { kind: "heard", sound, behind, state: state as EngineWord, places };
}

/** What the ear is told, a line each. Its pass is the only thing it is given, and it opens one room for listening. */
export type Told =
  | { kind: "enter"; server: string; pass: string }
  /** The one person whose microphone it takes, by their name in the room; null for nobody. */
  | { kind: "listen"; to: string | null }
  /** A person put the place: the engine begins anew with the same reciter, and knows nothing of what it heard. */
  | { kind: "again" }
  | { kind: "leave" };
