/**
 * Whom the voice server was told to refuse, kept on this Mac for as long as anything they hold could still be good.
 *
 * The voice server keeps that in its own memory and nowhere else. One that was stopped and started has forgotten it, and
 * the room of a live made again would be open to the saved pass of a person who was removed, and to an app that kept a
 * leave which was taken: tried on 28 December 2026 (`tooling/voice-trial/again.test.ts`). So a program that begins
 * tells the voice server all of them again before it hears an order ([tellAgain]). The server takes a refusal for a room
 * that is not there yet, and no room is made but by an order, so there is no moment between the two.
 *
 * It is written before the voice server is asked, so that none is lost with a Mac that goes out in the middle. A line
 * is the moment, the kind of the order, the room, and the person by the name the pass gives them there: never an account
 * or a name, and nothing of it is printed. It is its owner's alone to read, and is taken out as it runs out ([forget]).
 */
import { appendFileSync, existsSync, readFileSync, renameSync, writeFileSync } from "node:fs";
import type { Hands } from "./orders.ts";
import { type Order, orderOf } from "./rules.ts";

/**
 * As long as the voice server itself keeps one (`token_revocation`, `tooling/voice-trial/livekit.yaml`): a pass is good
 * for ten minutes, and so is a token the server hands a phone whose leave changes.
 */
export const STANDS_MS = (11 * 60 + 10) * 1000;

const REFUSES: Order["kind"][] = ["TakeLeave", "Remove"];

const lineOf = (order: Order): string => `${order.at} ${order.kind} ${order.room} ${order.who}\n`;
/** A line as the order it was, dated by this Mac's clock; null for one that was not written to its end. */
function orderIn(line: string): Order | null {
  const [at, kind, room, who, ...more] = line.split(" ");
  const order = orderOf({ kind, room, who, at: Number(at) });
  return order !== null && more.length === 0 && REFUSES.includes(order.kind) ? order : null;
}

/** The voice server's hands, with whom they refuse kept beside them. */
export class Refusals implements Hands {
  private readonly hands: Hands;
  private readonly file: string;
  private readonly now: () => number;
  /** All that stands, in the order it was told. */
  private standing: Order[];
  /** What was told by a program before this one, and may be forgotten by the voice server. */
  private readonly before: Order[];

  /** [now] is this Mac's own clock: what is kept is dated and forgotten by the same one. */
  constructor(hands: Hands, file: string, now: () => number) {
    this.hands = hands;
    this.file = file;
    this.now = now;
    const lines = existsSync(file) ? readFileSync(file, "utf8").split("\n") : [];
    this.standing = lines.map(orderIn).filter((order) => order !== null);
    this.forget();
    this.before = [...this.standing];
    this.write();
  }

  async carryOut(order: Order): Promise<boolean> {
    if (REFUSES.includes(order.kind)) {
      const kept = { ...order, at: this.now() };
      this.standing.push(kept);
      appendFileSync(this.file, lineOf(kept), { mode: 0o600, flush: true });
    }
    return this.hands.carryOut(order);
  }

  /**
   * Tells the voice server again whom it refuses. True once it took every one; until then no order may be heard. A
   * person who only gave their leave back asks for a new pass, as they did after the first time.
   */
  async tellAgain(): Promise<boolean> {
    for (const order of this.before) {
      if (!(await this.hands.carryOut(order).catch(() => false))) return false;
    }
    return true;
  }

  /** What can refuse nothing any more is taken out of the file: asked now and then for as long as the program runs. */
  forget(): void {
    const stand = this.standing.filter((order) => order.at > this.now() - STANDS_MS);
    if (stand.length === this.standing.length) return;
    this.standing = stand;
    this.write();
  }

  /** The whole file anew, in one step: whoever reads it finds the old one or the new one. */
  private write(): void {
    writeFileSync(`${this.file}.new`, this.standing.map(lineOf).join(""), { mode: 0o600, flush: true });
    renameSync(`${this.file}.new`, this.file);
  }
}
