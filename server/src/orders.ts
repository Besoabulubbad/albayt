/**
 * The service's orders, each carried out once (ADR 0059): "It is done by its number; one fetched twice, or after a
 * restart, is answered from what was written. Orders older than a stated age are refused, not carried out late."
 *
 * What was done is written on this Mac, in one small file: an order's number and its answer, and nothing else of
 * it. A number is written before its order is carried out, so an order this program stopped in the middle of is
 * never tried a second time: it is answered as not done.
 */
import { appendFileSync, existsSync, readFileSync, writeFileSync } from "node:fs";
import { type Order, type OrderAnswer, orderOf, tooOld } from "./rules.ts";

/** Numbers older than this are forgotten: the service deletes an order within minutes of writing it. */
const REMEMBERED_MS = 60 * 60 * 1000;
/** The moment an order was written, in the first digits of its number (`orders.ts` of the functions). */
const MOMENT_DIGITS = 15;

/** What was done, by the orders' numbers. Null: begun, and never known to be done. */
export class Journal {
  private readonly file: string;
  private readonly known = new Map<string, OrderAnswer | null>();

  constructor(file: string, now: number) {
    this.file = file;
    const lines = existsSync(file) ? readFileSync(file, "utf8").split("\n").filter(Boolean) : [];
    for (const line of lines) {
      const [number, answer] = line.split(" ");
      if (Number(number.slice(0, MOMENT_DIGITS)) > now - REMEMBERED_MS) {
        this.known.set(number, answer === undefined ? null : (answer as OrderAnswer));
      }
    }
    writeFileSync(file, [...this.known].map(([n, a]) => (a === null ? `${n}\n` : `${n} ${a}\n`)).join(""), { mode: 0o600 });
  }

  /** The answer of an order that was met before; undefined when it never was. */
  answerOf(number: string): OrderAnswer | null | undefined {
    return this.known.get(number);
  }

  begin(number: string): void {
    this.known.set(number, null);
    appendFileSync(this.file, `${number}\n`);
  }

  end(number: string, answer: OrderAnswer): void {
    this.known.set(number, answer);
    appendFileSync(this.file, `${number} ${answer}\n`);
  }
}

export interface Hands {
  /** Carries an order out on the voice server: whether it was done. */
  carryOut(order: Order): Promise<boolean>;
  /** Told of an order that was not carried out, by its age or by the voice server. */
  missed?(order: Order): void;
}

export class Orders {
  private readonly hands: Hands;
  private readonly journal: Journal;
  private readonly now: () => number;
  private readonly said: (words: string) => void;
  /** What is under way, by number, so that an order fetched twice at once is waited for and not begun again. */
  private readonly underWay = new Map<string, Promise<OrderAnswer>>();
  /** The last order of each room: those of one room are carried out one after another, in the order they came. */
  private readonly last = new Map<string, Promise<unknown>>();

  /** [now] is the service's moment, as this program knows it: an order's age is told by the clock that dated it. */
  constructor(hands: Hands, journal: Journal, now: () => number, said: (words: string) => void = () => {}) {
    this.hands = hands;
    this.journal = journal;
    this.now = now;
    this.said = said;
  }

  /** The answer to the order [number], which holds [written]: carried out now, or as it was answered before. */
  answer(number: string, written: Record<string, unknown>): Promise<OrderAnswer> {
    const going = this.underWay.get(number);
    if (going !== undefined) return going;
    const before = this.journal.answerOf(number);
    if (before !== undefined) return Promise.resolve(before ?? "NotDone");
    const order = orderOf(written);
    const room = order?.room ?? "";
    const turn = (this.last.get(room) ?? Promise.resolve()).then(() => this.carry(number, order));
    this.underWay.set(number, turn);
    this.last.set(room, turn);
    void turn.finally(() => {
      this.underWay.delete(number);
      if (this.last.get(room) === turn) this.last.delete(room);
    });
    return turn;
  }

  private async carry(number: string, order: Order | null): Promise<OrderAnswer> {
    const began = performance.now();
    this.journal.begin(number);
    const answer = await this.judge(order);
    this.journal.end(number, answer);
    if (order !== null && answer !== "Done") this.hands.missed?.(order);
    this.said(`${order?.kind ?? "an order that is none"}: ${answer}, ${Math.round(performance.now() - began)} ms`);
    return answer;
  }

  private async judge(order: Order | null): Promise<OrderAnswer> {
    if (order === null) return "NotDone";
    if (tooOld(order.at, this.now())) return "TooOld";
    try {
      return (await this.hands.carryOut(order)) ? "Done" : "NotDone";
    } catch {
      return "NotDone";
    }
  }
}
