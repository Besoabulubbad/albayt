/**
 * The other side of a live for a drive in which the app recites (docs/testing/live.md, layer 5): three people, on this
 * Mac, who enter the live that a developer's build of the app begins, write in its chat, raise a hand and ask about
 * ayahs. Everything between the two is real: the functions and the rules in the Firebase emulator suite, the voice
 * server of this Mac, and the program that carries out the service's orders. What they do is asked for over HTTP, and
 * what each of them is sent is read back: so what the app did is held by what another phone sees of it.
 *
 *   VOICE_PORT=17880 server/try.sh "node --experimental-strip-types ../../tooling/voice-trial/listeners.ts fatima"
 *
 * [fatima] is the made-up person of the app's build. She is the owner of this house, so she may recite:
 *
 *   ./gradlew :app:android:installDirectDebug -Palbayt.emulators=fatima -Palbayt.voiceServer=ws://10.0.2.2:17880
 *
 * Once her live is on air, on port 17891 (the voice server's and eleven); [who] is 0, 1 or 2:
 *
 *   /in?n=3                                  the first so many enter it (three, unless it is said)
 *   /out?who=0                               one leaves it, as with «غادر البث»
 *   /write?who=0&text=...                    one message, or the rules' word for why not
 *   /many?n=400                              so many messages, from each in turn, as fast as the guard against
 *                                            flooding lets them: thirty at once, and two a second after
 *   /rate?ms=250   /hush                     a message every so often, until it is enough
 *   /hand?who=0                              asks to join
 *   /mic?who=0&open=1                        opens the microphone of their seat, or closes it (open=0)
 *   /about?who=0&surah=1&ayah=2&subject=0    asks about an ayah
 *   /state                                   what each of them is sent: the state, the chat, and what was done to them
 *   /sound?ms=10000                          what reached the ear of the first from the app's microphone: how many frames
 *                                            of ten milliseconds, and the longest wait between two
 *   /kept?text=...                           whether the service holds these words anywhere, in any document
 *   /server?gone=10000                       the voice server is stopped, and started again after so long
 *   /server?still=10000                      it is there and says nothing for so long: a network that swallows
 *
 * What the first of them is told and hears is written here as it changes, each line with its hour: the state, the
 * place, the ayah that is shown, the stage, the chat, and every wait of more than half a second for the next frame of
 * the app's sound. So a reciter who loses his network, leaves his page or locks his phone is followed from outside.
 */
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { randomUUID } from "node:crypto";
import { createServer } from "node:http";
import { type Person, allText, did, member } from "../../firebase/functions/emulator/world.ts";
import { InLive, type Seen, closed, open } from "./in-live.ts";
import { PORT, now, sleep } from "./world.ts";

const NAMES = ["سارة", "عمر", "نور"];
const say = (words: string): void => console.log(`# ${new Date().toISOString().slice(11, 23)} ${words}`);

await open(`${process.argv[2] ?? "fatima"}@example.com`);
const people: Person[] = [];
for (const name of NAMES) {
  const person = await member();
  await did("account", person.token, { ask: "name", name });
  people.push(person);
}
let inside: InLive[] = [];
let writing: NodeJS.Timeout | undefined;
let written = 0;

/** The live that the app has on air. */
async function onAir(): Promise<string> {
  const lives = (await did("house", people[0].token, { ask: "schedule" })).lives as { id: string; phase: string }[];
  const live = lives.find((each) => ["Reciting", "Break", "ReciterAway"].includes(each.phase));
  if (live === undefined) throw new Error("no live is on air");
  return live.id;
}

/** Who of the three is meant, and what else the address says. */
const who = (url: URL): InLive => {
  const one = inside[Number(url.searchParams.get("who") ?? 0)];
  if (one === undefined) throw new Error("nobody is inside: ask /in first");
  return one;
};
const words = (url: URL): string => url.searchParams.get("text") ?? "";
const number = (url: URL, name: string, otherwise: number): number => Number(url.searchParams.get(name) ?? otherwise);

const writes = (one: InLive, text: string): Promise<string | null> =>
  one.tries({ ask: "Write", message: randomUUID(), text });

/** The next message of a chat with many in it, from each in turn. */
const another = (): Promise<string | null> => {
  written += 1;
  return writes(inside[written % inside.length], `رسالة رقم ${written.toLocaleString("ar-EG", { useGrouping: false })} عن هذه الآية`);
};

/** The voice server this trial started, whoever started it: `server/try.sh` at first, and then this program. */
const server = (): number =>
  Number(execFileSync("lsof", ["-nP", "-t", `-iTCP:${PORT}`, "-sTCP:LISTEN"]).toString().trim().split("\n")[0]);
let ours: ChildProcess | undefined;

/** Stopped for good, with every room in it, and started again with the same key, as its keeper on the Mac would. */
async function restarted(gone: number): Promise<void> {
  process.kill(server(), "SIGTERM");
  await sleep(gone);
  ours = spawn(new URL("server.sh", import.meta.url).pathname, ["--alone"], { stdio: "ignore" });
}

const does: Record<string, (url: URL) => Promise<object>> = {
  "/in": async (url) => {
    const live = await onAir();
    inside = people.slice(0, number(url, "n", people.length)).map((person) => new InLive(person, live));
    for (const one of inside) await one.ask({ ask: "Enter", way: "Inside" });
    await inside[0].hears();
    return { inside: NAMES.slice(0, inside.length) };
  },
  "/out": async (url) => {
    const one = who(url);
    await one.ask("Leave");
    inside = inside.filter((each) => each !== one);
    return { inside: inside.length };
  },
  "/write": async (url) => ({ refused: await writes(who(url), words(url)) }),
  "/many": async (url) => {
    const began = Date.now();
    const refused = new Set<string>();
    for (let n = number(url, "n", 400); n > 0; n -= 1) {
      let why = await another();
      // One person writes ten in fifteen seconds at most (`LiveNumbers.messagesAtOnce`): the next one's turn, a little later.
      while (why === "TooSoon") {
        await sleep(500);
        why = await another();
      }
      if (why !== null) refused.add(why);
    }
    return { refused: [...refused], tookMs: Date.now() - began };
  },
  "/rate": async (url) => {
    clearInterval(writing);
    writing = setInterval(() => void another().catch(() => {}), number(url, "ms", 250));
    return {};
  },
  "/hush": async () => {
    clearInterval(writing);
    return { written };
  },
  "/hand": async (url) => ({ refused: await who(url).tries("RaiseHand") }),
  "/mic": async (url) => ({ refused: await who(url).tries(number(url, "open", 1) === 1 ? "OpenMic" : "CloseMic") }),
  "/about": async (url) => {
    const one = who(url);
    const subject = ((await one.see()) as Seen).subjects[number(url, "subject", 0)];
    const ayah = { surah: number(url, "surah", 1), ayah: number(url, "ayah", 2) };
    return { about: ayah, under: subject.name, refused: await one.tries({ ask: "AskAbout", ayah, subject: subject.id }) };
  },
  "/state": async () => ({
    each: await Promise.all(inside.map(async (one, n) => {
      const seen = await one.see().catch((error: Error) => error.message);
      if (typeof seen === "string" || !seen.view) return { name: NAMES[n], sees: String(seen).slice(0, 200) };
      const { phase, chatOpen, messages, me } = seen.view;
      return { name: NAMES[n], phase, chatOpen, stopped: me.stoppedWriting, removed: me.removed, messages: messages.length, last: messages.slice(-5).map(({ text }) => text) };
    })),
  }),
  "/sound": async (url) => {
    const last = number(url, "ms", 10_000);
    const heard = [...who(url).sound.heard.values()].flatMap(({ sounds }) => sounds.map(({ at }) => at));
    const came = heard.filter((at) => at >= now() - last).sort((a, b) => a - b);
    const waits = came.slice(1).map((at, n) => at - came[n]);
    return { frames: came.length, longestWaitMs: Math.round(Math.max(0, ...waits)) };
  },
  "/server": async (url) => {
    const gone = number(url, "gone", 0);
    if (gone > 0) {
      await restarted(gone);
    } else {
      const held = server();
      process.kill(held, "SIGSTOP");
      await sleep(number(url, "still", 10_000));
      process.kill(held, "SIGCONT");
    }
    say("the voice server is back");
    return {};
  },
  "/kept": async (url) => ({ kept: (await allText()).includes(words(url)) }),
};

/** What the first of them is told, in one line. */
function told({ view, faces }: Seen): string {
  const on = view.stage.map(({ person, micOpen }) => `${faces[person]?.name ?? "?"}${micOpen ? "" : " (closed)"}`);
  const at = (ayah: { surah: number; ayah: number } | null | undefined): string => (ayah ? `${ayah.surah}:${ayah.ayah}` : "none");
  return `${view.phase} ; sees ${at(view.place)} ; shown so far ${view.shown.map(at).join(" ") || "none"} ; stage ${on.join(", ")} ; chat ${view.chatOpen ? "on" : "off"}, ${view.messages.length}`;
}
let last = "";
let quiet = false;
setInterval(() => {
  void inside[0]?.see().then(
    (seen) => seen.view ? told(seen) : "nothing newer",
    (error: Error) => `not told: ${error.message.slice(0, 160)}`,
  ).then((words) => {
    if (words !== last && words !== "nothing newer") say(`told: ${words}`);
    if (words !== "nothing newer") last = words;
  });
}, 500);
setInterval(() => {
  const latest = Math.max(0, ...[...(inside[0]?.sound?.heard.values() ?? [])].map(({ sounds }) => sounds.at(-1)?.at ?? 0));
  if (latest === 0) return;
  const waited = now() - latest;
  if (waited > 500 && !quiet) say(`ear: nothing for ${Math.round(waited)} ms`);
  if (waited <= 500 && quiet) say("ear: the sound is here again");
  quiet = waited > 500;
}, 100);

// Each says that they are there, as the app does: a phone that is not heard from has left.
setInterval(() => inside.forEach((one) => void one.see().catch(() => {})), 5000);

createServer((ask, answer) => {
  const url = new URL(ask.url ?? "/", "http://this-mac");
  const act = does[url.pathname];
  const reply = (status: number, body: object) => answer.writeHead(status, { "Content-Type": "application/json" }).end(`${JSON.stringify(body)}\n`);
  if (act === undefined) return void reply(404, { does: Object.keys(does) });
  act(url).then(
    (body) => {
      if (url.pathname !== "/state") say(`${decodeURIComponent(url.pathname + url.search)} ${JSON.stringify(body).slice(0, 400)}`);
      reply(200, body);
    },
    (error: Error) => reply(500, { error: error.message }),
  );
}).listen(PORT + 11, "127.0.0.1", () => say(`the house is open; begin a live in the app, then ask on port ${PORT + 11}`));

for (const signal of ["SIGINT", "SIGTERM"] as const) {
  process.on(signal, () => {
    clearInterval(writing);
    ours?.kill("SIGTERM");
    void closed().finally(() => process.exit(0));
  });
}
