/**
 * Whom the voice server refuses, kept on this Mac for as long as anything they were given could still be good.
 *
 * The voice server keeps that in its own memory and nowhere else. One that was stopped and started has forgotten it, and
 * the room of a live made again would be open to the saved pass of a person who was removed, and to an app that kept a
 * leave which was taken: tried on 28 December 2026 (`tooling/voice-trial/again.test.ts`). So a program that begins
 * tells the voice server all of them again before it hears an order ([tellAgain]). The server takes a refusal for a room
 * that is not there yet, and no room is made but by an order, so there is no moment between the two.
 *
 * Each is written before the voice server is asked, so that none is lost with a Mac that goes out in the middle. A line
 * is the second up to which what they were given is refused, the room, and the person by the name the pass gives them
 * there: never an account or a name, and nothing of it is printed. The file is its owner's alone to read, and a line is
 * taken out as it runs out ([forget]).
 */
import { appendFileSync, existsSync, readFileSync, renameSync, writeFileSync } from "node:fs";
import type { Hands } from "./orders.ts";
import type { Order } from "./rules.ts";

/** Somebody put out of a room: whatever they were given for it before the second [until] opens it no more. */
export interface Refusal {
  until: number;
  room: string;
  /** By the name the pass gives them there. */
  who: string;
}

/** The voice server, as far as it is needed here (`voice-server.ts`). */
export interface PutsOut extends Hands {
  /** What [order] has refused; null for one that takes nothing from anybody. */
  refusalOf(order: Order): Refusal | null;
  putOut(refusal: Refusal): Promise<boolean>;
}

/**
 * How long after its second a refusal is of use, as long as the voice server itself keeps one (`token_revocation`,
 * `tooling/voice-trial/livekit.yaml`): a pass is good for ten minutes, and so is a token the server hands a phone whose
 * leave changes.
 */
export const STANDS_S = 11 * 60 + 10;

const lineOf = ({ until, room, who }: Refusal): string => `${until} ${room} ${who}\n`;
/**
 * The whole lines of [text]. What follows the last end of a line was not written to its own, and a line without its three
 * parts names nobody: the voice server would never take it, and no order would ever be heard for it.
 */
const refusalsIn = (text: string): Refusal[] =>
  text.slice(0, text.lastIndexOf("\n") + 1).split("\n").map((line) => line.split(" "))
    .filter((parts) => parts.length === 3 && parts.every(Boolean))
    .map(([until, room, who]) => ({ until: Number(until), room, who }));

const stillStanding = (refusals: Refusal[]): Refusal[] => refusals.filter(({ until }) => until + STANDS_S > Date.now() / 1000);

export class Refusals implements Hands {
  private readonly voice: PutsOut;
  private readonly file: string;
  private standing: Refusal[];
  /** What was told by a program before this one, and may be forgotten by the voice server. */
  private readonly before: Refusal[];

  constructor(voice: PutsOut, file: string) {
    this.voice = voice;
    this.file = file;
    this.standing = stillStanding(existsSync(file) ? refusalsIn(readFileSync(file, "utf8")) : []);
    this.before = [...this.standing];
    this.write(this.standing);
  }

  carryOut(order: Order): Promise<boolean> {
    const refusal = this.voice.refusalOf(order);
    if (refusal === null) return this.voice.carryOut(order);
    this.standing.push(refusal);
    appendFileSync(this.file, lineOf(refusal), { mode: 0o600, flush: true });
    return this.voice.putOut(refusal);
  }

  /** Tells the voice server again whom it refuses. True once it took every one: until then no order may be heard. */
  async tellAgain(): Promise<boolean> {
    for (const refusal of this.before) {
      if (!(await this.voice.putOut(refusal).catch(() => false))) return false;
    }
    return true;
  }

  /**
   * What can refuse nothing any more is taken out of the file: asked now and then for as long as the program runs. A disk
   * that takes nothing is asked again the next time, and ends no live: a line too many refuses nobody wrongly.
   */
  forget(): void {
    const stand = stillStanding(this.standing);
    if (stand.length === this.standing.length) return;
    try {
      this.write(stand);
      this.standing = stand;
    } catch {}
  }

  /** The whole file anew, in one step: whoever reads it finds the old one or the new one. */
  private write(refusals: Refusal[]): void {
    writeFileSync(`${this.file}.new`, refusals.map(lineOf).join(""), { mode: 0o600, flush: true });
    renameSync(`${this.file}.new`, this.file);
  }
}
