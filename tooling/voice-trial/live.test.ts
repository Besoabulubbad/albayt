/**
 * A live whole, with its sound (docs/specs/realtime.md, "A live, on Firebase"): the functions in the Firebase
 * emulator suite, the voice server on this Mac, and the program between them (ADR 0059), all three real. Every pass
 * is `voicePass`'s and every order is written by a live's own ask; the test asks nothing of the voice server but to
 * be let in, as a phone does. It is where the live's rules, the orders and the sound are first joined.
 *
 *   server/try.sh "node --experimental-strip-types --test ../../tooling/voice-trial/live.test.ts"
 *
 * The times it writes down are an emulator's on one Mac, and nothing of Google's servers or of a network.
 */
import assert from "node:assert/strict";
import { type ChildProcess, spawn } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, before, test } from "node:test";
import { type Person, call, did, empty, member, put, refusal } from "../../firebase/functions/emulator/world.ts";
import { ChangedApp, Phone, SOCKET, askToPublish, identity, key, now, record, sleep, spread, until } from "./world.ts";

const RECITER = 400;
const SPEAKER = 700;
const HERE = new URL(".", import.meta.url).pathname;
const kept = mkdtempSync(join(tmpdir(), "albayt-voice-"));
const word = /^VOICE_PROGRAM_WORD=(.+)$/m.exec(readFileSync(".secret.local", "utf8"))?.[1] as string;
let program: ChildProcess;
let output = "";
let top: Person;

before(async () => {
  await empty();
  await put("private/owners", { top: "live-top@example.com", others: [] });
  top = await member({ email: "live-top@example.com" });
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
  for (const stream of [program.stdout, program.stderr]) stream?.on("data", (data) => (output += String(data)));
  const began = now();
  while (!((await call("trialVoice", null, { ask: "there" })).result as unknown as { there: boolean }).there) {
    assert.ok(now() - began < 20_000, `the program did not say it is there:\n${output}`);
    await sleep(50);
  }
});

after(async () => {
  program.kill("SIGTERM");
  rmSync(kept, { recursive: true, force: true });
  await empty();
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

/** One person in one live, on one phone: what they ask of the service, and the sound they are in. */
class InLive {
  sound!: Phone;
  readonly who: Person;
  readonly live: string;
  constructor(who: Person, live: string) {
    this.who = who;
    this.live = live;
  }
  private said = (what: string | object) => ({ ask: "live", live: this.live, phone: `phone-${this.who.id}`, what: typeof what === "string" ? { ask: what } : what });
  ask = async (what: string | object) => (await did("house", this.who.token, this.said(what))) as { number: number; view: { phase: string } };
  no = (what: string | object) => refusal("house", this.who.token, this.said(what));
  see = () => did("house", this.who.token, { ask: "seeLive", live: this.live, phone: `phone-${this.who.id}` });
  pass = async () => ((await did("voicePass", this.who.token, { ask: "live", live: this.live, phone: `phone-${this.who.id}` })) as { pass: string }).pass;
  /** Joins the sound with a pass of its own, as the app does. */
  hears = async (): Promise<Phone> => (this.sound = await Phone.join(await this.pass()));
  get name(): string {
    return identity(this.who.id, this.live);
  }
}

test("a live is begun, heard, paused, spoken in, resumed and ended, and only whom the rules let be heard is heard", async () => {
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_000, minute: 900, repeat: "Once", days: [] };
  const live = (await did("house", top.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
  const [reciter, listener, speaker] = [new InLive(top, live), new InLive(await member(), live), new InLive(await member(), live)];
  const all = [reciter, listener, speaker];

  const began = now();
  await reciter.ask("Begin");
  record("a live begins, its room made on the voice server, ms", Math.round(now() - began));
  for (const each of [listener, speaker]) await each.ask({ ask: "Enter", way: "Inside" });
  // Each says that it is there, as the app does.
  const there = setInterval(() => void reciter.see().catch(() => {}), 3000);
  try {
    await reciter.hears();
    await reciter.sound.speak(RECITER);
    for (const each of [listener, speaker]) await each.hears();
    await until("the reciter is heard", () => [listener, speaker].every((each) => each.sound.lastHeard(reciter.name, RECITER) !== undefined));

    // The place moves, and every phone in the room is told by the room's word: the number of the state it asks for.
    const told: number[] = [];
    for (let ayah = 1; ayah <= 10; ayah += 1) {
      const pressed = now();
      const { number } = await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah } });
      await until("the room's word is the state's number", () => Number(listener.sound.room.metadata) === number);
      told.push(now() - pressed);
    }
    record("from the reciter's press to the number on the listener's phone, ms", spread(told));

    // While he recites nobody else is heard, whatever an app sends.
    assert.equal(await speaker.no("OpenMic"), "NotOnTheStage");
    await assert.rejects(speaker.sound.speak(SPEAKER), /NOT_ALLOWED/);

    // A break: a hand, a seat, and the microphone the voice server opens because the live did.
    await reciter.ask("StartBreak");
    await speaker.ask("RaiseHand");
    await reciter.ask({ ask: "Accept", person: speaker.who.id });
    await assert.rejects(speaker.sound.speak(SPEAKER), /NOT_ALLOWED/, "a seat is not an open microphone");
    await speaker.ask("OpenMic");
    await speaker.sound.speakOnceGiven(SPEAKER);
    await until("the speaker is heard", () => listener.sound.lastHeard(speaker.name, SPEAKER) !== undefined);

    // Play: by the time the reciter is told that he recites, nobody else is heard, and the leave is worth nothing.
    await reciter.ask("Resume");
    const resumed = now();
    await until("the speaker's phone is put out", () => speaker.sound.events.some((each) => each.what.startsWith("disconnected")));
    await sleep(700);
    const last = listener.sound.lastHeard(speaker.name, SPEAKER) as number;
    record("the speaker was last heard, after the reciter was told that he recites, ms", Math.round(last - resumed));
    assert.ok(last - resumed < 250, `heard ${Math.round(last - resumed)} ms after`);
    assert.ok((listener.sound.lastHeard(reciter.name, RECITER) as number) > resumed, "and the reciter goes on");
    // Back with a new pass, as a listener: an app made to publish is refused by the server itself.
    // The leave is taken with every pass made up to a second after, so the first new one may be too early: it is
    // asked for again, as the app must.
    await speaker.sound.leave();
    let again = "";
    for (;;) {
      again = await speaker.pass();
      const answer = await askToPublish(again);
      if (answer.opened) {
        assert.equal(answer.reason, "NOT_ALLOWED");
        break;
      }
      assert.equal(answer.status, 401);
      assert.ok(now() - resumed < 5000, "no new pass was taken for five seconds");
      await sleep(200);
    }
    record("a new pass was taken, after the reciter was told that he recites, ms (700 of them waited)", Math.round(now() - resumed));
    await speaker.hears();
    await until("the speaker hears again", () => speaker.sound.lastHeard(reciter.name, RECITER) !== undefined);

    // Removed: out of the room and out of the live, and no pass is given.
    await reciter.ask({ ask: "Remove", person: speaker.who.id });
    await until("the removed person is out", () => speaker.sound.events.some((each) => each.what.startsWith("disconnected")));
    assert.equal(await refusal("voicePass", speaker.who.token, { ask: "live", live, phone: `phone-${speaker.who.id}` }), "Removed");
    assert.equal((await ChangedApp.join(again)).answer.opened, false, "nor is the pass they kept taken");

    // The end closes the room on everyone in it.
    await reciter.ask({ ask: "End", keepChat: false });
    await until("everyone is out", () => [reciter, listener].every((each) => each.sound.events.some((e) => e.what.startsWith("disconnected"))));
    assert.equal(await refusal("voicePass", listener.who.token, { ask: "live", live, phone: `phone-${listener.who.id}` }), "LiveEnded");
  } finally {
    clearInterval(there);
    await Promise.all(all.map((each) => each.sound?.leave()));
  }
});
