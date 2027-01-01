/**
 * The chat of a live, from outside, over the real database's emulator (docs/specs/live-chat-apart.md): that a message
 * is a record no phone may read, in one order for everybody though many write at once, that a phone of today's app
 * and of the new one show the same, and that nothing is left. What each ask reads and holds is `test/chat.test.ts`'s,
 * and how a live bears an eager chat is measured by `load/chat.ts`.
 */
import assert from "node:assert/strict";
import { after, before, beforeEach, test } from "node:test";
import { Mac } from "./mac.ts";
import { type Kind, type Person, Wire, allText, call, cast, did, empty, everything, look, member, phoneReads, phoneWrites, refusal } from "./world.ts";

const mac = new Mac();
const wire = new Wire();
let people: Record<Kind, Person | null>;
const as = (kind: Kind): Person => people[kind] as Person;

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  await mac.start();
});
beforeEach(() => mac.alive());
after(async () => {
  await mac.stop();
  await wire.close();
  await empty();
});

interface Line { message: string; by: string; text: string; order: number }
interface Given {
  number: number;
  view?: { messages: Line[] };
  chat?: { upTo: number | null; whole: boolean; messages: Line[]; gone: string[] } | null;
}

/** One phone of the new app, or of today's. */
class Phone {
  readonly who: Person;
  readonly live: string;
  readonly apart: boolean;
  held = 0;
  upTo: number | null = null;
  readonly lines = new Map<string, Line>();
  constructor(who: Person, live: string, apart = true) {
    [this.who, this.live, this.apart] = [who, live, apart];
  }
  asked = (more: object) => ({ live: this.live, phone: `p-${this.apart}-${this.who.id}`, newer: this.held, ...(this.apart ? { chat: this.upTo, blocked: 0 } : {}), ...more });
  private take(given: Given): Given {
    this.held = Math.max(this.held, given.number);
    if (!this.apart) {
      if (given.view) this.lines.clear();
      for (const each of given.view?.messages ?? []) this.lines.set(each.message, each);
    } else if (given.chat) {
      if (given.chat.whole) this.lines.clear();
      for (const each of given.chat.messages) this.lines.set(each.message, each);
      for (const each of given.chat.gone) this.lines.delete(each);
      this.upTo = given.chat.upTo;
    }
    return given;
  }
  ask = async (what: object | string): Promise<Given> =>
    this.take((await did("house", this.who.token, this.asked({ ask: "live", what: typeof what === "string" ? { ask: what } : what }))) as unknown as Given);
  see = async (): Promise<Given> => this.take((await did("house", this.who.token, this.asked({ ask: "seeLive" }))) as unknown as Given);
  hears = async (word: number): Promise<Given> => this.take((await did("house", this.who.token, this.asked({ ask: "seeChat", word }))) as unknown as Given);
  chat = (): string[] =>
    [...this.lines.values()].sort((a, b) => (this.apart ? a.order - b.order || (a.message < b.message ? -1 : 1) : 0)).map((each) => each.message);
}
const write = (id: string, text = "سلام") => ({ ask: "Write", message: id, text });

/** A live that runs now, by the clock everybody goes by: the order of messages is the database's own. */
async function begun(listeners: Person[]) {
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: Math.floor(Date.now() / 86_400_000), minute: 1, repeat: "Once", days: [] };
  const live = (await did("house", as("Reciter").token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
  const reciter = new Phone(as("Reciter"), live);
  await reciter.ask("Begin");
  await reciter.ask("OpenChat");
  const phones = listeners.map((who) => new Phone(who, live));
  for (const phone of phones) await phone.ask({ ask: "Enter", way: "Inside" });
  return { live, reciter, phones };
}
/** The room's word, once the program has read what was ordered. */
const wordSoon = async (atLeast: number): Promise<number> => {
  for (let tries = 0; tries < 100 && word() < atLeast; tries += 1) await new Promise((over) => setTimeout(over, 20));
  return word();
};
const word = (): number => Math.max(0, ...mac.orders.filter((order) => order.kind === "SetWord").map((order) => order.word as number));

test("many write at one moment while the reciter goes on: nobody is lost, and the order is one for every phone", async () => {
  const writers = [];
  for (let n = 0; n < 8; n += 1) writers.push(await member());
  const { live, reciter, phones } = await begun([...writers, as("Member")]);
  const old = new Phone(as("Moderator"), live, false);
  await old.ask({ ask: "Enter", way: "Inside" });
  const presses = (async () => {
    for (let ayah = 1; ayah <= 6; ayah += 1) await reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah } });
  })();
  await Promise.all(phones.slice(0, 8).map((phone, n) => phone.ask(write(`m${n}`))));
  await presses;
  for (const phone of [reciter, ...phones, old]) await phone.see();
  const order = reciter.chat();
  assert.deepEqual([...order].sort(), Array.from({ length: 8 }, (_, n) => `m${n}`));
  for (const phone of [...phones, old]) assert.deepEqual(phone.chat(), order, phone.apart ? "the new app" : "today's app");
  // One more, and the room's word brings it to a phone that asks for the chat alone, and no other message again.
  const listener = phones[8];
  const wrote = await phones[0].ask(write("later"));
  // Whoever wrote is answered with the number that the room is told: the two are one.
  assert.equal(await wordSoon(wrote.number), wrote.number);
  const given = await listener.hears(word());
  assert.equal(given.view, undefined, "the live is not sent again");
  assert.deepEqual(listener.chat(), [...order, "later"]);
  // Messages may bear one moment to the last digit, and a phone that knows the chat up to that moment is given all of
  // them again, so that none of them can be missed: those and the new one are the most it is sent.
  const moments = await Promise.all(order.map(async (id) => Date.parse(String((await look(`liveStates/${live}/chat/${id}`))?.changed))));
  const atTheLast = moments.filter((moment) => moment === Math.max(...moments)).length;
  const sent = given.chat?.messages.length ?? Infinity;
  assert.ok(sent <= atTheLast + 1, `${sent} messages are sent, of which ${atTheLast} could be again`);
  assert.equal(given.number, word());
  await reciter.ask({ ask: "End", keepChat: false });
});

test("a message is a record no phone reads or writes, and a deleted one has no words there", async () => {
  const { live, reciter, phones: [writer, other] } = await begun([await member(), await member()]);
  await writer.ask(write("m1", "كلمة تُحذف من قاعدة البيانات"));
  const place = `liveStates/${live}/chat/m1`;
  assert.equal((await look(place))?.text, "كلمة تُحذف من قاعدة البيانات");
  for (const who of [as("Reciter"), as("TopOwner"), writer.who]) {
    assert.equal(await phoneReads(place, who.token), 403);
    assert.equal(await phoneReads(`liveStates/${live}/writers/${writer.who.id}`, who.token), 403);
    assert.equal(await phoneWrites(`liveStates/${live}/chat/mine`, "create", who.token), 403);
  }
  await other.ask({ ask: "Report", message: "m1" });
  await reciter.ask({ ask: "DeleteMessage", message: "m1" });
  const { written, changed, ...left } = (await everything()).get(place) as Record<string, unknown>;
  // Nor whom it answered or named, nor who liked it.
  const nobody = { replyTo: null, mentions: [], mentioned: [], likes: [], dislikes: [], reports: {}, reporters: [] };
  assert.deepEqual(left, { by: "", face: { name: null, picture: null }, text: "", at: 0, ...nobody, gone: true, changes: 3 });
  assert.ok(!(await allText()).includes("كلمة تُحذف"));
  await other.see();
  assert.deepEqual(other.chat(), []);
  // A name that is no name is the app's fault, and never a place in the database.
  for (const bad of ["../../accounts/x", "a/b", ".", "x".repeat(101)]) {
    assert.equal((await call("house", writer.who.token, writer.asked({ ask: "live", what: write(bad) }))).error?.status, "INVALID_ARGUMENT", bad);
  }
  await reciter.ask({ ask: "End", keepChat: false });
  assert.deepEqual([...(await everything()).keys()].filter((path) => path.startsWith(`liveStates/${live}`)), [`liveStates/${live}`]);
});

test("messages written as the live ends are in nobody's database after it", async () => {
  for (let round = 0; round < 4; round += 1) {
    const { live, reciter, phones } = await begun([await member(), await member(), await member()]);
    await phones[0].ask(write("before", "قبل النهاية"));
    const last = phones.map((phone, n) => call("house", phone.who.token, phone.asked({ ask: "live", what: write(`last-${n}`, "مع النهاية") })));
    await reciter.ask({ ask: "End", keepChat: false });
    const answers = (await Promise.all(last)).map((each) => each.result?.refused ?? "done");
    assert.ok(answers.every((each) => ["done", "LiveEnded"].includes(each)), answers.join());
    const left = [...(await everything()).keys()].filter((path) => path.startsWith(`liveStates/${live}`));
    assert.deepEqual(left, [`liveStates/${live}`], `round ${round}: ${answers}`);
    assert.equal(await refusal("house", phones[0].who.token, phones[0].asked({ ask: "live", what: write("after") })), "LiveEnded");
  }
});
