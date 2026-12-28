/**
 * The program that hears the reciter (`server/follow.sh`; docs/specs/realtime.md), over a real room of the voice
 * server: whom it hears, that nobody sees it, and that the voice goes on whatever becomes of it.
 *
 * In the engine's place stands `pitch-engine/`, which names each pitch as an ayah: 400 Hz is الفاتحة ١, 700 Hz is
 * الفاتحة ٢ and so on. The reciter and the person of the stage speak at pitches of their own, so whoever is heard is
 * read in the program's window. Everything else is the real one: the lock, the ear, the rules and the window.
 *
 * It needs the server of `server.sh` running on this Mac, `./gradlew :server:rules:toServer` and the verse data.
 */
import assert from "node:assert/strict";
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { cpSync, mkdirSync, mkdtempSync, realpathSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, afterEach, before, test } from "node:test";
import { fileURLToPath } from "node:url";
import { RoomEvent } from "@livekit/rtc-node";
import { earPass } from "../../server/src/ear/pass.ts";
import { ChangedApp, PORT, Phone, aRoom, asService, askToPublish, identity, key, makeRoom, now, passFor, people, remove, setLeave, sleep, until } from "./world.ts";

const HERE = dirname(fileURLToPath(import.meta.url));
const REPO = join(HERE, "../..");
// Ayahs of four words or more, which is what the rules ask before they go anywhere but on.
const [FIRST, SECOND, SEVENTH, SLOW] = [400, 700, 2200, 1600];

const phones: Phone[] = [];
const join_ = async (pass: string): Promise<Phone> => {
  const phone = await Phone.join(pass);
  phones.push(phone);
  return phone;
};

/** The program with its window, which is where everything it says is read. */
class Program {
  readonly lines: string[] = [];
  private readonly run: ChildProcess;

  constructor() {
    const { name, secret } = key();
    const env = { ...process.env, LIVEKIT_API_KEY: name, LIVEKIT_API_SECRET: secret, VOICE_PORT: String(PORT), EAR: ear, KEPT: join(ear, "kept"), QURAN_DB: join(REPO, "core/quran/build/generated/quran/composeResources/files/quran.db") };
    this.run = spawn(join(REPO, "server/ear/in-lock.sh"), [join(REPO, "server/src/follow.ts")], { env });
    this.run.stdout?.on("data", (part: Buffer) => this.lines.push(...String(part).split("\n").filter((line) => line !== "")));
    this.run.stderr?.on("data", (part: Buffer) => this.lines.push(`FAILED ${String(part)}`));
  }

  says(what: string, since = 0): boolean {
    return this.lines.slice(since).some((line) => line.includes(what));
  }

  async tells(what: string, since = 0, limitMs = 8000): Promise<void> {
    await until(what, () => this.says(what, since), limitMs).catch((error) => {
      throw new Error(`${String(error)}\n${this.lines.join("\n")}`);
    });
  }

  /** The ear's own process. */
  ear(): number {
    return Number(execFileSync("/usr/bin/pgrep", ["-P", String(this.run.pid)], { encoding: "utf8" }).trim());
  }

  end(): void {
    this.run.kill("SIGINT");
  }
}

let ear = "";
let program: Program;
before(() => {
  ear = realpathSync(mkdtempSync(join(tmpdir(), "albayt-ear-")));
  mkdirSync(join(ear, "kept"));
  cpSync(join(HERE, "node_modules"), join(ear, "node_modules"), { recursive: true });
  cpSync(join(HERE, "pitch-engine"), join(ear, "node_modules/@tilawa/core"), { recursive: true });
  program = new Program();
});
afterEach(async () => {
  await Promise.all(phones.splice(0).map((phone) => phone.leave()));
});
after(() => {
  program.end();
  rmSync(ear, { recursive: true, force: true });
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

/** A live as the service opens it: the room, its reciter reciting at the first pitch, and a listener. */
async function aLive(what: string) {
  await program.tells("locked in and ready");
  const since = program.lines.length;
  const room = aRoom(what);
  await makeRoom(room, { metadata: "1" });
  const reciter = await join_(passFor(room, "reciter", true));
  const listener = await join_(passFor(room, "listener", false));
  await reciter.speak(FIRST);
  return { room, reciter, listener, since, him: identity("reciter", room) };
}
const ends = (room: string) => asService("DeleteRoom", { room }, { roomCreate: true });

test("the reciter is heard from the room, and nobody of the room sees or counts the one who hears him", async () => {
  const seen: string[] = [];
  const { room, reciter, listener, since } = await aLive("follow");
  for (const phone of [reciter, listener]) phone.room.on(RoomEvent.ParticipantConnected, (person) => seen.push(person.identity));
  await program.tells("يتبع القارئ ، الفاتحة ١ ، ثقة ٩٠٪", since);
  reciter.tone(SECOND);
  await program.tells("يتبع القارئ ، الفاتحة ٢", since);

  const listed = ((await people(room)).body.participants as { identity: string; permission: { hidden: boolean } }[]);
  assert.equal(listed.filter(({ permission }) => permission.hidden).length, 1, "it is there");
  // The voice server tells a speaker of a listener only after some seconds. The ear was there before this listener.
  const late = await join_(passFor(room, "a second listener", false));
  await until("he sees both listeners", () => reciter.room.remoteParticipants.size >= 2, 15_000);
  await sleep(3000);
  assert.deepEqual(seen.filter((name) => name === "ear"), []);
  assert.deepEqual(
    [...reciter.room.remoteParticipants.values()].map((one) => one.identity).sort(),
    [identity("listener", room), identity("a second listener", room)].sort(),
  );
  assert.deepEqual([...late.room.remoteParticipants.values()].filter((one) => one.identity === "ear"), []);
  assert.deepEqual([...listener.room.remoteParticipants.values()].filter((one) => one.identity === "ear"), []);
  await ends(room);
  await program.tells("The live ended", since);
});

test("in a break nobody is heard, and a person of the stage is never heard at all", async () => {
  const { room, reciter, listener, since, him } = await aLive("break");
  const member = await join_(passFor(room, "member", false));
  const guest = identity("member", room);
  await program.tells("الفاتحة ١", since);

  // The break: the guest is given the microphone, and speaks at a pitch of its own. The room hears it.
  await setLeave(room, guest, true);
  await member.speakOnceGiven(SEVENTH);
  await until("the listener hears the guest", () => listener.lastHeard(guest, SEVENTH) !== undefined);
  await program.tells("استراحة ، لا نسمع أحدًا ، نبقى على الفاتحة ١", since);
  const inTheBreak = program.lines.length;
  reciter.tone(SECOND);
  await sleep(2500);
  assert.deepEqual(program.lines.slice(inTheBreak), [], "neither the guest nor he himself");

  // He presses play: the guest's leave is taken, as the service takes it, and he recites the second.
  await remove(room, guest);
  await program.tells("يتبع القارئ ، الفاتحة ٢", inTheBreak);
  assert.equal(program.says("الفاتحة ٧"), false, "the guest was heard");

  // His phone is lost and he comes back: he is known again by his pass.
  const beforeHeLeft = program.lines.length;
  await reciter.leave();
  await remove(room, him);
  await program.tells("القارئ ليس في البث ، نبقى على الفاتحة ٢", beforeHeLeft);
  await sleep(2000);
  const back = await join_(passFor(room, "reciter", true));
  await back.speak(FIRST);
  await program.tells("يتبع القارئ ، الفاتحة ١", beforeHeLeft);
  await ends(room);
});

test("in a room made again in the middle of a break, a guest who is back before the reciter is never taken for him", async () => {
  const { room, reciter, since } = await aLive("made-again");
  const member = await join_(passFor(room, "member", false));
  const guest = identity("member", room);
  await program.tells("الفاتحة ١", since);
  await setLeave(room, guest, true);
  await program.tells("استراحة", since);

  // The voice server was stopped and started: everyone is out, the room is gone, and an order makes it again. The
  // guest's phone finds it first, and he presses his microphone: he alone holds the leave to speak.
  const stopped = program.lines.length;
  await Promise.all([reciter.leave(), member.leave()]);
  await ends(room);
  await program.tells("The live ended", stopped);
  const again = program.lines.length;
  await makeRoom(room, { metadata: "2" });
  const alone = await join_(passFor(room, "member", false));
  await setLeave(room, guest, true);
  await alone.speakOnceGiven(SEVENTH);
  await program.tells("استراحة ، لا نسمع أحدًا", again);
  await sleep(4000);
  // He is back, and it is still the break.
  const back = await join_(passFor(room, "reciter", true));
  await back.speak(SECOND);
  await sleep(2500);
  assert.equal(program.says("الفاتحة", again), false, "somebody was heard");
  // He presses play.
  await remove(room, guest);
  await program.tells("يتبع القارئ ، الفاتحة ٢", again);
  assert.equal(program.says("الفاتحة ٧", again), false, "the guest was heard");
  await ends(room);
});

test("killed, frozen or too slow, the voice goes on without it, and it comes back to the present ayah", async () => {
  const { room, reciter, listener, since, him } = await aLive("killed");
  await program.tells("الفاتحة ١", since);
  await until("the listener hears him", () => listener.lastVoice(him) !== undefined);
  /** The longest the listener was without the reciter's voice, looked at every few milliseconds, while [act] went on. */
  const longestSilence = async (act: () => Promise<void>): Promise<number> => {
    let longest = 0;
    const looking = setInterval(() => (longest = Math.max(longest, now() - listener.lastVoice(him)!)), 5);
    await act();
    clearInterval(looking);
    return longest;
  };

  const killed = await longestSilence(async () => {
    const from = program.lines.length;
    process.kill(program.ear(), "SIGKILL");
    await program.tells("The ear ended. The live goes on without it", from);
    reciter.tone(SECOND);
    await program.tells("يتبع القارئ ، الفاتحة ٢", from, 15_000);
  });
  const frozen = await longestSilence(async () => {
    const from = program.lines.length;
    const it = program.ear();
    process.kill(it, "SIGSTOP");
    await sleep(4000);
    reciter.tone(FIRST);
    process.kill(it, "SIGCONT");
    await program.tells("يتبع القارئ ، الفاتحة ١", from, 15_000);
  });
  const slow = await longestSilence(async () => {
    const from = program.lines.length;
    reciter.tone(SLOW);
    await program.tells("seconds behind. It let go of them", from, 15_000);
    reciter.tone(SEVENTH);
    await program.tells("يتبع القارئ ، الفاتحة ٧", from, 15_000);
  });
  for (const silence of [killed, frozen, slow]) assert.ok(silence < 400, `the voice was gone for ${Math.round(silence)} ms`);
  console.log(`# the longest silence at a listener's ear: ${[killed, frozen, slow].map(Math.round).join(", ")} ms (killed, frozen, slow)`);
  await ends(room);
});

test("an abandoned room closes when it would have without it", async () => {
  const { room, reciter, listener, since, him } = await aLive("abandoned");
  await program.tells("الفاتحة ١", since);
  await until("the listener hears him", () => listener.lastVoice(him) !== undefined);
  await Promise.all([reciter.leave(), listener.leave()]);
  const left = now();
  const open = async (): Promise<boolean> =>
    (((await asService("ListRooms", {}, { roomList: true })).body.rooms ?? []) as { name: string }[]).some(({ name }) => name === room);
  while ((await open()) && now() - left < 40_000) await sleep(500);
  const seconds = (now() - left) / 1000;
  // The settings' `departure_timeout` is 20 seconds; the program looks once a second.
  assert.ok(seconds < 25, `it was open for ${seconds.toFixed(0)} s after the last person left`);
  await program.tells("The live ended", since);
});

test("a live whose reciter comes late is not closed on him", async () => {
  const since = program.lines.length;
  const room = aRoom("late");
  await makeRoom(room, { metadata: "1" });
  await program.tells("A live. Waiting for its reciter.", since);
  await sleep(24_000);
  const reciter = await join_(passFor(room, "reciter", true));
  await reciter.speak(FIRST);
  await program.tells("يتبع القارئ ، الفاتحة ١", since);
  await ends(room);
});

/** It goes in by the ear's own name, and the program, put out by it, ends: the test after it starts its own. */
test("its pass opens the room for listening, and nothing can be sent by it", async () => {
  const { room, listener, since } = await aLive("pass");
  await program.tells("الفاتحة ١", since);
  const changed = await ChangedApp.join(earPass(room, key()));
  assert.equal(changed.answer.opened, true, "it opens the room");
  const refused = await askToPublish(earPass(room, key()));
  assert.equal(refused.published, false, "no sound");
  const own = await Phone.join(earPass(room, key()), { listen: false });
  phones.push(own);
  await own.room.localParticipant!.publishData(Buffer.from('{"a":"voice"}'), { reliable: true }).catch(() => {});
  await sleep(700);
  assert.deepEqual(listener.told.filter(({ topic }) => topic !== "room"), [], "and no word");
  await program.tells("Another window of this program hears the live already. This one ends.");
  await ends(room);
});

test("in a live that was open before the program he is known all the same, and the guest who speaks is not heard", async () => {
  const room = aRoom("before");
  await makeRoom(room, { metadata: "1" });
  const member = await join_(passFor(room, "member", false));
  const guest = identity("member", room);
  await setLeave(room, guest, true);
  await member.speakOnceGiven(SEVENTH);
  const reciter = await join_(passFor(room, "reciter", true));
  await reciter.speak(FIRST);
  program = new Program();
  await program.tells("locked in and ready");
  await program.tells("استراحة ، لا نسمع أحدًا");
  await sleep(2500);
  assert.equal(program.says("الفاتحة"), false, "somebody was heard in the break");
  await remove(room, guest);
  await program.tells("يتبع القارئ ، الفاتحة ١");
  assert.equal(program.says("الفاتحة ٧"), false, "the guest was heard");
  await ends(room);
});
