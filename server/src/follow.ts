/**
 * The program that hears the reciter, beside the voice server (docs/specs/realtime.md; ADR 0060, which is proposed).
 * It is a trial's. It tells the window it runs in, and nobody else: the service, the phones and the room learn nothing
 * of it, and a live goes on as it would without it. With `--wheel` it also tells the phones of the live, by one word it
 * writes on the reciter in the room (`ear/wheel.ts`), and then every wheel follows him.
 *
 * It is two. **This one has the voice server's key and hears nothing:** it finds the live's room, says whom the ear
 * may take (`ear/who.ts`), and gives what the ear reports to the app's own rules (`:server:rules`). **The ear
 * (`ear/ear.ts`) hears him and has nothing,** not even the key. Between them pass a few words and numbers
 * (`ear/report.ts`), and never sound.
 *
 * `server/follow.sh` starts it, both parts under the system's own lock (`server/ear/lock.sb`): neither may write a
 * file, or reach anything but the voice server. With `--times FILE` the script opens that one file before the lock and
 * hands it to this part alone, which writes down what the rules were told and what they told the wheels: places and
 * their times (`ear/record.ts` reads it).
 */
import { type ChildProcess, spawn } from "node:child_process";
import { writeSync } from "node:fs";
import { homedir, tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { createInterface } from "node:readline";
import { fileURLToPath } from "node:url";
import type { Follow } from "../tracking/albayt-tracking.mjs";
import { earPass } from "./ear/pass.ts";
import { type Span, portionOf } from "./ear/portion.ts";
import { quranIn } from "./ear/quran.ts";
import { type Rule, ayahWord, headOf } from "./ear/record.ts";
import { type Said, type Told, saidBy } from "./ear/report.ts";
import { Reciter, type Whom } from "./ear/who.ts";
import { type Him, Wheel } from "./ear/wheel.ts";
import { type Shown, awayLine, breakLine, clock, differs, lineOf } from "./ear/window.ts";
import { type PlaceSet, placeHeard, placeSet, portionTyped } from "./ear/words.ts";
import { type InRoom, VoiceServer } from "./voice-server.ts";

const need = (name: string): string => {
  const value = process.env[name]?.trim();
  if (!value) {
    console.error(`The program has no ${name}. Start it with server/follow.sh.`);
    process.exit(2);
  }
  return value;
};

/** How long after it was made a room is still seen from its beginning: before anyone but its reciter can be given a voice. */
const BEGINNING_MS = 5000;
const LOOK_EVERY_MS = 1000;
const LONGEST_WAIT_MS = 30_000;

const HERE = dirname(fileURLToPath(import.meta.url));
const port = Number(process.env.VOICE_PORT ?? 7880);
const key = { name: need("LIVEKIT_API_KEY"), secret: need("LIVEKIT_API_SECRET") };
const own = need("EAR");
const voice = new VoiceServer(`http://127.0.0.1:${port}`, key, Date.now);

// The Quran's own counts and the surahs' names, from the verse data the app is built with.
const quran = quranIn(need("QURAN_DB"));
const { surahs, quarters } = quran;
const names = surahs.map(({ name }) => name);
/** A run of words did not pass, so it is on only where it was asked for by name (docs/research/verse-tracking.md). */
const rule: Rule = process.env.RUN === "yes" ? "run" : "today";
const newFollow = (): Follow => quran.follow(rule === "run", Date.now());

// The window.

/** The line of the recitation stays the last one and is written over while only its confidence changes. */
class Window {
  private open = false;
  private since = "";
  private last = "";
  private readonly live = process.stdout.isTTY;

  private write(text: string): void {
    process.stdout.write(text);
  }

  private close(): void {
    if (this.open) this.write("\n");
    this.open = false;
  }

  /** A line of the program's own, for whoever stands at the Mac. */
  say(words: string): void {
    this.close();
    this.write(`${new Date().toTimeString().slice(0, 8)} ${words}\n`);
  }

  /** A new line of the recitation. */
  recitation(words: string): void {
    this.close();
    this.since = clock(new Date());
    this.last = words;
    this.write(`${this.since} ${words}${this.live ? "" : "\n"}`);
    this.open = this.live;
  }

  /** The same line, with what changed in it. Where lines cannot be written over, it is not worth another. */
  again(words: string): void {
    if (this.open && words !== this.last) this.write(`\r\u001b[2K${this.since} ${words}`);
    this.last = words;
  }
}
const window = new Window();
let lastSaid = "";
/** What stays so is said once. */
const saidOnce = (words: string): void => {
  if (words !== lastSaid) window.say(words);
  lastSaid = words;
};

// What is kept of a trial, when it is asked for: places and times.

const TIMES = 3;
const kept = process.env.TIMES === "yes";
const row = (what: string, ...parts: (string | number)[]): void => void (kept && writeSync(TIMES, `${[Date.now(), what, ...parts].join("\t")}\n`));
if (kept) writeSync(TIMES, `${headOf(rule)}\n`);

// The live.

interface Live {
  room: string;
  reciter: Reciter;
  follow: Follow;
  whom: Whom["kind"];
  taken: string | null;
  shown: Shown | null;
  /**
   * The ear is in the room, or on its way. It is there only while somebody else is: to the voice server it is one
   * more person, who would keep an abandoned room open, or, gone again before the reciter came, have it closed on him.
   */
  inside: boolean;
  /** The reciter in the room now, once the service said who he is; and what it last said of the place. */
  him: Him | null;
  set: PlaceSet | null;
  /** The portion he announced was read, or one was typed in this live, which wins. */
  held: boolean;
  wheel: Wheel | null;
  /** The last word of the service that was written down. */
  written: string | null;
}
let live: Live | null = null;
/** The portion the person at the Mac typed. It holds until another is, in every live whose reciter announced none. */
let portion: Span = [];
const wheels = process.env.WHEEL === "yes";
/** The ear died in this live, and the one after it has not begun yet. */
let earless = false;

function show(answer: string): void {
  if (live === null) return;
  const now = JSON.parse(answer) as Shown;
  const { shown } = live;
  // Between two words the engine has no confidence to give, and the last one stands.
  if (now.head === "Following" && now.confidence === null) now.confidence = shown?.confidence ?? null;
  live.shown = now;
  if (live.whom !== "take") return;
  turns(live);
  if (differs(shown, now)) window.recitation(lineOf(now, names));
  else window.again(lineOf(now, names));
}

/** The wheel of every phone, where it is switched on: what a listener may be shown, on the count of the service's. */
function turns({ wheel, him, set, shown }: Live): void {
  if (wheel === null || him === null || set === null || shown === null) return;
  wheel.shows(him, { count: set.count, ayah: shown.ayah, head: earless ? "Stopped" : shown.head });
}

function heard(said: Said): void {
  switch (said.kind) {
    case "ready":
      wait = LOOK_EVERY_MS;
      saidOnce(`The ear is locked in and ready (Tilawa ${said.engine}). ${live === null ? "Begin a live as you do today." : "It goes back to the live."}`);
      ready = true;
      return;
    case "unlocked":
      window.say("The system does not hold the ear: it could write a file or reach another program. Nothing was heard. This ends.");
      return end(3);
    case "in":
      return void tell({ kind: "listen", to: live?.taken ?? null });
    case "out":
      if (said.taken) {
        window.say("Another window of this program hears the live already. This one ends.");
        return end(0);
      }
      if (live !== null) live.inside = false;
      return;
    case "began":
      earless = false;
      if (live === null) return;
      if (said.behind > 0) window.say(`The ear was ${(said.behind / 1000).toFixed(1)} seconds behind. It let go of them and hears from now.`);
      row("began", said.behind);
      return show(live.follow.begins(Date.now()));
    case "sound":
      if (live !== null && live.whom === "take") window.say(said.arrives ? "His voice arrives." : "No sound from him: his microphone is closed, or his phone is away.");
      return;
    case "heard":
      if (live === null || live.whom !== "take") return;
      row("heard", said.sound, said.behind, said.state, placesOf(said.places));
      return show(live.follow.hears(said.state, said.places, Date.now()));
    case "failed":
      saidOnce(said.part === "engine" ? "The engine failed. Another ear is started." : "The ear could not enter the live. Trying again.");
      if (said.part === "room" && live !== null) live.inside = false;
  }
}

function placesOf(places: number[]): string {
  const out: string[] = [];
  for (let at = 0; at < places.length; at += 4) out.push(`${places.slice(at, at + 3).join(":")}:${places[at + 3].toFixed(4)}`);
  return out.join(" ");
}

// The ear.

let ear: ChildProcess | null = null;
/** It said that it is locked in and loaded; before that it is told nothing of a room. */
let ready = false;
let ending = false;
let wait = LOOK_EVERY_MS;

const tell = (what: Told): void => void ear?.stdin?.write(`${JSON.stringify(what)}\n`);

function startTheEar(): void {
  const how = ["--experimental-strip-types", "--disable-warning=ExperimentalWarning", join(HERE, "ear/ear.ts"), own];
  const started = spawn(process.execPath, how, {
    cwd: "/",
    // Nothing of this program's own settings, and so no key. The engine's counts and those of the library under it
    // (ONNX Runtime, which has Microsoft's) are off; and were they on, the lock lets them reach nobody.
    env: { PATH: "/usr/bin:/bin", HOME: homedir(), TMPDIR: tmpdir(), NODE_ENV: "production", TILAWA_TELEMETRY: "0", ORT_DISABLE_TELEMETRY: "1" },
    stdio: ["pipe", "pipe", "pipe"],
  });
  ear = started;
  started.stdin?.on("error", () => {});
  // What its libraries complain of is let go. (Not to /dev/null: the lock has no line for writing even there.)
  started.stderr?.resume();
  createInterface({ input: started.stdout as NodeJS.ReadableStream }).on("line", (line) => {
    // Whatever is not one of the ear's words (its libraries write lines of their own) is not read and not shown.
    const said = saidBy(line);
    if (said !== null && !ending) heard(said);
  });
  started.on("exit", () => {
    if (ending || ear !== started) return;
    ear = null;
    ready = false;
    if (live !== null) live.inside = false;
    earless = live !== null;
    if (live?.whom === "take") turns(live);
    saidOnce("The ear ended. The live goes on without it, and another is started.");
    setTimeout(startTheEar, wait);
    wait = Math.min(wait * 2, LONGEST_WAIT_MS);
  });
}

/** The ear goes into the live's room. */
function enter(live: Live): void {
  live.inside = true;
  tell({ kind: "enter", server: `ws://127.0.0.1:${port}`, pass: earPass(live.room, key) });
}

/** How long the last word may take: whoever pressed Ctrl-C is waiting. */
const LAST_WORD_MS = 1000;

function end(code: number): void {
  if (ending) return;
  ending = true;
  ear?.kill();
  process.stdout.write("\n");
  // Whoever ends it wants the wheel by hand; that it was ended is not a tracking that stopped.
  void Promise.race([live?.wheel?.ends(), new Promise((over) => setTimeout(over, LAST_WORD_MS))]).finally(() => process.exit(code));
}
process.on("SIGINT", () => end(0));
process.on("SIGTERM", () => end(0));

/** Looks once a second at what the voice server has: a live that began or ended, and who may be heard in it. */
async function look(): Promise<void> {
  const rooms = await voice.rooms();
  if (rooms === null) {
    saidOnce("The voice server does not answer. Start it in another window: server/start.sh");
    return;
  }
  const newest = rooms.sort((one, other) => other.madeAt - one.madeAt)[0];
  if (live !== null) {
    const ended = !rooms.some(({ name }) => name === live?.room);
    // One that nobody recites in now gives way to a newer one: a reciter whose phone was lost, and who began again.
    const givesWay = live.taken === null && live.whom !== "break" && newest !== undefined && newest.name !== live.room;
    if (ended || givesWay) {
      window.say(ended ? "The live ended. Waiting for another." : "Another live began. This one is left.");
      lastSaid = "";
      live = null;
      tell({ kind: "leave" });
    }
  }
  if (live === null && newest !== undefined) {
    const fromItsBeginning = Date.now() - newest.madeAt < BEGINNING_MS;
    const wheel = wheels ? new Wheel(newest.name, turnedTo) : null;
    const none = { whom: "wait", taken: null, shown: null, inside: false, him: null, set: null, held: false, written: null } as const;
    live = { ...none, room: newest.name, reciter: new Reciter(fromItsBeginning), follow: newFollow(), wheel };
    row("live");
    holdsTo(live, portion);
    window.say(`A live. Waiting for its reciter.${portion.length === 0 ? ` ${ASKS}` : ` It is held to ${asTyped(portion)}, as before.`}`);
  }
  if (live === null) return;
  const people = await voice.people(live.room);
  if (people === null || live === null) return;
  const said = people.map((one) => ({ ...one, set: placeSet(one.words.set) }));
  const him = said.find(({ set }) => set !== null);
  if (him !== undefined && him.set !== null) announced(live, him);
  const put = him === undefined || him.set === null ? null : putAnew(live, him, him.set);
  // Put in the moments before a break, the place is there before the break holds it; and after one, once he recites.
  if (put !== null && live.whom === "take") puts(live, put);
  follows(live, live.reciter.whom(said.map(({ name, maySpeak, set }) => ({ name, maySpeak, ...(set === null ? {} : { recites: set.reciting }) }))));
  if (put !== null && live.set !== put) puts(live, put);
  if (ready && live.taken !== null && !live.inside) enter(live);
  if (live.inside && people.length === 0) {
    live.inside = false;
    tell({ kind: "leave" });
  }
}

/** The word for every wheel, and once the voice server took it, what they were told. */
async function turnedTo(room: string, who: string, word: string): Promise<boolean> {
  const taken = await voice.write(room, who, "heard", word);
  if (taken) row("said", ...word.split(" ").slice(0, 3));
  return taken;
}

function holdsTo(live: Live, span: Span): void {
  row("held", span.length === 0 ? "-" : asTyped(span));
  live.follow.holdsTo(span, Date.now());
}

/** The portion he announced, once in a live. What is typed in it still wins. */
function announced(live: Live, { words }: InRoom): void {
  const typed = live.held ? null : portionTyped(words.portion);
  const span = typed === null ? null : portionOf(typed, { surahs, quarters });
  if (span === null) return;
  live.held = true;
  holdsTo(live, span);
  window.say(`He announced ${asTyped(span as number[])}, and it is held to that.`);
}

/** Who the reciter is now; and what the service says of the place, when a person put it since. */
function putAnew(live: Live, { name, coming, words }: InRoom, set: PlaceSet): PlaceSet | null {
  live.him = { name, coming };
  const word = `${set.count}\t${ayahWord(set.ayah)}\t${set.reciting ? "reciting" : "break"}`;
  if (word !== live.written) row("set", word);
  live.written = word;
  if (live.set !== null && set.count <= live.set.count) return null;
  // Met in the middle of a live, on the same count: what this program itself heard before it was started again.
  const mine = live.set === null ? placeHeard(words.heard) : null;
  return mine !== null && mine.count === set.count && mine.ayah !== null ? { ...set, ayah: mine.ayah } : set;
}

/** A person's word: the wheel is where they put it, and the engine begins anew from there. */
function puts(live: Live, set: PlaceSet): void {
  live.set = set;
  if (set.ayah === null) return turns(live);
  row("put", ayahWord(set.ayah));
  const answer = live.follow.puts(...set.ayah, Date.now());
  tell({ kind: "again" });
  show(answer);
}

/** An engine that has said nothing for long is known to be quiet by the clock alone. */
function timePasses(): void {
  if (live !== null) show(live.follow.passes(Date.now()));
}

/** What changed in who may be heard, told to the ear, to the rules and to the window. */
function follows(live: Live, whom: Whom): void {
  const before = live.whom;
  live.whom = whom.kind;
  const taken = whom.kind === "take" ? whom.name : null;
  if (taken !== live.taken) {
    live.taken = taken;
    row("recites", taken !== null ? "yes" : "no");
    const answer = live.follow.recites(taken !== null, Date.now());
    tell({ kind: "listen", to: taken });
    if (taken !== null) window.say("The reciter is in. The ear goes in to him, unseen, and nothing of his voice is kept.");
    else show(answer);
  }
  if (whom.kind !== "take") live.wheel?.rests();
  if (whom.kind === before) return;
  const shown = live.shown ?? { head: "Finding", ayah: null, confidence: null, maybe: [], outside: null };
  if (whom.kind === "break") window.recitation(breakLine(shown, names));
  if (whom.kind === "wait") window.recitation(awayLine(shown, names));
  if (whom.kind === "say") window.say("This live began before I did, so I cannot tell who its reciter is. Press Enter while he recites.");
}

const ASKS = "Type the portion he recites and press Enter (67, or 67:1-15, or juz 29, or hizb 57); until then an ayah he quotes from elsewhere moves the place.";
const asTyped = ([from, first, to, last]: number[]): string => `${from}:${first}-${to}:${last}`;

// What is typed at the Mac: a portion; or Enter alone, that he recites now.
createInterface({ input: process.stdin }).on("line", (typed) => {
  if (typed.trim() !== "") {
    const span = portionOf(typed, { surahs, quarters });
    if (span === null) return window.say("That is no portion of the Quran as I read it. For example: 67, or 67:1-15, or juz 29, or hizb 57.");
    portion = span;
    if (live !== null) {
      live.held = true;
      holdsTo(live, span);
    }
    return window.say(span.length === 0 ? "Held to nothing: the whole Quran." : `Held to ${asTyped(span)}. What he quotes from elsewhere is named, and moves nothing.`);
  }
  if (live?.whom !== "say") return;
  const { room, reciter } = live;
  void voice.people(room).then((people) => {
    if (people !== null && !reciter.recitesNow(people)) window.say("More than one may be heard now, so he is not reciting. Press Enter while he recites.");
  });
});

window.say(`Hears a live's reciter and says the ayah here, ${wheels ? "and on the wheel of every phone in the live" : "and nowhere else"}. Ctrl-C ends it.${rule === "run" ? " It also follows a run of words none of which is sure (--run), a rule that did not pass its trial." : ""}${!kept ? "" : " The places and their times are written down, and nothing else."}`);
startTheEar();
for (;;) {
  await look();
  timePasses();
  await new Promise((resolve) => setTimeout(resolve, LOOK_EVERY_MS));
}
