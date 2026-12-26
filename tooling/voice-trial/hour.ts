/**
 * The owner's hour, the part where his own voice is heard (docs/research/voice-server.md, "For the owner's hour",
 * steps 7 to 9). His phone speaks with its microphone and no pitch; the Android emulator on this Mac listens and
 * plays what it hears through the Mac's speakers. This script is the service: it makes the room, hands both their
 * passes, and gives or takes the phone's leave to speak when it is told to on its input.
 *
 *   tooling/voice-trial/server.sh                                   in another window
 *   TRIAL_DEVICE=<the phone's serial> PHONE_URL=ws://<this Mac on the Wi-Fi>:7880 \
 *     node --experimental-strip-types tooling/voice-trial/hour.ts [minutes]
 *
 * A file `build/voice-trial/leave` holding `off` or `on` takes or gives the leave while it runs. Passes are handed
 * to the phones and never printed.
 */
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync, writeFileSync } from "node:fs";
import { homedir } from "node:os";
import { join } from "node:path";
import { KEPT, aRoom, identity, makeRoom, passFor, people, setLeave, sleep } from "./world.ts";

const ADB = join(homedir(), "Library/Android/sdk/platform-tools/adb");
const APP = "app.albayt.tooling.voiceclient";
const PHONE = process.env.TRIAL_DEVICE ?? "";
const EAR = "emulator-5554";
const TO_PHONE = process.env.PHONE_URL ?? "";
if (!PHONE || !TO_PHONE) throw new Error("name the phone (TRIAL_DEVICE) and this Mac's address on the Wi-Fi (PHONE_URL)");
const minutes = Number(process.argv[2] ?? 6);

const adb = (device: string, ...args: string[]): string => execFileSync(ADB, ["-s", device, ...args], { encoding: "utf8" });
const start = (device: string, url: string, pass: string, speak: number): void => {
  for (const permission of ["RECORD_AUDIO", "POST_NOTIFICATIONS", "ACCESS_LOCAL_NETWORK"]) {
    try { adb(device, "shell", "pm", "grant", APP, `android.permission.${permission}`); } catch { /* an older Android has no such permission */ }
  }
  adb(device, "shell", "am", "force-stop", APP);
  adb(device, "shell", "am", "start", "-n", `${APP}/.TrialActivity`, "--es", "url", url, "--es", "pass", pass, "--ei", "speak", String(speak), "--ez", "service", "true");
};

const room = aRoom("hour");
await makeRoom(room);
start(EAR, "ws://10.0.2.2:7880", passFor(room, "mac-ear", false), 0);
// VOICE: -1 the microphone as it is, -2 with echo and rumble taken out, -3 cleaned whole (noise out, loudness evened).
start(PHONE, TO_PHONE, passFor(room, "owner-phone", true), Number(process.env.VOICE ?? -3));
const who = identity("owner-phone", room);
const flag = join(KEPT, "leave");
writeFileSync(flag, "on");
let leave = true;
console.log(`# the room is open for ${minutes} minutes: the phone speaks, the Mac's emulator listens`);
const until = Date.now() + minutes * 60_000;
while (Date.now() < until) {
  await sleep(1000);
  const wanted = existsSync(flag) ? readFileSync(flag, "utf8").trim() !== "off" : true;
  if (wanted !== leave) {
    leave = wanted;
    await setLeave(room, who, leave);
    console.log(`# ${new Date().toLocaleTimeString()} leave to speak: ${leave ? "given" : "taken"}`);
  }
  if (Math.floor((until - Date.now()) / 1000) % 20 === 0) {
    const there = ((await people(room)).body.participants as { identity: string; tracks?: unknown[] }[] | undefined) ?? [];
    console.log(`# in the room: ${there.length}; the phone publishes: ${there.some((p) => p.identity === who && (p.tracks?.length ?? 0) > 0)}`);
  }
}
for (const device of [EAR, PHONE]) adb(device, "shell", "am", "force-stop", APP);
console.log("# the hour's room is closed");
