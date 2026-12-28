/**
 * The program that hears the reciter, beside the voice server (docs/specs/realtime.md; ADR 0060, which is proposed).
 * It is a trial's: it tells nobody but the window it runs in. The service, the phones and the room learn nothing of
 * it, and a live goes on as it would without it.
 *
 * It is two. **This one has the voice server's key and hears nothing:** it finds the live's room, says whom the ear
 * may take (`ear/who.ts`), and gives what the ear reports to the app's own rules (`:server:rules`). **The ear
 * (`ear/ear.ts`) hears him and has nothing,** not even the key. Between them pass a few words and numbers
 * (`ear/report.ts`), and never sound.
 *
 * `server/follow.sh` starts it, both parts under the system's own lock (`server/ear/lock.sb`): neither may write a
 * file, or reach anything but the voice server. With `--times FILE` the script opens that one file before the lock and
 * hands it to this part alone, which writes down the places the ear reported and their times.
 */
import { type ChildProcess, spawn } from "node:child_process";
import { writeSync } from "node:fs";
import { homedir, tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { createInterface } from "node:readline";
import { DatabaseSync } from "node:sqlite";
import { fileURLToPath } from "node:url";
import { Follow, readAlike } from "../tracking/albayt-tracking.mjs";
import { earPass } from "./ear/pass.ts";
import { type Mushaf, type Span, portionOf } from "./ear/portion.ts";
import { type Said, type Told, saidBy } from "./ear/report.ts";
import { Reciter, type Whom } from "./ear/who.ts";
import { type Shown, awayLine, breakLine, clock, differs, lineOf } from "./ear/window.ts";
import { VoiceServer } from "./voice-server.ts";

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
const quran = new DatabaseSync(need("QURAN_DB"), { readOnly: true });
const surahs = quran.prepare("SELECT name, ayahs FROM surah ORDER BY number").all() as { name: string; ayahs: number }[];
const words = quran.prepare("SELECT SUM(is_end = 0) AS words FROM word GROUP BY surah, ayah ORDER BY surah, ayah").all() as { words: number }[];
const texts = quran.prepare("SELECT text FROM word WHERE is_end = 0 ORDER BY surah, ayah, position").all() as { text: string }[];
const quarters = quran.prepare("SELECT surah, ayah FROM quarter ORDER BY number").all() as Mushaf["quarters"];
quran.close();
const names = surahs.map(({ name }) => name);
const alike = readAlike(texts.map(({ text }) => text));
const newFollow = (): Follow => new Follow(surahs.map(({ ayahs }) => ayahs), words.map((ayah) => ayah.words), alike, Date.now());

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
const row = (...parts: (string | number)[]): void => void (kept && writeSync(TIMES, `${parts.join("\t")}\n`));
if (kept) row("# milliseconds", "of sound", "behind", "state", "surah:ayah:word:confidence");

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
}
let live: Live | null = null;
/** The portion the person at the Mac typed. It holds until another is. */
let portion: Span = [];

function show(answer: string): void {
  if (live === null) return;
  const now = JSON.parse(answer) as Shown;
  const { shown } = live;
  // Between two words the engine has no confidence to give, and the last one stands.
  if (now.head === "Following" && now.confidence === null) now.confidence = shown?.confidence ?? null;
  live.shown = now;
  if (live.whom !== "take") return;
  if (differs(shown, now)) window.recitation(lineOf(now, names));
  else window.again(lineOf(now, names));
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
      if (live === null) return;
      if (said.behind > 0) window.say(`The ear was ${(said.behind / 1000).toFixed(1)} seconds behind. It let go of them and hears from now.`);
      return show(live.follow.begins(Date.now()));
    case "sound":
      if (live !== null && live.whom === "take") window.say(said.arrives ? "His voice arrives." : "No sound from him: his microphone is closed, or his phone is away.");
      return;
    case "heard":
      if (live === null || live.whom !== "take") return;
      row(Date.now(), said.sound, said.behind, said.state, placesOf(said.places));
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

function end(code: number): void {
  if (ending) return;
  ending = true;
  ear?.kill();
  process.stdout.write("\n");
  process.exit(code);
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
    live = { room: newest.name, reciter: new Reciter(fromItsBeginning), follow: newFollow(), whom: "wait", taken: null, shown: null, inside: false };
    live.follow.holdsTo(portion, Date.now());
    window.say(`A live. Waiting for its reciter.${portion.length === 0 ? ` ${ASKS}` : ` It is held to ${asTyped(portion)}, as before.`}`);
  }
  if (live === null) return;
  const people = await voice.people(live.room);
  if (people === null || live === null) return;
  follows(live, live.reciter.whom(people));
  if (ready && live.taken !== null && !live.inside) enter(live);
  if (live.inside && people.length === 0) {
    live.inside = false;
    tell({ kind: "leave" });
  }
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
    const answer = live.follow.recites(taken !== null, Date.now());
    tell({ kind: "listen", to: taken });
    if (taken !== null) window.say("The reciter is in. The ear goes in to him, unseen, and nothing of his voice is kept.");
    else show(answer);
  }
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
    live?.follow.holdsTo(span, Date.now());
    return window.say(span.length === 0 ? "Held to nothing: the whole Quran." : `Held to ${asTyped(span)}. What he quotes from elsewhere is named, and moves nothing.`);
  }
  if (live?.whom !== "say") return;
  const { room, reciter } = live;
  void voice.people(room).then((people) => {
    if (people !== null && !reciter.recitesNow(people)) window.say("More than one may be heard now, so he is not reciting. Press Enter while he recites.");
  });
});

window.say(`Hears a live's reciter and says the ayah here, and nowhere else. Ctrl-C ends it.${!kept ? "" : " The places and their times are written down, and nothing else."}`);
startTheEar();
for (;;) {
  await look();
  timePasses();
  await new Promise((resolve) => setTimeout(resolve, LOOK_EVERY_MS));
}
