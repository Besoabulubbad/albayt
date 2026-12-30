/**
 * The chat of a live, kept apart from the live (docs/specs/live-chat-apart.md): so that nothing the reciter, a hand
 * or a seat does ever meets a message.
 *
 * - **Each message is a record of its own,** `liveStates/{live}/chat/{message}`, under the name its writer's phone
 *   drew. It is made once and by nobody twice, and making it holds nothing: two people who write at one moment do not
 *   wait for each other. Beside them, `writers/{person}`: when each person last wrote, for the rules' guard.
 * - **Nothing is decided here.** What may be written, deleted, reported and kept is the rules' to say (`onair.ts` asks
 *   them); this file keeps what they answer.
 * - **The order is the database's own moment of writing,** and then the message's name: the same for every phone, with
 *   a new message always the last.
 * - **A message that was deleted keeps its place** with no words, no writer, no reports and nobody who liked it or did
 *   not, so that a phone that shows it learns that it is gone. It goes with the live.
 * - **Who liked a message and who did not** («أعجبني», «لم يعجبني») are two lists in its own record, changed as a
 *   report is: holding that message and no other.
 * - **A server keeps the chat in its memory while it is asked for,** and reads only what changed since. So a word that
 *   sets fifty phones asking is one reading and not fifty.
 * - **When the live is over nothing of it is left** ([clearChat]).
 */
import { type DocumentReference, type DocumentSnapshot, type Firestore, FieldValue, Timestamp } from "firebase-admin/firestore";
import { onceMore } from "./once-more.js";

/** The rules' own form of a message, as they read it in a live and write it. */
export interface RuledMessage {
  message: string;
  by: string;
  text: string;
  at: number;
  reports: Record<string, number>;
  /** Who said «أعجبني» of it, and who «لم يعجبني»: a person is in one of the two at most. */
  likes: string[];
  dislikes: string[];
  /** The message it answers, which may be in the chat no more; and the people it names, each where in its words. */
  replyTo: string | null;
  mentions: { person: string; start: number; length: number }[];
}

/** A message as it is kept, and as a server remembers it. */
export interface Message extends RuledMessage {
  /** The name and the picture of its writer as they wrote it. */
  face: { name: string | null; picture: number | null };
  gone: boolean;
  /** The database's moments of its writing and of its last change, in millionths of a second. */
  order: number;
  changed: number;
  /** How often it was changed, its writing the first time. */
  changes: number;
}

const chatIn = (db: Firestore, live: string) => db.collection(`liveStates/${live}/chat`);
const writersIn = (db: Firestore, live: string) => db.collection(`liveStates/${live}/writers`);

/** In place of a writer: a message that is gone says nothing of whose it was. No account has an empty name. */
const NOBODY = "";
const GONE = { by: NOBODY, face: { name: null, picture: null }, text: "", at: 0, reports: {}, reporters: [], likes: [], dislikes: [], replyTo: null, mentions: [], mentioned: [], gone: true };

const micros = (moment: unknown): number =>
  moment instanceof Timestamp ? moment.seconds * 1_000_000 + Math.floor(moment.nanoseconds / 1000) : 0;

const messageOf = (kept: DocumentSnapshot): Message => ({
  message: kept.id,
  by: kept.get("by") as string,
  text: kept.get("text") as string,
  at: kept.get("at") as number,
  reports: (kept.get("reports") ?? {}) as Record<string, number>,
  // A message written before «أعجبني» says nothing of it.
  likes: (kept.get("likes") ?? []) as string[],
  dislikes: (kept.get("dislikes") ?? []) as string[],
  // Nor does one written before answers and names say anything of them.
  replyTo: (kept.get("replyTo") ?? null) as string | null,
  mentions: (kept.get("mentions") ?? []) as RuledMessage["mentions"],
  face: kept.get("face") as Message["face"],
  gone: kept.get("gone") === true,
  order: micros(kept.get("written")),
  changed: micros(kept.get("changed")),
  changes: kept.get("changes") as number,
});

// What a server remembers.

/** The chat of one live as this server has read it. */
export class Chat {
  readonly messages = new Map<string, Message>();
  /** How many changes it holds: every message once for each time it was changed. It only rises, on every server alike. */
  count = 0;
  private upTo: Timestamp | null = null;
  private read = false;
  private running: Promise<void> = Promise.resolve();
  private next: Promise<void> | null = null;
  usedAt = Date.now();

  /** Whether at least [count] changes are here already, so that nothing need be read. */
  holds = (count: number): boolean => this.read && this.count >= count;

  /**
   * Reads what changed. A reading that began before it was asked for may miss what was written since, so whoever
   * asks meanwhile waits for the next one, and all who ask meanwhile share that.
   */
  async brought(db: Firestore, live: string): Promise<void> {
    if (this.next === null) {
      const mine: Promise<void> = this.running
        .catch(() => {})
        .then(() => {
          [this.running, this.next] = [mine, null];
          return this.bring(db, live);
        });
      this.next = mine;
    }
    await this.next;
  }

  private async bring(db: Firestore, live: string): Promise<void> {
    const all = chatIn(db, live).orderBy("changed");
    // From the last change on, and that one again: two may bear one moment.
    const found = await onceMore(() => (this.upTo === null ? all : all.startAt(this.upTo)).get());
    for (const each of found.docs) {
      const now = messageOf(each);
      const before = this.messages.get(now.message)?.changes ?? 0;
      if (now.changes > before) {
        this.count += now.changes - before;
        this.messages.set(now.message, now);
      }
      this.upTo = each.get("changed") as Timestamp;
    }
    this.read = true;
  }

  /** The newest [most] that are there, in their order. */
  newest(most: number): Message[] {
    return inOrder([...this.messages.values()].filter((each) => !each.gone)).slice(-most);
  }

  /** What changed at [upTo] or since, and what is gone among it. */
  since = (upTo: number): Message[] => inOrder([...this.messages.values()].filter((each) => each.changed >= upTo));

  reported = (): Message[] => [...this.messages.values()].filter((each) => Object.keys(each.reports).length > 0);

  /** The last change that is here: a phone that was sent the chat has read up to it. */
  get last(): number {
    return this.upTo === null ? 0 : micros(this.upTo);
  }
}

const inOrder = (messages: Message[]): Message[] =>
  messages.sort((a, b) => a.order - b.order || (a.message < b.message ? -1 : 1));

const here = new Map<string, Chat>();
/** A chat nobody asked this server for in so long is not remembered. */
const REMEMBERED_FOR = 10 * 60_000;

/**
 * The chat of [live] with everything that was written before this moment; or, where [count] is what somebody was told
 * it holds, with at least that, and then most often from memory.
 */
export async function chatOf(db: Firestore, live: string, count = Infinity): Promise<Chat> {
  const now = Date.now();
  for (const [each, chat] of here) if (now - chat.usedAt > REMEMBERED_FOR) here.delete(each);
  const chat = here.get(live) ?? new Chat();
  here.set(live, chat);
  chat.usedAt = now;
  if (!chat.holds(count)) await chat.brought(db, live);
  return chat;
}

/** This server remembers nothing of [live]'s chat any more. */
export const forgetChatHere = (live: string): void => void here.delete(live);

// What is kept.

/** When [person] last wrote in [live], as the guard needs it. */
export async function latelyOf(db: Firestore, live: string, person: string): Promise<number[]> {
  return ((await onceMore(() => writersIn(db, live).doc(person).get())).get("wrote") ?? []) as number[];
}

/**
 * Makes [message], with [wrote], when its writer wrote lately. False when there is one under its name already. Made
 * twice, it is one: "there already" on a second try means that the first had made it.
 */
export async function made(db: Firestore, live: string, message: RuledMessage, face: Message["face"], wrote: number[]): Promise<boolean> {
  const { message: id, by, text, at } = message;
  // `mentioned` is who it names, for the one question that finds them: whose account is deleted.
  const names = { replyTo: message.replyTo ?? null, mentions: message.mentions ?? [], mentioned: (message.mentions ?? []).map(({ person }) => person) };
  let tries = 0;
  try {
    await onceMore(async () => {
      tries += 1;
      const batch = db.batch();
      const now = FieldValue.serverTimestamp();
      batch.create(chatIn(db, live).doc(id), { by, face, text, at, reports: {}, reporters: [], likes: [], dislikes: [], ...names, written: now, changed: now, changes: 1 });
      batch.set(writersIn(db, live).doc(by), { wrote });
      await batch.commit();
    });
    return true;
  } catch (error) {
    if ((error as { code?: unknown }).code !== ALREADY_EXISTS) throw error;
    return tries > 1;
  }
}
const ALREADY_EXISTS = 6;

/**
 * One change to one message, as [judge] says with the message as it is at that moment, or with none. Only this
 * message's record is held: people who report the same one wait for each other, and for nobody else.
 */
export async function changed<T>(
  db: Firestore,
  live: string,
  message: string,
  judge: (now: RuledMessage | null) => { said: T; becomes: RuledMessage | null | undefined },
): Promise<T> {
  const ref = chatIn(db, live).doc(message);
  return db.runTransaction(async (tx) => {
    const kept = await tx.get(ref);
    const now = kept.exists ? messageOf(kept) : null;
    const { said, becomes } = judge(now === null || now.gone ? null : ruled(now));
    // Undefined: the rules said no, and it stays as it is.
    if (becomes === undefined || now === null) return said;
    if (becomes === null) tx.update(ref, { ...GONE, ...ONE_MORE() });
    else tx.update(ref, { reports: becomes.reports, reporters: Object.keys(becomes.reports), likes: becomes.likes ?? [], dislikes: becomes.dislikes ?? [], ...ONE_MORE() });
    return said;
  });
}
const ONE_MORE = () => ({ changed: FieldValue.serverTimestamp(), changes: FieldValue.increment(1) });

/** A message as the rules read it, and with nothing they do not. */
export const ruled = ({ message, by, text, at, reports, likes, dislikes, replyTo, mentions }: Message): RuledMessage => ({ message, by, text, at, reports, likes, dislikes, replyTo, mentions });

/** A message that was written into a live that ended in that very moment takes itself away. */
export async function takenBack(db: Firestore, live: string, message: string, by: string): Promise<void> {
  await onceMore(() => chatIn(db, live).doc(message).delete());
  await onceMore(() => writersIn(db, live).doc(by).delete());
}

/**
 * [person]'s account is deleted: their messages lose their words and their writer, and others' lose their reports,
 * that they liked them or did not, and that they name them (the name stays as the words somebody else wrote).
 */
export async function forgetWriter(db: Firestore, live: string, person: string): Promise<boolean> {
  const chat = chatIn(db, live);
  const [theirs, ...touched] = await Promise.all([
    onceMore(() => chat.where("by", "==", person).get()),
    ...["reporters", "likes", "dislikes", "mentioned"].map((list) => onceMore(() => chat.where(list, "array-contains", person).get())),
  ]);
  // One they reported and liked is one record, changed once.
  const others = new Map(touched.flatMap((found) => found.docs).map((each) => [each.ref.path, each]));
  const work: [DocumentReference, Record<string, unknown>][] = [
    ...theirs.docs.map((each): [DocumentReference, Record<string, unknown>] => [each.ref, GONE]),
    ...[...others.values()].map((each): [DocumentReference, Record<string, unknown>] => {
      const { reports: all, likes, dislikes, mentions: named } = messageOf(each);
      const reports = Object.fromEntries(Object.entries(all).filter(([by]) => by !== person));
      const without = (list: string[]) => list.filter((by) => by !== person);
      const mentions = named.filter((each) => each.person !== person);
      const names = { mentions, mentioned: mentions.map((each) => each.person) };
      return [each.ref, { reports, reporters: Object.keys(reports), likes: without(likes), dislikes: without(dislikes), ...names }];
    }),
  ];
  // One by one, so that a chat of any length goes; done twice, a message is as gone.
  for (const [ref, becomes] of work) await onceMore(() => ref.update({ ...becomes, ...ONE_MORE() }));
  await onceMore(() => writersIn(db, live).doc(person).delete());
  return work.length > 0;
}

/** The live is over, and its end is kept: nothing of its chat is left. Deleted twice, it is gone. */
export async function clearChat(db: Firestore, live: string): Promise<void> {
  forgetChatHere(live);
  await Promise.all([chatIn(db, live), writersIn(db, live)].map((each) => onceMore(() => db.recursiveDelete(each))));
}
