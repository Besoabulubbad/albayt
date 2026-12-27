/**
 * The trial's phone on the Android emulator (docs/research/voice-server.md, questions 1, 5 and 6).
 *
 *   ./gradlew :tooling:voice-client:assembleDebug :tooling:voice-client:assembleDebugAndroidTest
 *   tooling/voice-trial/server.sh --alone            in another window
 *   node --experimental-strip-types tooling/voice-trial/emulator.ts [parts]      parts: sound background, or both
 *
 * It needs one emulator running, `emulator-5554`, and touches no other device and no other app on it. This script
 * is the room's other side: it makes the room, stands a reciter in it who sends the reciter's pitch, listens for
 * the phone's own pitch, and is the service that gives and takes the phone's leave to speak. A number measured on
 * an emulator shows that a thing works; it is never a bar (docs/testing/README.md).
 */
import { execFile, execFileSync } from "node:child_process";
import { existsSync } from "node:fs";
import { homedir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { Phone, aRoom, identity, makeRoom, now, passFor, people, record, setLeave, sleep, until } from "./world.ts";

const HERE = dirname(fileURLToPath(import.meta.url));
/** The emulator, unless the owner's own phone is named for his hour (TRIAL_DEVICE, with PHONE_URL as the Mac's Wi-Fi address). */
const DEVICE = process.env.TRIAL_DEVICE ?? "emulator-5554";
const ADB = join(homedir(), "Library/Android/sdk/platform-tools/adb");
const APP = "app.albayt.tooling.voiceclient";
const APKS = join(HERE, "../voice-client/build/outputs/apk");
/** This Mac as the emulator sees it; PHONE_URL names another address, as the Mac's own on its Wi-Fi. */
const FROM_PHONE = process.env.PHONE_URL ?? "ws://10.0.2.2:7880";
const RECITER = 400;
const OWN = 1000;

const adb = (...args: string[]): string => execFileSync(ADB, ["-s", DEVICE, ...args], { encoding: "utf8" });
// Nothing sounds in the room, and nothing listens to it.
execFileSync(join(HERE, "../flows/quiet.sh"), [DEVICE], { stdio: "inherit" });
const shell = (...args: string[]): string => adb("shell", ...args);

function ready(): void {
  const devices = execFileSync(ADB, ["devices"], { encoding: "utf8" });
  if (!new RegExp(`^${DEVICE}\\s+device$`, "m").test(devices)) throw new Error(`${DEVICE} is not running`);
  for (const apk of ["debug/voice-client-debug.apk", "androidTest/debug/voice-client-debug-androidTest.apk"]) {
    if (!existsSync(join(APKS, apk))) throw new Error(`build the trial app first: ${apk} is not there`);
    adb("install", "-r", "-t", join(APKS, apk));
  }
  // The third is Android 17's: without it an app's packets to this Mac, a device of the local network, are dropped.
  for (const permission of ["RECORD_AUDIO", "POST_NOTIFICATIONS", "ACCESS_LOCAL_NETWORK"]) shell("pm", "grant", APP, `android.permission.${permission}`);
}

/** One test of the trial app, with what it reported. The pass is handed to it and never printed. */
function runTest(name: string, pass: string): Promise<{ passed: boolean; said: Record<string, string>; raw: string }> {
  return new Promise((resolve) => {
    execFile(
      ADB,
      ["-s", DEVICE, "shell", "am", "instrument", "-w", "-r", "-e", "url", FROM_PHONE, "-e", "pass", pass, "-e", "class", `${APP}.VoiceTrialTest#${name}`, `${APP}.test/androidx.test.runner.AndroidJUnitRunner`],
      { encoding: "utf8", timeout: 120_000 },
      (_error, out) => {
        const said: Record<string, string> = {};
        for (const line of out.matchAll(/INSTRUMENTATION_STATUS: trial=([a-z_]+)=(.*)/g)) said[line[1]] = line[2];
        resolve({ passed: /OK \(1 test\)/.test(out), said, raw: out.replaceAll(pass, "<the pass>") });
      },
    );
  });
}

async function sound(): Promise<void> {
  const room = aRoom("emulator");
  await makeRoom(room);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  const listener = await Phone.join(passFor(room, "listener", false));
  await reciter.speak(RECITER);

  // A listener: joins, hears the reciter's pitch in the sound it decoded, and may not open the microphone.
  const first = await runTest("aListenerJoinsHearsTheReciterAndMayNotSpeak", passFor(room, "android-listener", false));
  record("the emulator as a listener", { passed: first.passed, ...first.said });
  if (!first.passed) console.log(first.raw.split("\n").slice(-30).join("\n"));

  // A person of the stage: given the microphone by the service, heard by the listener, and the leave taken away.
  const who = identity("android-speaker", room);
  const second = runTest("aPersonGivenTheMicrophoneIsHeardUntilTheLeaveIsTaken", passFor(room, "android-speaker", false));
  const inRoom = async () => ((await people(room)).body.participants as { identity: string }[] | undefined)?.some((p) => p.identity === who) ?? false;
  const waited = now();
  while (!(await inRoom())) {
    if (now() - waited > 60_000) throw new Error("the emulator did not join");
    await sleep(200);
  }
  await setLeave(room, who, true);
  const heardIn = await until("the emulator's pitch reaches the listener", () => listener.lastHeard(who, OWN) !== undefined, 30_000);
  await sleep(3000);
  const hears = listener.hears(now() - 500);
  const asked = now();
  await setLeave(room, who, false);
  await sleep(1500);
  const still = Math.max(0, listener.lastHeard(who, OWN)! - asked);
  const done = await second;
  record("the emulator as a speaker", {
    passed: done.passed,
    ...done.said,
    msFromLeaveToHeard: Math.round(heardIn),
    listenerHears: Object.fromEntries(Object.entries(hears).map(([id, pitches]) => [id === who ? "the emulator" : "the reciter", pitches])),
    msStillHeardAfterLeaveTaken: Math.round(still),
  });
  if (!done.passed) console.log(done.raw.split("\n").slice(-30).join("\n"));

  // Who has the phone's sound when a live and another player want it.
  const third = await runTest("theRoomTakesTheSoundFromAnotherPlayerAndDoesNotGiveWayByItself", passFor(room, "android-focus", false));
  record("the emulator: the live and another player", { passed: third.passed, ...third.said });
  if (!third.passed) console.log(third.raw.split("\n").slice(-30).join("\n"));

  await reciter.leave();
  await listener.leave();
}

/** The trial app's own lines since the log was last cleared: one a second, with what it hears. */
const lines = (): string[] => adb("logcat", "-d", "-s", "VoiceTrial:I").split("\n").filter((line) => line.includes("VoiceTrial"));
const home = (): string => shell("input", "keyevent", "KEYCODE_HOME");
const stop = (): string => shell("am", "force-stop", APP);

function start(pass: string, speakHz: number, inService: boolean): void {
  shell("am", "start", "-n", `${APP}/.TrialActivity`, "--es", "url", FROM_PHONE, "--es", "pass", pass, "--ei", "speak", String(speakHz), "--ez", "service", String(inService));
}

/** How the app is held by Android: its process state and whether a service of it is in the foreground. */
function held(): string {
  const state = /\(([^)]*)\)\s*$/m.exec(shell("dumpsys", "activity", "processes", APP).split("\n").find((l) => l.includes("curProcState=")) ?? "")?.[1];
  const services = shell("dumpsys", "activity", "services", APP);
  const types = /isForeground=true.*?foregroundServiceType=(\w+)|foregroundServiceType=(\w+)/.exec(services);
  return `${shell("dumpsys", "activity", "processes", APP).match(/curProcState=\d+ \(?[^\n]*/)?.[0]?.trim() ?? state ?? "?"}; foreground service: ${/isForeground=true/.test(services)}${types ? ` (${types[1] ?? types[2]})` : ""}`;
}

async function background(seconds: number): Promise<void> {
  const room = aRoom("background");
  await makeRoom(room);
  const reciter = await Phone.join(passFor(room, "reciter", true));
  const listener = await Phone.join(passFor(room, "listener", false));
  await reciter.speak(RECITER);

  for (const inService of [true, false]) {
    // A listener.
    stop();
    adb("logcat", "-c");
    start(passFor(room, `bg-listener-${inService}`, false), 0, inService);
    await sleep(8000);
    const before = lines().filter((line) => line.includes(`hears [${RECITER}]`)).length;
    const onScreen = held();
    home();
    await sleep(seconds * 1000);
    const all = lines();
    const after = all.filter((line) => line.includes(`hears [${RECITER}]`)).length - before;
    record(`a listener, ${inService ? "held by the service" : "held by nothing but its screen"}, ${seconds} s after leaving the screen`, {
      secondsHeardOnScreen: before,
      secondsHeardOffScreen: after,
      of: seconds,
      heldOnScreen: onScreen,
      heldOffScreen: held(),
      lastLine: all.at(-1)?.replace(/^.*VoiceTrial: /, ""),
    });

    // A person who speaks: the reciter's kind of pass, so that the phone may publish at once.
    stop();
    adb("logcat", "-c");
    const name = `bg-speaker-${inService}`;
    const who = identity(name, room);
    start(passFor(room, name, true), OWN, inService);
    await until("the emulator's pitch reaches the listener", () => listener.lastHeard(who, OWN) !== undefined, 30_000);
    await sleep(3000);
    home();
    const left = now();
    await sleep(seconds * 1000);
    const lastHeard = listener.lastHeard(who, OWN)!;
    record(`a speaker, ${inService ? "held by the service" : "held by nothing but its screen"}, ${seconds} s after leaving the screen`, {
      secondsStillHeard: Math.round(Math.max(0, lastHeard - left) / 1000),
      heardAtTheEnd: now() - lastHeard < 1000,
      of: seconds,
      heldOffScreen: held(),
    });
  }
  stop();
  await reciter.leave();
  await listener.leave();
}

const parts = process.argv.slice(2);
ready();
if (parts.length === 0 || parts.includes("sound")) await sound();
if (parts.length === 0 || parts.includes("background")) await background(Number(process.env.OFF_SCREEN_SECONDS ?? 90));
process.exit(0);
