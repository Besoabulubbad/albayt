import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { after, before, test } from "node:test";
import { pathToFileURL } from "node:url";
import type { House } from "../src/accounts/house.ts";
import type * as Lives from "../src/accounts/lives.ts";
import type * as Onair from "../src/accounts/onair.ts";

/**
 * How seldom it is written that a phone was heard, and that nobody loses their place by it (docs/specs/realtime.md,
 * "What it costs, and how late"). The live is the real one, judged by the real rules; the database is a few lines in
 * memory, which counts what is written. The functions are read as they are built for a deploy.
 */
const out = "lib-heard";
let onair: typeof Onair;
let lives: typeof Lives;

before(async () => {
  rmSync(out, { recursive: true, force: true });
  execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
  const built = async (name: string) => import(pathToFileURL(`${process.cwd()}/${out}/accounts/${name}.js`).href);
  onair = (await built("onair")) as typeof Onair;
  lives = (await built("lives")) as typeof Lives;
});
after(() => rmSync(out, { recursive: true, force: true }));

type Doc = Record<string, unknown>;

/** The database, as far as a live that runs asks of it. */
class Store {
  readonly docs = new Map<string, Doc>();
  /** The writings, by the document's place; the orders to the voice server are not among them. */
  readonly writes: string[] = [];
  private lives = 0;

  private set = (path: string, doc: Doc): void => {
    this.docs.set(path, structuredClone(doc));
    this.writes.push(path);
  };
  private snapshot = (path: string) => {
    const doc = this.docs.get(path);
    return { id: path.split("/").at(-1) as string, exists: doc !== undefined, ref: this.doc(path), data: () => structuredClone(doc), get: (field: string) => doc?.[field] };
  };
  private under = (path: string, is: (doc: Doc) => boolean) => {
    const found = [...this.docs].filter(([each, doc]) => each.startsWith(`${path}/`) && !each.slice(path.length + 1).includes("/") && is(doc));
    return { docs: found.map(([each]) => this.snapshot(each)), empty: found.length === 0, size: found.length };
  };
  doc = (path: string): Record<string, unknown> => ({
    path,
    id: path.split("/").at(-1),
    get: async () => this.snapshot(path),
    set: async (doc: Doc) => this.set(path, doc),
    update: async (doc: Doc) => {
      const was = this.docs.get(path) ?? {};
      // The one operation of the database's own that a live asks for: names taken off a list.
      const taken = Object.entries(doc).map(([field, value]) => {
        const off = (value as { elements?: unknown[] } | null)?.elements;
        return [field, off === undefined ? value : (was[field] as unknown[]).filter((each) => !off.includes(each))];
      });
      this.set(path, { ...was, ...Object.fromEntries(taken) });
    },
    collection: (name: string) => this.collection(`${path}/${name}`),
    onSnapshot: (next: (doc: object) => void) => (setImmediate(() => next({ exists: true, get: () => "Done" })), () => {}),
  });
  collection = (path: string) => ({
    path,
    doc: (name = `live-${(this.lives += 1)}`) => this.doc(`${path}/${name}`),
    get: async () => this.under(path, () => true),
    where: (field: string, is: string, value: unknown) => ({
      get: async () => this.under(path, (doc) => (is === "<=" ? (doc[field] as number) <= (value as number) : doc[field] === value)),
    }),
  });
  batch = () => ({ create: () => {}, delete: () => {}, commit: async () => {} });
  runTransaction = async (work: (tx: object) => Promise<unknown>) =>
    work({
      get: async (ref: { path: string }) => this.snapshot(ref.path),
      getAll: async (...refs: { path: string }[]) => refs.map((ref) => this.snapshot(ref.path)),
      set: (ref: { path: string }, doc: Doc) => this.set(ref.path, doc),
      delete: (ref: { path: string }) => void this.docs.delete(ref.path),
    });
  recursiveDelete = async (ref: { path: string }) => {
    for (const path of [...this.docs.keys()]) if (`${path}/`.startsWith(`${ref.path}/`)) this.docs.delete(path);
  };
  readonly house = { db: this } as unknown as House;
}

const SECOND = 1000;
const NOW = Date.UTC(2027, 0, 1, 15, 0);
type Seen = { number: number; same?: boolean; every: number; apartEvery: number; view: { listeners: number; place: { ayah: number } | null } };

/** A live «أحمد» begins at NOW, with «سارة» in it from one phone. Every live here has another name in its server's memory. */
async function live() {
  const store = new Store();
  store.docs.set("private/voice", { heard: Date.now() });
  for (const [id, role] of [["ahmad", "Reciter"], ["sara", "Member"]]) store.docs.set(`accounts/${id}`, { role, name: null, picture: null });
  const plan = { title: "تلاوة", portion: { kind: "Hizb", number: 3 }, day: 20_819, minute: 900, repeat: "Once", days: [] };
  for (let skip = (drawn += 1); skip > 1; skip -= 1) store.collection("plans").doc();
  const set = (await lives.setLive(store.house, "ahmad", { plan, zone: "UTC", now: true }, NOW)) as { done: { live: string } };
  const id = set.done.live;
  const given = async (answer: Promise<unknown>): Promise<Seen> => {
    const said = (await answer) as { done?: Seen; refused?: string };
    assert.ok(said.done, JSON.stringify(said));
    return said.done;
  };
  const ask = (by: string, what: object, at: number) => given(onair.askLive(store.house, by, { live: id, phone: "p", what }, at));
  const see = (by: string, at: number, newer?: number) => given(onair.seeLive(store.house, by, { live: id, phone: "p", newer }, at));
  /** The reciter's phone is there, as it says every three seconds, until [second]. */
  let said = 0;
  const there = async (second: number): Promise<void> => {
    for (; said + 3 <= second; ) await see("ahmad", NOW + (said += 3) * SECOND);
  };
  await ask("ahmad", { ask: "Begin" }, NOW);
  const entered = await ask("sara", { ask: "Enter", way: "Inside" }, NOW);
  store.writes.length = 0;
  return { ask, see, there, entered, wrote: (who: string) => store.writes.filter((path) => path.endsWith(`/heard/${who}:p`)).length };
}
let drawn = 0;

test("an hour of ayahs writes that a listener was heard a third as often as they ask, and the reciter each time", async () => {
  const { ask, see, wrote, entered } = await live();
  let [held, back, asked] = [entered.number, NOW + entered.every, 0];
  let missed = 0;
  for (let at = NOW + 3 * SECOND, ayah = 1; at < NOW + 3600 * SECOND; at += SECOND) {
    const second = (at - NOW) / SECOND;
    if (second % 3 === 0) await see("ahmad", at);
    const moved = second % 8 === 0;
    if (moved) await ask("ahmad", { ask: "MovePlace", ayah: { surah: 2, ayah: ((ayah += 1) % 286) + 1 } }, at);
    if (!moved && at < back) continue;
    const seen = await see("sara", at, held);
    asked += 1;
    // As the app does: the timing is taken from an answer that carries the live, and from no other.
    if (!seen.same) back = at + seen.every;
    else back += 30 * SECOND;
    held = seen.number;
    if (seen.view?.listeners !== undefined && seen.view.listeners !== 1) missed += 1;
  }
  assert.equal(missed, 0, "she was in it all the hour");
  assert.equal(asked, 449, "once at each change, and never late");
  assert.ok(wrote("sara") <= asked / 3 + 1 && wrote("sara") >= 100, `${wrote("sara")} writings for ${asked} askings`);
  assert.ok(wrote("ahmad") >= 1200, `${wrote("ahmad")} for the reciter, who is written of each time`);
});

test("a phone that is not written of again is told the moment it is due, and counts as dropped from that moment", async () => {
  for (const last of [6, 12, 19]) {
    const { ask, see, there, wrote } = await live();
    const first = await see("sara", NOW + 5 * SECOND, 0);
    // Entered at NOW, which is what stands: due at thirty.
    assert.equal(first.every, 25 * SECOND);
    assert.equal(wrote("sara"), 0);
    await there(last);
    const told = await see("sara", NOW + last * SECOND, 0);
    assert.equal(NOW + last * SECOND + told.every, NOW + 30 * SECOND, "whenever it asks, it is told the same moment");
    // Silent from then on: the rules' thirty seconds are counted from the moment it was told.
    await there(57);
    assert.equal((await see("ahmad", NOW + 59.9 * SECOND, 0)).view.listeners, 1);
    assert.equal((await see("ahmad", NOW + 60 * SECOND, 0)).view.listeners, 0);
    await ask("ahmad", { ask: "End", keepChat: false }, NOW + 61 * SECOND);
  }
});

test("it is written again after twenty seconds, and with every answer that nothing is newer", async () => {
  const { see, there, wrote, entered } = await live();
  await there(18);
  assert.equal((await see("sara", NOW + 19.9 * SECOND, 0)).every, 10.1 * SECOND);
  assert.equal(wrote("sara"), 0);
  assert.equal((await see("sara", NOW + 20 * SECOND, 0)).every, 30 * SECOND);
  assert.equal(wrote("sara"), 1);
  // Today's app takes no timing from this answer, so it goes on by what it was told before: it must be written.
  const same = await see("sara", NOW + 21 * SECOND, entered.number);
  assert.deepEqual([same.same, same.every, wrote("sara")], [true, 30 * SECOND, 2]);
  // A clock that goes back, as another server's may, is no reason to pass over it.
  await see("sara", NOW + 5 * SECOND, 0);
  assert.equal(wrote("sara"), 3);
});
