/**
 * Reads the record of a live that was followed (`server/follow.sh --times FILE`) and says what the wheel was each time
 * a person put it right, by the rule that was on and by the other one. Started by `server/record.sh FILE`. It reads
 * the file and the verse data, and writes nothing.
 */
import { readFileSync } from "node:fs";
import { quranIn } from "./ear/quran.ts";
import { type Hand, type Row, type Rule, RULES, type Showing, type Verdict, Way, ayahWord, before, handsOf, livesOf, recordFrom, replayed, toldIn, verdictOf } from "./ear/record.ts";

const [file] = process.argv.slice(2);
const quran = quranIn(process.env.QURAN_DB as string);
const way = new Way(quran.surahs.map(({ ayahs }) => ayahs), quran.words);
const { rule, rows } = recordFrom(readFileSync(file, "utf8"));
const NAMES: Record<Rule, string> = { today: "sure words only", run: "with a run of words" };
const other = RULES.find((one) => one !== rule) as Rule;

const clock = (at: number): string => new Date(at).toTimeString().slice(0, 8);
const seconds = (ms: number): string => `${(ms / 1000).toFixed(1)} s`;
const ayahs = (by: number): string => `${by} ${by === 1 ? "ayah" : "ayahs"}`;

/** One hand against one rule: what the wheel was, and how long it had been so. */
interface Mark {
  verdict: Verdict;
  stood: number;
  shown: Showing | null;
}

function markOf(hand: Hand, showings: Showing[]): Mark {
  const { showing, since } = before(showings, hand.at);
  return { verdict: verdictOf(showing?.ayah ?? null, hand, way), stood: hand.at - since, shown: showing };
}

function said({ verdict, stood, shown }: Mark): string {
  const on = `on ${ayahWord(shown?.ayah ?? null)} for ${seconds(stood)}`;
  switch (verdict.kind) {
    case "there":
      return `there already, for ${seconds(stood)}`;
    case "nothing":
      return "nothing shown yet";
    case "jump":
      return `${on}; he went elsewhere himself`;
    case "ahead":
      return `${on}, ahead by ${ayahs(verdict.by)}`;
    default:
      return `${on}, ${verdict.kind === "wrong" ? "WRONG" : "behind"} by ${ayahs(verdict.by)}`;
  }
}

const KINDS: [Verdict["kind"], string][] = [
  ["there", "there already"],
  ["behind", "behind him"],
  ["wrong", "wrong"],
  ["ahead", "ahead: wrong, or he went back himself"],
  ["jump", "he went elsewhere himself"],
  ["nothing", "nothing shown yet"],
];

function sum(marks: Mark[], showings: Showing[], hands: Hand[]): string[] {
  const lines = KINDS.flatMap(([kind, name]) => {
    const of = marks.filter(({ verdict }) => verdict.kind === kind);
    if (of.length === 0) return [];
    const stood = of.map((mark) => mark.stood).sort((one, two) => one - two);
    const long = kind === "nothing" ? "" : `, the middle one for ${seconds(stood[Math.floor(stood.length / 2)])}, the longest ${seconds(stood[stood.length - 1])}`;
    return [`    ${String(of.length).padStart(3)}  ${name}${long}`];
  });
  const known = new Set(hands.map(({ ayah }) => ayahWord(ayah)));
  const unknown = showings.filter(({ ayah }, at) => ayah !== null && ayahWord(ayah) !== ayahWord(showings[at - 1]?.ayah ?? null) && !known.has(ayahWord(ayah)));
  return [...lines, `    ${String(unknown.length).padStart(3)}  ayahs shown that no hand spoke of: not known`];
}

/** How late an ayah came after somebody pressed that it begins. Only a press says when one began; a hand does not. */
function late(live: Row[], showings: Showing[]): string[] {
  const presses = live.filter(({ what }) => what === "press");
  if (presses.length === 0) return [];
  const came = presses.map(({ at, parts }, index) => {
    const until = presses[index + 1]?.at ?? Infinity;
    if (ayahWord(before(showings, at).showing?.ayah ?? null) === parts[0]) return 0;
    const first = showings.find((showing) => showing.at >= at && showing.at < until && ayahWord(showing.ayah) === parts[0]);
    return first === undefined ? null : first.at - at;
  });
  const delays = came.filter((one): one is number => one !== null).sort((one, two) => one - two);
  const half = delays.length === 0 ? "" : `, the middle one after ${seconds(delays[Math.floor(delays.length / 2)])}, the latest ${seconds(delays[delays.length - 1])}`;
  return [`    ${String(delays.length).padStart(3)}  of the ${presses.length} ayahs pressed for came before the next press${half}`];
}

console.log(`The rule that was on: ${NAMES[rule]}. Beside it is what the other would have shown, told the same.`);
for (const live of livesOf(rows)) {
  const [first, last] = [live[0].at, live[live.length - 1].at];
  const held = live.filter(({ what }) => what === "held").at(-1)?.parts[0] ?? "-";
  console.log(`\nA live from ${clock(first)} to ${clock(last)}, ${held === "-" ? "held to no portion" : `held to ${held}`}.`);
  const hands = handsOf(live);
  const showings = Object.fromEntries(RULES.map((one) => [one, replayed(live, (at) => quran.follow(one === "run", at))])) as Record<Rule, Showing[]>;
  const told = toldIn(live);
  const same = told.filter(({ at, ayah }) => {
    // Said a moment after it was shown: what stood then or in the second before is what was said.
    const stood = showings[rule].filter((showing) => showing.at <= at).slice(-3);
    return stood.some((showing) => ayahWord(showing.ayah) === ayahWord(ayah));
  });
  if (told.length > 0) console.log(`The wheels were told ${told.length} times, and following it again gives the same ayah in ${same.length} of them.`);
  const marks = Object.fromEntries(RULES.map((one) => [one, hands.map((hand) => markOf(hand, showings[one]))])) as Record<Rule, Mark[]>;
  if (hands.length === 0) console.log("No hand moved the wheel, so nothing is known of how right it was.");
  hands.forEach((hand, index) => {
    console.log(`  ${clock(hand.at)}  put on ${ayahWord(hand.ayah)}`);
    for (const one of [rule, other]) console.log(`    ${NAMES[one].padEnd(20)} ${said(marks[one][index])}`);
  });
  for (const one of [rule, other]) {
    console.log(`  ${NAMES[one]}${one === rule ? ", which was on" : ""}`);
    for (const line of [...sum(marks[one], showings[one], hands), ...late(live, showings[one])]) console.log(line);
  }
}
console.log(`\nA hand comes where the rule that was on failed, so the other one looks better here than it is.
Between two hands nothing is known: an ayah nobody put right is not thereby right.`);
