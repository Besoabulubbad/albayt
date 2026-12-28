/**
 * The record of a live that `server/follow.sh --times` writes: what the ear heard, what was said to the wheels, and
 * every place a person put, each with its time. Places and times, and never a sound, a room or a person.
 *
 * It holds all that the rules were told, so the same live can be followed again by either rule (`replayed`), and what
 * each would have shown is held against what a hand put ([handsOf]). **A hand is the one truth in it.** Where nobody
 * moved the wheel, nothing is known: it is counted as not known, and never as right.
 */
import type { Follow } from "../../tracking/albayt-tracking.mjs";

export type Ayah = [number, number];

/** A row of it, as the program writes them (`follow.ts`). Its moment and its kind come before the rest. */
export interface Row {
  at: number;
  what: string;
  parts: string[];
}

export const RULES = ["today", "run"] as const;
export type Rule = (typeof RULES)[number];

/** Its first two lines. The [rule] that is on is in the head, so that whoever reads it knows which one moved the wheels. */
export const headOf = (rule: Rule): string =>
  `# A live that was followed: places and their times, and nothing of a voice. Read it with server/record.sh\n# rule\t${rule}`;

export function recordFrom(text: string): { rule: Rule; rows: Row[] } {
  const lines = text.split("\n").filter((line) => line !== "");
  const rule = lines.find((line) => line.startsWith("# rule\t"))?.split("\t")[1];
  if (!(RULES as readonly (string | undefined)[]).includes(rule)) throw new Error("this is no record of server/follow.sh --times, or an older one");
  const rows = lines.filter((line) => !line.startsWith("#")).map((line) => {
    const [at, what, ...parts] = line.split("\t");
    return { at: Number(at), what, parts };
  });
  return { rule: rule as Rule, rows };
}

export const ayahIn = (word: string): Ayah | null => (word === "-" ? null : (word.split(":").map(Number) as Ayah));
export const ayahWord = (ayah: Ayah | null): string => ayah?.join(":") ?? "-";

/** What a wheel showed from [at] on. */
export interface Showing {
  at: number;
  ayah: Ayah | null;
  head: string;
}

/** The lives of the record, each from its own beginning. */
export function livesOf(rows: Row[]): Row[][] {
  const lives: Row[][] = [];
  for (const row of rows) {
    if (row.what === "live") lives.push([]);
    lives.at(-1)?.push(row);
  }
  return lives;
}

const SECOND = 1000;

/** What the wheels of [live] would have shown by the rule that [begin] starts, told all that the program was told. */
export function replayed(live: Row[], begin: (at: number) => Follow): Showing[] {
  const showings: Showing[] = [];
  const follow = begin(live[0].at);
  let last = live[0].at;
  const shows = (at: number, answer: string): void => {
    const { ayah, head } = JSON.parse(answer) as Omit<Showing, "at">;
    const before = showings.at(-1);
    if (before?.head !== head || ayahWord(before.ayah) !== ayahWord(ayah)) showings.push({ at, ayah, head });
  };
  for (const { at, what, parts } of live) {
    // The program looks at its clock once a second.
    for (let second = last + SECOND; second < at; second += SECOND) shows(second, follow.passes(second));
    last = at;
    if (what === "held") follow.holdsTo(parts[0] === "-" ? [] : parts[0].split(/[:-]/).map(Number), at);
    else if (what === "recites") shows(at, follow.recites(parts[0] === "yes", at));
    else if (what === "began") shows(at, follow.begins(at));
    else if (what === "heard") shows(at, follow.hears(parts[2], placesIn(parts[3] ?? ""), at));
    else if (what === "put") {
      const [surah, ayah] = ayahIn(parts[0]) as Ayah;
      shows(at, follow.puts(surah, ayah, at));
    }
  }
  return showings;
}

const placesIn = (word: string): number[] => (word === "" ? [] : word.split(" ").flatMap((place) => place.split(":").map(Number)));

/** What the wheels were told in [live], by the program that followed it. */
export const toldIn = (live: Row[]): Showing[] =>
  live.filter(({ what }) => what === "said").map(({ at, parts }) => ({ at, ayah: ayahIn(parts[1]), head: parts[2] }));

/** What was shown just before [at], and since when that ayah stood there. */
export function before(showings: Showing[], at: number): { showing: Showing | null; since: number } {
  const until = showings.filter((showing) => showing.at < at);
  const showing = until.at(-1) ?? null;
  let since = showing?.at ?? at;
  for (const one of until.reverse()) {
    if (ayahWord(one.ayah) !== ayahWord(showing?.ayah ?? null)) break;
    since = one.at;
  }
  return { showing, since };
}

/** An ayah a hand put, or was pressed for, at the moment [at]; and the one before it that is known, and its moment. */
export interface Hand {
  at: number;
  ayah: Ayah;
  from: { at: number; ayah: Ayah } | null;
}

/**
 * Every hand on the wheel in [live]: each rise of the service's count (`set`), but for the place the live began with,
 * which is where the first of them is counted from. A `press` with its ayah, by whoever sat beside him, is one too.
 */
export function handsOf(live: Row[]): Hand[] {
  const hands: Hand[] = [];
  let from: Hand["from"] = null;
  let count: number | null = null;
  for (const { at, what, parts } of live) {
    if (what !== "set" && what !== "press") continue;
    const ayah = ayahIn(parts[what === "set" ? 1 : 0]);
    const isHand = what === "press" || (count !== null && Number(parts[0]) > count);
    if (what === "set") {
      // The same count again, as at a break, is no hand. Its ayah is what was heard, or what he shows in the break.
      if (count !== null && !isHand) continue;
      count = Number(parts[0]);
    }
    if (ayah === null) continue;
    if (isHand) hands.push({ at, ayah, from });
    from = { at, ayah };
  }
  return hands;
}

/** How a reciter gets from ayah to ayah: how many of them lie between, and whether he can have read that far since. */
export class Way {
  private readonly firsts: number[];
  private readonly starts: number[] = [0];

  constructor(ayahs: number[], words: number[]) {
    this.firsts = ayahs.reduce<number[]>((sums, count) => [...sums, sums[sums.length - 1] + count], [0]);
    for (const count of words) this.starts.push(this.starts[this.starts.length - 1] + count);
  }

  index([surah, ayah]: Ayah): number {
    return this.firsts[surah - 1] + ayah - 1;
  }

  /** The fastest that anybody reads, as the rules have it (`readsInASecond`, docs/specs/tracking-rules.md). */
  static readonly WORDS_IN_A_SECOND = 3;

  /** [to] is [from] or after it, and no further than he can have read in [ms]. */
  reaches(from: Ayah, to: Ayah, ms: number): boolean {
    const [one, other] = [this.index(from), this.index(to)];
    return other === one || (other > one && this.starts[other] - this.starts[one + 1] <= (ms / SECOND) * Way.WORDS_IN_A_SECOND);
  }
}

/** What the wheel was when the hand came. [by]: how many ayahs lie between the two. */
export type Verdict =
  /** The wheel was on that ayah already. */
  | { kind: "there" }
  /** Nothing was shown yet. */
  | { kind: "nothing" }
  /** He had read on, and the wheel had not come with him. */
  | { kind: "behind"; by: number }
  /** It stood where he cannot have been: before the last ayah that is known, or further than he can have read. */
  | { kind: "wrong"; by: number }
  /** It stood further on, where he can have been: it ran ahead, or he went back himself. The record cannot tell. */
  | { kind: "ahead"; by: number }
  /** He went where nobody reads on to: back, or far ahead. That is his own, and no fault of the wheel. */
  | { kind: "jump" };

export function verdictOf(shown: Ayah | null, { at, ayah, from }: Hand, way: Way): Verdict {
  if (shown === null) return { kind: "nothing" };
  const [is, put] = [way.index(shown), way.index(ayah)];
  if (is === put) return { kind: "there" };
  if (from !== null && !way.reaches(from.ayah, ayah, at - from.at)) return { kind: "jump" };
  const by = Math.abs(put - is);
  if (from !== null && !way.reaches(from.ayah, shown, at - from.at)) return { kind: "wrong", by };
  return is < put ? { kind: "behind", by } : { kind: "ahead", by };
}
