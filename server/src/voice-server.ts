/**
 * The voice server beside this program (LiveKit, ADR 0058), asked over its own API at this Mac's own address with
 * the server's own key. No library of LiveKit's is here: each ask is JSON over HTTP with a token that lives a
 * minute, as the trial asked it (`tooling/voice-trial/world.ts`).
 */
import { type VoiceKey, signed } from "../../firebase/functions/src/accounts/token.ts";
import type { Order } from "./rules.ts";

/**
 * How far ahead a removed person's tokens are refused. A pass asked for between their removal and the moment the
 * service has kept it is made in the seconds after, and is refused by this. The server takes no moment more than a
 * minute ahead of its own clock ("revoke_token_ts must be within 60 seconds of current time", LiveKit 1.14.1).
 */
const REMOVED_AHEAD_S = 50;
const FURTHEST_S = 59;
/** An ask of a server on this same Mac that takes longer than this has failed. */
const PATIENCE_MS = 2000;

interface Said {
  status: number;
  body: Record<string, unknown>;
}

/** A person of a room, as the voice server lists them. */
interface Listed {
  identity: string;
  sid?: string;
  permission?: { can_publish?: boolean; hidden?: boolean };
  attributes?: Record<string, string>;
}

/** A person of a room, by their name in it. */
export interface InRoom {
  name: string;
  /** Another each time they come in. */
  coming: string;
  maySpeak: boolean;
  /** What they carry, which everybody in the room is told (LiveKit's participant attributes). */
  words: Record<string, string>;
}

const NOT_THERE = 404;
const DONE = 200;

export class VoiceServer {
  private readonly address: string;
  private readonly key: VoiceKey;
  private readonly now: () => number;

  /** [now] is the service's moment, as this program knows it. */
  constructor(address: string, key: VoiceKey, now: () => number) {
    this.address = address;
    this.key = key;
    this.now = now;
  }

  private async ask(method: string, body: Record<string, unknown>, grant: Record<string, unknown>): Promise<Said> {
    const nowS = Math.floor(Date.now() / 1000);
    const token = signed({ iss: this.key.name, sub: "service", nbf: nowS - 5, exp: nowS + 60, video: grant }, this.key.secret);
    const answer = await fetch(`${this.address}/twirp/livekit.RoomService/${method}`, {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(PATIENCE_MS),
    });
    const text = await answer.text();
    try {
      return { status: answer.status, body: JSON.parse(text) as Record<string, unknown> };
    } catch {
      return { status: answer.status, body: {} };
    }
  }

  /** Whether the voice server answers, and takes this program's key. */
  async there(): Promise<boolean> {
    try {
      return (await this.ask("ListRooms", { names: ["no-such-room"] }, { roomList: true })).status === DONE;
    } catch {
      return false;
    }
  }

  /** The rooms that are open now, each with the moment it was made, by the voice server's clock; null when it is not there. */
  async rooms(): Promise<{ name: string; madeAt: number }[] | null> {
    const said = await this.ask("ListRooms", {}, { roomList: true }).catch(() => null);
    if (said?.status !== DONE) return null;
    const rooms = (said.body.rooms ?? []) as { name: string; creation_time_ms?: string }[];
    return rooms.map(({ name, creation_time_ms }) => ({ name, madeAt: Number(creation_time_ms ?? 0) }));
  }

  /** Whoever is in [room], and who of them holds the leave to speak; null when it is not there. The hidden are left out. */
  async people(room: string): Promise<InRoom[] | null> {
    const said = await this.ask("ListParticipants", { room }, { roomAdmin: true, room }).catch(() => null);
    if (said?.status !== DONE) return null;
    const people = (said.body.participants ?? []) as Listed[];
    return people
      .filter(({ permission }) => permission?.hidden !== true)
      .map(({ identity, sid, permission, attributes }) => ({
        name: identity,
        coming: sid ?? "",
        maySpeak: permission?.can_publish === true,
        words: attributes ?? {},
      }));
  }

  /** Writes the word [name] that [who] carries in [room], and leaves the others as they are. Whether it was done. */
  async write(room: string, who: string, name: string, word: string): Promise<boolean> {
    const asked = { room, identity: who, attributes: { [name]: word } };
    return (await this.ask("UpdateParticipant", asked, { roomAdmin: true, room })).status === DONE;
  }

  /** Carries [order] out. True when the voice server did it, or when it was so already. */
  async carryOut(order: Order): Promise<boolean> {
    const { room } = order;
    const admin = { roomAdmin: true, room };
    switch (order.kind) {
      case "MakeRoom":
        // The state's number is the room's word from its first moment, so that a phone that joins is handed it.
        return (await this.ask("CreateRoom", { name: room, metadata: String(order.word) }, { roomCreate: true })).status === DONE;
      case "SetWord":
        return (await this.ask("UpdateRoomMetadata", { room, metadata: String(order.word) }, admin)).status === DONE;
      case "CloseRoom":
        return so(await this.ask("DeleteRoom", { room }, { roomCreate: true }));
      case "SetPlace":
        // What he carries of the place is written by one hand, so that the later of two stays (`places.ts`).
        return false;
      case "GiveLeave":
        return (await this.ask("UpdateParticipant", { room, identity: order.who, permission: MAY_SPEAK }, admin)).status === DONE;
      case "TakeLeave":
        // Every token of theirs until now is refused; the fresh listener's pass they ask for next is taken.
        return so(await this.putOut(order, 1));
      case "Remove":
        // Nobody gives them a new pass, so whatever was made for them in the same moments is refused as well.
        return so(await this.putOut(order, REMOVED_AHEAD_S));
      case "Mute":
        return this.mute(order);
    }
  }

  /**
   * [order]'s person is put out of the room, and their tokens made up to [furtherS] seconds from now are refused:
   * ADR 0058's "removal with the server's revocation". Without the moment the server leaves a minute's tokens alive.
   * It is asked for a person who is not in the room too: their tokens are what is taken. A pass is dated by the
   * service's clock and a token of the server's own by this Mac's, so it is the later of the two.
   */
  private putOut(order: Order, furtherS: number): Promise<Said> {
    const here = Math.floor(Date.now() / 1000);
    const until = Math.min(Math.max(here, Math.floor(this.now() / 1000)) + furtherS, here + FURTHEST_S);
    return this.ask(
      "RemoveParticipant",
      { room: order.room, identity: order.who, revoke_token_ts: String(until) },
      { roomAdmin: true, room: order.room },
    );
  }

  /** Every open microphone of the person is closed. One who is not in the room, or has none open, is so already. */
  private async mute(order: Order): Promise<boolean> {
    const admin = { roomAdmin: true, room: order.room };
    const person = await this.ask("GetParticipant", { room: order.room, identity: order.who }, admin);
    if (person.status !== DONE) return person.status === NOT_THERE;
    const tracks = (person.body.tracks ?? []) as { sid: string; muted?: boolean }[];
    const open = tracks.filter((track) => track.muted !== true);
    const muted = await Promise.all(
      open.map((track) =>
        this.ask("MutePublishedTrack", { room: order.room, identity: order.who, track_sid: track.sid, muted: true }, admin),
      ),
    );
    return muted.every(so);
  }
}

const MAY_SPEAK = { can_subscribe: true, can_publish: true, can_publish_data: false, can_publish_sources: ["MICROPHONE"] };

/** What is asked to go is gone: the server did it, or it was not there. */
const so = (said: Said): boolean => said.status === DONE || said.status === NOT_THERE;
