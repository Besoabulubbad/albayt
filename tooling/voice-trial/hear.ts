/**
 * A live that is really heard in a developer's build of the app, before the service gives passes
 * (docs/specs/realtime.md, "The stand-in in a developer's build"). The app's live is the stand-in's; this program is
 * what stands beside the voice server for it: it makes the live's room, stands a reciter in it who sends one steady
 * tone (400 Hz), and hands a listener's pass to an app that asks.
 *
 *   tooling/voice-trial/server.sh                                                in another window
 *   node --experimental-strip-types tooling/voice-trial/hear.ts [the live's id]  for the phones on this Wi-Fi
 *   ... with `server.sh --alone` and `hear.ts --alone`: for this Mac and its emulator only
 *
 * The app: ./gradlew :app:android:installDirectDebug -Palbayt.standIn=true -Palbayt.voiceServer=ws://<this Mac>:7880
 *
 * The key stays in this program. A pass is good for ten minutes, for listening alone, and is never printed. While it
 * runs, anybody on this Wi-Fi can ask it for one, and would hear the tone: stop it (Ctrl-C) when you are done.
 */
import { createServer } from "node:http";
import { Phone, asService, identity, makeRoom, passFor, people, sleep } from "./world.ts";

const PORT = 7890;
const TONE = 400;
const args = process.argv.slice(2);
const alone = args.includes("--alone");
/** The stand-in's one scripted live (`StandInHouse.scriptedLive`). */
const live = args.find((arg) => !arg.startsWith("--")) ?? "live-1";

await makeRoom(live);
const reciter = await Phone.join(passFor(live, "reciter", true), { listen: false });
await reciter.speak(TONE);

let phones = 0;
createServer((ask, answer) => {
  const url = new URL(ask.url ?? "/", "http://this-mac");
  if (url.pathname !== "/pass" || url.searchParams.get("room") !== live) {
    answer.writeHead(404).end();
    return;
  }
  phones += 1;
  answer.writeHead(200, { "Content-Type": "text/plain" }).end(passFor(live, `phone-${phones}`, false));
  console.log(`# ${new Date().toLocaleTimeString()} a pass was given (${phones})`);
}).listen(PORT, alone ? "127.0.0.1" : undefined);
console.log(`# the room «${live}» is open: a reciter sends ${TONE} Hz; passes are given on port ${PORT}`);

// Who listens, said when it changes; and the room's number, which only rises.
const own = identity("reciter", live);
let there = "";
let number = 0;
for (;;) {
  await sleep(1000);
  const inRoom = ((await people(live)).body.participants as { identity: string }[] | undefined) ?? [];
  const listeners = inRoom.map((one) => one.identity).filter((one) => one !== own).sort();
  if (listeners.join() === there) continue;
  there = listeners.join();
  number += 1;
  await asService("UpdateRoomMetadata", { room: live, metadata: String(number) }, { roomAdmin: true, room: live });
  console.log(`# ${new Date().toLocaleTimeString()} listening now: ${listeners.length}`);
}
