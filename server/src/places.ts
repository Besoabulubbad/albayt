/**
 * The place of a live between its room and the service (docs/specs/realtime.md, "The Mac tells the service, and no
 * phone moves for it"). The program that hears the reciter reaches nothing but the voice server, so this one, beside
 * the service's orders, does two things for it:
 *
 * - **What was heard is told to the service.** The ayah is on the reciter in the room, in the word `heard`, where every
 *   phone reads it. It is looked for once a second, and a new one is handed on with the count it stands on.
 * - **What the service says is written on him,** in the word `set`: by its order, and by its answer to the above. Both
 *   are written here, one after the other for each room, and one that is not later than what he carries is not written.
 *   So the room comes right again after an order that was lost.
 */
import { type Order, placeHeard, placeSet } from "./rules.ts";
import type { InRoom } from "./voice-server.ts";

/** An ayah heard just as his break began is still the one he ended with. One heard later than this is not told. */
const LATE_WITHIN_MS = 5000;
const FIRST_WAIT_MS = 1000;
const LONGEST_WAIT_MS = 30_000;

/** What is needed of the voice server (`voice-server.ts`). */
export interface Rooms {
  rooms(): Promise<{ name: string }[] | null>;
  people(room: string): Promise<InRoom[] | null>;
  write(room: string, who: string, name: string, word: string): Promise<boolean>;
}

/** What was heard, or null to ask only how the live stands. The answer is the word `set`; null for a live that is over. */
export type Tell = (live: string, heard: { count: number; ayah: string } | null) => Promise<string | null>;

interface Known {
  /** The reciter's coming in, by which another of his is told; null when the room must be put right. */
  coming: string | null;
  /** The last ayah that was told, with its count. */
  told: string | null;
  breakSince: number | null;
  asking: boolean;
  wait: number;
  notBefore: number;
}

export class Places {
  private readonly voice: Rooms;
  private readonly tell: Tell;
  private readonly now: () => number;
  private readonly known = new Map<string, Known>();
  /** The last writing in each room. */
  private readonly writing = new Map<string, Promise<boolean>>();

  constructor(voice: Rooms, tell: Tell, now: () => number = Date.now) {
    this.voice = voice;
    this.tell = tell;
    this.now = now;
  }

  /** Carries out the service's order for the place. False when he is not in the room: his next pass brings it. */
  carryOut(order: Order): Promise<boolean> {
    return this.write(order.room, order.who as string, order.place as string);
  }

  /** An order for the place of [room] was not carried out: how the live stands is asked at the next look. */
  missed(room: string): void {
    const known = this.known.get(room);
    if (known !== undefined) known.coming = null;
  }

  private write(room: string, who: string, word: string): Promise<boolean> {
    const turn = (this.writing.get(room) ?? Promise.resolve(true)).then(async () => {
      const carries = (await this.voice.people(room))?.find(({ name }) => name === who);
      const comes = placeSet(word);
      if (carries === undefined || comes === null) return false;
      const is = placeSet(carries.words.set);
      return is !== null && is.number >= comes.number ? true : this.voice.write(room, who, "set", word);
    });
    const over = turn.catch(() => false);
    this.writing.set(room, over);
    void over.then(() => {
      if (this.writing.get(room) === over) this.writing.delete(room);
    });
    return over;
  }

  /** Looks at every room once. It fails at nothing: what could not be asked is asked again, less and less often. */
  async look(): Promise<void> {
    const rooms = await this.voice.rooms();
    if (rooms === null) return;
    const open = new Set(rooms.map(({ name }) => name));
    for (const room of this.known.keys()) if (!open.has(room)) this.known.delete(room);
    await Promise.all([...open].map((room) => this.lookAt(room)));
  }

  private async lookAt(room: string): Promise<void> {
    const people = (await this.voice.people(room)) ?? [];
    // Nobody but a live's reciter carries it, and no pass but the service's gives it.
    const him = people.find(({ words }) => placeSet(words.set) !== null);
    const set = placeSet(him?.words.set);
    if (him === undefined || set === null) return;
    const known = this.known.get(room) ?? { coming: null, told: null, breakSince: null, asking: false, wait: FIRST_WAIT_MS, notBefore: 0 };
    this.known.set(room, known);
    known.breakSince = set.reciting ? null : (known.breakSince ?? this.now());
    const heard = placeHeard(him.words.heard);
    const news = heard === null || heard.ayah === null ? null : { count: heard.count, ayah: heard.ayah };
    const name = news === null ? null : `${news.count} ${news.ayah}`;
    const isNew = name !== null && name !== known.told && name !== `${set.count} ${set.ayah}`;
    const inTime = known.breakSince === null || this.now() - known.breakSince <= LATE_WITHIN_MS;
    const tells = isNew && inTime;
    if ((!tells && known.coming === him.coming) || known.asking || this.now() < known.notBefore) return;
    known.asking = true;
    try {
      const says = await this.tell(room, tells ? news : null);
      if (tells) known.told = name;
      [known.coming, known.wait] = [him.coming, FIRST_WAIT_MS];
      if (says !== null) await this.write(room, him.name, says);
    } catch {
      known.notBefore = this.now() + known.wait;
      known.wait = Math.min(known.wait * 2, LONGEST_WAIT_MS);
    } finally {
      known.asking = false;
    }
  }
}
