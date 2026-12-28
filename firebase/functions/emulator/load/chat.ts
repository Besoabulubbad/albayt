/**
 * The chat beside the recitation, under load, in the emulator suite (docs/specs/realtime.md, "A live, on Firebase"):
 * how long the reciter waits for his own press while others write, how late a message is on the other phones, and
 * whether the live stands. It is a measurement and no test: `firebase/emulator.sh` does not run it by itself.
 *
 *   firebase/emulator.sh "node --experimental-strip-types emulator/load/chat.ts <scene> [servers] [listeners] [seconds] [app]"
 *
 * | Scene | The chat holds | Somebody writes | What it tells apart |
 * |---|---|---|---|
 * | `quiet` | nothing | nobody | The recitation by itself |
 * | `full` | 400 messages | nobody | What the chat's SIZE costs a press |
 * | `eager` | nothing | every 250 ms | What WAITING for each other costs it |
 * | `both` | 400 messages | every 250 ms | The two together |
 *
 * The phones ask as the app does (`LivesOnFirebase`): at the room's word, one ask at a time and two a second at most;
 * the reciter's says each three seconds that it is there. The place moves every 1.2 seconds and a message leaves every
 * quarter of one, whether the ones before were answered or not, as people press. The program beside the voice server
 * stands in for itself here, and takes away each order it has read. One JSON line is printed at the end.
 *
 * **[app]:** `new`, by default: the chat is sent a part at a time, and asked for alone at the room's word
 * (docs/specs/live-chat-apart.md); `old`: the app of before, which is sent all of it each time.
 *
 * **[servers]:** 0 is the emulator's own way, a server for each ask in flight, so that asks which would wait their
 * turn in one server meet at the database. Google's takes up to eighty asks in one and starts up to five of ours
 * (`functions.ts`), so 1 to 5 run the same built functions in that many ordinary processes (`server.mjs`) that share
 * the asks. The database is the emulator's either way: how Google's own bears two writers of one record is not
 * measured here, nor anywhere.
 */
import { type ChildProcess, spawn } from "node:child_process";
import { type Person, call, cast, change, did, empty, fromFields, look, member, put, toFields } from "../world.ts";

const [scene = "quiet", serving = "0", many = "10", long = "40", app = "new"] = process.argv.slice(2);
const [SERVERS, LISTENERS, SECONDS] = [Number(serving), Number(many), Number(long)];
const FULL = scene === "full" || scene === "both";
const EAGER = scene === "eager" || scene === "both";
const [PLACE_MS, MESSAGE_MS, BETWEEN_MS, RECITER_MS, LISTENER_MS] = [1200, 250, 500, 3000, 30_000];
/** A press that waits this long is a live that fell: the scene ends, so that the Mac is not filled with servers. */
const FELL_MS = 15_000;

const DOCS = "http://127.0.0.1:8180/v1/projects/demo-albayt/databases/(default)/documents";
const ADMIN = { Authorization: "Bearer owner", "Content-Type": "application/json" };
const wait = (ms: number): Promise<void> => new Promise((over) => setTimeout(over, ms));
const now = (): number => performance.now();

/** Our own servers, where they are asked for. Each ask goes to the next one, as a balancer would send it. */
const servers: ChildProcess[] = [];
const FIRST_PORT = 9411;
let turn = 0;
async function serve(): Promise<void> {
  for (let n = 0; n < SERVERS; n += 1) {
    const one = spawn("node", ["emulator/load/server.mjs", String(FIRST_PORT + n)], { stdio: ["ignore", "pipe", "inherit"] });
    servers.push(one);
    await new Promise<void>((ready, no) => {
      one.stdout?.on("data", (said) => String(said).includes("ready") && ready());
      one.on("exit", (code) => no(new Error(`a server ended with ${code}`)));
    });
  }
}
process.on("exit", () => servers.forEach((one) => one.kill()));

type Said = { result?: { done?: unknown; refused?: string } };
async function house(as: string, data: Record<string, unknown>): Promise<Said> {
  if (SERVERS === 0) return call("house", as, data);
  const answer = await fetch(`http://127.0.0.1:${FIRST_PORT + (turn += 1) % SERVERS}/house`, {
    method: "POST",
    headers: { Authorization: `Bearer ${as}`, "Content-Type": "application/json" },
    body: JSON.stringify({ data }),
  });
  return (await answer.json()) as Said;
}

let going = true;
/** The room's word, as every phone in the room is told it. */
let word = 0;

/** The program beside the voice server: it answers what is ordered, and tells the room its word. */
async function program(): Promise<void> {
  while (going) {
    await put("private/voice", { heard: Date.now(), since: 1 });
    for (const until = now() + 10_000; going && now() < until; await wait(20)) {
      const asked = await fetch(`${DOCS}:runQuery`, {
        method: "POST",
        headers: ADMIN,
        body: JSON.stringify({ structuredQuery: { from: [{ collectionId: "voiceOrders" }] } }),
      }).catch(() => null);
      type Row = { document?: { name: string; fields: Record<string, Record<string, unknown>> } };
      for (const { document } of asked?.ok ? ((await asked.json()) as Row[]) : []) {
        if (document === undefined) continue;
        const order = fromFields(document.fields) as { kind: string; word: number | null; answer: string | null };
        const path = `${DOCS}/voiceOrders/${document.name.split("/").at(-1)}`;
        if (order.kind === "SetWord") {
          word = Math.max(word, order.word ?? 0);
          await fetch(path, { method: "DELETE", headers: ADMIN }).catch(() => null);
        } else if (order.answer === null) {
          const body = JSON.stringify({ fields: toFields({ answer: "Done" }) });
          await fetch(`${path}?updateMask.fieldPaths=answer&currentDocument.exists=true`, { method: "PATCH", headers: ADMIN, body }).catch(() => null);
        }
      }
    }
  }
}

const sentAt = new Map<string, number>();
/** How long after it was sent each message was on each phone. */
const late = new Map<string, number[]>();
const went = { asks: 0, failed: 0, out: 0, bytes: 0 };

class Phone {
  readonly who: Person;
  readonly live: string;
  readonly every: number;
  held = 0;
  private upTo: number | null = null;
  private readonly met = new Set<string>();

  constructor(who: Person, live: string, every: number) {
    [this.who, this.live, this.every] = [who, live, every];
  }

  async ask(data: Record<string, unknown>): Promise<string> {
    went.asks += 1;
    const said = await house(this.who.token, { live: this.live, phone: `phone-of-${this.who.id}`, newer: this.held, ...(app === "new" ? { chat: this.upTo, blocked: 0 } : {}), ...data }).catch(() => null);
    if (said?.result === undefined) {
      went.failed += 1;
      return "Failed";
    }
    if (said.result.refused === "NotInTheLive") went.out += 1;
    if (said.result.refused !== undefined) return said.result.refused;
    type Line = { message: string };
    const given = said.result.done as { number: number; view?: { messages: Line[] }; chat?: { upTo: number | null; messages: Line[] } | null };
    went.bytes += JSON.stringify(given).length;
    if (given.number >= this.held) this.held = given.number;
    if (given.chat) this.upTo = given.chat.upTo;
    for (const { message: id } of given.chat?.messages ?? given.view?.messages ?? []) {
      const from = sentAt.get(id);
      if (this.met.has(id) || from === undefined) continue;
      this.met.add(id);
      late.set(id, [...(late.get(id) ?? []), now() - from]);
    }
    return "Done";
  }

  request = (what: object): Promise<string> => this.ask({ ask: "live", what });

  /** The watch: at a higher word, or when it is due. Let go meanwhile, it enters again. */
  async watch(): Promise<void> {
    let looked = now();
    while (going) {
      if (word <= this.held && now() - looked < this.every) await wait(15);
      else {
        await wait(BETWEEN_MS - (now() - looked));
        looked = now();
        const alone = app === "new" && word > this.held;
        if ((await this.ask(alone ? { ask: "seeChat", word } : { ask: "seeLive" })) === "NotInTheLive") await this.request({ ask: "Enter", way: "Inside" });
      }
    }
  }
}

/** The chat as it would stand after an hour: written by the administrator, since this measures no writing of it. */
async function fill(live: string, writers: Person[]): Promise<void> {
  const at = Date.now() - 3_600_000;
  const messages = Array.from({ length: 400 }, (_, n) => ({
    message: `before-${n}`,
    by: writers[n % writers.length].id,
    text: "السلام عليكم ورحمة الله وبركاته ، ما معنى هذه الآية وما قبلها؟ ".repeat(2).slice(0, 120),
    at: at + n * 1000,
    reports: {},
  }));
  const kept = (await look(`liveStates/${live}`)) as { chat: object };
  // Where this service keeps them: in the live's own record, as until 28 December 2026, or each by itself.
  await did("house", writers[0].token, { ask: "live", live, phone: `phone-of-${writers[0].id}`, what: { ask: "Write", message: "probe", text: "." } });
  if ((await look(`liveStates/${live}/chat/probe`)) === null) return change(`liveStates/${live}`, { chat: { ...kept.chat, messages } });
  // Written now, a millionth of a second apart: a server that read the chat already asks for what came after that.
  const written = new Date().toISOString().slice(0, -1);
  const moment = (n: number): { timestampValue: string } => ({ timestampValue: `${written}${String(n).padStart(3, "0")}Z` });
  const writes = messages.map(({ message, by, text, at: said, reports }, n) => ({
    update: {
      name: `projects/demo-albayt/databases/(default)/documents/liveStates/${live}/chat/${message}`,
      fields: {
        ...toFields({ by, text, at: said, reports, reporters: [], face: { name: null, picture: null }, changes: 1 }),
        written: moment(n),
        changed: moment(n),
      },
    },
  }));
  const filled = await fetch(`${DOCS}:commit`, { method: "POST", headers: ADMIN, body: JSON.stringify({ writes }) });
  if (!filled.ok) throw new Error(`the chat was not filled: ${filled.status}`);
}

const middle = (all: number[]): number => Math.round([...all].sort((a, b) => a - b)[Math.floor(all.length / 2)] ?? 0);
const longest = (all: number[]): number => Math.round(Math.max(0, ...all));

await empty();
await serve();
const people = await cast();
const by = people.Reciter as Person;
const running = [program()];
await wait(200);
const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: Math.floor(Date.now() / 86_400_000), minute: 1, repeat: "Once", days: [] };
const live = (await did("house", by.token, { ask: "setLive", plan, zone: "UTC", now: true })).live as string;
const reciter = new Phone(by, live, RECITER_MS);
const listeners: Phone[] = [];
if ((await reciter.request({ ask: "Begin" })) !== "Done") throw new Error("the live did not begin");
for (let n = 0; n < LISTENERS; n += 1) {
  const one = new Phone(await member(), live, LISTENER_MS);
  if ((await one.request({ ask: "Enter", way: "Inside" })) !== "Done") throw new Error("a listener did not enter");
  listeners.push(one);
}
await reciter.request({ ask: "OpenChat" });
if (FULL) await fill(live, listeners.map((one) => one.who));
Object.assign(went, { asks: 0, failed: 0, out: 0, bytes: 0 });

const waits: number[] = [];
/** The same by the press's number: a server that had to start shows as one of the first. */
const byPress: [press: number, ms: number][] = [];
const answers: Record<string, number> = {};
const pending = new Map<number, number>();
let fellAfter: number | null = null;
const began = now();
for (const phone of [reciter, ...listeners]) running.push(phone.watch());

let ayah = 0;
const places = setInterval(() => {
  const [press, from] = [(ayah += 1), now()];
  pending.set(press, from);
  void reciter.request({ ask: "MovePlace", ayah: { surah: 2, ayah: press } }).then((answer) => {
    pending.delete(press);
    waits.push(now() - from);
    byPress.push([press, Math.round(now() - from)]);
    answers[answer] = (answers[answer] ?? 0) + 1;
  });
}, PLACE_MS);
let written = 0;
const writes: Record<string, number> = {};
const writing = EAGER
  ? setInterval(() => {
      const id = `eager-${(written += 1)}`;
      sentAt.set(id, now());
      void listeners[written % LISTENERS].request({ ask: "Write", message: id, text: `رسالة رقم ${written} عن هذه الآية` }).then((answer) => {
        writes[answer] = (writes[answer] ?? 0) + 1;
      });
    }, MESSAGE_MS)
  : undefined;

while (now() - began < SECONDS * 1000 && fellAfter === null) {
  await wait(100);
  if ([...pending.values()].some((from) => now() - from > FELL_MS)) fellAfter = Math.round((now() - began - FELL_MS) / 1000);
}
clearInterval(places);
clearInterval(writing);
// What is still on its way is waited for a little, and then counted as it stands.
for (const until = now() + 5000; pending.size > 0 && now() < until; ) await wait(50);
for (const from of pending.values()) waits.push(now() - from);
if (fellAfter === null) await wait(1500);
const ending = now();
const ended = fellAfter === null ? await reciter.request({ ask: "End", keepChat: false }) : "not asked";
const endTook = Math.round(now() - ending);
going = false;
const spread = [...late.values()].map((each) => Math.max(...each));
/** Which messages took more than a second to be on the last phone, by their number: the first ones, or any? */
const slow = [...late].filter(([, each]) => Math.max(...each) > 1000).map(([id, each]) => `${id.split("-")[1]}: ${Math.round(Math.max(...each))}`);
const slowest = byPress.sort(([, a], [, b]) => b - a).slice(0, 3).map(([press, ms]) => `${press}: ${ms}`);
const onEveryPhone = [...late.values()].filter((each) => each.length === LISTENERS + 1).length;
console.log(
  `LOAD ${JSON.stringify({
    scene,
    app,
    servers: SERVERS === 0 ? "one for each ask" : SERVERS,
    listeners: LISTENERS,
    seconds: Math.round((now() - began) / 1000),
    fellAfterSeconds: fellAfter,
    press: { of: waits.length, middle: middle(waits), longest: longest(waits), unanswered: pending.size, slowest, answers },
    messages: { written, answers: writes, onEveryPhone, lastPhoneMiddle: middle(spread), lastPhoneLongest: longest(spread), overASecond: slow },
    end: { answer: ended, ms: endTook },
    asks: went.asks,
    failed: went.failed,
    lettingGo: went.out,
    kilobytesAnswered: Math.round(went.bytes / 1024),
  })}`,
);
process.exit(0);
