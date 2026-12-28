/**
 * The program beside the voice server (ADR 0059), standing in for itself: it says that it is there, and answers
 * every order as the test says. No voice server and no program are here: the real program's proofs are
 * `tooling/voice-trial/orders.test.ts`, and what its sign-in may do is `voice-orders.test.ts`. It reads and writes
 * the orders as the administrator.
 */
import { fromFields, put, remove, toFields } from "./world.ts";

const DOCS = "http://127.0.0.1:8180/v1/projects/demo-albayt/databases/(default)/documents";
const ADMIN = { Authorization: "Bearer owner", "Content-Type": "application/json" };
const EVERY_MS = 15;

export interface Ordered {
  kind: string;
  room: string;
  who: string | null;
  word: number | null;
  /** What the service says of the place, where the order carries it. */
  place?: string;
}

export class Mac {
  /** Every order that was answered, in the order they were written in. */
  readonly orders: Ordered[] = [];
  /** What each order is answered: "Done" unless a test says otherwise. Null: it is not answered at all. */
  answer: (order: Ordered) => string | null = () => "Done";
  /** The orders it did not answer. */
  private readonly left: string[] = [];
  private going = false;
  private round: Promise<void> = Promise.resolve();
  private readonly met = new Set<string>();
  /** The looks at the orders: how many were begun, and which was the last to read and answer them all. */
  private begun = 0;
  private ended = 0;

  /** The program starts: it is heard from, and answers from now on. */
  async start(): Promise<void> {
    await this.alive();
    this.going = true;
    this.round = this.run();
  }

  /** It is heard from now, on the clock the orders go by, which is never a test's. */
  alive = (heard = Date.now()): Promise<void> => put("private/voice", { heard, since: 1 });

  /** The Mac is gone: nothing is answered, and the service has not heard from it. */
  async stop(): Promise<void> {
    this.going = false;
    await this.round;
    await remove("private/voice");
  }

  /** The orders since the last look, and forgets them. */
  take(): Ordered[] {
    return this.orders.splice(0);
  }

  /** Answers, late, what it left unanswered. */
  async answersLate(answer = "Done"): Promise<void> {
    await Promise.all(this.left.splice(0).map((number) => this.says(number, answer)));
  }

  /**
   * Waits until everything that is ordered by now was met and answered: for one whole look that begins after this. The
   * service writes an order before it answers a phone, so what [take] does not hold then was never ordered, however
   * slow this computer is. A fixed wait takes an order that is late for one that was never made. Fails after [within].
   */
  async settled(within = 10_000): Promise<void> {
    const [next, from] = [this.begun + 1, performance.now()];
    while (this.ended < next) {
      if (performance.now() - from > within) throw new Error(`the Mac's stand-in did not look at the orders within ${within} ms`);
      await new Promise((resolve) => setTimeout(resolve, 5));
    }
  }

  private async run(): Promise<void> {
    while (this.going) {
      this.begun += 1;
      const asked = await fetch(`${DOCS}:runQuery`, {
        method: "POST",
        headers: ADMIN,
        body: JSON.stringify({ structuredQuery: { from: [{ collectionId: "voiceOrders" }] } }),
      });
      type Row = { document?: { name: string; fields: Record<string, Record<string, unknown>> } };
      const rows = asked.ok ? ((await asked.json()) as Row[]) : [];
      for (const { document } of rows) {
        const number = document?.name.split("/").at(-1);
        if (document === undefined || number === undefined || this.met.has(number)) continue;
        this.met.add(number);
        const order = fromFields(document.fields) as unknown as Ordered & { answer: string | null };
        if (order.answer !== null) continue;
        const { kind, room, who, word, place } = order;
        const said: Ordered = { kind, room, who, word, ...(place === undefined ? {} : { place }) };
        this.orders.push(said);
        const answer = this.answer(said);
        if (answer === null) this.left.push(number);
        else await this.says(number, answer);
      }
      if (asked.ok) this.ended = this.begun;
      await new Promise((resolve) => setTimeout(resolve, EVERY_MS));
    }
  }

  private says = (number: string, answer: string): Promise<unknown> =>
    fetch(`${DOCS}/voiceOrders/${number}?updateMask.fieldPaths=answer&currentDocument.exists=true`, {
      method: "PATCH",
      headers: ADMIN,
      body: JSON.stringify({ fields: toFields({ answer }) }),
    });
}
