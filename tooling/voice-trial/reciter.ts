/**
 * The other side of a live for a drive with two sides (docs/testing/live.md, layer 5): the reciter, on this Mac, of a
 * live that a developer's build of the app is in as a listener. Everything between the two is real: the functions and
 * the rules in the Firebase emulator suite, the voice server of this Mac, and the program that carries out the
 * service's orders. What he does is asked for over HTTP, so that a hand at the keyboard or a scripted flow can ask it;
 * and what reaches a listener's ear is measured by a second person of this program's, who only listens.
 *
 *   VOICE_PORT=17880 server/try.sh "node --experimental-strip-types ../../tooling/voice-trial/reciter.ts 18556"
 *
 * [18556] is the port the app's emulator was given for its controller (`-grpc 18556`): `/voice` then puts a voice in its
 * microphone (`emulator-microphone.ts`), to be asked for once the app has it open. The emulator is started
 * with `-no-audio` besides, as every one is. The app beside it:
 *
 *   ./gradlew :app:android:installDirectDebug -Palbayt.emulators=layla -Palbayt.voiceServer=ws://10.0.2.2:17880
 *
 * He begins at once and recites one tone. Then, on port 17891 (the voice server's and eleven):
 *
 *   /break /play /end                      his button, and the end
 *   /accept /decline                       the first who asks to join
 *   /mute /down /remove                    the first on the stage beside him
 *   /state                                 the live, who asks, who is on the stage, and who was heard how long ago
 *   /sounds?ms=3000                        what reached the listener of everyone but him: each stretch of a voice, and
 *                                          how many frames came at all, which is none from a closed microphone
 *   /short?ms=300                          a recitation of so long, a pause, and then what `/opens` says
 *   /opens                                 how long after his last press whoever sits beside him is open and heard
 *   /voice /novoice                        a voice in the microphone of the app's emulator, on and off
 *   /quiet /recite                         his own tone, off and on
 *   /place?ayah=143                        he is at another ayah of البقرة
 *   /chat?open=1                           he turns the chat on for everyone, or off (open=0)
 *   /write?text=...                        «عمر», who listens beside the app, writes a message
 *   /many?n=400   /rate?ms=250   /hush     so many of them; one every so often, until it is enough
 *   /stop                                  he stops the app's person from writing until the end
 *   /said                                  what that other listener is sent of the chat, and how many messages stand
 *                                          reported, which is his to know, and is not asked while he is cut off
 *   /report?by=3                           «عمر»'s last message is reported by so many of those who listen beside him: for
 *                                          that they are here (LISTENERS=4 for three). The third hides it from everyone
 *   /react?text=...&as=Like                that other listener says «أعجبني» of the message with these words, or
 *                                          «لم يعجبني» (as=Dislike), or takes it back (no `as`)
 *   /liked                                 what he and that listener are each sent of it, for the last five messages
 *   /role?is=Moderator                     he owns the house, and gives the app's person this role, or takes it (is=Member)
 *   /told                                  the nudges he was told of: how many, the last one's ayah, word and name, how many
 *                                          were taken back; and how many of all these «عمر» was told of
 *   /hand?up=1                             «عمر» asks to join the stage, or takes his hand back (up=0)
 *   /speak                                 in a seat he opens his microphone, once in each, and sends a tone of his own
 *   /sees                                  what «عمر» is sent of the live and of himself, why the live ended, and whether the
 *                                          reciter hears him
 *   /kept?text=...                         whether the service holds these words anywhere, in any document
 *   /gone                                  his phone is cut off: it says nothing more, and leaves the sound
 *   /back                                  it is there again, by the way a phone comes back
 *   /there                                 whether the app's phone is in the live's sound, and since or until when
 *   /silence?ms=15000                      the voice server says nothing for so long: a connection that is lost
 *
 * With WHEEL=yes the program that hears him runs too (`server/follow.sh --wheel`), and the wheels follow him: he
 * recites الفاتحة, each ayah a tone of its own, which is what the trial's engine knows (`pitch-engine/`). Then also:
 *   /tone?ayah=3                           he recites this ayah (not the fifth, which that engine is too slow for)
 *   /deaf /hearing                         the program is killed, and started again
 */
import { execFileSync } from "node:child_process";
import { randomUUID } from "node:crypto";
import { createServer } from "node:http";
import { allText, did, look, member } from "../../firebase/functions/emulator/world.ts";
import { EmulatorMicrophone } from "./emulator-microphone.ts";
import { Program, anEar } from "./follow-program.ts";
import { InLive, type Seen, closed, house } from "./in-live.ts";
import { PITCHES, PORT, VOICE, identity, now, sleep } from "./world.ts";

const RECITER = 400;
const OMAR = 1000;
const emulator = Number(process.argv[2] ?? 0);
/** How many listen beside the app, «عمر» the first of them. */
const LISTENERS = Number(process.env.LISTENERS ?? 1);
const say = (words: string): void => console.log(`# ${new Date().toTimeString().slice(0, 8)} ${words}`);

const top = await house();
const ears = process.env.WHEEL === "yes" ? anEar() : null;
let program = ears === null ? null : new Program(ears.ear, { wheel: true });
/** What he recites, and where he begins. */
const surah = ears === null ? 2 : 1;
const portion = ears === null ? { kind: "Hizb", number: 3 } : { kind: "Surah", number: surah };
const plan = { title: "تلاوة المساء", portion, day: 20_000, minute: 900, repeat: "Once", days: [] };
const live = (await did("house", top.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
const reciter = new InLive(top, live);
const omar = await member();
await did("account", omar.token, { ask: "name", name: "عمر" });
const ear = new InLive(omar, live);
let held: Seen = await reciter.ask("Begin");
await reciter.ask({ ask: "MovePlace", ayah: { surah, ayah: ears === null ? 142 : 1 } });
await ear.ask({ ask: "Enter", way: "Inside" });
await reciter.hears();
await reciter.sound.speak(RECITER);
await ear.hears();
const more: InLive[] = [];
while (more.length < LISTENERS - 1) {
  const one = new InLive(await member(), live);
  await one.ask({ ask: "Enter", way: "Inside" });
  more.push(one);
}
let microphone: EmulatorMicrophone | null = null;
// Each says that it is there, as the app does; and the live is read by it.
let away = false;
const shows = (seen: Seen | null): Seen => (held = seen ?? held);
setInterval(() => void (away ? ear : reciter).follow().then(shows).catch(() => {}), 1000);
setInterval(() => void [ear, ...more].forEach((one) => one.follow().catch(() => {})), 5000);

/** The app's phone in the live's sound: who is there and is none of this program's. */
const mine = () => [...ear.sound.room.remoteParticipants.keys()].find((who) => who !== reciter.name && !more.some((one) => one.name === who));
let inTheSound = { there: false, since: now() };
setInterval(() => {
  const there = mine() !== undefined;
  if (there !== inTheSound.there) {
    inTheSound = { there, since: now() };
    say(there ? "the app's phone is in the sound" : "the app's phone is out of the sound");
  }
}, 50);

/** Back from a cut he has a connection of its own, and his microphone opens with his play, as in his app. */
let silentSince = false;
async function speaksAgain(): Promise<void> {
  if (!silentSince) return;
  await reciter.sound.speakOnceGiven(RECITER);
  silentSince = false;
}

/** His phone is cut off, as the service sees it: it is not heard from again, and is not in the sound. */
async function gone(): Promise<object> {
  away = true;
  await reciter.sound.leave();
  return {};
}

/** It is there again: he enters as his app does, and his tone is in the sound; reciting is his own press. */
async function back(): Promise<object> {
  held = await reciter.ask({ ask: "Enter", way: "Inside" });
  away = false;
  await reciter.hears();
  silentSince = true;
  if (held.view.phase === "Reciting") await speaksAgain();
  return { phase: held.view.phase };
}

const others = () => held.view.stage.filter((seat) => seat.person !== top.id);
const nameOf = (person: string): string => identity(person, live);
const ms = (value: number | undefined): number | null => (value === undefined ? null : Math.round(value));

/** Everyone but the reciter who reached the ear in the last [last] milliseconds: each stretch, by how long ago. */
function sounds(last: number): string[] {
  const out: string[] = [];
  const since = now() - last;
  for (const [who, heard] of ear.sound.heard) {
    if (who === reciter.name) continue;
    let from: number | null = null;
    let to = 0;
    for (const { at, loud } of heard.sounds.filter((each) => each.at >= since)) {
      if (loud <= VOICE) continue;
      // Between two words of one voice there is a third of a second at most.
      if (from === null || at - to > 350) {
        if (from !== null) out.push(`${Math.round(from - now())} to ${Math.round(to - now())}`);
        from = at;
      }
      to = at;
    }
    if (from !== null) out.push(`${Math.round(from - now())} to ${Math.round(to - now())}`);
  }
  return out;
}

/**
 * When each frame (ten milliseconds of sound) reached the ear from anyone but the reciter, loud or not: a microphone
 * that is open sends a hundred a second whatever is in them, and one that is closed sends none at all.
 */
function frames(since: number): number[] {
  const others = [...ear.sound.heard].filter(([who]) => who !== reciter.name);
  return others.flatMap(([, heard]) => heard.sounds.map(({ at }) => at).filter((at) => at >= since)).sort((a, b) => a - b);
}

/** When he last pressed something. */
let lastPress = now();

async function asked(what: string | object): Promise<object> {
  const pressed = (lastPress = now());
  held = await reciter.ask(what);
  return { answeredAfter: ms(now() - pressed), phase: held.view.phase };
}

/** Whoever sits beside him opens by themselves: how long after his press the live says so, and they are heard. */
async function opens(): Promise<object> {
  let said: number | undefined;
  let heard: number | undefined;
  const asked = now();
  while (now() - asked < 10_000 && (said === undefined || heard === undefined)) {
    if (said === undefined && (await reciter.see()).view.stage.some((seat) => seat.person !== top.id && seat.micOpen)) said = now();
    heard ??= frames(lastPress)[0];
    await sleep(10);
  }
  return { theLiveSaysSoAfter: ms(said === undefined ? undefined : said - lastPress), heardAfter: ms(heard === undefined ? undefined : heard - lastPress) };
}

/** He recites for so long, and pauses: who sits beside him is put out of the room by the first, and heard after the second. */
async function short(url: URL): Promise<object> {
  held = await reciter.ask("Resume");
  await speaksAgain();
  await sleep(Number(url.searchParams.get("ms") ?? 300));
  lastPress = now();
  held = await reciter.ask("StartBreak");
  return opens();
}

/** A voice begins only in a microphone that is open: the emulator ends otherwise (`emulator-microphone.ts`). */
async function voice(): Promise<object> {
  for (let tries = 0; frames(now() - 300).length === 0; tries += 1) {
    if (tries === 50) throw new Error("no microphone of the app's is open");
    await sleep(200);
  }
  await (microphone ??= new EmulatorMicrophone(emulator)).speak();
  return {};
}

/** Play, with everyone who spoke until then listened to for two seconds after. */
async function play(): Promise<object> {
  const speakers = others().map((seat) => seat.person);
  const pressed = (lastPress = now());
  held = await reciter.ask("Resume");
  const answered = now();
  await speaksAgain();
  await sleep(2000);
  const last = speakers.map((person) => ear.sound.lastVoice(nameOf(person))).filter((at) => at !== undefined);
  const latest = last.length > 0 ? Math.max(...last) : undefined;
  const frame = frames(pressed - 3000).at(-1);
  return {
    phase: held.view.phase,
    answeredAfter: ms(answered - pressed),
    lastHeardAfterThePress: ms(latest === undefined ? undefined : latest - pressed),
    lastHeardAfterTheAnswer: ms(latest === undefined ? undefined : latest - answered),
    // The last frame that came at all, with a voice in it or not.
    lastFrameAfterThePress: ms(frame === undefined ? undefined : frame - pressed),
    lastFrameAfterTheAnswer: ms(frame === undefined ? undefined : frame - answered),
    reciterStillHeard: reciter.sound !== undefined && (ear.sound.lastHeard(reciter.name, RECITER) ?? 0) > answered,
  };
}

// The chat, from his side and from another listener's.
let written = 0;
let writing: NodeJS.Timeout | undefined;
const writes = (text: string, more: object = {}) => ear.tries({ ask: "Write", message: randomUUID(), text, ...more });

/** The message that says what the address gives under [key], as the listener is sent it. */
async function saying(url: URL, key: string) {
  const text = url.searchParams.get(key);
  if (text === null) return undefined;
  const found = (await ear.see()).view.messages.find((each) => each.text === text);
  if (found === undefined) throw new Error(`no message says «${text}»`);
  return found;
}

/** Writes, answering the message that says `answers` and naming, at the end, whoever wrote the one that says `names`. */
async function writesTo(url: URL) {
  const answered = await saying(url, "answers");
  const named = await saying(url, "names");
  const name = named === undefined ? undefined : `@${held.faces[named.by]?.name ?? ""}`;
  const text = [url.searchParams.get("text") ?? "", ...(name === undefined ? [] : [name])].join(" ");
  const mentions =
    named === undefined || name === undefined ? [] : [{ person: named.by, start: text.length - name.length, length: name.length }];
  return writes(text, { ...(answered === undefined ? {} : { replyTo: answered.message }), mentions });
}
const another = () => writes(`رسالة رقم ${(written += 1).toLocaleString("ar-EG", { useGrouping: false })} عن هذه الآية`);

// The app's person runs the live too (M1, M2, M5): what they need of others, and what each of these is sent of it.
const moderated: Record<string, (url: URL) => Promise<object>> = {
  "/role": async (url) => {
    const kept = (await look(`liveStates/${live}`)) as { people: Record<string, unknown> };
    const theirs = Object.keys(kept.people).find((id) => ![reciter, ear, ...more].some((one) => one.who.id === id));
    if (theirs === undefined) throw new Error("the app's person is not in the live");
    const is = url.searchParams.get("is") ?? "Moderator";
    await did("house", top.token, { ask: "give", of: theirs, to: is });
    return { is };
  },
  "/told": async () => {
    await Promise.all([reciter.follow().then(shows), ear.follow()]);
    const nudges = reciter.told.filter(({ what }) => what === "Nudged");
    const last = nudges.at(-1);
    return {
      nudges: nudges.length,
      last: last === undefined ? null : { ayah: last.ayah?.ayah, word: last.word ?? null, by: last.name },
      takenBack: reciter.told.filter(({ what }) => what === "NudgeTakenBack").length,
      toOmar: ear.told.filter(({ what }) => what.startsWith("Nudge")).length,
    };
  },
  "/hand": async (url) => ({ refused: await ear.tries(url.searchParams.get("up") === "0" ? "TakeBackHand" : "RaiseHand") }),
  "/speak": async () => {
    const refused = await ear.tries("OpenMic");
    if (refused === null) await ear.sound.speakOnceGiven(OMAR);
    return { refused };
  },
  "/sees": async () => {
    const seen = await ear.see();
    if (seen.over !== undefined) return { phase: "Ended", ended: seen.over.reason };
    const { phase, endReason, place, stage, me } = seen.view;
    const seat = stage.find(({ person }) => person === omar.id);
    // A tone of his own, by the reciter's ear: a closed microphone's silence is handed out as frames too.
    const heard = now() - (reciter.sound.lastHeard(ear.name, OMAR) ?? Number.NEGATIVE_INFINITY) < 1000;
    return { phase, ended: endReason ?? null, place: place?.ayah ?? null, seat: seat !== undefined, open: seat?.micOpen === true, heard, stopped: me.stoppedWriting, removed: me.removed };
  },
  "/report": async (url) => {
    const by = Number(url.searchParams.get("by") ?? 1);
    if (more.length < by) throw new Error(`${more.length} listen beside him: LISTENERS=${by + 1} brings ${by}`);
    const message = (await ear.see()).view.messages.filter((each) => each.by === omar.id).at(-1)?.message;
    if (message === undefined) throw new Error("he has written nothing that is there");
    const answers = await Promise.all(more.slice(0, by).map((one) => one.tries({ ask: "Report", message })));
    return { refused: answers.find((no) => no !== null) ?? null };
  },
};

// Where he is, for a wheel that has to turn.
const place = (url: URL) => asked({ ask: "MovePlace", ayah: { surah, ayah: Number(url.searchParams.get("ayah") ?? 143) } });

// The program that hears him.
const hears: Record<string, (url: URL) => Promise<object>> = {
  "/tone": async (url) => (reciter.sound.tone(PITCHES[Number(url.searchParams.get("ayah") ?? 1) - 1]), {}),
  "/deaf": async () => (await program?.end("SIGKILL"), {}),
  "/hearing": async () => {
    if (ears !== null) program = new Program(ears.ear, { wheel: true });
    return {};
  },
};

const chats: Record<string, (url: URL) => Promise<object>> = {
  "/chat": (url) => asked(url.searchParams.get("open") === "0" ? "CloseChat" : "OpenChat"),
  "/write": async (url) => ({ refused: await writesTo(url) }),
  "/many": async (url) => {
    for (let n = Number(url.searchParams.get("n") ?? 400); n > 0; n -= 1) await another();
    return { written };
  },
  "/rate": async (url) => {
    clearInterval(writing);
    writing = setInterval(() => void another().catch(() => {}), Number(url.searchParams.get("ms") ?? 250));
    return {};
  },
  "/hush": async () => (clearInterval(writing), { written }),
  // Whoever wrote and is none of this program's.
  "/stop": async () => {
    const theirs = held.view.messages.map(({ by }) => by).find((by) => by !== omar.id && by !== top.id);
    if (theirs === undefined) throw new Error("the app's person has written nothing");
    return asked({ ask: "StopWriting", person: theirs });
  },
  "/said": async () => {
    const seen = (await ear.see()).view;
    // To ask for him would say that he is there.
    const reported = away ? null : ((await reciter.see()).view.running?.reportedMessages ?? []).length;
    return { chatOpen: seen.chatOpen, last: seen.messages.slice(-5).map(({ text }) => text), reported };
  },
  "/kept": async (url) => ({ kept: (await allText()).includes(url.searchParams.get("text") ?? "") }),
  "/react": async (url) => {
    const text = url.searchParams.get("text") ?? "";
    const about = (await ear.see()).view.messages.find((each) => each.text === text);
    if (about === undefined) throw new Error(`no message says «${text}»`);
    return { refused: await ear.tries({ ask: "React", message: about.message, reaction: url.searchParams.get("as") }) };
  },
  "/liked": async () => {
    const of = async (who: typeof ear) =>
      (await who.see()).view.messages.slice(-5).map(({ text, likes, mine, dislikes }) => ({ text, likes, mine, dislikes }));
    return { he: await of(reciter), listener: await of(ear) };
  },
  // What each of the last messages answers and whom it names, as the reciter is sent it.
  "/answers": async () => {
    const said = (await reciter.see()).view.messages;
    const words = (id?: string | null) => (id == null ? null : (said.find((each) => each.message === id)?.text ?? "gone"));
    return {
      last: said.slice(-5).map(({ text, replyTo, mentions }) => ({
        text,
        answers: words(replyTo),
        names: (mentions ?? []).map((each) => text.slice(each.start, each.start + each.length)),
      })),
    };
  },
};

const does: Record<string, (url: URL) => Promise<object>> = {
  ...chats,
  ...moderated,
  ...(ears === null ? {} : hears),
  "/place": place,
  "/state": async () => ({
    phase: held.view.phase,
    listeners: held.view.listeners,
    asks: (held.view.running?.hands ?? []).map((hand) => held.faces[hand.person]?.name ?? hand.person),
    stage: others().map((seat) => ({
      name: held.faces[seat.person]?.name ?? null,
      micOpen: seat.micOpen,
      heardAgo: ms(now() - (ear.sound.lastVoice(nameOf(seat.person)) ?? Number.NaN)),
    })),
  }),
  "/sounds": async (url) => {
    const last = Number(url.searchParams.get("ms") ?? 3000);
    const loudest = Math.max(0, ...[...ear.sound.heard].flatMap(([who, heard]) =>
      who === reciter.name ? [] : heard.sounds.filter(({ at }) => at >= now() - last).map(({ loud }) => loud)));
    return { stretches: sounds(last), frames: frames(now() - last).length, loudest };
  },
  "/break": () => asked("StartBreak"),
  "/play": play,
  "/end": () => asked({ ask: "End", keepChat: false }),
  "/accept": async () => asked({ ask: "Accept", person: (await first("hands")) }),
  "/decline": async () => asked({ ask: "Decline", person: (await first("hands")) }),
  "/mute": async () => asked({ ask: "Mute", person: await first("stage") }),
  "/down": async () => asked({ ask: "TakeDown", person: await first("stage") }),
  "/remove": async () => asked({ ask: "Remove", person: await first("stage") }),
  "/opens": opens,
  "/short": short,
  "/voice": voice,
  "/novoice": async () => (microphone?.quiet(), {}),
  "/quiet": async () => (reciter.sound.tone(0), {}),
  "/recite": async () => (reciter.sound.tone(RECITER), {}),
  "/gone": gone,
  "/back": back,
  "/there": async () => ({ there: inTheSound.there, ago: ms(now() - inTheSound.since) }),
  "/silence": async (url) => {
    const server = execFileSync("lsof", ["-nP", "-t", `-iTCP:${PORT}`, "-sTCP:LISTEN"]).toString().trim().split("\n")[0];
    process.kill(Number(server), "SIGSTOP");
    await sleep(Number(url.searchParams.get("ms") ?? 15_000));
    process.kill(Number(server), "SIGCONT");
    return {};
  },
};

/** The first who asks to join, or the first on the stage beside him; waited for, since a press is on its way. */
async function first(where: "hands" | "stage"): Promise<string> {
  for (let tries = 0; tries < 50; tries += 1) {
    const found = where === "stage" ? others()[0]?.person : held.view.running?.hands[0]?.person;
    if (found !== undefined) return found;
    await sleep(200);
  }
  throw new Error(where === "stage" ? "nobody is on the stage beside him" : "nobody asks to join");
}

createServer((ask, answer) => {
  const url = new URL(ask.url ?? "/", "http://this-mac");
  const act = does[url.pathname];
  const reply = (status: number, body: object) => answer.writeHead(status, { "Content-Type": "application/json" }).end(`${JSON.stringify(body)}\n`);
  if (act === undefined) return void reply(404, { does: Object.keys(does) });
  act(url).then(
    (body) => {
      say(`${url.pathname} ${JSON.stringify(body)}`);
      reply(200, body);
    },
    (error: Error) => reply(500, { error: error.message }),
  );
}).listen(PORT + 11, "127.0.0.1", () => say(`the live is on air; ask on port ${PORT + 11}`));

for (const signal of ["SIGINT", "SIGTERM"] as const) {
  process.on(signal, () => {
    microphone?.quiet();
    void Promise.all([closed(), program?.end()]).finally(() => {
      ears?.gone();
      process.exit(0);
    });
  });
}
