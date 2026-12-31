import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { after, before, test } from "node:test";
import { pathToFileURL } from "node:url";
import type * as Lives from "../src/accounts/lives.ts";
import type * as Onair from "../src/accounts/onair.ts";
import { type Doc, Store, anotherLive } from "./store.ts";

/**
 * The chat kept apart from its live (docs/specs/live-chat-apart.md), over the real functions and the real rules with
 * a database in memory, which says what each ask read, held and wrote: what the emulator cannot show. That a live
 * bears an eager chat is measured there (`emulator/load/chat.ts`).
 */
const out = "lib-chat";
let onair: typeof Onair;
let lives: typeof Lives;

before(async () => {
  rmSync(out, { recursive: true, force: true });
  execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
  const built = async (name: string) => import(pathToFileURL(`${process.cwd()}/${out}/accounts/${name}.js`).href);
  onair = (await built("onair")) as typeof Onair;
  lives = (await built("lives")) as typeof Lives;
  // The room is told of messages twice a second at most, and whoever writes waits for it. Only one test here has the time.
  pauses(0);
});
const pauses = (ms: number): void => void ((onair.WAITS as { chatWordEvery: number }).chatWordEvery = ms);
after(() => rmSync(out, { recursive: true, force: true }));

const SECOND = 1000;
const NOW = Date.UTC(2027, 0, 1, 15, 0);
const M = 1_000_000;
const ROLES = { ahmad: "Reciter", omar: "Moderator", sara: "Member", noor: "Member", salma: "Member", reem: "Member" };
type Who = keyof typeof ROLES;

interface Mention { person: string; start: number; length: number }
interface Line { message: string; by: string; text: string; at: number; reportedByMe: boolean; likes: number; mine: string | null; dislikes: number | null; replyTo: string | null; mentions: Mention[]; order?: number }
interface Given {
  number: number;
  same?: boolean;
  view: { number: number; messages: Line[]; phase: string; moderators: string[]; reactions?: boolean; running: { reportedMessages: { message: string; reports: number; hidden: boolean }[] } | null };
  chat?: { upTo: number | null; whole: boolean; messages: Line[]; gone: string[]; reported: { message: string }[] | null } | null;
  moderators?: string[];
  faces: Record<string, { name: string | null }>;
  told: { what: string; n: number }[];
  over?: { reason: string };
}

/** One phone of one person. [apart]: the new app, which is sent what it has not read; without it, today's. */
class Phone {
  held = 0;
  upTo: number | null = null;
  readonly shows = new Map<string, Line>();
  reported: { message: string }[] | null = null;
  /** Whom it knows to run the live, and whose name it has, of those it was last told of. */
  run: string[] = [];
  names: string[] = [];
  readonly live: Running;
  readonly who: Who;
  readonly name: string;
  readonly apart: boolean;
  constructor(live: Running, who: Who, name: string, apart: boolean) {
    [this.live, this.who, this.name, this.apart] = [live, who, name, apart];
  }

  private asked = (more: object) => ({ live: this.live.id, phone: this.name, newer: this.held || undefined, ...(this.apart ? { chat: this.upTo, blocked: this.live.blocks.has(this.who) ? 1 : 0 } : {}), ...more });
  private async take(answer: Promise<unknown>): Promise<Given | string> {
    const said = (await answer) as { done?: Given; refused?: string };
    if (said.refused !== undefined) return said.refused;
    const given = said.done as Given;
    if (given.same || given.over) return given;
    assert.ok(given.number >= this.held, "a number never falls");
    this.held = given.number;
    // With a press that says nothing of the chat, its writers are who they were until the phone has asked once more.
    if (given.chat !== null) [this.run, this.names] = [given.moderators ?? given.view.moderators, Object.keys(given.faces)];
    if (!this.apart) {
      this.shows.clear();
      for (const each of given.view.messages) this.shows.set(each.message, each);
      this.reported = given.view.running?.reportedMessages ?? null;
      return given;
    }
    const part = given.chat;
    if (part === undefined) throw new Error("a phone that reads apart is told of the chat, or that nothing is said of it");
    if (part === null) return given;
    if (part.whole) this.shows.clear();
    for (const each of part.messages) this.shows.set(each.message, each);
    for (const each of part.gone) this.shows.delete(each);
    [this.upTo, this.reported] = [part.upTo, part.reported];
    return given;
  }
  ask = (what: object | string): Promise<Given | string> =>
    this.take(onair.askLive(this.live.store.house, this.who, this.asked({ what: typeof what === "string" ? { ask: what } : what }), this.live.at));
  /** Its live, and with it that it is there. Let go while it was not heard from, it enters again, as the app does. */
  see = async (): Promise<Given | string> => {
    const seen = await this.take(onair.seeLive(this.live.store.house, this.who, this.asked({}), this.live.at));
    return seen === "NotInTheLive" ? this.ask({ ask: "Enter", way: "Inside" }) : seen;
  };
  /** What the app asks at the room's word: of the chat alone where only the chat moved. */
  hears = (word: number): Promise<Given | string> => {
    if (word <= this.held) return Promise.resolve("nothing newer");
    const chatAlone = this.apart && Math.floor(word / M) === Math.floor(this.held / M);
    if (!chatAlone) return this.see();
    const seen = this.take(onair.seeChat(this.live.store.house, this.who, this.asked({ word }), this.live.at));
    return seen.then((said) => (said === "NotInTheLive" ? this.see() : said));
  };
  /** The chat as the page draws it. */
  chat = (): { message: string; by: string; text: string; reportedByMe: boolean }[] =>
    [...this.shows.values()]
      .sort((a, b) => (this.apart ? (a.order as number) - (b.order as number) || (a.message < b.message ? -1 : 1) : 0))
      .slice(-400)
      .map(({ message, by, text, reportedByMe }) => ({ message, by, text, reportedByMe }));
}

/** A live that runs, begun by «أحمد» on today's app, with its chat on. */
class Running {
  readonly store = new Store();
  readonly blocks = new Set<Who>();
  id = "";
  at = NOW;
  phone = (who: Who, name = "p", apart = true): Phone => new Phone(this, who, name, apart);
  async begin(apart = true): Promise<Phone> {
    this.store.docs.set("private/voice", { heard: Date.now() });
    for (const [who, role] of Object.entries(ROLES)) this.store.docs.set(`accounts/${who}`, { role, name: `اسم ${who}`, picture: null });
    const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_819, minute: 900, repeat: "Once", days: [] };
    anotherLive(this.store);
    this.id = ((await lives.setLive(this.store.house, "ahmad", { plan, zone: "UTC", now: true }, NOW)) as { done: { live: string } }).done.live;
    const reciter = this.phone("ahmad", "p", apart);
    await reciter.ask("Begin");
    await reciter.ask("OpenChat");
    return reciter;
  }
  comes = async (who: Who, name = "p", apart = true): Promise<Phone> => {
    const phone = this.phone(who, name, apart);
    assert.notEqual(typeof (await phone.ask({ ask: "Enter", way: "Inside" })), "string");
    return phone;
  };
  get word(): number {
    return Math.max(...this.store.words);
  }
  get record(): string {
    return `liveStates/${this.id}`;
  }
  message = (id: string): Doc | undefined => this.store.docs.get(`${this.record}/chat/${id}`);
}
const write = (id: string, text = "سلام") => ({ ask: "Write", message: id, text });
const texts = (phone: Phone) => phone.chat().map((each) => each.text);

test("a message is a record of its own: the live's is neither held nor written, by it or by its deletion or a report", async () => {
  const live = new Running();
  await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  const asBefore = JSON.stringify(live.store.docs.get(live.record));
  live.store.since();
  await sara.ask(write("m1"));
  await noor.ask({ ask: "Report", message: "m1" });
  await sara.ask({ ask: "DeleteMessage", message: "m1" });
  const done = live.store.since();
  assert.deepEqual(done.filter((line) => line === `hold ${live.record}` || line === `write ${live.record}`), []);
  assert.equal(JSON.stringify(live.store.docs.get(live.record)), asBefore);
  // What a message does hold is itself, when it is reported or deleted; and nothing at all when it is written.
  assert.deepEqual(done.filter((line) => line.startsWith("hold ")), [`hold ${live.record}/chat/m1`, `hold ${live.record}/chat/m1`]);
});

test("the reciter's press asks nothing of the chat, and its word is higher than any message before it", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const sara = await live.comes("sara");
  for (let n = 1; n <= 5; n += 1) await sara.ask(write(`m${n}`));
  const before = live.word;
  live.store.since();
  for (const press of [{ ask: "MovePlace", ayah: { surah: 2, ayah: 255 } }, "StartBreak", "Resume"]) await reciter.ask(press);
  assert.deepEqual(live.store.since().filter((line) => line.includes("/chat") || line.includes("/writers")), []);
  assert.ok(live.word > before);
  // Each is one more change of the live, whatever the chat counts.
  assert.equal(live.word % M, 0);
  assert.equal(Math.floor(live.word / M), Math.floor(before / M) + 3);
  // A phone that hears it is told both: the live, and what it had not read.
  const seen = (await sara.hears(live.word)) as Given;
  assert.equal(seen.number, live.word + 5);
});

test("a message is on every phone, of the new app and of today's, in one order, by the word alone", async () => {
  const live = new Running();
  const phones = [await live.begin(), await live.comes("sara"), await live.comes("noor", "p", false), await live.comes("omar")];
  for (let n = 1; n <= 12; n += 1) {
    await phones[n % 4].ask(write(`m${n}`, `رسالة ${n}`));
    live.at += 2 * SECOND;
    for (const phone of phones) await phone.hears(live.word);
    for (const phone of phones) assert.deepEqual(texts(phone), Array.from({ length: n }, (_, k) => `رسالة ${k + 1}`), `${phone.who}, after ${n}`);
  }
  // With each message its writer's face, though they left since.
  await phones[1].ask("Leave");
  const late = await live.comes("salma");
  assert.deepEqual(texts(late).length, 12);
  assert.deepEqual(((await live.phone("reem").ask({ ask: "Enter", way: "Inside" })) as Given).faces.sara?.name, "اسم sara");
});

test("a word sets fifty phones asking, and the chat is read once", async () => {
  const live = new Running();
  await live.begin();
  const sara = await live.comes("sara");
  const others = [];
  for (let n = 0; n < 50; n += 1) others.push(await live.comes(n % 2 === 0 ? "noor" : "reem", `p${n}`));
  // The first asking of each says whether its person blocked anybody; from then on the phone's own word is taken.
  await sara.ask(write("m1"));
  for (const phone of others) await phone.hears(live.word);
  await sara.ask(write("m2"));
  live.store.since();
  const seen = (await Promise.all(others.map((phone) => phone.hears(live.word)))) as Given[];
  assert.ok(seen.every((each) => each.chat?.messages.at(-1)?.message === "m2"));
  assert.deepEqual(live.store.since(), [], "the server that kept the message answers all of them from its memory");
  // One that asks for its whole live, together with the others: they share a reading that began after they asked.
  await Promise.all(others.map((phone) => phone.see()));
  assert.ok(live.store.since().filter((line) => line === `ask ${live.record}/chat`).length <= 2);
});

test("in a burst the room is told twice a second at most, of all that came, and only those who write wait", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  pauses(500);
  try {
    await sara.ask(write("m0"));
    live.store.words.length = 0;
    const began = performance.now();
    const burst = [1, 2, 3, 4, 5, 6].map((n) => (n % 2 === 0 ? sara : noor).ask(write(`m${n}`)));
    const press = performance.now();
    await reciter.ask("StartBreak");
    assert.ok(performance.now() - press < 250, "the reciter's press waits for none of them");
    await Promise.all(burst);
    assert.ok(performance.now() - began < 900);
    const ofTheChat = live.store.words.filter((word) => word % M !== 0);
    assert.ok(ofTheChat.length <= 2, `${ofTheChat.length} words for six messages`);
    assert.equal(ofTheChat.at(-1)! % M, 7, "the last word is of all that is there");
  } finally {
    pauses(0);
  }
});

/** The same numbers each time: a run that fails can be run again. */
function drawing(seed: number): (below: number) => number {
  let state = seed;
  return (below) => {
    state = (state * 1_103_515_245 + 12_345) % 2_147_483_648;
    return Math.floor((state / 2_147_483_648) * below);
  };
}

test("a phone that is sent only what changed shows what one that is sent the whole chat shows, whatever happens", async () => {
  let compared = 0;
  for (const seed of [1, 2, 3, 4, 5, 6, 7, 8]) {
    const draw = drawing(seed);
    const live = new Running();
    await live.begin();
    const people: Who[] = ["ahmad", "omar", "sara", "noor", "salma"];
    const pairs: [Phone, Phone][] = [];
    for (const who of people) {
      const both: [Phone, Phone] = [live.phone(who, "new", true), live.phone(who, "old", false)];
      if (who === "ahmad") both[0] = live.phone(who, "p", true);
      for (const phone of both) if (phone.name !== "p") await phone.ask({ ask: "Enter", way: "Inside" });
      pairs.push(both);
    }
    let made = 0;
    for (let step = 0; step < 90; step += 1) {
      live.at += draw(4) * SECOND;
      const who = draw(people.length);
      const one = pairs[who][draw(2)];
      const some = { message: `m${1 + draw(Math.max(1, made))}` };
      const what = [
        () => write(`m${(made += 1)}`, `رسالة ${made}`),
        () => write(`m${(made += 1)}`, `رسالة ${made}`),
        () => ({ ask: "DeleteMessage", ...some }),
        () => ({ ask: "Report", ...some }),
        () => ({ ask: "Report", ...some }),
        () => ({ ask: "TakeBackReport", ...some }),
        () => ({ ask: "Keep", ...some }),
        () => ({ ask: "MovePlace", ayah: { surah: 2, ayah: 1 + draw(286) } }),
        () => (draw(6) === 0 ? { ask: "Block", person: people[draw(people.length)] } : write(`m${(made += 1)}`, `رسالة ${made}`)),
      ][draw(9)]();
      const answer = await one.ask(what);
      if ((what as { ask: string }).ask === "Block" && typeof answer !== "string") {
        // The app asks for the whole again on the phone it was done on; the other phone of the same person learns by the list.
        live.blocks.add(people[who]);
        for (const phone of pairs[who]) phone.upTo = null;
        for (const phone of pairs[who]) await phone.see();
      }
      // Now and then a phone hears nothing for a while, and then the last word.
      if (draw(3) === 0) continue;
      for (const [now, whole] of pairs) {
        await now.hears(live.word);
        await whole.see();
        assert.deepEqual(now.chat(), whole.chat(), `seed ${seed}, step ${step}, ${now.who}: ${JSON.stringify(what)}`);
        assert.deepEqual(names(now.reported), names(whole.reported), `reports, seed ${seed}, step ${step}, ${now.who}`);
        // Everybody whose words are shown is named to both alike, and known to run the live or not.
        const writers = [...new Set(whole.chat().map((each) => each.by))];
        const known = (phone: Phone) => writers.map((who) => [who, phone.run.includes(who), phone.names.includes(who)]);
        assert.deepEqual(known(now), known(whole), `who they are, seed ${seed}, step ${step}, ${now.who}`);
        compared += 1;
      }
      for (const phone of pairs.flat()) if (draw(8) === 0) await phone.see();
    }
    assert.ok(made > 20);
  }
  assert.ok(compared > 1500, `${compared} times`);
});
const names = (reported: { message: string }[] | null) => reported?.map((each) => each.message).sort() ?? null;

test("a deleted message keeps its place, and its words, its writer and its reports are gone from the record itself", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1", "كلمة تُحذف"));
  await noor.ask({ ask: "Report", message: "m1" });
  assert.equal(live.message("m1")?.text, "كلمة تُحذف");
  await reciter.ask({ ask: "DeleteMessage", message: "m1" });
  const { written, changed, ...left } = live.message("m1") as Doc;
  assert.ok(written && changed);
  assert.deepEqual(left, { by: "", face: { name: null, picture: null }, text: "", at: 0, reports: {}, reporters: [], likes: [], dislikes: [], replyTo: null, mentions: [], mentioned: [], gone: true, changes: 3 });
  assert.ok(!JSON.stringify([...live.store.docs]).includes("كلمة تُحذف"));
  await noor.hears(live.word);
  assert.deepEqual(noor.chat(), []);
  // Its name is taken still: a phone that sends it again is told that it is there, and nothing comes back.
  assert.equal(await sara.ask(write("m1", "مرة أخرى")), "AlreadySo");
  assert.equal(live.message("m1")?.text, "");
});

test("when the live ends nothing of the chat is left, nor of one written in that very moment", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const sara = await live.comes("sara");
  await sara.ask(write("m1"));
  // The end is kept and cleared between the message's record and its writer's second look at the live.
  live.store.since();
  let looks = 0;
  const end = async (): Promise<unknown> => {
    looks += 1;
    if (looks === 2) return reciter.ask({ ask: "End", keepChat: false });
    live.store.before = { line: `read ${live.record}`, does: end };
    return undefined;
  };
  live.store.before = { line: `read ${live.record}`, does: end };
  assert.equal(await sara.ask(write("m2", "في آخر لحظة")), "LiveEnded");
  assert.equal(looks, 2);
  assert.deepEqual(live.store.held(live.record), [live.record], "how it ended, and nothing under it");
  assert.ok(!JSON.stringify([...live.store.docs]).includes("سلام") && !JSON.stringify([...live.store.docs]).includes("في آخر لحظة"));
  assert.equal(((await sara.see()) as Given).over?.reason, "ByTheReciter");
});

test("a chat its reciter kept stays with its words, and goes with them", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, omar] = [await live.comes("sara"), await live.comes("omar")];
  await sara.ask(write("m1"));
  await reciter.ask({ ask: "End", keepChat: true });
  const told = live.store.words.length;
  await sara.ask(write("m2", "بعد البث"));
  assert.equal(live.store.words.length, told, "its room is closed: there is nobody to tell");
  await omar.see();
  assert.deepEqual(texts(omar), ["سلام", "بعد البث"]);
  await omar.ask("CloseChat");
  assert.deepEqual(live.store.held(live.record), [live.record]);
});

test("a deleted account's words are gone at once, and its reports with them", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1", "كلمة من سيحذف حسابه"));
  await noor.ask(write("m2"));
  await sara.ask({ ask: "Report", message: "m2" });
  await onair.forgetInLives(live.store.house, "sara", live.at);
  assert.ok(!JSON.stringify([...live.store.docs].filter(([path]) => path.startsWith(live.record))).includes("sara"));
  assert.ok(!JSON.stringify([...live.store.docs]).includes("كلمة من"));
  for (const phone of [reciter, noor]) {
    await phone.hears(live.word);
    assert.deepEqual(texts(phone), ["سلام"]);
  }
  assert.deepEqual(reciter.reported, []);
});

// «أعجبني» and «لم يعجبني» (30 December 2026).

const react = (message: string, reaction: "Like" | "Dislike" | null) => ({ ask: "React", message, reaction });
const line = (phone: Phone, message: string): Line => phone.shows.get(message) as Line;

test("a like is the message's own record and no other, and every phone is sent how many and its own", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor, salma] = [await live.comes("sara"), await live.comes("noor"), await live.comes("salma")];
  await sara.ask(write("m1"));
  const asBefore = JSON.stringify(live.store.docs.get(live.record));
  live.store.since();
  const liked = (await noor.ask(react("m1", "Like"))) as Given;
  const done = live.store.since();
  assert.deepEqual(done.filter((each) => each.startsWith("hold ")), [`hold ${live.record}/chat/m1`], "the message, and nothing else");
  assert.deepEqual(done.filter((each) => each === `write ${live.record}`), [], "the live's record is read and never written");
  assert.equal(JSON.stringify(live.store.docs.get(live.record)), asBefore);
  assert.equal(liked.view.reactions, true, "the service says that it knows them");
  assert.deepEqual([line(noor, "m1").likes, line(noor, "m1").mine], [1, "Like"], "with the answer, on the phone that pressed");
  await salma.ask(react("m1", "Like"));
  for (const phone of [reciter, sara, noor, salma]) await phone.hears(live.word);
  assert.deepEqual([reciter, sara, noor, salma].map((phone) => line(phone, "m1").likes), [2, 2, 2, 2]);
  assert.deepEqual([reciter, sara, noor, salma].map((phone) => line(phone, "m1").mine), [null, null, "Like", "Like"]);
  // Who they are is in the record and in nothing a phone is sent.
  assert.deepEqual((live.message("m1") as { likes: string[] }).likes.sort(), ["noor", "salma"]);
  // On an app of today's too, which is sent the whole chat with the live.
  const old = await live.comes("reem", "p", false);
  assert.equal(line(old, "m1").likes, 2);
});

test("one person holds one of the two, only those who run the live are sent how many did not like it, and it hides nothing", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor, omar] = [await live.comes("sara"), await live.comes("noor"), await live.comes("omar")];
  await sara.ask(write("m1"));
  await noor.ask(react("m1", "Like"));
  await noor.ask(react("m1", "Dislike"));
  assert.deepEqual(live.message("m1"), { ...live.message("m1"), likes: [], dislikes: ["noor"] });
  for (const phone of [reciter, sara, noor, omar]) await phone.hears(live.word);
  assert.deepEqual([reciter, omar].map((phone) => line(phone, "m1").dislikes), [1, 1], "the reciter and a moderator");
  assert.deepEqual([sara, noor].map((phone) => line(phone, "m1").dislikes), [null, null], "never its writer, nor a listener");
  assert.equal(line(noor, "m1").mine, "Dislike");
  assert.deepEqual(texts(sara), ["سلام"], "it is read by all as before");
  assert.deepEqual(reciter.reported, [], "and it is no report");
  // Taken back, the record is as it was written.
  await noor.ask(react("m1", null));
  assert.deepEqual([(live.message("m1") as Doc).likes, (live.message("m1") as Doc).dislikes], [[], []]);
});

test("the rules refuse it of one's own message, twice, of none, while the chat is off, and from one who was stopped", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1"));
  assert.equal(await sara.ask(react("m1", "Like")), "NotYourOwn");
  await noor.ask(react("m1", "Like"));
  live.store.since();
  assert.equal(await noor.ask(react("m1", "Like")), "AlreadySo");
  assert.equal(await noor.ask(react("none", "Like")), "NoSuchMessage");
  assert.deepEqual(live.store.since().filter((each) => each.startsWith("write ")), [], "a refusal writes nothing");
  await reciter.ask({ ask: "StopWriting", person: "noor" });
  assert.equal(await noor.ask(react("m1", null)), "StoppedFromWriting");
  await reciter.ask("CloseChat");
  assert.equal(await reciter.ask(react("m1", "Like")), "ChatClosed");
  assert.deepEqual((live.message("m1") as Doc).likes, ["noor"], "what was said stays while the chat is off");
});

test("a deleted message, a deleted account and the live's end leave nothing of who liked", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1"));
  await sara.ask(write("m2"));
  await noor.ask(react("m1", "Like"));
  await noor.ask(react("m2", "Dislike"));
  await noor.ask({ ask: "Report", message: "m2" });
  await reciter.ask(react("m2", "Like"));
  await sara.ask({ ask: "DeleteMessage", message: "m1" });
  assert.deepEqual([(live.message("m1") as Doc).likes, (live.message("m1") as Doc).gone], [[], true]);
  await onair.forgetInLives(live.store.house, "noor", live.at);
  const chat = [...live.store.docs].filter(([path]) => path.startsWith(`${live.record}/chat/`));
  assert.ok(!JSON.stringify(chat).includes("noor"), "nothing of the deleted account, in any list");
  assert.deepEqual((live.message("m2") as Doc).likes, ["ahmad"], "and what others said stays");
  await reciter.ask({ ask: "End", keepChat: false });
  assert.deepEqual(live.store.held(`${live.record}/chat/`), []);
});

// A message that answers another, and one that names people (30 December 2026).

const answers = (id: string, text: string, replyTo: string | null, mentions: Mention[] = []) => ({ ask: "Write", message: id, text, replyTo, mentions });

test("an answer and the names in it are kept with the message, written as any message is, and sent to every phone", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1", "ما معنى الآية"));
  live.store.since();
  const named = { person: "sara", start: 0, length: 5 };
  const given = (await noor.ask(answers("m2", "@سارة نعم", "m1", [named]))) as Given;
  const done = live.store.since();
  assert.deepEqual(done.filter((each) => each.startsWith("hold ")), [], "written as any message is: nothing is held, the one it answers neither");
  assert.equal((given.view as { replies?: boolean }).replies, true, "the service says that it knows them");
  for (const phone of [reciter, sara, noor]) await phone.hears(live.word);
  for (const phone of [reciter, sara, noor]) assert.deepEqual([line(phone, "m2").replyTo, line(phone, "m2").mentions], ["m1", [named]]);
  assert.deepEqual([line(sara, "m1").replyTo, line(sara, "m1").mentions], [null, []]);
  const kept = live.message("m2") as Doc;
  assert.deepEqual([kept.replyTo, kept.mentions, kept.mentioned], ["m1", [named], ["sara"]]);
  // A like changes the message and leaves what it answers and whom it names.
  await sara.ask(react("m2", "Like"));
  assert.deepEqual([(live.message("m2") as Doc).replyTo, (live.message("m2") as Doc).mentioned], ["m1", ["sara"]]);
  // On an app of today's too, which is sent the whole chat with the live.
  const old = await live.comes("reem", "p", false);
  assert.deepEqual([line(old, "m2").replyTo, line(old, "m2").mentions], ["m1", [named]]);
});

test("a name that does not stand in the words is let go, an answer to nothing is written, and an app of before writes as it did", async () => {
  const live = new Running();
  await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  assert.notEqual(typeof (await noor.ask(answers("m1", "سارة نعم", "nowhere", [{ person: "sara", start: 0, length: 4 }]))), "string");
  assert.deepEqual([(live.message("m1") as Doc).replyTo, (live.message("m1") as Doc).mentions, (live.message("m1") as Doc).mentioned], ["nowhere", [], []]);
  await sara.ask(write("m2"));
  assert.deepEqual([(live.message("m2") as Doc).replyTo, (live.message("m2") as Doc).mentions], [null, []]);
  await assert.rejects(() => noor.ask({ ...write("m3"), mentions: [{ person: "sara", start: "0", length: 2 }] }), "what is no name is no ask");
  assert.equal(live.message("m3"), undefined);
});

test("a deleted message's answers stay and say what they answered, and a deleted account is named by nobody", async () => {
  const live = new Running();
  const reciter = await live.begin();
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor")];
  await sara.ask(write("m1"));
  await noor.ask(answers("m2", "@سارة و @أحمد", "m1", [{ person: "sara", start: 0, length: 5 }, { person: "ahmad", start: 8, length: 5 }]));
  await sara.ask({ ask: "DeleteMessage", message: "m1" });
  assert.equal((live.message("m2") as Doc).replyTo, "m1", "a phone that holds no such message says that it is gone");
  await onair.forgetInLives(live.store.house, "sara", live.at);
  const kept = live.message("m2") as Doc;
  assert.deepEqual([kept.mentions, kept.mentioned, kept.text], [[{ person: "ahmad", start: 8, length: 5 }], ["ahmad"], "@سارة و @أحمد"]);
  await noor.ask({ ask: "DeleteMessage", message: "m2" });
  assert.deepEqual([(live.message("m2") as Doc).replyTo, (live.message("m2") as Doc).mentioned], [null, []]);
  await reciter.ask({ ask: "End", keepChat: false });
  assert.deepEqual(live.store.held(`${live.record}/chat/`), []);
});

test("one who floods is told to slow down on whichever phone, and deleting is no way round it", async () => {
  const live = new Running();
  await live.begin();
  const phones = [await live.comes("sara", "one"), await live.comes("sara", "two")];
  const noor = await live.comes("noor");
  for (let n = 0; n < 10; n += 1) assert.notEqual(typeof (await phones[n % 2].ask(write(`m${n}`))), "string");
  await phones[0].ask({ ask: "DeleteMessage", message: "m9" });
  for (const phone of phones) assert.equal(await phone.ask(write("more")), "TooSoon");
  assert.notEqual(typeof (await noor.ask(write("theirs"))), "string");
  live.at += 15 * SECOND;
  assert.notEqual(typeof (await phones[0].ask(write("more"))), "string");
  // What is kept of it is the moments, and only the last ones.
  assert.deepEqual(live.store.docs.get(`${live.record}/writers/sara`), { wrote: [live.at] });
});

test("an app of today's is answered as it always was, and no phone is sent a field it does not ask for", async () => {
  const live = new Running();
  const reciter = await live.begin(false);
  const sara = await live.comes("sara", "p", false);
  await sara.ask(write("m1"));
  const seen = (await reciter.hears(live.word)) as Given;
  assert.equal(seen.chat, undefined);
  assert.equal(seen.view.number, seen.number);
  // What was added since (30 December 2026: who liked it, as counts; what it answers and whom it names) an app of
  // before passes over.
  assert.deepEqual(Object.keys(seen.view.messages[0]).sort(), ["at", "by", "dislikes", "likes", "mentions", "message", "mine", "replyTo", "reportedByMe", "text"]);
  // His press brings the whole of it too: his page holds nothing by itself.
  assert.equal(((await reciter.ask("StartBreak")) as Given).view.messages.length, 1);
  // What a report tells its own reporter comes with its answer, under a number their phone has not heard yet.
  const before = reciter.held;
  const report = (await reciter.ask({ ask: "Report", message: "m1" })) as Given;
  assert.deepEqual(report.told.filter((each) => each.what === "ReportReceived").map((each) => each.n > before), [true]);
});

// The move from the service of before, whose lives held their messages in their own record.

/** Turns [live] into one that the service of before 28 December 2026 kept: its messages inside, its number small. */
function asKeptBefore(live: Running, words: string[]): void {
  const kept = live.store.docs.get(live.record) as Doc & { number: number; chat: Doc };
  // The record that service wrote, and this one's: the same but for the messages (compared on 28 December 2026).
  assert.deepEqual(kept.chat.messages, [], "and an empty list is what that service must find, if it has to come back");
  const messages = words.map((text, n) => ({ message: `old-${n}`, by: n === 0 ? "sara" : "noor", text, at: live.at, reports: n === 0 ? { noor: live.at } : {} }));
  live.store.docs.set(live.record, { ...kept, chat: { ...kept.chat, messages } });
  for (const each of live.store.held(`${live.record}/`)) if (/\/(chat|writers)\//.test(each)) live.store.docs.delete(each);
}
const holds = (live: Running, words: string[]): string[] =>
  [...live.store.docs].filter(([, doc]) => words.some((each) => JSON.stringify(doc).includes(each))).map(([path]) => path);

test("a live the service of before left running goes on, its chat empty, and at its end nothing of that chat is left", async () => {
  const words = ["كلام من قبل", "وجواب من قبل"];
  const live = new Running();
  const reciter = await live.begin(false);
  const [sara, noor] = [await live.comes("sara"), await live.comes("noor", "p", false)];
  await reciter.ask("StartBreak");
  await sara.ask("RaiseHand");
  asKeptBefore(live, words);
  // Their phones hold that service's numbers: the live's own count, with no million in it.
  const number = (live.store.docs.get(live.record) as { number: number }).number;
  for (const phone of [reciter, sara, noor]) phone.held = number;
  // It is read, with everything but its chat; and every phone takes it, since the number is higher than any before.
  for (const phone of [sara, noor]) {
    const seen = (await phone.see()) as Given;
    assert.equal(seen.view.phase, "Break");
    assert.ok(seen.number > number);
    assert.deepEqual(phone.chat(), []);
  }
  // Its chat goes on from nothing, also under a name that was used in it.
  await sara.ask(write("old-1", "رسالة جديدة"));
  for (const phone of [noor, sara]) assert.deepEqual((await phone.see(), texts(phone)), ["رسالة جديدة"]);
  assert.equal(await noor.ask({ ask: "Report", message: "old-0" }), "NoSuchMessage");
  // The words of before lie in the live's record, sent to nobody, until the live itself next changes.
  assert.deepEqual(holds(live, words), [live.record]);
  await reciter.ask("Resume");
  assert.deepEqual(holds(live, words), []);
  assert.equal(((await reciter.ask({ ask: "End", keepChat: false })) as Given).view.phase, "Ended");
  assert.deepEqual(live.store.held(live.record), [live.record]);
  assert.deepEqual(holds(live, [...words, "رسالة جديدة"]), []);
});

test("one that is ended or closed before anything else changes it leaves nothing of that chat either", async () => {
  const words = ["كلام من قبل"];
  const ended = new Running();
  const reciter = await ended.begin(false);
  asKeptBefore(ended, words);
  await reciter.ask({ ask: "End", keepChat: false });
  assert.deepEqual([holds(ended, words), ended.store.held(ended.record)], [[], [ended.record]]);
  // A chat its reciter kept after the live, whose two hours the clock closes.
  const kept = new Running();
  const his = await kept.begin(false);
  await his.ask({ ask: "End", keepChat: true });
  asKeptBefore(kept, words);
  await onair.passOnAir(kept.store.house, kept.at + 2 * 3600 * SECOND);
  assert.deepEqual([holds(kept, words), kept.store.held(kept.record)], [[], [kept.record]]);
});
