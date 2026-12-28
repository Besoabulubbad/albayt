/**
 * The ear: it sits in a live's room, unseen, takes the reciter's microphone alone, and says which ayah the engine
 * hears (docs/specs/realtime.md, "The program that hears the reciter"). `follow.ts` starts it, inside the system's lock
 * (`server/ear/lock.sb`), tells it where to go and reads what it says.
 *
 * It is the one place on this Mac, beside the voice server, that holds a voice, so it holds nothing else: no key, no
 * file it may write, and no connection but the voice server's. The sound is in memory for as long as it takes to hear
 * it. The engine's own taps of the sound, its evidence and its report to its makers are never asked for.
 *
 *   node ear.ts <the ear's own folder>     the engine and the voice client, installed by follow.sh --setup
 */
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { createInterface } from "node:readline";
import { pathToFileURL } from "node:url";
import { notLocked } from "./lock.ts";
import type { EngineWord, Said, Told } from "./report.ts";

/** What is used of the engine (`@tilawa/core` 3.0.0) and of the voice client (`@livekit/rtc-node` 1.2.4). */
interface Position {
  type: string;
  state: EngineWord;
  observed: { word: { surah: number; ayah: number; word: number }; confidence: number }[];
}
interface Session {
  subscribe(listener: (event: Position) => void): () => void;
  pushAudio(samples: Float32Array, rate: number): Promise<unknown>;
  dispose(): void;
}
interface Publication {
  kind?: number;
  source?: number;
  subscribed: boolean;
  setSubscribed(on: boolean): void;
}
interface Person {
  identity: string;
  trackPublications: Map<string, Publication>;
}
interface Sound {
  getReader(): { read(): Promise<{ done: boolean; value?: { data: Int16Array } }>; cancel(): Promise<void> };
}

const RATE = 16_000;
/** The engine is given a tenth of a second at a time, as in the trial. */
const TENTH = RATE / 10;
/** Further behind than this, what waits is let go and it begins from the present: an old ayah is a wrong one. */
const FURTHEST_BEHIND_MS = 3000;
/** No sound for this long, and the reciter's microphone is closed or he is away. */
const SILENT_AFTER_MS = 2000;

const say = (what: Said): void => void process.stdout.write(`${JSON.stringify(what)}\n`);

const own = process.argv[2];
if (own === undefined) throw new Error("the ear is started by server/follow.sh");
const open = await notLocked(own);
if (open.length > 0) {
  say({ kind: "unlocked" });
  process.exit(3);
}

const installed = (file: string): Promise<Record<string, never>> =>
  import(pathToFileURL(join(own, "node_modules", file)).href) as Promise<Record<string, never>>;
const { createTilawa } = (await installed("@tilawa/core/dist/node.js")) as unknown as {
  createTilawa(options: { modelDir: string; telemetry: false; threads: number }): Promise<{ startFreeRecitation(): Session }>;
};
const { AudioStream, DisconnectReason, Room, RoomEvent, TrackKind, TrackSource } = (await installed("@livekit/rtc-node/dist/index.js")) as unknown as {
  AudioStream: new (track: unknown, rate: number, channels: number) => Sound;
  DisconnectReason: { DUPLICATE_IDENTITY: number };
  RoomEvent: Record<"TrackPublished" | "TrackSubscribed" | "Disconnected", string>;
  TrackKind: { KIND_AUDIO: number };
  TrackSource: { SOURCE_MICROPHONE: number };
  Room: new () => {
    remoteParticipants: Map<string, Person>;
    on(event: string, act: (...what: never[]) => void): void;
    connect(server: string, pass: string, how: { autoSubscribe: boolean; dynacast: boolean }): Promise<void>;
    disconnect(): Promise<void>;
  };
};
const engine = await createTilawa({ modelDir: join(own, "model"), telemetry: false, threads: 1 });
const version = (JSON.parse(readFileSync(join(own, "node_modules/@tilawa/core/package.json"), "utf8")) as { version: string }).version;

/** One stretch of listening: from when the reciter is listened to until he is not. Nothing of it outlives it. */
class Listening {
  private session: Session = this.begin(0);
  private waiting: Float32Array[] = [];
  private tenth = new Float32Array(TENTH);
  private filled = 0;
  private busy = false;
  private given = 0;
  private over = false;
  last = 0;

  private begin(behind: number): Session {
    const session = engine.startFreeRecitation();
    session.subscribe((event) => {
      if (event.type !== "position" || this.over || session !== this.session) return;
      const places = event.observed.flatMap(({ word, confidence }) => [word.surah, word.ayah, word.word, confidence]);
      say({ kind: "heard", sound: Math.round(this.given), behind: this.behind, state: event.state, places });
    });
    say({ kind: "began", behind });
    return session;
  }

  private get behind(): number {
    return (this.waiting.length * 1000) / 10;
  }

  hear(samples: Int16Array): void {
    this.last = performance.now();
    for (const sample of samples) {
      this.tenth[this.filled] = sample / 32768;
      this.filled += 1;
      if (this.filled < TENTH) continue;
      this.waiting.push(this.tenth);
      this.tenth = new Float32Array(TENTH);
      this.filled = 0;
    }
    if (!this.busy) void this.give();
  }

  private async give(): Promise<void> {
    this.busy = true;
    try {
      while (!this.over && this.waiting.length > 0) {
        if (this.behind > FURTHEST_BEHIND_MS) {
          const { behind } = this;
          this.waiting = [];
          this.session.dispose();
          this.session = this.begin(behind);
          return;
        }
        const next = this.waiting.shift() as Float32Array;
        this.given += (next.length * 1000) / RATE;
        await this.session.pushAudio(next, RATE);
      }
    } catch {
      // Stopped in the middle of a push it is no failure; otherwise the engine is of no more use, and follow.ts
      // starts another ear.
      if (this.over) return;
      say({ kind: "failed", part: "engine" });
      process.exit(4);
    } finally {
      this.busy = false;
    }
  }

  /** The engine begins anew, and what waited for the one before is let go. */
  again(): void {
    this.waiting = [];
    this.session.dispose();
    this.session = this.begin(0);
  }

  end(): void {
    this.over = true;
    this.waiting = [];
    this.tenth = new Float32Array(0);
    this.session.dispose();
  }
}

let to: string | null = null;
let listening: Listening | null = null;
/** The room the ear is in, and whether its connection stands. */
const now: { room: InstanceType<typeof Room> | null; stands: boolean } = { room: null, stands: false };
let arrives = false;

const isMicrophone = (publication: Publication): boolean =>
  publication.kind === TrackKind.KIND_AUDIO && publication.source === TrackSource.SOURCE_MICROPHONE;

/**
 * His microphone is asked for, and everybody else's is not: the room hands over nothing that was not asked for. It is
 * asked for once the connection stands and not before: asked for while it is being made, his sound came seconds late in
 * six joins of nine, and in two of them not at all (docs/research/verse-tracking.md, part 7).
 */
function ask(person: Person): void {
  if (!now.stands) return;
  for (const publication of person.trackPublications.values()) {
    const wanted = person.identity === to && isMicrophone(publication);
    if (wanted !== publication.subscribed) publication.setSubscribed(wanted);
  }
}

async function take(track: unknown, from: string): Promise<void> {
  const mine = listening;
  try {
    const reader = new AudioStream(track, RATE, 1).getReader();
    for (;;) {
      const { done, value } = await reader.read();
      if (done || value === undefined || mine === null || mine !== listening || from !== to) break;
      mine.hear(value.data);
    }
    await reader.cancel();
  } catch {
    // He left in the very moment his sound was taken: there is no more of it, and his next one is asked for anew.
  }
}

/** A person put the place: with the same reciter, and nothing known of what was heard before. */
function again(): void {
  listening?.again();
}

function listenTo(who: string | null): void {
  if (who === to) return;
  to = who;
  listening?.end();
  listening = who === null ? null : new Listening();
  arrives = false;
  for (const person of now.room?.remoteParticipants.values() ?? []) ask(person);
}

async function enter(server: string, pass: string): Promise<void> {
  const entered = new Room();
  now.room = entered;
  now.stands = false;
  entered.on(RoomEvent.TrackPublished, (_: Publication, person: Person) => ask(person));
  entered.on(RoomEvent.TrackSubscribed, (track: unknown, publication: Publication, person: Person) => {
    // Asked for by nobody else, and checked all the same.
    if (person.identity === to && isMicrophone(publication)) void take(track, person.identity);
    else publication.setSubscribed(false);
  });
  entered.on(RoomEvent.Disconnected, (why: number) => {
    if (now.room !== entered) return;
    now.room = null;
    say({ kind: "out", taken: why === DisconnectReason.DUPLICATE_IDENTITY });
  });
  try {
    await entered.connect(server, pass, { autoSubscribe: false, dynacast: false });
    if (now.room !== entered) return await entered.disconnect();
    now.stands = true;
    say({ kind: "in" });
    for (const person of entered.remoteParticipants.values()) ask(person);
  } catch {
    if (now.room !== entered) return;
    now.room = null;
    say({ kind: "failed", part: "room" });
  }
}

setInterval(() => {
  const does = listening !== null && listening.last > 0 && performance.now() - listening.last < SILENT_AFTER_MS;
  if (does !== arrives) say({ kind: "sound", arrives: does });
  arrives = does;
}, 250);

say({ kind: "ready", engine: version });
for await (const line of createInterface({ input: process.stdin })) {
  const told = JSON.parse(line) as Told;
  // Not waited for: a break, or a leave, that comes while it is still connecting is heeded at once.
  if (told.kind === "enter") void enter(told.server, told.pass);
  else if (told.kind === "listen") listenTo(told.to);
  else if (told.kind === "again") again();
  else {
    listenTo(null);
    const left = now.room;
    now.room = null;
    await left?.disconnect();
  }
}
process.exit(0);
