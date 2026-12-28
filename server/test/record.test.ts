/** The record of a live that was followed, read again: whose hand it was, what the wheel was then, and by which rule. */
import assert from "node:assert/strict";
import { test } from "node:test";
import { Follow } from "../tracking/albayt-tracking.mjs";
import { type Ayah, Way, before, handsOf, headOf, livesOf, recordFrom, replayed, toldIn, verdictOf } from "../src/ear/record.ts";

// A Quran of two surahs made for the test: ten ayahs and five, six words each, and nothing reads the same.
const AYAHS = [10, 5];
const WORDS = Array(15).fill(6) as number[];
const way = new Way(AYAHS, WORDS);
const follow = (runs: boolean) => (at: number) => new Follow(AYAHS, WORDS, Array(90).fill(0) as number[], runs, at);
const T = 1_700_000_000_000;

/** A record as the program writes it, from rows of a second and the rest. */
const record = (...rows: [number, ...(string | number)[]][]): string =>
  `${headOf("today")}\n${rows.map(([second, ...rest]) => [T + second * 1000, ...rest].join("\t")).join("\n")}\n`;

/** Words of an ayah, one every half second from [second] on, each so sure. */
const heard = (second: number, ayah: string, words: number[], sure: number): [number, ...(string | number)[]][] =>
  words.map((word, index) => [second + index / 2, "heard", 0, 0, "locked", `${ayah}:${word}:${sure.toFixed(4)}`]);

test("a record says in its head which rule was on, and one without it is refused", () => {
  assert.equal(recordFrom(record([0, "live"])).rule, "today");
  assert.equal(recordFrom(`${headOf("run")}\n`).rule, "run");
  assert.throws(() => recordFrom("# milliseconds\tof sound\n1\t2\t3\tlocked\t1:1:1:0.9\n"));
  assert.throws(() => recordFrom(`${T}\tlive\n`));
});

test("a hand is each rise of the count, and not the place it began with, the ayah that was heard, or a break", () => {
  const rows = recordFrom(record(
    [0, "live"],
    [1, "set", 0, "1:1", "reciting"],
    [20, "set", 0, "1:3", "reciting"],
    [30, "set", 1, "1:5", "reciting"],
    [40, "set", 1, "1:6", "break"],
    [90, "set", 1, "1:6", "reciting"],
    [95, "set", 2, "1:7", "reciting"],
  )).rows;
  const hands = handsOf(livesOf(rows)[0]);
  assert.deepEqual(hands.map(({ at, ayah, from }) => [(at - T) / 1000, ayah.join(":"), from?.ayah.join(":")]), [[30, "1:5", "1:1"], [95, "1:7", "1:5"]]);
});

test("what the wheel was when the hand came is told by where he can have read on to", () => {
  const from = { at: T, ayah: [1, 3] as Ayah };
  const of = (shown: Ayah | null, put: Ayah, seconds: number) => {
    const verdict = verdictOf(shown, { at: T + seconds * 1000, ayah: put, from }, way);
    return "by" in verdict ? `${verdict.kind} ${verdict.by}` : verdict.kind;
  };
  assert.equal(of([1, 5], [1, 5], 20), "there");
  assert.equal(of(null, [1, 5], 20), "nothing");
  assert.equal(of([1, 3], [1, 5], 20), "behind 2");
  // Before the last ayah that is known, or further than he can have read, it was wrong and nothing else.
  assert.equal(of([1, 1], [1, 5], 20), "wrong 4");
  assert.equal(of([2, 5], [1, 5], 4), "wrong 10");
  assert.equal(of([1, 7], [1, 5], 20), "ahead 2");
  // He himself went back, or further than anybody reads: no fault of the wheel, whatever it showed.
  assert.equal(of([1, 3], [1, 2], 20), "jump");
  assert.equal(of([1, 4], [2, 5], 4), "jump");
});

test("the same live is followed again by either rule, told what the program was told", () => {
  const { rows } = recordFrom(record(
    [0, "live"],
    [0, "held", "1:1-1:10"],
    [1, "set", 0, "1:1", "reciting"],
    [1, "recites", "yes"],
    [1, "put", "1:1"],
    [1, "began", 0],
    ...heard(2, "1:1", [1, 2, 3, 4], 0.9),
    // Faint, and he reads on: only a run takes it.
    ...heard(6, "1:2", [1, 2, 3, 4, 5, 6], 0.2),
    [30, "set", 1, "1:3", "reciting"],
    [30, "put", "1:3"],
    [30, "began", 0],
    [30.2, "said", 1, "1:3", "Following"],
    ...heard(31, "1:3", [1, 2, 3], 0.9),
  ));
  const [live] = livesOf(rows);
  const [today, run] = [false, true].map((runs) => replayed(live, follow(runs)));
  const at = T + 30_000;
  assert.deepEqual([before(today, at).showing?.ayah, before(run, at).showing?.ayah], [[1, 1], [1, 2]]);
  assert.equal(before(today, at).since, T + 1000, "it stood there since the live began");
  assert.equal(before(run, at).since, T + 7000, "the third word of the ayah");
  assert.equal(before(today, at).showing?.head, "Stopped", "the engine had said nothing for more than fifteen seconds");
  for (const showings of [today, run]) assert.deepEqual(showings.at(-1)?.ayah, [1, 3], "a hand moves both");
  assert.deepEqual(toldIn(live), [{ at: T + 30_200, ayah: [1, 3], head: "Following" }]);
});

test("two lives of one evening are two", () => {
  assert.equal(livesOf(recordFrom(record([0, "live"], [1, "recites", "yes"], [60, "live"])).rows).length, 2);
});
