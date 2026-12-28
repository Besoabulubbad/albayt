/**
 * Whom the ear may take, from the room alone: who is in it, who holds the voice server's leave to speak, who its reciter
 * is, and what the service wrote on him.
 *
 * - **The reciter is known by his pass and by nothing else.** The service gives it to the live's own reciter alone
 *   (`voicePass`), and it says that he is the one. Nobody can say it of themselves: no pass lets a phone change what
 *   the room is told of its person. So he is known in a live that was open before the program, in a room that was made
 *   again in the middle of a break, and after his phone was lost; and nobody who came before him is taken for him.
 * - **While he recites he is the only one who holds the leave:** his play takes it from everybody else. Where somebody
 *   else holds it, with him or without, it is a break, and nobody is taken, also not him.
 *
 * - **A break in which he gave a microphone to nobody** is one by the word the service writes on him with every play and
 *   every break (docs/specs/realtime.md, "The wheel that follows him"). A service older than that word does not say it:
 *   he is then the only one who holds the leave, as in the recitation, and what he says is heard and nothing of it kept.
 */

/** A person of the room, as the voice server lists them, by their name in it. */
export interface InRoom {
  name: string;
  maySpeak: boolean;
  /** The pass they came in with is the reciter's. */
  recites: boolean;
  /** What the service last wrote on him of the live: whether he recites, or it is a break. */
  set?: { reciting: boolean } | null;
}

export type Whom =
  /** Nobody holds the leave: he has not come in yet, or he is away. */
  | { kind: "wait" }
  /** Others may be heard: a break. */
  | { kind: "break" }
  | { kind: "take"; name: string };

export function whomToHear(room: InRoom[]): Whom {
  const [first, ...more] = room.filter((one) => one.maySpeak);
  if (first === undefined) return { kind: "wait" };
  const alone = first.recites && more.length === 0;
  return alone && first.set?.reciting !== false ? { kind: "take", name: first.name } : { kind: "break" };
}
