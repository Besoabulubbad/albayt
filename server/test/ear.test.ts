/** What the program that hears the reciter goes by, with no voice server, no engine and no sound. */
import assert from "node:assert/strict";
import { readFileSync, readdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";
import { saidBy } from "../src/ear/report.ts";
import { type Mushaf, portionOf } from "../src/ear/portion.ts";
import { type InRoom, whomToHear } from "../src/ear/who.ts";
import { type Shown, awayLine, breakLine, differs, lineOf } from "../src/ear/window.ts";

/** A room of these people. The one called "him" came in with the reciter's pass. */
const room = (speak: string[], listen: string[] = []): InRoom[] => [
  ...speak.map((name) => ({ name, maySpeak: true, recites: name === "him" })),
  ...listen.map((name) => ({ name, maySpeak: false, recites: name === "him" })),
];

test("the reciter is known by his pass alone, and is heard while nobody else may be", () => {
  assert.deepEqual(whomToHear([]), { kind: "wait" });
  assert.deepEqual(whomToHear(room([], ["a listener"])), { kind: "wait" });
  assert.deepEqual(whomToHear(room(["him"], ["a listener", "a guest"])), { kind: "take", name: "him" });
  assert.deepEqual(whomToHear(room([], ["him", "a listener"])), { kind: "wait" });
});

test("where anybody else may be heard it is a break: nobody is taken, whoever came first", () => {
  assert.deepEqual(whomToHear(room(["him", "a guest"])), { kind: "break" }, "also not him");
  assert.deepEqual(whomToHear(room(["a guest", "him"])), { kind: "break" });
  assert.deepEqual(whomToHear(room(["a guest"], ["a listener"])), { kind: "break" }, "alone: he is away, or not back yet in a room made again");
  assert.deepEqual(whomToHear(room(["a guest", "another"])), { kind: "break" });
});

test("a break in which he gave nobody the microphone is one by the service's word on him, and by nobody else's", () => {
  const him = (set?: { reciting: boolean } | null, maySpeak = true): InRoom => ({ name: "him", maySpeak, recites: true, set });
  const guest: InRoom = { name: "a guest", maySpeak: true, recites: false, set: { reciting: true } };
  assert.deepEqual(whomToHear([him({ reciting: true })]), { kind: "take", name: "him" });
  assert.deepEqual(whomToHear([him({ reciting: false })]), { kind: "break" });
  assert.deepEqual(whomToHear([him(null)]), { kind: "take", name: "him" }, "a service that does not say it yet");
  assert.deepEqual(whomToHear([him({ reciting: true }, false)]), { kind: "wait" });
  assert.deepEqual(whomToHear([guest, him({ reciting: true })]), { kind: "break" }, "until the guest's leave is gone");
  assert.deepEqual(whomToHear([guest]), { kind: "break" }, "the word makes nobody the reciter");
});

test("the ear can say a few words and numbers, and a line of anything else is dropped", () => {
  const report = { kind: "heard", sound: 4400, behind: 0, state: "locked", places: [77, 1, 2, 0.93] };
  assert.deepEqual(saidBy(JSON.stringify(report)), report);
  assert.deepEqual(saidBy(JSON.stringify({ ...report, pcm: "UklGRg==", note: "more" })), report, "nothing rides along");
  const refused = [
    { ...report, state: "UklGRg==" },
    { ...report, places: [77, 1, 2] },
    { ...report, places: [77, 1, 2, "0.93"] },
    { ...report, places: Array.from({ length: 160 }, () => 1) },
    { ...report, sound: null },
    { kind: "ready", engine: "UklGRgAAAAAAAAAA" },
    { kind: "failed", part: "his voice" },
    { kind: "sound", arrives: "yes" },
    { kind: "voice", data: [1, 2, 3] },
    [1, 2, 3],
    null,
  ];
  for (const one of refused) assert.equal(saidBy(JSON.stringify(one)), null, JSON.stringify(one));
  assert.equal(saidBy("a line of a library's own"), null);
  assert.equal(saidBy(JSON.stringify({ ...report, more: "x".repeat(5000) })), null);
});

test("the engine's report to its makers, its evidence and its tap of the sound are named nowhere", () => {
  const src = join(dirname(fileURLToPath(import.meta.url)), "../src");
  const files = readdirSync(src, { recursive: true, encoding: "utf8" }).filter((file) => file.endsWith(".ts"));
  assert.ok(files.includes(join("ear", "ear.ts")));
  for (const file of files) {
    const text = readFileSync(join(src, file), "utf8");
    // Its parts that hold sound, or that send: `@tilawa/core/report`, `recordEvidence`, `evidence()`, `onAudio()`.
    assert.doesNotMatch(text, /core\/(dist\/)?report|recordEvidence|\.evidence\(|onAudio\(|startMemorization/, file);
  }
});

const names = ["الفاتحة", "البقرة"];
const shown = (more: Partial<Shown>): Shown => ({ head: "Following", ayah: [2, 143], confidence: 0.934, maybe: [], outside: null, ...more });

test("the window says the ayah, how sure it is, and what is held when it is not", () => {
  assert.equal(lineOf(shown({}), names), "يتبع القارئ ، البقرة ١٤٣ ، ثقة ٩٣٪");
  assert.equal(lineOf(shown({ head: "Unsure" }), names), "نتأكد من الموضع ، نبقى على البقرة ١٤٣");
  assert.equal(
    lineOf(shown({ head: "Unsure", maybe: [[2, 144], [1, 3]] }), names),
    "نتأكد من الموضع ، نبقى على البقرة ١٤٣ ، ربما البقرة ١٤٤ أو الفاتحة ٣",
  );
  assert.equal(
    lineOf(shown({ head: "Unsure", outside: [1, 5] }), names),
    "نتأكد من الموضع ، نبقى على البقرة ١٤٣ ، سمعنا من خارج النطاق الفاتحة ٥",
  );
  assert.equal(lineOf(shown({ head: "Unsure", ayah: null }), names), "نتأكد من الموضع ، لا آية بعد");
  assert.equal(lineOf(shown({ head: "Stopped" }), names), "التتبّع متوقف ، آخر آية البقرة ١٤٣");
  assert.equal(lineOf(shown({ head: "Finding", ayah: null }), names), "يستمع ليجد الموضع");
  assert.equal(breakLine(shown({}), names), "استراحة ، لا نسمع أحدًا ، نبقى على البقرة ١٤٣");
  assert.equal(awayLine(shown({ ayah: null }), names), "القارئ ليس في البث");
});

/** A Mushaf of three surahs and three hizbs, made for the test. */
const mushaf: Mushaf = {
  surahs: [{ name: "الفاتحة", ayahs: 7 }, { name: "البقرة", ayahs: 286 }, { name: "آل عمران", ayahs: 200 }],
  quarters: [[1, 1], [2, 26], [2, 44], [2, 60], [2, 75], [2, 92], [2, 106], [2, 124], [3, 1], [3, 33], [3, 75], [3, 93]].map(([surah, ayah]) => ({ surah, ayah })),
};

test("the portion is typed as it is said, and what is none is refused", () => {
  const same: [string[], number[]][] = [
    [["2", "٢", "surah 2", "سورة البقرة", "البقرة", " البقره "], [2, 1, 2, 286]],
    [["آل عمران", "ال عمران"], [3, 1, 3, 200]],
    [["2:255-2:257", "2:255-257", "٢:٢٥٥ - ٢٥٧"], [2, 255, 2, 257]],
    [["1:1-2:5"], [1, 1, 2, 5]],
    [["hizb 1", "حزب ١", "الحزب 1"], [1, 1, 2, 74]],
    [["hizb 2"], [2, 75, 2, 286]],
    [["juz 1", "الجزء ١", "جزء 1"], [1, 1, 2, 286]],
    [["hizb 3"], [3, 1, 3, 200]],
    [["all", "القرآن كله"], []],
  ];
  for (const [typed, span] of same) for (const one of typed) assert.deepEqual(portionOf(one, mushaf), span, one);
  for (const none of ["4", "0", "2:287-2:288", "2:5-2:1", "2:5-1:1", "hizb 4", "juz 0", "hizb 0", "مريم", "hello", "2:"]) assert.equal(portionOf(none, mushaf), null, none);
});

test("a line is new when the ayah or the state is, and not when only the confidence is", () => {
  assert.equal(differs(null, shown({})), true);
  assert.equal(differs(shown({}), shown({ confidence: 0.6 })), false);
  assert.equal(differs(shown({}), shown({ ayah: [2, 144] })), true);
  assert.equal(differs(shown({}), shown({ head: "Unsure" })), true);
});
