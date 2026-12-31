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
 *   /role?who=1&is=Moderator                 one of them has this role in the house, or none (is=Member): before /in
 *   /nudge?who=1&word=4                      as a moderator, nudges the reciter at the ayah he is at, or at a word of it;
 *                                            sooner than the rules let them nudge again, it waits until they may
 *   /unnudge?who=1                           takes that back, within the rules' five seconds
 *   /state                                   what each of them is sent: the state, the chat, and what was done to them
 *   /voice?port=18556                        a voice counts in the emulator's microphone from now on (`EmulatorMicrophone`):
 *                                            asked for only while the app has that microphone open; from=178000 begins so far into it
 *   /sound?ms=10000                          what reached the first of them of the app's sound: how many packets, how many
 *                                            were lost on the way, and the longest wait between two looks with a new one
 *   /kept?text=...                           whether the service holds these words anywhere, in any document
 *   /server?gone=10000                       the voice server is stopped, and started again after so long
 *   /server?still=10000                      it is there and says nothing for so long: a network that swallows
 *
 * With ENGINE=<the engine's folder> the program that hears her runs too (`server/follow.sh --wheel`), and RECORD names
 * the file of its record. RECITES=<a recitation, one channel of 48,000 samples a second> is then what /voice gives the
 * microphone, in the place of the voice that counts. The first of them writes each move of the wheel down, and /wheel
 * says where it is and what its head says.
 *
 * What the first of them is told and hears is written here as it changes, each line with its hour: the state, the
 * place, the ayah that is shown, the stage, the chat, and every second in which nothing came of the app's sound. So a
 * reciter who loses his network, leaves his page or locks his phone is followed from outside.
 *
 * What came is known by the voice in it, once there is one. Without one it is counted in packets, by the listening
 * phone's own statistics: a quiet microphone sends about one in 400 ms. The frames a library hands out prove nothing:
 * where no packet comes it goes on handing out silence.
 */
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { randomUUID } from "node:crypto";
import { createServer } from "node:http";
import { type Person, allText, change, did, member } from "../../firebase/functions/emulator/world.ts";
import { EmulatorMicrophone } from "./emulator-microphone.ts";
import { Program } from "./follow-program.ts";
import { InLive, type Seen, closed, open } from "./in-live.ts";
import { KEPT, PORT, VOICE, now, sleep } from "./world.ts";
import { Wheel } from "./wheels.ts";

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

/** The program that hears her, with the real engine. */
const { ENGINE, RECORD } = process.env;
const program = ENGINE === undefined ? null : new Program(ENGINE, { wheel: true, record: RECORD, kept: KEPT });
let wheel: Wheel | undefined;
let turned = 0;
setInterval(() => {
  if (wheel === undefined || wheel.shown.length === turned) return;
  for (const { ayah, head } of wheel.shown.slice(turned)) say(`wheel: ${ayah} ${head}`);
  turned = wheel.shown.length;
}, 50);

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

/**
 * Stopped for good, with every room in it, and started again with the same key, as its keeper on the Mac would. Only
 * one of the trial's own: on the usual port it may be the one that somebody holds a live on.
 */
async function restarted(gone: number): Promise<void> {
  if (process.env.VOICE_PORT === undefined) throw new Error("give the trial a voice server of its own: VOICE_PORT");
  const it = server();
  process.kill(it, "SIGTERM");
  // Told once, it waits for everyone in its rooms to go. Told again, it stops.
  await sleep(300);
  process.kill(it, "SIGTERM");
  await sleep(gone);
  ours = spawn(new URL("server.sh", import.meta.url).pathname, ["--alone"], { stdio: "ignore" });
}

const does: Record<string, (url: URL) => Promise<object>> = {
  "/in": async (url) => {
    const live = await onAir();
    inside = people.slice(0, number(url, "n", people.length)).map((person) => new InLive(person, live));
    // Each is in the live's voice room too, as a phone is: nobody can be let speak who is not there.
    for (const one of inside) {
      await one.ask({ ask: "Enter", way: "Inside" });
      await one.hears();
    }
    wheel?.stop();
    turned = 0;
    wheel = program === null ? undefined : new Wheel(inside[0]);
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
  // The owner of this house is the app's person, so nobody here can give a role: it is written as the administrator.
  "/role": async (url) => {
    const [person, role] = [people[number(url, "who", 1)], url.searchParams.get("is") ?? "Moderator"];
    await change(`accounts/${person.id}`, { role });
    return { role };
  },
  "/nudge": async (url) => {
    const one = who(url);
    const ayah = (await one.see()).view.place;
    const word = url.searchParams.has("word") ? number(url, "word", 1) : null;
    let refused = await one.tries({ ask: "Nudge", ayah, word });
    for (const began = now(); refused === "TooSoon" && now() - began < 11_000; await sleep(500)) {
      refused = await one.tries({ ask: "Nudge", ayah, word });
    }
    return { ayah, word, refused };
  },
  "/unnudge": async (url) => ({ refused: await who(url).tries("TakeBackNudge") }),
  "/state": async () => ({
    each: await Promise.all(inside.map(async (one, n) => {
      const seen = await one.see().catch((error: Error) => error.message);
      if (typeof seen === "string" || !seen.view) return { name: NAMES[n], sees: String(seen).slice(0, 200) };
      const { phase, chatOpen, messages, me } = seen.view;
      return { name: NAMES[n], phase, chatOpen, stopped: me.stoppedWriting, removed: me.removed, messages: messages.length, last: messages.slice(-5).map(({ text }) => text) };
    })),
  }),
  "/wheel": async () => ({ ayah: wheel?.now.ayah ?? null, head: wheel?.now.head ?? null }),
  "/voice": async (url) => {
    voice ??= new EmulatorMicrophone(number(url, "port", 18_556), process.env.RECITES);
    await voice.speak(number(url, "from", 0));
    return {};
  },
  "/sound": async (url) => {
    const last = number(url, "ms", 10_000);
    await sleep(last);
    const looks = came.filter(({ at }) => at >= now() - last);
    const waits = looks.slice(1).map(({ at }, n) => at - looks[n].at);
    const sum = (what: "packets" | "lost"): number => looks.reduce((all, look) => all + look[what], 0);
    return { packets: sum("packets"), lost: sum("lost"), longestWaitMs: Math.round(Math.max(0, ...waits)) };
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
/** Each look at which something new had come of the app's sound to the first of them: how much, and how much was lost. */
const came: { at: number; packets: number; lost: number }[] = [];
let counted = { packets: 0, lost: 0 };

/** What the first of them has been sent of sound until now. Nobody but the app sends any: the three are only let speak. */
async function countsPackets(): Promise<void> {
  const room = inside[0]?.sound?.room;
  if (room === undefined) return;
  const sum = { packets: 0, lost: 0 };
  // A phone with one connection for both ways has all of it under the way it speaks by.
  const { publisherStats, subscriberStats } = await room.getRtcStats();
  for (const { stats } of [...publisherStats, ...subscriberStats]) {
    if (stats.case !== "inboundRtp" || stats.value.stream?.kind !== "audio") continue;
    sum.packets += Number(stats.value.received?.packetsReceived ?? 0);
    sum.lost += Number(stats.value.received?.packetsLost ?? 0);
  }
  // A track that begins anew counts from nothing again.
  const packets = sum.packets >= counted.packets ? sum.packets - counted.packets : sum.packets;
  const lost = Math.max(0, sum.lost >= counted.lost ? sum.lost - counted.lost : sum.lost);
  counted = sum;
  if (packets === 0) return;
  came.push({ at: now(), packets, lost });
  if (came.length > 6000) came.shift();
}
let notCounted = "";
setInterval(() => void countsPackets().catch((error: Error) => {
  // Said once: a count that fails is not a count of nothing.
  if (error.message !== notCounted) say(`the packets cannot be counted: ${(notCounted = error.message).slice(0, 160)}`);
}), 100);

/** The voice in the app's microphone, once it was given one: the first of them hears it, or nothing of him. */
let voice: EmulatorMicrophone | undefined;
function heardAt(): number | undefined {
  if (voice === undefined) return came.at(-1)?.at;
  const loud = [...(inside[0]?.sound?.heard.values() ?? [])].map(({ sounds }) => sounds.findLast((each) => each.loud > VOICE)?.at ?? 0);
  return Math.max(0, ...loud) || undefined;
}
setInterval(() => {
  const latest = heardAt();
  if (latest === undefined) return;
  const waited = now() - latest;
  if (waited > 1000 && !quiet) say("ear: nothing of him for a second");
  if (waited <= 1000 && quiet) say("ear: he is heard");
  quiet = waited > 1000;
}, 50);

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
    void Promise.all([closed(), program?.end()]).finally(() => process.exit(0));
  });
}
