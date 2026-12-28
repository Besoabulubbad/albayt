/** What the program that hears the reciter says to the phones, and when, with no voice server and a clock of its own. */
import assert from "node:assert/strict";
import { test } from "node:test";
import { type Him, Wheel } from "../src/ear/wheel.ts";
import { type Heard, SAID_EVERY_MS, placeHeard, placeSet, portionTyped } from "../src/ear/words.ts";

const him: Him = { name: "him", coming: "one" };
const at = (ayah: number, head = "Following", count = 3): Heard => ({ count, ayah: [67, ayah], head });

function trial() {
  const said: { who: string; word: string }[] = [];
  const clock = { now: 1_700_000_000_000 };
  const voice = { takes: true, waits: Promise.resolve() };
  const write = async (_: string, who: string, word: string): Promise<boolean> => {
    said.push({ who, word });
    await voice.waits;
    return voice.takes;
  };
  const wheel = new Wheel("a room", write, () => clock.now);
  const settled = (): Promise<void> => new Promise((over) => setImmediate(over));
  const words = (): string[] => said.map(({ word }) => word.split(" ").slice(0, 3).join(" "));
  return { said, clock, voice, wheel, settled, words };
}

test("it is said when the ayah or the head changed, and again when it is due", async () => {
  const { clock, wheel, settled, words, said } = trial();
  for (const each of [at(1), at(1), at(1, "Unsure"), at(2)]) {
    wheel.shows(him, each);
    await settled();
  }
  assert.deepEqual(words(), ["3 67:1 Following", "3 67:1 Unsure", "3 67:2 Following"]);
  clock.now += SAID_EVERY_MS - 1;
  wheel.shows(him, at(2));
  await settled();
  assert.equal(said.length, 3);
  clock.now += 1;
  wheel.shows(him, at(2));
  await settled();
  assert.deepEqual(words().slice(3), ["3 67:2 Following"]);
  const numbers = said.map(({ word }) => Number(word.split(" ")[3]));
  assert.deepEqual(numbers, [...numbers].sort((one, other) => one - other));
  assert.equal(new Set(numbers).size, numbers.length, "it rises each time");
});

test("what was overtaken while one was on its way is not said, and what was not taken is said again", async () => {
  const { voice, wheel, settled, words } = trial();
  let arrive = (): void => {};
  voice.waits = new Promise((over) => {
    arrive = over;
  });
  for (const ayah of [1, 2, 3, 4]) wheel.shows(him, at(ayah));
  await settled();
  assert.deepEqual(words(), ["3 67:1 Following"]);
  arrive();
  await settled();
  assert.deepEqual(words(), ["3 67:1 Following", "3 67:4 Following"]);
  voice.takes = false;
  wheel.shows(him, at(5));
  await settled();
  voice.takes = true;
  wheel.shows(him, at(5));
  await settled();
  assert.deepEqual(words().slice(2), ["3 67:5 Following", "3 67:5 Following"]);
});

test("a person's word, his coming back and the end of a break are told at once, though the ayah is the same", async () => {
  const { wheel, settled, words } = trial();
  wheel.shows(him, at(1));
  await settled();
  wheel.shows(him, at(1, "Following", 4));
  await settled();
  wheel.shows({ ...him, coming: "two" }, at(1, "Following", 4));
  await settled();
  wheel.rests();
  wheel.shows({ ...him, coming: "two" }, at(1, "Following", 4));
  await settled();
  assert.deepEqual(words(), ["3 67:1 Following", "4 67:1 Following", "4 67:1 Following", "4 67:1 Following"]);
});

test("ended by a person's hand it leaves the wheel by hand, also in a break; and says nothing if it never did", async () => {
  const { wheel, settled, words } = trial();
  wheel.shows(him, at(7));
  await settled();
  wheel.rests();
  await wheel.ends();
  assert.deepEqual(words(), ["3 67:7 Following", "3 67:7 ByHand"]);
  const never = trial();
  await never.wheel.ends();
  assert.deepEqual(never.words(), []);
});

test("the words are read whole or not at all, and the portion as it would be typed", () => {
  assert.deepEqual(placeSet("8 67:5 reciting 214"), { count: 8, ayah: [67, 5], reciting: true });
  assert.deepEqual(placeSet("0 - break 2"), { count: 0, ayah: null, reciting: false });
  assert.deepEqual(placeHeard("8 67:6 Following 41"), { count: 8, ayah: [67, 6] });
  for (const word of [undefined, "", "8 67:5", "8 115:1 reciting 2"]) assert.equal(placeSet(word), null);
  assert.deepEqual(
    ["Surah 67", "Juz 29", "Hizb 57", "Range 67:1 67:15", "Page 5", undefined].map(portionTyped),
    ["67", "juz 29", "hizb 57", "67:1-67:15", null, null],
  );
});
