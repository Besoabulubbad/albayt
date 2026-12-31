/**
 * What a phone shows of a live's place while the Mac hears its reciter, by the page's own table (docs/specs/
 * realtime.md, "The wheel that follows him"), written here a second time so that it is not the app that checks itself:
 * the service's cut, asked for when the room's word changes, and the word `heard` on the reciter.
 */
import { RoomEvent } from "@livekit/rtc-node";
import type { InLive, Seen } from "./in-live.ts";
import { now, sleep } from "./world.ts";

const SILENT_AFTER_MS = 25_000;

export interface Shown {
  at: number;
  ayah: string;
  head: string;
}

export class Wheel {
  /** Everything it showed, in order; and how often it asked the service. */
  readonly shown: Shown[] = [];
  asked = 0;
  private readonly who: InLive;
  private cut: Seen | null = null;
  private heard: { count: number; ayah: string; head: string; said: number } | null = null;
  /** Since when it was told nothing while he recites. */
  private since: number | null = null;
  private asking = false;
  private due = false;
  private readonly looks: ReturnType<typeof setInterval>;

  /** [old]: an app of before, which knows nothing of the word `heard`. */
  constructor(who: InLive, { old = false } = {}) {
    this.who = who;
    const room = who.sound.room;
    room.on(RoomEvent.RoomMetadataChanged, () => void this.asks());
    if (!old) {
      // Whoever carries it: the reciter as another sees him, or he himself.
      const read = () => {
        for (const one of [...room.remoteParticipants.values(), room.localParticipant]) this.isTold(one?.attributes.heard);
      };
      room.on(RoomEvent.ParticipantAttributesChanged, read);
      room.on(RoomEvent.ParticipantConnected, read);
      read();
    }
    void this.asks();
    this.looks = setInterval(() => this.draws(), 20);
  }

  get now(): Shown {
    return this.shown[this.shown.length - 1] ?? { at: 0, ayah: "-", head: "ByHand" };
  }
  get wheel(): string {
    return `${this.now.ayah} ${this.now.head}`;
  }
  /** The count the Mac's last word stands on. */
  get told(): number | undefined {
    return this.heard?.count;
  }
  get number(): number {
    return this.cut?.number ?? 0;
  }
  /** What the service itself says: the place, the count, and the phase. */
  get service(): Seen["view"] | undefined {
    return this.cut?.view;
  }

  private isTold(word: string | undefined): void {
    const [count, ayah, head, said] = (word ?? "").split(" ");
    if (said === undefined || Number(said) <= (this.heard?.said ?? -1)) return;
    this.heard = { count: Number(count), ayah, head, said: Number(said) };
    if (this.since !== null) this.since = now();
    this.draws();
  }

  /** One asking at a time; a word that comes meanwhile is asked for after it. */
  async asks(): Promise<void> {
    this.due = true;
    if (this.asking) return;
    this.asking = true;
    while (this.due) {
      this.due = false;
      this.asked += 1;
      const seen = await this.who.see().catch(() => null);
      if (seen !== null && seen.number >= this.number) this.cut = seen;
      if (seen === null) await sleep(200).then(() => (this.due = true));
    }
    this.asking = false;
    this.draws();
  }

  private draws(): void {
    if (this.cut === null) return;
    const { phase, place, placeCount } = this.cut.view;
    this.since = phase === "Reciting" ? (this.since ?? now()) : null;
    const service = place ? `${place.surah}:${place.ayah}` : "-";
    const byHeard = phase === "Reciting" && this.heard !== null && this.heard.count >= placeCount;
    const silent = this.since !== null && now() - this.since >= SILENT_AFTER_MS;
    const is = byHeard && this.heard !== null
      ? { ayah: this.heard.ayah === "-" ? service : this.heard.ayah, head: silent && this.heard.head !== "ByHand" ? "Stopped" : this.heard.head }
      : { ayah: service, head: "ByHand" };
    if (is.ayah !== this.now.ayah || is.head !== this.now.head || this.shown.length === 0) this.shown.push({ at: now(), ...is });
  }

  stop(): void {
    clearInterval(this.looks);
  }
}
