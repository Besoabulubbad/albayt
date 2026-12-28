/**
 * What the program says to the phones of a live, with `server/follow.sh --wheel`: the word `heard` on its reciter, which
 * the voice server tells everybody in the room. It is said when the ayah or the head changed, and every ten seconds
 * though nothing did, so that a phone can tell a long ayah from a program that died.
 *
 * It says what a listener may be shown, by the rules (`Follow.said`), and nothing else that is known here: not how sure
 * the engine is, not a place it only thinks of, not an ayah from outside his portion.
 */
import { type Heard, SAID_EVERY_MS, heardWord } from "./words.ts";

/** The reciter as he is in the room now: another [coming] carries nothing of what was said on the one before. */
export interface Him {
  name: string;
  coming: string;
}

/** Writes the word on him. Whether the voice server took it. */
export type Write = (room: string, who: string, word: string) => Promise<boolean>;

export class Wheel {
  private readonly room: string;
  private readonly write: Write;
  private readonly now: () => number;
  private number = 0;
  /** What stands in the room, by this program: on whom, what, and since when. */
  private there: { on: string; what: string; at: number } | null = null;
  private wants: { him: Him; heard: Heard } | null = null;
  private last: { him: Him; heard: Heard } | null = null;
  private busy: Promise<void> | null = null;

  constructor(room: string, write: Write, now: () => number = Date.now) {
    this.room = room;
    this.write = write;
    this.now = now;
  }

  /** What is shown now. It may be told as often as one likes: it is written when it is news, or is due again. */
  shows(him: Him, heard: Heard): void {
    this.wants = { him, heard };
    this.last = this.wants;
    this.busy ??= this.say().finally(() => {
      this.busy = null;
    });
  }

  /** He recites no more: nothing is said until he does, and then at once. */
  rests(): void {
    this.wants = null;
    this.there = null;
  }

  /** This program ends by a person's own hand: the wheel is by hand again, on the ayah it is on. Also in a break. */
  async ends(): Promise<void> {
    await this.busy;
    const { last } = this;
    if (last === null) return;
    this.shows(last.him, { ...last.heard, head: "ByHand" });
    await this.busy;
  }

  /** One writing at a time, and always of the latest: what was overtaken while one was on its way is not said. */
  private async say(): Promise<void> {
    for (;;) {
      const { wants } = this;
      if (wants === null) return;
      const { him, heard } = wants;
      const what = `${heard.count} ${heard.ayah?.join(":")} ${heard.head}`;
      const stands = this.there?.on === him.coming && this.there.what === what;
      if (stands && this.now() - (this.there?.at ?? 0) < SAID_EVERY_MS) return;
      // It rises also from one run of this program to the next.
      this.number = Math.max(this.number + 1, this.now());
      const taken = await this.write(this.room, him.name, heardWord(heard, this.number)).catch(() => false);
      // Not taken, it is tried again with the next that is told: a second later at most.
      if (!taken) return;
      this.there = { on: him.coming, what, at: this.now() };
    }
  }
}
