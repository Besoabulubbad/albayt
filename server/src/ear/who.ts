/**
 * Whom the ear may take, from the room alone: who is in it, who holds the voice server's leave to speak, and what the
 * live's reciter carries.
 *
 * - **The service says it, where it does.** Nobody but the live's reciter carries the word `set`, by his pass alone, and
 *   it says whether he recites or it is a break (docs/specs/realtime.md, "The wheel that follows him"). Then nothing
 *   below is asked. A live of a service older than that word has none, and then:
 * - **The reciter is the first to hold it.** His pass alone gives it, and nobody can be given it before the first
 *   break (docs/specs/live-rules.md; `voiceFollows`). So in a room seen from its beginning he is known for certain,
 *   and by his name in the room from then on.
 * - **While he recites he is the only one who holds it:** his play takes it from everybody else. Where somebody else
 *   holds it too, it is a break, and nobody is taken, also not him.
 * - **A room that was open before the program was** does not say who he is: with the reciter away, the one who holds
 *   it may be a person of the stage. Then the person at the Mac says so, while he recites.
 *
 * Without the service's word it cannot see a break in which he gave a microphone to nobody: he is the only one who holds
 * the leave, as in the recitation, and what he says then is heard and nothing of it kept.
 */

/** A person of the room, as the voice server lists them, by their name in it. */
export interface InRoom {
  name: string;
  maySpeak: boolean;
  /** Of the live's reciter, by the service's word: he recites, or it is a break. Of anybody else nothing is said. */
  recites?: boolean;
}

export type Whom =
  /** The room was open before the program: nobody is taken until somebody at the Mac says that he recites now. */
  | { kind: "say" }
  /** Nobody holds the leave: he has not come in yet, or he is away. */
  | { kind: "wait" }
  /** Others may be heard: a break. */
  | { kind: "break" }
  | { kind: "take"; name: string };

export class Reciter {
  private name: string | null = null;
  private readonly fromItsBeginning: boolean;

  constructor(fromItsBeginning: boolean) {
    this.fromItsBeginning = fromItsBeginning;
  }

  /** The person at the Mac says that he recites now. It is believed when one alone holds the leave. */
  recitesNow(room: InRoom[]): boolean {
    const [first, ...more] = room.filter((one) => one.maySpeak);
    if (this.name === null && first !== undefined && more.length === 0) this.name = first.name;
    return this.name !== null;
  }

  whom(room: InRoom[]): Whom {
    const him = room.find((one) => one.recites !== undefined);
    if (him !== undefined) {
      this.name = him.name;
      if (him.recites !== true) return { kind: "break" };
      return him.maySpeak ? { kind: "take", name: him.name } : { kind: "wait" };
    }
    const speak = room.filter((one) => one.maySpeak).map((one) => one.name);
    if (this.name === null && this.fromItsBeginning && speak.length === 1) [this.name] = speak;
    if (this.name === null) return speak.length === 0 ? { kind: "wait" } : { kind: "say" };
    if (speak.some((name) => name !== this.name)) return { kind: "break" };
    return speak.length === 0 ? { kind: "wait" } : { kind: "take", name: this.name };
  }
}
