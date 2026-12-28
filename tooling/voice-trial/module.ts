/**
 * The app's own voice module, `:core:voice`, on the Android emulator with this Mac's voice server
 * (docs/specs/realtime.md, "The voice"). Where `emulator.ts` tries the trial app, this tries the module the app
 * binds, through the interface the app will ask (`Voice`), in the module's own test on a device
 * (`VoiceOnADeviceTest`).
 *
 *   ./gradlew :core:voice:assembleAndroidDeviceTest
 *   tooling/voice-trial/server.sh --alone            in another window
 *   node --experimental-strip-types tooling/voice-trial/module.ts [parts]
 *       parts: listener speaker removed refused servers, or all five; and only by name: closing giving-up silence
 *
 * It needs one emulator running, `emulator-5554` or the one that DEVICE names, and touches no other device and no other
 * app on it. (`closing` has the emulator's networks go and come.) This script is
 * the room's other side: it makes the room, stands a reciter in it who sends the reciter's pitch, listens for the
 * phone's own, and is the service that gives and takes the phone's leave, removes it, and writes the room's word.
 * A number measured on an emulator shows that a thing works; it is never a bar (docs/testing/README.md).
 */
import { execFile, execFileSync, spawnSync } from "node:child_process";
import { readdirSync } from "node:fs";
import { homedir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { PORT, Phone, aRoom, asService, identity, key, makeRoom, now, passFor, people, record, remove, setLeave, sleep, until } from "./world.ts";

const HERE = dirname(fileURLToPath(import.meta.url));
const DEVICE = process.env.DEVICE ?? "emulator-5554";
if (!/^emulator-\d+$/.test(DEVICE)) throw new Error("an emulator, and never a person's phone");
const ADB = join(homedir(), "Library/Android/sdk/platform-tools/adb");
const APP = "app.albayt.core.voice.test";
const TEST = "app.albayt.core.voice.VoiceOnADeviceTest";
const CLOSING = "app.albayt.core.voice.ClosingOnADeviceTest";
const SILENCE = "app.albayt.core.voice.SilenceOnADeviceTest";
const APKS = join(HERE, "../../core/voice/build/outputs/apk/androidTest");
/** This Mac as its emulator sees it. */
const FROM_PHONE = `ws://10.0.2.2:${PORT}`;
const RECITER = 400;
const OWN = 1000;

const adb = (...args: string[]): string => execFileSync(ADB, ["-s", DEVICE, ...args], { encoding: "utf8" });
// Nothing sounds in the room, and nothing listens to it.
execFileSync(join(HERE, "../flows/quiet.sh"), [DEVICE], { stdio: "inherit" });
const shell = (...args: string[]): string => adb("shell", ...args);

function apk(): string {
  const found = (readdirSync(APKS, { recursive: true }) as string[]).filter((file) => file.endsWith(".apk"));
  if (found.length !== 1) throw new Error(`build the module's test first: ${found.length} files under ${APKS}`);
  return join(APKS, found[0]);
}

function ready(): void {
  const devices = execFileSync(ADB, ["devices"], { encoding: "utf8" });
  if (!new RegExp(`^${DEVICE}\\s+device$`, "m").test(devices)) throw new Error(`${DEVICE} is not running`);
  adb("install", "-r", "-t", apk());
  // The third is Android 17's, and no older one knows it: without it an app's packets to this Mac, a device of the
  // local network, are dropped.
  const isSeventeen = Number(shell("getprop", "ro.build.version.sdk")) >= 37;
  for (const permission of ["RECORD_AUDIO", "POST_NOTIFICATIONS", ...(isSeventeen ? ["ACCESS_LOCAL_NETWORK"] : [])]) shell("pm", "grant", APP, `android.permission.${permission}`);
}

/** One test of the module, with what it reported. Passes are handed to it and never printed. */
function runTest(name: string, given: Record<string, string>, passes: string[], of = TEST, timeout = 180_000): Promise<{ passed: boolean; said: Record<string, string>; raw: string }> {
  const args = Object.entries({ url: FROM_PHONE, ...given }).flatMap(([what, value]) => ["-e", what, value]);
  return new Promise((resolve) => {
    execFile(
      ADB,
      ["-s", DEVICE, "shell", "am", "instrument", "-w", "-r", ...args, "-e", "class", `${of}#${name}`, `${APP}/androidx.test.runner.AndroidJUnitRunner`],
      { encoding: "utf8", timeout },
      (_error, out) => {
        const said: Record<string, string> = {};
        for (const line of out.matchAll(/INSTRUMENTATION_STATUS: trial=([a-z_]+)=(.*)/g)) said[line[1]] = line[2];
        let raw = out;
        for (const pass of passes) raw = raw.replaceAll(pass, "<a pass>");
        resolve({ passed: /OK \(1 test\)/.test(out), said, raw });
      },
    );
  });
}

function show(what: string, done: { passed: boolean; said: Record<string, string>; raw: string }, more: Record<string, unknown> = {}): void {
  record(what, { passed: done.passed, ...done.said, ...more });
  if (!done.passed) console.log(done.raw.split("\n").slice(-40).join("\n"));
}

/** How Android holds the module's service: whether it stands in the foreground, and as which kinds. */
function held(): string {
  const services = shell("dumpsys", "activity", "services", APP);
  const foreground = /isForeground=true/.test(services);
  const kinds = /foregroundServiceType=(\w+)/.exec(services)?.[1] ?? /types=(\w+)/.exec(services)?.[1];
  return `foreground service: ${foreground}${kinds ? `, kinds ${kinds}` : ""}`;
}

const inRoom = async (room: string, who: string): Promise<boolean> =>
  ((await people(room)).body.participants as { identity: string }[] | undefined)?.some((p) => p.identity === who) ?? false;

async function waitInRoom(room: string, who: string): Promise<void> {
  const began = now();
  while (!(await inRoom(room, who))) {
    if (now() - began > 60_000) throw new Error("the emulator did not join");
    await sleep(200);
  }
}

/** The room's word as the service is to write it: the state's number and nothing else. */
const setNumber = (room: string, number: number) => asService("UpdateRoomMetadata", { room, metadata: String(number) }, { roomAdmin: true, room });

async function listener(): Promise<void> {
  const room = aRoom("module-listener");
  await makeRoom(room);
  await setNumber(room, 7);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  const mac = await Phone.join(passFor(room, "listener", false));
  await reciter.speak(RECITER);
  const who = identity("android-listener", room);
  const pass = passFor(room, "android-listener", false);
  const test = runTest("aListenerJoinsHearsTheReciterAndIsRefusedTheMicrophone", { pass, self: who, reciter: identity("reciter", room), number: "7" }, [pass]);
  await waitInRoom(room, who);
  await sleep(2500);
  const heldAs = held();
  await sleep(3500);
  await setNumber(room, 8);
  const done = await test;
  show("the module as a listener", done, {
    heldWhileListening: heldAs,
    theMacHeardFromThePhone: mac.hears(0)[who] ?? [],
    heldAfterLeaving: held(),
  });
  await reciter.leave();
  await mac.leave();
}

async function speaker(): Promise<void> {
  const room = aRoom("module-speaker");
  await makeRoom(room);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  const mac = await Phone.join(passFor(room, "listener", false));
  await reciter.speak(RECITER);
  const who = identity("android-speaker", room);
  const pass = passFor(room, "android-speaker", false);
  const test = runTest("aPersonGivenLeaveIsHeardUntilTheLeaveIsTaken", { pass }, [pass]);
  await waitInRoom(room, who);
  await sleep(1500);
  const before = mac.hears(0)[who] ?? [];
  const given = now();
  await setLeave(room, who, true);
  await until("the phone's pitch reaches the Mac's listener", () => mac.lastHeard(who, OWN) !== undefined, 30_000);
  const heardIn = mac.firstHeard(who, OWN)! - given;
  await sleep(3000);
  const heldAs = held();
  const hears = mac.hears(now() - 500);
  const asked = now();
  await setLeave(room, who, false);
  await sleep(1000);
  const heldAfter = held();
  await sleep(500);
  const still = Math.max(0, mac.lastHeard(who, OWN)! - asked);
  const done = await test;
  show("the module as a speaker", done, {
    theMacHeardFromThePhoneBeforeLeave: before,
    msFromLeaveGivenToHeardOnTheMac: Math.round(heardIn),
    heldWhileSpeaking: heldAs,
    theMacHears: Object.fromEntries(Object.entries(hears).map(([id, pitches]) => [id === who ? "the phone" : "the reciter", pitches])),
    msStillHeardAfterLeaveTaken: Math.round(still),
    heldAfterLeaveTaken: heldAfter,
  });
  await reciter.leave();
  await mac.leave();
}

async function removed(): Promise<void> {
  const room = aRoom("module-removed");
  await makeRoom(room);
  const who = identity("android-removed", room);
  const pass = passFor(room, "android-removed", false);
  const test = runTest("aPersonTheServiceRemovesIsOutAndTheirOldPassIsNotTaken", { pass }, [pass]);
  await waitInRoom(room, who);
  await sleep(1000);
  await remove(room, who);
  // A pass made from the next second on is good again; it is handed to the test in the app's own folder.
  await sleep(2100);
  const fresh = passFor(room, "android-removed", false);
  spawnSync(ADB, ["-s", DEVICE, "shell", `run-as ${APP} sh -c 'mkdir -p files && cat > files/fresh-pass'`], { input: fresh });
  const done = await test;
  shell(`run-as ${APP} rm -f files/fresh-pass`);
  done.raw = done.raw.replaceAll(fresh, "<a pass>");
  show("the module, removed by the service", done);
}

/** Which address servers the phone asked, read from its own connection, beside the library handed an empty list. */
async function servers(): Promise<void> {
  const room = aRoom("module-servers");
  await makeRoom(room);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  await reciter.speak(RECITER);
  const pass = passFor(room, "android-servers", false);
  const second = passFor(room, "android-servers-bare", false);
  const first = process.env.FIRST ?? "module";
  const done = await runTest("thePhoneAsksNoAddressServerButTheVoiceServerItself", { pass, second, first }, [pass, second]);
  show(`the module, and the address servers it asked (${first} first)`, done);
  await reciter.leave();
}

async function refused(): Promise<void> {
  const room = aRoom("module-refused");
  await makeRoom(room);
  const other = { name: key().name, secret: "0".repeat(64) };
  const forged = passFor(room, "android-forged", false, Math.floor(Date.now() / 1000), other);
  const old = passFor(room, "android-old", false, Math.floor(Date.now() / 1000) - 3600);
  const nowhere = passFor(aRoom("nobody-made-this"), "android-nowhere", false);
  const done = await runTest("whatTheServerRefusesIsSaidAsWhatItIs", { forged, old, nowhere }, [forged, old, nowhere]);
  show("the module, refused by the server", done);
}

/**
 * A room closed while the library makes its connection, [TIMES] times: by the test's name, just as it was answered, or
 * as it gives the connection up. It may end the app (docs/specs/realtime.md, "The way back"); a run that ended is begun
 * again, until all the times are done.
 */
async function closing(what: string, test: string): Promise<void> {
  const times = Number(process.env.TIMES ?? 96);
  let closed = 0;
  let met = 0;
  const where: string[] = [];
  adb("logcat", "-b", "crash", "-c");
  while (closed + where.length < times) {
    const room = aRoom("module-closing");
    await makeRoom(room);
    // Somebody is heard in it, so that the phone has a way to hear by, and the server takes that one up too.
    const reciter = await Phone.join(passFor(room, "reciter", true));
    await reciter.speak(RECITER);
    const pass = passFor(room, "android-closing", true);
    // A pass is good for ten minutes, and each time takes some four seconds.
    const some = Math.min(times - closed - where.length, 100);
    const done = await runTest(test, { pass, times: String(some) }, [pass], CLOSING, 600_000);
    await reciter.leave();
    closed += Number(done.said.closed ?? 0);
    met += Number(done.said.just_then ?? 0);
    if (done.passed) continue;
    if (!/Process crashed|shortMsg|INSTRUMENTATION_ABORTED/.test(done.raw)) throw new Error(done.raw.split("\n").slice(-30).join("\n"));
    // Its place in the library, and nothing else of the trace.
    const trace = adb("logcat", "-d", "-b", "crash", "-v", "raw");
    where.push(/Java_livekit_org_webrtc_(\w+)/.exec(trace)?.[1] ?? /in tid \d+ \(([^)]*)\)/.exec(trace)?.[1] ?? "unknown");
    adb("logcat", "-b", "crash", "-c");
  }
  record(what, { times: closed + where.length, theAppEnded: where.length, where, closedJustThen: met });
}
/** What comes to a phone in a room in which somebody was heard and nobody speaks any more, for SECONDS. */
async function silence(): Promise<void> {
  const room = aRoom("module-silence");
  await makeRoom(room);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  const spoken = await reciter.speak(RECITER);
  const pass = passFor(room, "android-silence", false);
  const test = runTest("aRoomInWhichNobodySpeaksStillAnswers", { pass, seconds: process.env.SECONDS ?? "120" }, [pass], SILENCE, 600_000);
  await waitInRoom(room, identity("android-silence", room));
  await sleep(3000);
  await reciter.room.localParticipant!.unpublishTrack(spoken.sid!);
  show("what comes in a room in which nobody speaks: how often each count rose, and its longest pause", await test);
  await reciter.leave();
}

const parts = process.argv.slice(2);
const asked = (part: string): boolean => parts.length === 0 || parts.includes(part);
ready();
if (asked("listener")) await listener();
if (asked("speaker")) await speaker();
if (asked("removed")) await removed();
if (asked("refused")) await refused();
if (asked("servers")) await servers();
if (parts.includes("silence")) await silence();
if (parts.includes("closing")) {
  await closing("a room closed just as it was answered", "aRoomClosedJustAsTheServerAnsweredEndsNothing");
}
if (parts.includes("giving-up")) {
  await closing("a room closed as the library gives it up", "aRoomClosedAsTheLibraryGivesItUpEndsNothing");
}
process.exit(0);
