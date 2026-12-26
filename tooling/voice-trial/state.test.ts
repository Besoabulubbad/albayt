/**
 * How the live's state could travel in the voice server's own messages (docs/testing/live.md, layer 4; the trial's
 * question 7): what the server does with a message that is repeated, late or lost, with fifty phones in the room.
 *
 * Two carriers of the server's are tried. A **message** from the service on the reliable channel (`SendData`): one
 * event, to whoever is in the room at that moment. The **room's word** (`UpdateRoomMetadata`): one value the server
 * keeps for the room and hands to everyone in it and to everyone who joins. No phone can send either: a pass says
 * `canPublishData: false`, and the room's word is the service's alone (voice.test.ts).
 *
 * The other way, beside the voice server (a function and the database), is read in the research page and not
 * tried here: its times are the real project's to give, and the emulator's are not those.
 */
import assert from "node:assert/strict";
import { after, test } from "node:test";
import { type ChildProcess, fork } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { aRoom, makeRoom, passFor, record, say, setRoomWord, sleep, spread, until } from "./world.ts";

const PHONES = 50;
const PROCESSES = 5;
/** The Mac's clock, the same in every process. */
const now = (): number => performance.timeOrigin + performance.now();

/** A phone that lives in another process (state-phones.ts): what it was told, and the way to make it leave. */
class Phone {
  readonly told: { at: number; topic: string; payload: Record<string, unknown> }[] = [];
  private static readonly holders: ChildProcess[] = [];
  private static readonly present = new Map<string, Phone>();
  private static readonly waiting = new Map<number, () => void>();
  private static asks = 0;

  private readonly key: string;
  private readonly holder: ChildProcess;

  private constructor(key: string, holder: ChildProcess) {
    this.key = key;
    this.holder = holder;
  }

  private static start(): void {
    const script = join(dirname(fileURLToPath(import.meta.url)), "state-phones.ts");
    for (let i = 0; i < PROCESSES; i += 1) {
      const holder = fork(script, [], { execArgv: ["--experimental-strip-types", "--no-warnings"], stdio: ["ignore", "ignore", "ignore", "ipc"] });
      holder.on("message", (said: { done?: number; name?: string; told?: Phone["told"] }) => {
        if (said.done !== undefined) Phone.waiting.get(said.done)?.();
        if (said.name !== undefined) Phone.present.get(said.name)?.told.push(...(said.told ?? []));
      });
      Phone.holders.push(holder);
    }
  }

  private static ask(holder: ChildProcess, ask: Record<string, unknown>): Promise<void> {
    const id = (Phone.asks += 1);
    return new Promise((resolve) => {
      Phone.waiting.set(id, resolve);
      holder.send({ id, ...ask });
    });
  }

  static async join(room: string, index: number): Promise<Phone> {
    if (Phone.holders.length === 0) Phone.start();
    const name = `listener-${index}`;
    const key = `${room}/${name}`;
    const phone = new Phone(key, Phone.holders[index % PROCESSES]);
    Phone.present.set(key, phone);
    await Phone.ask(phone.holder, { cmd: "join", name: key, pass: passFor(room, name, false) });
    return phone;
  }

  async leave(): Promise<void> {
    await Phone.ask(this.holder, { cmd: "leave", name: this.key });
    if (Phone.present.get(this.key) === this) Phone.present.delete(this.key);
  }

  static end(): void {
    for (const holder of Phone.holders) holder.kill();
  }
}

after(() => {
  Phone.end();
  setTimeout(() => process.exit(process.exitCode ?? 0), 200);
});

async function fifty(room: string): Promise<Phone[]> {
  await makeRoom(room);
  return Promise.all(Array.from({ length: PHONES }, (_, index) => Phone.join(room, index)));
}

const got = (phone: Phone, topic: string, v: number) => phone.told.filter((said) => said.topic === topic && said.payload.v === v);

test("a change of state reaches fifty phones: as a message, and as the room's word", async () => {
  const room = aRoom("state");
  const phones = await fifty(room);
  for (const [topic, send] of [
    ["live", (v: number) => say(room, "live", { v, phase: v % 2 ? "Reciting" : "Break", place: v })],
    ["room", (v: number) => setRoomWord(room, { v, phase: v % 2 ? "Reciting" : "Break", place: v })],
  ] as const) {
    const times: number[] = [];
    for (let v = 1; v <= 20; v += 1) {
      const asked = now();
      const answer = await send(v);
      assert.equal(answer.status, 200, JSON.stringify(answer.body));
      await until(`change ${v} on every phone`, () => phones.every((phone) => got(phone, topic, v).length > 0), 3000);
      for (const phone of phones) times.push(got(phone, topic, v)[0].at - asked);
      await sleep(50);
    }
    const seen = spread(times);
    record(`milliseconds from the service's ask to a phone holding the change, as ${topic === "live" ? "a message" : "the room's word"} (${PHONES} phones, 20 changes)`, seen);
    assert.ok(seen.p90 < 1000, "9 in 10 listeners within one second");
  }
});

test("what the server does with a message that is repeated, late or lost", async () => {
  const room = aRoom("state-faults");
  const phones = await fifty(room);

  // Repeated: the same change sent twice.
  await say(room, "live", { v: 1 });
  await say(room, "live", { v: 1 });
  await sleep(500);
  const twice = phones.filter((phone) => got(phone, "live", 1).length === 2).length;
  record("phones that were handed a message twice when the service sent it twice", `${twice} of ${PHONES}`);
  assert.equal(twice, PHONES, "the server does not know two messages are one");
  await setRoomWord(room, { v: 1 });
  await setRoomWord(room, { v: 1 });
  await sleep(500);
  record("times a phone was told of the room's word when the same word was set twice", spread(phones.map((phone) => got(phone, "room", 1).length)));

  // Late: two changes asked at the same moment, the later one first, as two functions answering two requests would.
  let outOfOrder = 0;
  let sameForAll = 0;
  for (let pair = 0; pair < 10; pair += 1) {
    const first = 10 + pair * 2;
    await Promise.all([say(room, "live", { v: first + 1 }), say(room, "live", { v: first })]);
    await sleep(200);
    const orders = phones.map((phone) =>
      phone.told.filter((said) => said.topic === "live" && (said.payload.v === first || said.payload.v === first + 1)).map((said) => said.payload.v).join(">"),
    );
    if (orders[0] === `${first + 1}>${first}`) outOfOrder += 1;
    if (orders.every((order) => order === orders[0])) sameForAll += 1;
  }
  record("pairs of changes asked together that reached the phones later-one-first", `${outOfOrder} of 10`);
  record("pairs that every phone was handed in the same order as every other phone", `${sameForAll} of 10`);
  // Seen on LiveKit 1.14.1: neither holds. Two changes asked together may arrive in either order, and not in the
  // same order on every phone, so the order of arrival says nothing and the state's own number must.

  // Lost: a phone that is away when a change is sent.
  const away = phones[0];
  await away.leave();
  await say(room, "live", { v: 100 });
  await setRoomWord(room, { v: 100 });
  await sleep(300);
  const back = await Phone.join(room, 0);
  await sleep(700);
  record("what a phone that was away is handed when it returns", {
    messages: back.told.filter((said) => said.topic === "live").length,
    theRoomsWord: back.told.find((said) => said.topic === "room")?.payload ?? null,
  });
  assert.equal(got(back, "live", 100).length, 0, "a message is not kept for a phone that was away");
  assert.equal(got(back, "room", 100).length, 1, "the room's word is handed to whoever joins");
});

test("with a number on every state, every phone ends in the same state whatever was repeated, late or lost", async () => {
  const room = aRoom("state-rule");
  const phones = await fifty(room);
  const LAST = 30;
  /** The phone's rule: a state is taken when its number is higher than the one held, and never otherwise. */
  const held = (phone: Phone, topics: string[]) =>
    phone.told.filter((said) => topics.includes(said.topic)).reduce((v, said) => Math.max(v, Number(said.payload.v ?? 0)), 0);

  // The service's side, made as unkind as a network can be: each change sent once or twice, and neighbours swapped.
  const order: number[] = [];
  for (let v = 1; v <= LAST; v += 3) order.push(v + 1, v, v + 2, v + 1);
  let done = 0;
  for (const v of order) {
    await Promise.all([say(room, "live", { v, place: v }), v > done ? setRoomWord(room, { v, place: v }) : Promise.resolve()]);
    done = Math.max(done, v);
    // A fifth of the phones drop and return while the changes go by.
    if (v % 6 === 0) {
      const index = v % PHONES;
      await phones[index].leave();
      phones[index] = await Phone.join(room, index);
    }
  }
  // And five more return after the last change, when no further message will come.
  for (let index = 40; index < 45; index += 1) {
    await phones[index].leave();
    phones[index] = await Phone.join(room, index);
  }
  await sleep(800);
  const byMessagesAlone = phones.filter((phone) => held(phone, ["live"]) !== LAST).length;
  const withTheRoomsWord = phones.filter((phone) => held(phone, ["live", "room"]) !== LAST).length;
  record("phones not in the last state at the end, by messages alone", `${byMessagesAlone} of ${PHONES}`);
  record("phones not in the last state at the end, with the room's word read on joining", `${withTheRoomsWord} of ${PHONES}`);
  assert.ok(byMessagesAlone >= 5, "a phone that returns after the last message knows nothing of it");
  assert.equal(withTheRoomsWord, 0);
});
