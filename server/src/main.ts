/**
 * The program beside the voice server (ADR 0059; docs/specs/realtime.md, "The program on the Mac"). It keeps one
 * outgoing connection to the service's orders, carries each out on the voice server of this Mac, writes back what
 * that server answered, and says at the rules' interval that both are there. Beside that it hands the service the ayah
 * a live's reciter was heard at (`places.ts`), when another program hears him (`follow.ts`). It is started with the
 * voice server by `server/start.sh`, which hands it its settings and stops the one when the other ends.
 *
 * What it prints is for whoever stands at the Mac: the kind of each order and its answer, and what it cannot reach.
 * Never a room, a person, a key or its word.
 */
import { join } from "node:path";
import { type Hands, Journal, Orders } from "./orders.ts";
import { Places } from "./places.ts";
import { Refusals } from "./refusals.ts";
import { NUMBERS } from "./rules.ts";
import { type Line, NotTaken, type Place, Service } from "./service.ts";
import { VoiceServer } from "./voice-server.ts";

const need = (name: string): string => {
  const value = process.env[name]?.trim();
  if (!value) {
    console.error(`The program has no ${name}. Start it with server/start.sh.`);
    process.exit(2);
  }
  return value;
};

const project = need("FIREBASE_PROJECT");
const place: Place = {
  project,
  apiKey: need("FIREBASE_API_KEY"),
  functions: process.env.VOICE_FUNCTIONS ?? `https://europe-west1-${project}.cloudfunctions.net`,
};
if (process.env.VOICE_EMULATORS === "yes") {
  // The tests' own, on this Mac (`firebase/emulator.json`), and for a made-up project alone.
  if (!project.startsWith("demo-")) throw new Error("the emulators are for a made-up project");
  place.emulators = { auth: "http://127.0.0.1:9109", store: { host: "127.0.0.1", port: 8180 } };
}

const said = (words: string): void => console.log(`${new Date().toTimeString().slice(0, 8)} ${words}`);
let lastSaid = "";
/** What stays so is said once. */
const saidOnce = (words: string): void => {
  if (words !== lastSaid) said(words);
  lastSaid = words;
};

const service = new Service(place, need("VOICE_PROGRAM_WORD"));
const voice = new VoiceServer(
  process.env.VOICE_SERVER ?? "http://127.0.0.1:7880",
  { name: need("LIVEKIT_API_KEY"), secret: need("LIVEKIT_API_SECRET") },
  () => service.now(),
);
const since = Date.now();
const refusals = new Refusals(voice, join(need("VOICE_KEPT"), "refused.txt"));
const places = new Places(voice, (live, heard) => service.place(live, heard));
const hands: Hands = {
  carryOut: (order) => (order.kind === "SetPlace" ? places.carryOut(order) : refusals.carryOut(order)),
  missed: (order) => order.kind === "SetPlace" && places.missed(order.room),
};
const orders = new Orders(hands, new Journal(join(need("VOICE_KEPT"), "orders-done.txt"), since), () => service.now(), said);
const sleep = (ms: number): Promise<void> => new Promise((resolve) => setTimeout(resolve, ms));

let line: Line | null = null;
let ending = false;

/** Opens a new line before the old one is let go, so that no order falls between them; one fetched on both is one. */
async function renew(): Promise<void> {
  const before = line;
  let opened: Line | null = null;
  opened = await service.listen(
    (number, order) => orders.answer(number, order),
    (why) => {
      saidOnce(`The orders are no longer heard (${why}). Trying again.`);
      if (line === opened) line = null;
    },
  );
  line = opened;
  await before?.close();
}

/** Keeps a line open: a new one when there is none, and in good time before the sign-in of the present one ends. */
async function keepListening(): Promise<void> {
  for (let wait = 1000; !ending; ) {
    const due = line === null || service.now() > line.until - NUMBERS.signInFor / 2;
    if (due) {
      try {
        await renew();
        wait = 1000;
        saidOnce("Listening for the service's orders.");
        void sayAlive();
      } catch (error) {
        saidOnce(`Not listening: ${error instanceof NotTaken ? error.message : "unexpected"}. Trying again.`);
        await sleep(wait);
        wait = Math.min(wait * 2, 30_000);
        continue;
      }
    }
    await sleep(1000);
  }
}

/** Says that both are there, and only when they are: the orders are heard, and the voice server answers. */
async function sayAlive(): Promise<void> {
  if (line === null || !line.listening) return saidOnce("Not said to be there: the orders are not heard.");
  if (!(await voice.there())) return saidOnce("Not said to be there: the voice server does not answer.");
  try {
    await service.alive(since);
    saidOnce("Listening for the service's orders. The service knows that the voice server is there.");
  } catch (error) {
    saidOnce(`Not said to be there: ${error instanceof NotTaken ? error.message : "unexpected"}.`);
  }
}

async function end(): Promise<void> {
  if (ending) return;
  ending = true;
  await line?.close();
  process.exit(0);
}
process.on("SIGINT", () => void end());
process.on("SIGTERM", () => void end());

/**
 * A voice server that was started again has forgotten whom it refuses. Until it took every one again no order is heard,
 * and so no room is made: that would be open to whoever saved a pass or a leave (`refusals.ts`).
 */
async function tellAgain(): Promise<void> {
  for (let wait = 250; !ending; wait = Math.min(wait * 2, 5000)) {
    if (await refusals.tellAgain()) return;
    saidOnce("Not listening: the voice server did not take again whom it refuses. Trying again.");
    await sleep(wait);
  }
}

setInterval(() => {
  refusals.forget();
  void sayAlive();
}, NUMBERS.aliveEvery);

/** The place of each live, once a second and never two looks at once. Without the service there is nobody to tell. */
const LOOK_EVERY_MS = 1000;
let looking = false;
setInterval(() => {
  if (looking || line === null || !line.listening) return;
  looking = true;
  void places.look().catch(() => {}).then(() => {
    looking = false;
  });
}, LOOK_EVERY_MS);

await tellAgain();
await keepListening();
