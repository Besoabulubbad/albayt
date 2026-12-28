/**
 * The service, as this program reaches it (ADR 0059): the function `voiceProgram`, asked with the program's one
 * word, and the database's one collection of orders, listened to over one outgoing connection with the sign-in that
 * function hands out. Nothing listens on this Mac for it, and no key of Google's is here: [apiKey] is the
 * project's public number for its apps, which every copy of the app carries.
 *
 * Firebase's own library for a client is used, and of it three parts alone (the app, its sign-in, the database):
 * it is what the database's rules are held against, and what keeps a connection open and returns to it.
 */
import { type FirebaseApp, deleteApp, initializeApp } from "@firebase/app";
import { connectAuthEmulator, getAuth, signInWithCustomToken } from "@firebase/auth";
import { collection, connectFirestoreEmulator, doc, getFirestore, onSnapshot, query, updateDoc, where } from "@firebase/firestore";
import type { OrderAnswer } from "./rules.ts";

const COLLECTION = "voiceOrders";
const PATIENCE_MS = 15_000;
/** An answer the database did not take is written again this often at most: the order is most likely gone. */
const TRIES = 3;

/** Where the service is. [emulators]: this Mac's own Firebase emulators, in the tests. */
export interface Place {
  project: string;
  apiKey: string;
  /** Where the functions answer, with no last slash. */
  functions: string;
  emulators?: { auth: string; store: { host: string; port: number } };
}

/** The service did not take the word, or could not be asked. [refused]: the word is not the one it has. */
export class NotTaken extends Error {
  readonly refused: boolean;
  constructor(words: string, refused: boolean) {
    super(words);
    this.refused = refused;
  }
}

export class Service {
  private readonly place: Place;
  private readonly word: string;
  /** How far the service's clock is ahead of this Mac's, by the quickest answers: `[how long it took, how far]`. */
  private readonly clocks: [number, number][] = [];
  private lines = 0;

  constructor(place: Place, word: string) {
    this.place = place;
    this.word = word;
  }

  /** The service's moment: an order's age is told by the clock that dated it, whatever this Mac's says. */
  now(): number {
    const quickest = this.clocks.reduce<[number, number] | null>((a, b) => (a === null || b[0] < a[0] ? b : a), null);
    return Date.now() + (quickest?.[1] ?? 0);
  }

  private async ask(asked: Record<string, unknown>): Promise<Record<string, unknown>> {
    const left = Date.now();
    let answer: Response;
    try {
      answer = await fetch(`${this.place.functions}/voiceProgram`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ data: { ...asked, word: this.word } }),
        signal: AbortSignal.timeout(PATIENCE_MS),
      });
    } catch {
      throw new NotTaken("the service cannot be reached", false);
    }
    const back = Date.now();
    const body = (await answer.json().catch(() => ({}))) as { result?: { done?: Record<string, unknown> }; error?: { status?: string; message?: string } };
    const done = body.result?.done;
    if (done === undefined) {
      const refused = body.error?.message === "Word";
      throw new NotTaken(refused ? "the service does not take this Mac's word" : `the service answered ${answer.status} ${body.error?.message ?? ""}`.trim(), refused);
    }
    this.clocks.push([back - left, (done.asOf as number) - (left + back) / 2]);
    if (this.clocks.length > 10) this.clocks.shift();
    return done;
  }

  /** Says that this program and the voice server are there, and since when. */
  async alive(since: number): Promise<void> {
    await this.ask({ ask: "alive", since });
  }

  /**
   * Tells the ayah the reciter of [live] was heard at, or asks only how the live stands. It is answered with what he is
   * to carry of the place, or with null for a live that does not run.
   */
  async place(live: string, heard: { count: number; ayah: string } | null): Promise<string | null> {
    const { set } = await this.ask({ ask: "place", live, heard });
    return typeof set === "string" ? set : null;
  }

  /**
   * One connection to the orders, with a sign-in of its own: [told] is handed each order that has no answer yet, and
   * its answer is written back. It returns once the database has answered, so that a line is only used when it hears.
   */
  async listen(told: (number: string, order: Record<string, unknown>) => Promise<OrderAnswer>, lost: (why: string) => void): Promise<Line> {
    const entered = await this.ask({ ask: "enter" });
    this.lines += 1;
    const app = initializeApp({ apiKey: this.place.apiKey, projectId: this.place.project }, `line-${this.lines}`);
    try {
      const auth = getAuth(app);
      const store = getFirestore(app);
      if (this.place.emulators !== undefined) {
        connectAuthEmulator(auth, this.place.emulators.auth, { disableWarnings: true });
        connectFirestoreEmulator(store, this.place.emulators.store.host, this.place.emulators.store.port);
      }
      await signInWithCustomToken(auth, entered.signIn as string);
      const line = new Line(app, entered.until as number);
      await line.open(told, lost);
      return line;
    } catch (error) {
      await deleteApp(app).catch(() => {});
      throw new NotTaken(`the orders cannot be read (${(error as { code?: string }).code ?? "unknown"})`, false);
    }
  }
}

/** One connection to the orders, good until its sign-in's end. */
export class Line {
  private readonly app: FirebaseApp;
  readonly until: number;
  private stop: () => void = () => {};
  private hears = false;
  private readonly tries = new Map<string, number>();

  constructor(app: FirebaseApp, until: number) {
    this.app = app;
    this.until = until;
  }

  /** Whether the database is heard now: its last word came from it, and not from what this program remembers. */
  get listening(): boolean {
    return this.hears;
  }

  open(told: (number: string, order: Record<string, unknown>) => Promise<OrderAnswer>, lost: (why: string) => void): Promise<void> {
    const orders = query(collection(getFirestore(this.app), COLLECTION), where("answer", "==", null));
    let heard = false;
    return new Promise((resolve, reject) => {
      const late = setTimeout(() => reject(new Error("no answer from the database")), PATIENCE_MS);
      this.stop = onSnapshot(
        orders,
        { includeMetadataChanges: true },
        (now) => {
          this.hears = !now.metadata.fromCache;
          if (this.hears) {
            heard = true;
            clearTimeout(late);
            resolve();
          }
          const added = now.docChanges().filter((change) => change.type === "added").map((change) => change.doc);
          // In the order of their numbers, which is the order they were asked in.
          for (const order of added.sort((a, b) => (a.id < b.id ? -1 : 1))) {
            void told(order.id, order.data()).then((answer) => this.answer(order.id, answer));
          }
        },
        (error) => {
          this.hears = false;
          clearTimeout(late);
          // A line that never heard was not opened, which is said by its opening; one that did is lost.
          if (heard) lost(error.code);
          else reject(error);
        },
      );
    });
  }

  private async answer(number: string, answer: OrderAnswer): Promise<void> {
    const tries = (this.tries.get(number) ?? 0) + 1;
    this.tries.set(number, tries);
    if (tries > TRIES) return;
    try {
      await updateDoc(doc(getFirestore(this.app), COLLECTION, number), { answer });
      this.tries.delete(number);
    } catch {
      // The service stopped waiting and took the order away, or another line has answered it: nobody is owed it.
    }
  }

  async close(): Promise<void> {
    this.hears = false;
    this.stop();
    await deleteApp(this.app).catch(() => {});
  }
}
