import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { after, before, test } from "node:test";
import { pathToFileURL } from "node:url";
import type { House } from "../src/accounts/house.ts";
import type * as Lives from "../src/accounts/lives.ts";
import type * as Onair from "../src/accounts/onair.ts";
import type * as Orders from "../src/accounts/orders.ts";

/**
 * A call to the database that is answered "unknown" (gRPC's code 2), each made to fail once and on purpose: the plain
 * calls a live begins and ends by are tried once more, no order is written twice, and an order the voice server
 * carried out is never failed by the note of it. The emulator cannot be told to answer so; the database here is a few lines
 * in memory that can. The functions are read as they are built for a deploy.
 */
const out = "lib-once-more";
let orders: typeof Orders;
let onair: typeof Onair;
let lives: typeof Lives;

before(async () => {
  rmSync(out, { recursive: true, force: true });
  execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
  const built = async (name: string) => import(pathToFileURL(`${process.cwd()}/${out}/accounts/${name}.js`).href);
  orders = (await built("orders")) as typeof Orders;
  onair = (await built("onair")) as typeof Onair;
  lives = (await built("lives")) as typeof Lives;
});
after(() => rmSync(out, { recursive: true, force: true }));

const failure = (code: number): Error => Object.assign(new Error("words nobody may read in a log"), { code });
const [UNKNOWN, ALREADY_EXISTS, DENIED] = [2, 6, 7];

type Doc = Record<string, unknown>;

/**
 * The database, as far as these calls go. [fails] are the answers that go wrong, by the call's name, each used once in
 * its order; "after": the work was done, and its answer lost.
 */
class Store {
  readonly docs = new Map<string, Doc>();
  readonly calls: string[] = [];
  readonly fails: { call: string; code: number; after?: true }[] = [];
  /** Every order that was ever made, by its number. */
  readonly made: string[] = [];
  /** Every word that left, to a phone or to the subject, by its kind. */
  readonly told: string[] = [];
  private drawn = 0;

  private async answered<T>(call: string, work: () => T): Promise<T> {
    this.calls.push(call);
    const next = this.fails.findIndex((each) => each.call === call);
    if (next < 0) return work();
    const [{ code, after: done }] = this.fails.splice(next, 1);
    if (done) work();
    throw failure(code);
  }

  private snapshot = (path: string) => {
    const doc = this.docs.get(path);
    return { exists: doc !== undefined, data: () => doc, get: (field: string) => doc?.[field] };
  };

  doc = (path: string) => ({
    path,
    id: path.split("/").at(-1) as string,
    get: () => this.answered(`get ${path}`, () => this.snapshot(path)),
    set: (doc: Doc) => this.answered(`set ${path}`, () => this.docs.set(path, doc)),
    update: (doc: Doc) => this.answered(`update ${path}`, () => this.docs.set(path, { ...this.docs.get(path), ...doc })),
    collection: (name: string) => this.collection(`${path}/${name}`),
    // The program beside the voice server answers every order at once.
    onSnapshot: (next: (doc: { exists: boolean; get: () => string }) => void) => {
      setImmediate(() => next({ exists: true, get: () => "Done" }));
      return () => {};
    },
  });

  collection = (path: string) => ({
    path,
    // A name drawn by the database: the first live's, and the next one's.
    doc: (name = `live-${(this.drawn += 1)}`) => this.doc(`${path}/${name}`),
    get: () =>
      this.answered(`ask ${path}`, () => {
        const under = [...this.docs.keys()].filter((each) => each.startsWith(`${path}/`) && !each.slice(path.length + 1).includes("/"));
        return { docs: under.map((each) => ({ id: each.split("/").at(-1), ...this.snapshot(each) })) };
      }),
    orderBy: () => ({ get: () => this.answered(`ask ${path}`, () => ({ docs: [], empty: true, size: 0 })) }),
    where: () => ({ get: () => this.answered(`ask ${path}`, () => ({ docs: [], empty: true, size: 0 })) }),
  });

  batch = () => {
    const work: (() => void)[] = [];
    const kinds = new Set<string>();
    return {
      create: (ref: { path: string }, doc: Doc) => {
        kinds.add("write");
        work.push(() => {
          if (this.docs.has(ref.path)) throw failure(ALREADY_EXISTS);
          this.docs.set(ref.path, doc);
          this.made.push(ref.path);
        });
      },
      delete: (ref: { path: string }) => {
        kinds.add("forget");
        work.push(() => this.docs.delete(ref.path));
      },
      commit: () => this.answered([...kinds].join("+"), () => work.forEach((each) => each())),
    };
  };

  /** A transaction, which the library tries again by itself: nothing fails in one here. */
  runTransaction = async (work: (tx: object) => Promise<unknown>) =>
    work({
      get: async (ref: { path: string }) => this.snapshot(ref.path),
      set: (ref: { path: string }, doc: Doc) => void this.docs.set(ref.path, doc),
      delete: (ref: { path: string }) => void this.docs.delete(ref.path),
    });

  recursiveDelete = (ref: { path: string }) =>
    this.answered(`clear ${ref.path}`, () => {
      for (const path of [...this.docs.keys()]) if (`${path}/`.startsWith(`${ref.path}/`)) this.docs.delete(path);
    });

  readonly house = {
    db: this,
    tell: async (word: { data: { kind: string } }) => (this.told.push(word.data.kind), "sent"),
  } as unknown as House;
  times = (call: string): number => this.calls.filter((each) => each === call).length;
}

/** What [work] wrote to the log, and what it gave. */
async function logged<T>(work: () => Promise<T>): Promise<{ given: T; log: string }> {
  const kept = [process.stdout.write, process.stderr.write] as const;
  let log = "";
  const catching = ((chunk: string | Uint8Array) => ((log += String(chunk)), true)) as typeof process.stdout.write;
  [process.stdout.write, process.stderr.write] = [catching, catching];
  try {
    return { given: await work(), log };
  } finally {
    [process.stdout.write, process.stderr.write] = kept;
  }
}

const CLOSE = [{ kind: "CloseRoom" as const }];
const LIVE = "liveStates/live-1";
const seen = (store: Store) => onair.seeLive(store.house, "someone", { live: "live-1", phone: "p" }, 1_000);
/** A live that is over: the shortest way through a reading of one. */
const OVER = { over: true, phase: "Ended", number: 7, endReason: "ByTheReciter", endedAt: 900 };

test("an order that was carried out stands, though the note of it could not be deleted", async () => {
  for (const codes of [[UNKNOWN], [UNKNOWN, UNKNOWN], [DENIED]]) {
    const store = new Store();
    store.fails.push(...codes.map((code) => ({ call: "forget", code })));
    const { given, log } = await logged(() => orders.carryOut(store.house, "live-1", CLOSE));
    assert.equal(given.carried, true, `forget answered ${codes}`);
    await orders.mustCarryOut(store.house, "live-1", CLOSE);
    const stays = codes.length === 2 || codes[0] === DENIED;
    assert.equal(store.docs.size, stays ? 1 : 0, "one that stays is the tick's to delete");
    // The log is told by a fixed word, and nothing of the order or of what the database said.
    assert.equal(log.includes("NotDeleted"), stays);
    assert.ok(!log.includes("live-1") && !log.includes("words nobody"), log);
  }
});

test("an order is written once more when its writing was answered unknown, and there is never a second one", async () => {
  // Nothing was written the first time; and it was, with its answer lost.
  for (const lost of [{}, { after: true as const }]) {
    const store = new Store();
    store.fails.push({ call: "write", code: UNKNOWN, ...lost });
    const both = [{ kind: "TakeLeave" as const, person: "a" }, { kind: "TakeLeave" as const, person: "b" }];
    assert.equal((await orders.carryOut(store.house, "live-1", both)).carried, true);
    assert.equal(store.times("write"), 2);
    assert.equal(store.made.length, 2, "two orders were asked for, and two were made");
    await orders.say(store.house, "live-1", 5);
    assert.equal(store.made.length, 3);
  }
  // Told so twice, or told anything else, it is not taken for written.
  for (const codes of [[UNKNOWN, UNKNOWN], [DENIED], [ALREADY_EXISTS]]) {
    const store = new Store();
    store.fails.push(...codes.map((code) => ({ call: "write", code })));
    await assert.rejects(orders.say(store.house, "live-1", 5), { code: codes.at(-1) });
    assert.equal(store.times("write"), codes.length);
  }
});

test("each reading of a live's asks is read once more when it was answered unknown, and no other failure is", async () => {
  const readings: [string, string, (store: Store) => Promise<unknown>, unknown][] = [
    ["whether the program is there", "get private/voice", (store) => orders.voiceIsThere(store.house), true],
    ["the live", `get ${LIVE}`, seen, { done: { number: 7_000_000, over: { reason: "ByTheReciter", at: 900 } } }],
    ["the phones that fell silent", `ask ${LIVE}/heard`, seen, { done: { number: 7_000_000, over: { reason: "ByTheReciter", at: 900 } } }],
  ];
  for (const [what, call, read, given] of readings) {
    const fresh = (...codes: number[]): Store => {
      const store = new Store();
      store.docs.set("private/voice", { heard: Date.now() }).set(LIVE, OVER);
      store.fails.push(...codes.map((code) => ({ call, code })));
      return store;
    };
    const once = fresh(UNKNOWN);
    assert.deepEqual(await read(once), given, what);
    assert.equal(once.times(call), 2, what);
    for (const codes of [[UNKNOWN, UNKNOWN], [DENIED]]) {
      const store = fresh(...codes);
      await assert.rejects(read(store), { code: codes.at(-1) }, what);
      assert.equal(store.times(call), codes.length, `${what}: ${codes}`);
    }
  }
});

test("a reciter begins his live and ends it, whichever of the calls on the way is answered unknown once", async () => {
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_819, minute: 900, repeat: "Once", days: [] };
  const at = Date.UTC(2027, 0, 1, 15, 0);
  const run = async (repeat: "Once" | "Daily", fail?: string, lost: { after?: true } = {}): Promise<Store> => {
    const store = new Store();
    store.docs.set("accounts/ahmad", { role: "Reciter", name: null, picture: null }).set("private/voice", { heard: Date.now() });
    await lives.setLive(store.house, "ahmad", { plan: { ...plan, repeat }, zone: "UTC", now: true }, at);
    store.calls.length = 0;
    if (fail !== undefined) store.fails.push({ call: fail, code: UNKNOWN, ...lost });
    for (const what of [{ ask: "Begin" }, { ask: "End", keepChat: false }]) {
      const answer = await onair.askLive(store.house, "ahmad", { live: "live-1", phone: "p", what }, at);
      assert.ok("done" in answer, `${fail ?? "nothing"} failed, and ${what.ask} answered ${JSON.stringify(answer)}`);
    }
    assert.deepEqual(store.fails, [], `${fail} was asked`);
    // Nothing of it is left but its end, whatever was tried twice; and the room's word, which waits for no answer and
    // is the tick's to delete.
    const left = [...store.docs].filter(([, doc]) => doc.kind !== "SetWord").map(([path]) => path);
    const next = repeat === "Daily" ? ["plans/live-2"] : [];
    assert.deepEqual(left.sort(), ["accounts/ahmad", LIVE, ...next, "private/voice"], fail);
    assert.deepEqual(store.told, ["lives-moved", "lives-moved", "lives-moved"], "set, begun and ended: a word for each");
    assert.equal(store.made.length, 3, "a room made, its word, and the room closed: no order twice");
    assert.deepEqual([store.docs.get(LIVE)?.phase, store.docs.get(LIVE)?.roomClosed], ["Ended", true], fail);
    return store;
  };
  for (const repeat of ["Once", "Daily"] as const) {
    const whole = await run(repeat);
    const calls = [...new Set(whole.calls)].filter((call) => !call.startsWith("update "));
    const known = ["get accounts/ahmad", "get private/voice", "write", "forget", `clear ${LIVE}/heard`, "clear plans/live-1"];
    for (const call of repeat === "Daily" ? [...known, "set plans/live-2"] : known) {
      assert.ok(calls.includes(call), `${call} is on the way: ${calls.join(", ")}`);
    }
    // Every one the way has, so that one added later without a second try is found here.
    for (const call of calls) {
      await run(repeat, call);
      await run(repeat, call, { after: true });
    }
  }
});

test("those who asked are told, though a repeat's next time could not be set; and it is set, though they could not be", async () => {
  const at = Date.UTC(2027, 0, 1, 15, 0);
  const was = {
    id: "live-1", title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_819, minute: 900, repeat: "Daily", days: [],
    at, reciter: "ahmad", phase: "AboutToBegin", asOf: at, openedAt: at, beganAt: null, revision: 1, endReason: null, listeners: 0, zone: "UTC",
  };
  const tell = [{ to: "Reminded", what: "CalledOff" }, { to: "TheService", what: "NextTimeIs", day: 20_820, minute: 900 }];
  const over = async (fail: string): Promise<Store> => {
    const store = new Store();
    store.docs.set("accounts/ahmad", { role: "Reciter" }).set("accounts/sara/phones/fid-of-sara", { seen: 1 });
    store.collection("plans").doc();
    store.fails.push({ call: fail, code: DENIED });
    const left = { tell, reminded: ["sara"], was, moved: true } as unknown as Lives.Left;
    await assert.rejects(lives.after(store.house, left, true, at, { soon: 0, began: 0, off: 0, again: 0 }), { code: DENIED });
    return store;
  };
  assert.deepEqual((await over("set plans/live-2")).told.sort(), ["live-off", "lives-moved"], "its old card is gone all the same");
  const untold = await over("ask accounts/sara/phones");
  assert.deepEqual(untold.told, ["lives-moved"]);
  assert.ok(untold.docs.has("plans/live-2"));
});
