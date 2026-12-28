/**
 * The database, as far as a live that runs asks of it, in a few lines of memory: for tests that must say what is
 * read, held and written, and when something else happens in between. It keeps what is asked of it in order (`log`):
 * a reading, a writing, and a record that a transaction holds. It is no emulator: the suite's tests are.
 */
import { FieldValue, Timestamp } from "firebase-admin/firestore";
import type { House } from "../src/accounts/house.ts";

export type Doc = Record<string, unknown>;
type Ref = { path: string };

const NOW = FieldValue.serverTimestamp();
const by = (value: unknown, kind: string): unknown => (value as { constructor?: { name?: string } } | null)?.constructor?.name === kind;

export class Store {
  readonly docs = new Map<string, Doc>();
  readonly log: string[] = [];
  /** The words set to the room, in order. */
  readonly words: number[] = [];
  /** What happens as something is about to be done, by the first line of the log that it is. */
  before: { line: string; does: () => Promise<unknown> } | null = null;
  private drawn = 0;
  /** The database's own clock, in millionths of a second: no two writings bear one moment. */
  private clock = 1_798_000_000_000_000;

  private async meet(line: string): Promise<void> {
    const waiting = this.before;
    if (waiting !== null && line === waiting.line) {
      this.before = null;
      await waiting.does();
    }
    this.log.push(line);
  }

  private written(path: string, doc: Doc, was: Doc = {}): void {
    const moment = new Timestamp(Math.floor(this.clock / 1_000_000), (this.clock % 1_000_000) * 1000);
    const value = (field: string, given: unknown): unknown => {
      if (given instanceof FieldValue) {
        if (given.isEqual(NOW)) return moment;
        if (by(given, "NumericIncrementTransform")) return ((was[field] as number) ?? 0) + (given as unknown as { operand: number }).operand;
        const off = (given as unknown as { elements?: unknown[] }).elements;
        if (off !== undefined) return ((was[field] as unknown[]) ?? []).filter((each) => !off.includes(each));
        throw new Error(`an operation this store does not know: ${given.constructor.name}`);
      }
      return given instanceof Timestamp ? given : structuredClone(given);
    };
    this.docs.set(path, { ...was, ...Object.fromEntries(Object.entries(doc).map(([field, given]) => [field, value(field, given)])) });
  }

  private snapshot = (path: string) => {
    const doc = this.docs.get(path);
    const copy = doc === undefined ? undefined : Object.fromEntries(Object.entries(doc).map(([field, value]) => [field, value instanceof Timestamp ? value : structuredClone(value)]));
    return { id: path.split("/").at(-1) as string, exists: doc !== undefined, ref: this.doc(path), data: () => copy, get: (field: string) => copy?.[field] };
  };

  private under = (path: string, is: (doc: Doc) => boolean = () => true, sort?: string, from?: Timestamp) => {
    let found = [...this.docs].filter(([each, doc]) => each.startsWith(`${path}/`) && !each.slice(path.length + 1).includes("/") && is(doc));
    if (sort !== undefined) {
      const at = (doc: Doc) => (doc[sort] as Timestamp).toMillis() * 1000 + ((doc[sort] as Timestamp).nanoseconds % 1_000_000) / 1000;
      found = found.filter(([, doc]) => from === undefined || at(doc) >= at({ [sort]: from })).sort(([, a], [, b]) => at(a) - at(b));
    }
    return { docs: found.map(([each]) => this.snapshot(each)), empty: found.length === 0, size: found.length };
  };

  doc = (path: string) => ({
    path,
    id: path.split("/").at(-1) as string,
    get: async () => (await this.meet(`read ${path}`), this.snapshot(path)),
    set: async (doc: Doc) => (await this.meet(`write ${path}`), this.at(() => this.written(path, doc))),
    update: async (doc: Doc) => (await this.meet(`write ${path}`), this.at(() => this.written(path, doc, this.there(path)))),
    delete: async () => (await this.meet(`write ${path}`), void this.docs.delete(path)),
    collection: (name: string) => this.collection(`${path}/${name}`),
    // The program beside the voice server answers every order at once.
    onSnapshot: (next: (doc: object) => void) => (setImmediate(() => next({ exists: true, get: () => "Done" })), () => {}),
  });

  private there(path: string): Doc {
    const was = this.docs.get(path);
    if (was === undefined) throw Object.assign(new Error("no such record"), { code: 5 });
    return was;
  }
  /** One commit is one moment of the database's. */
  private at(work: () => void): void {
    this.clock += 1;
    work();
  }

  collection = (path: string) => {
    const asked = (is?: (doc: Doc) => boolean, sort?: string, from?: Timestamp) => async () => (await this.meet(`ask ${path}`), this.under(path, is, sort, from));
    const where = (field: string, how: string, value: unknown) => (doc: Doc) => {
      if (how === "<=") return (doc[field] as number) <= (value as number);
      if (how === "array-contains") return ((doc[field] ?? []) as unknown[]).includes(value);
      return doc[field] === value;
    };
    return {
      path,
      doc: (name = `live-${(this.drawn += 1)}`) => this.doc(`${path}/${name}`),
      get: asked(),
      select: () => ({ get: asked() }),
      where: (field: string, how: string, value: unknown) => ({ get: asked(where(field, how, value)) }),
      orderBy: (sort: string) => ({
        get: asked(undefined, sort),
        startAt: (from: Timestamp) => ({ get: asked(undefined, sort, from) }),
      }),
    };
  };

  batch = () => {
    const work: [string, () => void][] = [];
    return {
      create: (ref: Ref, doc: Doc) =>
        work.push([ref.path, () => {
          if (this.docs.has(ref.path)) throw Object.assign(new Error("there already"), { code: 6 });
          this.written(ref.path, doc);
          if (doc.kind === "SetWord") this.words.push(doc.word as number);
        }]),
      set: (ref: Ref, doc: Doc) => work.push([ref.path, () => this.written(ref.path, doc)]),
      delete: (ref: Ref) => work.push([ref.path, () => this.docs.delete(ref.path)]),
      commit: async () => {
        for (const [path] of work) if (!path.startsWith("voiceOrders/")) await this.meet(`write ${path}`);
        // All or none.
        const was = new Map(this.docs);
        this.at(() => {
          try {
            for (const [, does] of work) does();
          } catch (error) {
            this.docs.clear();
            for (const [path, doc] of was) this.docs.set(path, doc);
            throw error;
          }
        });
      },
    };
  };

  runTransaction = async <T>(work: (tx: object) => Promise<T>): Promise<T> => {
    const writes: (() => void)[] = [];
    const given = await work({
      get: async (ref: Ref) => (await this.meet(`hold ${ref.path}`), this.snapshot(ref.path)),
      getAll: async (...refs: Ref[]) => refs.map((ref) => this.snapshot(ref.path)),
      create: (ref: Ref, doc: Doc) =>
        (this.log.push(`write ${ref.path}`),
        writes.push(() => {
          if (this.docs.has(ref.path)) throw Object.assign(new Error("there already"), { code: 6 });
          this.written(ref.path, doc);
        })),
      set: (ref: Ref, doc: Doc) => (this.log.push(`write ${ref.path}`), writes.push(() => this.written(ref.path, doc))),
      update: (ref: Ref, doc: Doc) => (this.log.push(`write ${ref.path}`), writes.push(() => this.written(ref.path, doc, this.there(ref.path)))),
      delete: (ref: Ref) => writes.push(() => this.docs.delete(ref.path)),
    });
    this.at(() => writes.forEach((each) => each()));
    return given;
  };

  recursiveDelete = async (ref: Ref) => {
    await this.meet(`clear ${ref.path}`);
    for (const path of [...this.docs.keys()]) if (`${path}/`.startsWith(`${ref.path}/`)) this.docs.delete(path);
  };

  /** The places that hold anything, under [path]. */
  held = (path: string): string[] => [...this.docs.keys()].filter((each) => each.startsWith(path)).sort();
  /** What was asked of the database since the last look. */
  since = (): string[] => this.log.splice(0);
  readonly house = { db: this, tell: async () => "sent" } as unknown as House;
}

/** Every live of these tests has a name of its own, since a server remembers the ones it met. */
let lives = 0;
export function anotherLive(store: Store): void {
  lives += 1;
  for (let skip = 1; skip < lives; skip += 1) store.collection("plans").doc();
}
