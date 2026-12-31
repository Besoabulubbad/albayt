/**
 * A live over the real functions in the Firebase emulator suite, with the voice server of this Mac and the program
 * between them (ADR 0059), all three real: what a test of a whole live (`live.test.ts`) and the reciter's side of a
 * drive (`reciter.ts`) both stand on. Every pass is `voicePass`'s and every order is written by a live's own ask.
 */
import assert from "node:assert/strict";
import { type ChildProcess, spawn } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { type Person, call, did, empty, member, put, refusal } from "../../firebase/functions/emulator/world.ts";
import { Phone, SOCKET, identity, key, now, sleep } from "./world.ts";

const HERE = new URL(".", import.meta.url).pathname;
const kept = mkdtempSync(join(tmpdir(), "albayt-voice-"));
let program: ChildProcess;
let output = "";

/** An empty house with one owner, who recites, and the program beside the voice server, which has said it is there. */
export async function house(): Promise<Person> {
  await open("live-top@example.com");
  return member({ email: "live-top@example.com" });
}

/** The same with nobody in it yet: whoever signs in with [owner]'s address is its owner, on whichever phone. */
export async function open(owner: string): Promise<void> {
  await empty();
  await put("private/owners", { top: owner, others: [] });
  await programBegins();
}

/** The program beside the voice server is started, and has said since then that it and the voice server are there. */
export async function programBegins(): Promise<void> {
  const word = /^VOICE_PROGRAM_WORD=(.+)$/m.exec(readFileSync(".secret.local", "utf8"))?.[1] as string;
  const env = {
    PATH: process.env.PATH,
    FIREBASE_PROJECT: "demo-albayt",
    FIREBASE_API_KEY: "made-up",
    VOICE_FUNCTIONS: "http://127.0.0.1:5101/demo-albayt/europe-west1",
    VOICE_EMULATORS: "yes",
    VOICE_PROGRAM_WORD: word,
    VOICE_SERVER: SOCKET.replace(/^ws/, "http"),
    VOICE_KEPT: kept,
    LIVEKIT_API_KEY: key().name,
    LIVEKIT_API_SECRET: key().secret,
  };
  program = spawn("node", ["--experimental-strip-types", "--disable-warning=ExperimentalWarning", join(HERE, "../../server/src/main.ts")], { env });
  const from = output.length;
  for (const stream of [program.stdout, program.stderr]) stream?.on("data", (data) => (output += String(data)));
  const began = now();
  const said = () => output.slice(from).includes("The service knows that the voice server is there.");
  while (!said() || !((await call("trialVoice", null, { ask: "there" })).result as unknown as { there: boolean }).there) {
    assert.ok(now() - began < 20_000, `the program did not say it is there:\n${output.slice(from)}`);
    await sleep(50);
  }
}

/** The program beside the voice server, for a trial that freezes it. */
export const beside = (): ChildProcess => program;

/** It ends, with no word to anybody. */
export function programEnds(): void {
  program.kill("SIGKILL");
}

export async function closed(): Promise<void> {
  program?.kill("SIGTERM");
  rmSync(kept, { recursive: true, force: true });
  await empty();
}

/** What a live sends whoever asks of it, as far as these programs read it. */
export interface Seen {
  number: number;
  view: {
    phase: string;
    endReason?: string | null;
    listeners: number;
    stage: { person: string; micOpen: boolean }[];
    running?: { hands: { person: string }[]; reportedMessages?: { reports: number }[] } | null;
    place?: { surah: number; ayah: number } | null;
    placeCount: number;
    shown: { surah: number; ayah: number }[];
    chatOpen: boolean;
    messages: {
      message: string;
      by: string;
      text: string;
      likes?: number;
      mine?: string | null;
      dislikes?: number | null;
      replyTo?: string | null;
      mentions?: { person: string; start: number; length: number }[];
    }[];
    me: { stoppedWriting: boolean; removed: boolean };
  };
  subjects: { id: string; name: string }[];
  faces: Record<string, { name?: string | null }>;
  told?: Notice[];
  /** Of a live that is over nothing is sent but this, and no view. */
  over?: { reason: string | null; at: number | null };
}

/** What a person is told inside a live, by the rules' own word for whom it is. */
export interface Notice {
  what: string;
  ayah?: { surah: number; ayah: number };
  word?: number | null;
  person?: string | null;
}

/** One person in one live, on one phone: what they ask of the service, and the sound they are in. */
export class InLive {
  sound!: Phone;
  /** All that this person was told, in order, since they [follow]; each with the name that came with it. */
  readonly told: (Notice & { name: string | null })[] = [];
  private holds: number | null = null;
  private looking: Promise<unknown> = Promise.resolve();
  readonly who: Person;
  readonly live: string;
  constructor(who: Person, live: string) {
    this.who = who;
    this.live = live;
  }
  private said = (what: string | object) => ({ ask: "live", live: this.live, phone: `phone-${this.who.id}`, what: typeof what === "string" ? { ask: what } : what });
  ask = async (what: string | object) => (await did("house", this.who.token, this.said(what))) as unknown as Seen;
  no = (what: string | object) => refusal("house", this.who.token, this.said(what));
  /** Asks, and says how the rules answered: null when it was done, or their word for why not. */
  tries = async (what: string | object): Promise<string | null> => {
    const called = await call("house", this.who.token, this.said(what));
    assert.ok(called.result?.done ?? called.result?.refused, JSON.stringify(called));
    return called.result?.refused ?? null;
  };
  private looks = (more: object = {}) => ({ ask: "seeLive", live: this.live, phone: `phone-${this.who.id}`, ...more });
  see = async () => (await did("house", this.who.token, this.looks())) as unknown as Seen;
  /**
   * Looks as the app does: it says which state it holds, and is told once of what came since. The live as it is now,
   * or null where nothing of it changed. One look at a time, so that nothing is told twice.
   */
  follow = (): Promise<Seen | null> => {
    const looked = this.looking.then(async () => {
      const seen = (await did("house", this.who.token, this.looks(this.holds === null ? {} : { newer: this.holds }))) as unknown as Seen;
      this.holds = seen.number;
      this.told.push(...(seen.told ?? []).map((each) => ({ ...each, name: seen.faces[each.person ?? ""]?.name ?? null })));
      return seen.view ? seen : null;
    });
    this.looking = looked.catch(() => {});
    return looked;
  };
  pass = async () => ((await did("voicePass", this.who.token, { ask: "live", live: this.live, phone: `phone-${this.who.id}` })) as { pass: string }).pass;
  /** Joins the sound with a pass of its own, as the app does. */
  hears = async (): Promise<Phone> => (this.sound = await Phone.join(await this.pass()));
  get name(): string {
    return identity(this.who.id, this.live);
  }
}
