/**
 * The second trial's test program (docs/research/voice-server.md): it stands outside the voice server and is three
 * things to it.
 *
 * - **The service:** it asks the server's own API over plain HTTP with a token it signs, as a function would, and
 *   names no library of LiveKit's for it.
 * - **A phone:** LiveKit's own client for Node, a real WebRTC client. A speaker sends a known tone as its
 *   microphone; a listener measures what reaches it, by who sent it and at what pitch.
 * - **A changed app:** a bare socket that speaks the server's signalling and sends what no honest client would.
 *
 * A pass is made by the functions' own code (`firebase/functions/src/accounts/token.ts`), so what is tried here is
 * the pass `voicePass` gives.
 */
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import {
  AddTrackRequest,
  JoinRequest,
  RequestResponse_Reason,
  SignalRequest,
  SignalResponse,
  TrackSource as WireSource,
  TrackType,
  UpdateParticipantMetadata,
  WrappedJoinRequest,
} from "@livekit/protocol";
import {
  AudioFrame,
  AudioSource,
  AudioStream,
  LocalAudioTrack,
  type LocalTrackPublication,
  type RemoteParticipant,
  type RemoteTrack,
  Room,
  RoomEvent,
  TrackKind,
  TrackPublishOptions,
  TrackSource,
} from "@livekit/rtc-node";
import { type VoiceKey, claims, identity, signed } from "../../firebase/functions/src/accounts/token.ts";

export { identity };

const HERE = dirname(fileURLToPath(import.meta.url));
export const KEPT = join(HERE, "../../build/voice-trial");
/** The voice server of `server.sh`, at the port it was given. */
export const PORT = Number(process.env.VOICE_PORT ?? 7880);
export const SOCKET = process.env.VOICE_URL ?? `ws://127.0.0.1:${PORT}`;
const HTTP = SOCKET.replace(/^ws/, "http");

/** The trial's key, from the build folder. It is never printed: a failure message is cleaned of it. */
export function key(): VoiceKey {
  const lines = Object.fromEntries(
    readFileSync(join(KEPT, "keys.env"), "utf8")
      .split("\n")
      .filter((line) => line.includes("="))
      .map((line) => [line.slice(0, line.indexOf("=")), line.slice(line.indexOf("=") + 1)]),
  );
  return { name: lines.LIVEKIT_API_KEY, secret: lines.LIVEKIT_API_SECRET };
}

export const clean = (text: string): string => text.replaceAll(key().secret, "<the secret>");
export const sleep = (ms: number): Promise<void> => new Promise((resolve) => setTimeout(resolve, ms));
export const now = (): number => performance.now();
const nowS = (): number => Math.floor(Date.now() / 1000);

let rooms = 0;
/** A room's name nobody else uses, so that tests do not hear each other. */
export const aRoom = (what: string): string => `${what}-${process.pid}-${(rooms += 1)}`;

// The pass.

/** The pass into a live as `voicePass` makes it: for one room and one person, its reciter's or a listener's. */
export const passFor = (room: string, person: string, recites: boolean, at = nowS(), with_: VoiceKey = key()): string =>
  signed(claims(with_, room, person, recites ? "recites" : "listens", at), with_.secret);

// The service.

export interface Answer {
  status: number;
  body: Record<string, unknown>;
  ms: number;
}

/** One ask of the server's own API, as the service: a token that lives a minute, and JSON over HTTP. */
export async function asService(
  method: string,
  body: Record<string, unknown>,
  grant: Record<string, unknown>,
  api = "RoomService",
  token?: string,
): Promise<Answer> {
  const k = key();
  const bearer = token ?? signed({ iss: k.name, sub: "service", nbf: nowS() - 5, exp: nowS() + 60, video: grant }, k.secret);
  const began = now();
  const answer = await fetch(`${HTTP}/twirp/livekit.${api}/${method}`, {
    method: "POST",
    headers: { Authorization: `Bearer ${bearer}`, "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const text = await answer.text();
  let read: Record<string, unknown>;
  try {
    read = JSON.parse(text) as Record<string, unknown>;
  } catch {
    read = { text };
  }
  return { status: answer.status, body: read, ms: now() - began };
}

export async function makeRoom(name: string, more: Record<string, unknown> = {}): Promise<void> {
  const made = await asService("CreateRoom", { name, ...more }, { roomCreate: true });
  if (made.status !== 200) throw new Error(`the room was not made: ${made.status} ${clean(JSON.stringify(made.body))}`);
}

const admin = (room: string) => ({ roomAdmin: true, room });

/** Leave to speak given or taken, in the middle: the microphone alone, and never data. */
export const setLeave = (room: string, who: string, speaks: boolean): Promise<Answer> =>
  asService(
    "UpdateParticipant",
    {
      room,
      identity: who,
      permission: {
        can_subscribe: true,
        can_publish: speaks,
        can_publish_data: false,
        ...(speaks ? { can_publish_sources: ["MICROPHONE"] } : {}),
      },
    },
    admin(room),
  );

export const mute = (room: string, who: string, track: string, muted: boolean): Promise<Answer> =>
  asService("MutePublishedTrack", { room, identity: who, track_sid: track, muted }, admin(room));

/** How far ahead of now the program on the Mac has what a person was given refused (`server/src/voice-server.ts`). */
export const LEAVE_TAKEN_AHEAD_S = 1;
export const REMOVED_AHEAD_S = 50;

/**
 * A person put out of the room, and every pass and token of theirs dated up to [ahead] seconds from now refused (the
 * settings' `token_revocation`): as their leave is taken, or as a moderator removes them. It is asked for a person who
 * is not in the room too: their tokens are what is taken. `revoke_token_ts` is the server's own field; without it
 * (null) the server leaves a minute's tokens alive.
 */
export const remove = (room: string, who: string, ahead: number | null = LEAVE_TAKEN_AHEAD_S): Promise<Answer> =>
  asService(
    "RemoveParticipant",
    { room, identity: who, ...(ahead === null ? {} : { revoke_token_ts: String(nowS() + ahead) }) },
    admin(room),
  );

export const people = (room: string): Promise<Answer> => asService("ListParticipants", { room }, admin(room));

/** A message from the service to the phones of a room, on the reliable channel. */
export const say = (room: string, topic: string, payload: object, to: string[] = []): Promise<Answer> =>
  asService(
    "SendData",
    {
      room,
      data: Buffer.from(JSON.stringify(payload)).toString("base64"),
      kind: "RELIABLE",
      topic,
      ...(to.length > 0 ? { destination_identities: to } : {}),
    },
    admin(room),
  );

export const setRoomWord = (room: string, word: object): Promise<Answer> =>
  asService("UpdateRoomMetadata", { room, metadata: JSON.stringify(word) }, admin(room));

// A phone.

const RATE = 48_000;
const FRAME = RATE / 100; // ten milliseconds
/** The pitches a test may send. Each is a whole number of waves in one frame, so one frame measures it cleanly. */
export const PITCHES = [400, 700, 1000, 1300, 1600, 1900, 2200, 2500, 2800];
const LOUD = 0.02; // a tone sent at a third of full scale arrives far above this; silence and comfort noise far below

/** How much of one pitch is in a frame, from 0 to 1 (Goertzel). */
function level(samples: Int16Array, hz: number): number {
  const w = (2 * Math.PI * hz) / RATE;
  const c = 2 * Math.cos(w);
  let a = 0;
  let b = 0;
  for (let i = 0; i < samples.length; i += 1) {
    const next = samples[i] / 32768 + c * a - b;
    b = a;
    a = next;
  }
  return (Math.sqrt(a * a + b * b - c * a * b) * 2) / samples.length;
}

interface Heard {
  /** The last moment each pitch was heard from this person, by the listener's own clock. */
  last: Map<number, number>;
  /** The first moment, since the listener last cleared its ear. */
  first: Map<number, number>;
  frames: number;
  /** The last moments of this person's sound, each as loud as it was: for a voice, which has no one pitch. */
  sounds: { at: number; loud: number }[];
}

/** How loud a frame is, from 0 to 1: its root mean square. */
function loudness(samples: Int16Array): number {
  let squares = 0;
  for (const sample of samples) squares += (sample / 32768) ** 2;
  return Math.sqrt(squares / samples.length);
}

/** Louder than this is a voice; a room, a phone's noise and the codec's comfort noise are far below it. */
export const VOICE = 0.01;
const KEPT_FRAMES = 6000; // a minute

export class Phone {
  readonly room = new Room();
  readonly heard = new Map<string, Heard>();
  /** Every message the phone was sent, with the moment it came. */
  readonly told: { at: number; topic: string; from: string | null; payload: Record<string, unknown> }[] = [];
  readonly events: { at: number; what: string; who?: string }[] = [];
  joinMs = 0;
  private source: AudioSource | null = null;
  private speaking: ReturnType<typeof setInterval> | null = null;
  private pitch = 0;
  published: LocalTrackPublication | null = null;
  /** The moment the first frame of the present pitch was handed to the client, by this program's clock. */
  pitchSince = 0;

  static async join(pass: string, options: { listen?: boolean } = {}): Promise<Phone> {
    const phone = new Phone();
    await phone.enter(pass, options.listen ?? true);
    return phone;
  }

  private note(what: string, who?: string): void {
    this.events.push({ at: now(), what, who });
  }

  private async enter(pass: string, listen: boolean): Promise<void> {
    const room = this.room;
    room.on(RoomEvent.TrackSubscribed, (track: RemoteTrack, _publication, participant: RemoteParticipant) => {
      this.note("subscribed", participant.identity);
      if (track.kind === TrackKind.KIND_AUDIO && listen) void this.listen(track, participant.identity);
    });
    room.on(RoomEvent.TrackUnpublished, (_publication, participant) => this.note("unpublished", participant.identity));
    room.on(RoomEvent.TrackMuted, (_publication, participant) => this.note("muted", participant.identity));
    room.on(RoomEvent.TrackUnmuted, (_publication, participant) => this.note("unmuted", participant.identity));
    room.on(RoomEvent.LocalTrackUnpublished, () => this.note("own track unpublished"));
    room.on(RoomEvent.Disconnected, (reason) => this.note(`disconnected:${String(reason)}`));
    room.on(RoomEvent.RoomMetadataChanged, (metadata: string) => {
      this.told.push({ at: now(), topic: "room", from: null, payload: metadata ? (JSON.parse(metadata) as Record<string, unknown>) : {} });
    });
    room.on(RoomEvent.DataReceived, (payload, participant, _kind, topic) => {
      let read: Record<string, unknown>;
      try {
        read = JSON.parse(Buffer.from(payload).toString()) as Record<string, unknown>;
      } catch {
        read = { bytes: payload.length };
      }
      this.told.push({ at: now(), topic: topic ?? "", from: participant?.identity ?? null, payload: read });
    });
    const began = now();
    await room.connect(SOCKET, pass, { autoSubscribe: true, dynacast: false });
    this.joinMs = now() - began;
    // The room's own word, as a phone that joins is handed it.
    if (room.metadata) this.told.push({ at: now(), topic: "room", from: null, payload: JSON.parse(room.metadata) as Record<string, unknown> });
  }

  private async listen(track: RemoteTrack, who: string): Promise<void> {
    const ear: Heard = this.heard.get(who) ?? { last: new Map(), first: new Map(), frames: 0, sounds: [] };
    this.heard.set(who, ear);
    const stream = new AudioStream(track, RATE, 1);
    for await (const frame of stream) {
      ear.frames += 1;
      const at = now();
      ear.sounds.push({ at, loud: loudness(frame.data) });
      if (ear.sounds.length > KEPT_FRAMES) ear.sounds.shift();
      // A pitch is present when it is loud and no other is twice as loud: a tone a little off its pitch (a phone's
      // own clock, a microphone at another rate) spills into its neighbours, far below itself.
      const levels = PITCHES.map((hz) => level(frame.data, hz));
      const loudest = Math.max(...levels);
      PITCHES.forEach((hz, i) => {
        if (levels[i] > LOUD && levels[i] >= loudest / 2) {
          ear.last.set(hz, at);
          if (!ear.first.has(hz)) ear.first.set(hz, at);
        }
      });
    }
  }

  /** What the listener heard since `since`: for each person, the pitches. Silence is not in it. */
  hears(since: number): Record<string, number[]> {
    const out: Record<string, number[]> = {};
    for (const [who, ear] of this.heard) {
      const pitches = [...ear.last].filter(([, at]) => at >= since).map(([hz]) => hz);
      if (pitches.length > 0) out[who] = pitches.sort((a, b) => a - b);
    }
    return out;
  }

  /** The last moment this pitch reached the listener from this person. */
  lastHeard(who: string, hz: number): number | undefined {
    return this.heard.get(who)?.last.get(hz);
  }

  /** The last moment a voice, whatever its pitch, reached the listener from this person. */
  lastVoice(who: string): number | undefined {
    return this.heard.get(who)?.sounds.findLast(({ loud }) => loud > VOICE)?.at;
  }

  /** The first moment a voice reached the listener from this person after [since]. */
  firstVoice(who: string, since: number): number | undefined {
    return this.heard.get(who)?.sounds.find(({ at, loud }) => at >= since && loud > VOICE)?.at;
  }

  /** The first moment a pitch reached the listener from this person, since the ear was cleared. */
  firstHeard(who: string, hz: number): number | undefined {
    return this.heard.get(who)?.first.get(hz);
  }

  clearEar(): void {
    for (const ear of this.heard.values()) ear.first.clear();
  }

  /** Opens the microphone: publishes a track from the microphone's source and sends a tone on it. */
  async speak(hz: number, source: TrackSource = TrackSource.SOURCE_MICROPHONE): Promise<LocalTrackPublication> {
    this.source = new AudioSource(RATE, 1, 100);
    const track = LocalAudioTrack.createAudioTrack("microphone", this.source);
    const options = new TrackPublishOptions();
    options.source = source;
    this.published = await this.room.localParticipant!.publishTrack(track, options);
    this.tone(hz);
    return this.published;
  }

  /**
   * Opens the microphone as soon as the server lets it: the service's word reaches the server before this phone
   * is told, and LiveKit's client for Node does not say when it was, so the ask is made again for a short while.
   */
  async speakOnceGiven(hz: number, withinMs = 3000): Promise<LocalTrackPublication> {
    const began = now();
    for (;;) {
      try {
        return await this.speak(hz);
      } catch (error) {
        if (!/NOT_ALLOWED/.test(String(error)) || now() - began > withinMs) throw error;
        await sleep(20);
      }
    }
  }

  /** Opens the microphone and recites [samples], of one channel at [rate], in its own time. Says when it began. */
  async plays(samples: Int16Array, rate: number): Promise<{ began: number; over: Promise<void> }> {
    const source = new AudioSource(rate, 1, 100);
    const options = new TrackPublishOptions();
    options.source = TrackSource.SOURCE_MICROPHONE;
    this.published = await this.room.localParticipant!.publishTrack(LocalAudioTrack.createAudioTrack("microphone", source), options);
    const frame = rate / 100;
    const began = now();
    const over = new Promise<void>((resolve) => {
      let sent = 0;
      this.speaking = setInterval(() => {
        const due = Math.floor((now() - began) / 10);
        for (; sent < due && sent * frame < samples.length; sent += 1) {
          const part = new Int16Array(frame);
          part.set(samples.subarray(sent * frame, (sent + 1) * frame));
          void source.captureFrame(new AudioFrame(part, rate, 1, frame)).catch(() => {});
        }
        if (sent * frame < samples.length) return;
        if (this.speaking !== null) clearInterval(this.speaking);
        this.speaking = null;
        resolve();
      }, 5);
    });
    return { began, over };
  }

  /** Changes the pitch from the next frame; 0 is silence. */
  tone(hz: number): void {
    this.pitch = hz;
    this.pitchSince = 0;
    if (this.speaking !== null) return;
    let sent = 0;
    const began = now();
    this.speaking = setInterval(() => {
      // As many frames as real time asks for, so the tone neither falls behind nor piles up.
      const due = Math.floor((now() - began) / 10);
      while (sent < due && this.source !== null) {
        const samples = new Int16Array(FRAME);
        if (this.pitch > 0) {
          for (let i = 0; i < FRAME; i += 1) {
            samples[i] = Math.round(Math.sin((2 * Math.PI * this.pitch * (sent * FRAME + i)) / RATE) * 0.3 * 32767);
          }
          if (this.pitchSince === 0) this.pitchSince = now();
        }
        void this.source.captureFrame(new AudioFrame(samples, RATE, 1, FRAME)).catch(() => {});
        sent += 1;
      }
    }, 5);
  }

  /**
   * The person opens their own microphone again after it was closed from outside. LiveKit's client for Node has
   * the call in its native part and no method for it, so it is asked there.
   */
  openAgain(): void {
    const native = (globalThis as { _ffiClientInstance?: { request: (ask: unknown) => unknown } })._ffiClientInstance!;
    const handle = (this.published!.track as unknown as { ffi_handle: { handle: bigint } }).ffi_handle.handle;
    native.request({ message: { case: "localTrackMute", value: { trackHandle: handle, mute: false } } });
  }

  async leave(): Promise<void> {
    if (this.speaking !== null) clearInterval(this.speaking);
    this.speaking = null;
    this.source = null;
    await this.room.disconnect().catch(() => {});
  }
}

/** Waits until a condition holds, and says how long it took; fails after the limit. */
export async function until(what: string, holds: () => boolean, limitMs = 5000): Promise<number> {
  const began = now();
  while (!holds()) {
    if (now() - began > limitMs) throw new Error(`waited ${limitMs} ms for: ${what}`);
    await sleep(5);
  }
  return now() - began;
}

// A changed app.

export interface Refusal {
  /** Whether the server took the socket. */
  opened: boolean;
  /** When it did not: the server's status and words for the same ask over HTTP. */
  status?: number;
  /** The kinds of message the server sent, in order. */
  kinds: string[];
  /** The server's answer to the ask, in its own words. */
  reason?: string;
  message?: string;
  /** Whether the server said a track was published. */
  published: boolean;
}

/**
 * What a changed app says of its person as it joins: the word that names a live's reciter, or words like those he carries.
 */
export type SaysOfItself = string | Record<string, string> | null;

/** How it asks to join: as LiveKit's clients do, or by the server's newer way, whose ask has a place for what it [says]. */
function askToJoin(pass: string, says: SaysOfItself): { path: string; query: string } {
  if (says === null) return { path: "/rtc", query: `access_token=${pass}&auto_subscribe=1&sdk=js&version=2.15.0&protocol=16` };
  const ask = new WrappedJoinRequest({ joinRequest: new JoinRequest(typeof says === "string" ? { metadata: says } : { participantAttributes: says }).toBinary() });
  const written = Buffer.from(ask.toBinary()).toString("base64").replaceAll("+", "-").replaceAll("/", "_");
  return { path: "/rtc/v1", query: `access_token=${pass}&join_request=${encodeURIComponent(written)}` };
}

/**
 * A changed app: a bare socket that joins with a pass and asks whatever it likes. It checks nothing itself, so
 * every answer is the server's. It keeps each token the server sends it, as an app made to cheat would.
 */
export class ChangedApp {
  readonly answer: Refusal = { opened: false, kinds: [], published: false };
  /** The tokens the server handed this connection, newest last. */
  readonly tokens: string[] = [];
  private socket: WebSocket | null = null;

  /** Joins with [pass], and with what it [says] of its person when that is given. */
  static async join(pass: string, says: SaysOfItself = null): Promise<ChangedApp> {
    const app = new ChangedApp();
    await app.open(pass, says);
    return app;
  }

  private async open(pass: string, says: SaysOfItself): Promise<void> {
    const out = this.answer;
    const { path, query } = askToJoin(pass, says);
    const socket = new WebSocket(`${SOCKET}${path}?${query}`);
    socket.binaryType = "arraybuffer";
    this.socket = socket;
    await new Promise<void>((resolve) => {
      const done = setTimeout(resolve, 4000);
      const end = () => {
        clearTimeout(done);
        resolve();
      };
      socket.onerror = end;
      socket.onclose = end;
      socket.onmessage = (event) => {
        const said = SignalResponse.fromBinary(new Uint8Array(event.data as ArrayBuffer));
        const kind = said.message.case ?? "none";
        out.kinds.push(kind);
        if (said.message.case === "join") {
          out.opened = true;
          end();
        }
        if (said.message.case === "refreshToken") this.tokens.push(said.message.value);
        if (said.message.case === "requestResponse") {
          out.reason = RequestResponse_Reason[said.message.value.reason];
          out.message = said.message.value.message;
        }
        if (said.message.case === "trackPublished") out.published = true;
      };
    });
    if (!out.opened) {
      // A socket says nothing of why it was not taken; the same ask over HTTP gives the server's status and words.
      const asked = await fetch(`${HTTP}${path}/validate?${query}`);
      out.status = asked.status;
      out.message = clean(await asked.text());
    }
  }

  /** Asks the server to take a track, whatever the pass allows, and waits for what it says. */
  async askToPublish(source: "MICROPHONE" | "CAMERA" | "SCREEN_SHARE_AUDIO" = "MICROPHONE", waitMs = 1200): Promise<Refusal> {
    if (!this.answer.opened || this.socket === null) return this.answer;
    const isVideo = source === "CAMERA";
    this.answer.reason = undefined;
    this.answer.published = false;
    const ask = new SignalRequest({
      message: {
        case: "addTrack",
        value: new AddTrackRequest({
          cid: `changed-app-${source}-${Date.now()}`,
          name: "microphone",
          type: isVideo ? TrackType.VIDEO : TrackType.AUDIO,
          source: WireSource[source],
          ...(isVideo ? { width: 640, height: 360 } : {}),
        }),
      },
    });
    this.socket.send(ask.toBinary());
    await sleep(waitMs);
    return this.answer;
  }

  /** Asks the server to tell the room [words] of its person from now on, whatever the pass allows. */
  async askToBeCalled(words: string, waitMs = 600): Promise<Refusal> {
    if (!this.answer.opened || this.socket === null) return this.answer;
    this.answer.reason = undefined;
    const value = new UpdateParticipantMetadata({ metadata: words, requestId: 1 });
    this.socket.send(new SignalRequest({ message: { case: "updateMetadata", value } }).toBinary());
    await sleep(waitMs);
    return this.answer;
  }

  close(): void {
    this.socket?.close();
    this.socket = null;
  }
}

/** What the server tells a phone as it joins: the servers it is to ask, and the server's own name for itself. */
export async function joinAnswer(pass: string): Promise<{ iceServers: { urls: string[] }[]; version: string; region: string }> {
  const socket = new WebSocket(`${SOCKET}/rtc?access_token=${pass}&auto_subscribe=1&sdk=js&version=2.15.0&protocol=16`);
  socket.binaryType = "arraybuffer";
  return new Promise((resolve, reject) => {
    setTimeout(() => reject(new Error("the server did not answer the join")), 4000);
    socket.onmessage = (event) => {
      const said = SignalResponse.fromBinary(new Uint8Array(event.data as ArrayBuffer));
      if (said.message.case !== "join") return;
      const join = said.message.value;
      socket.close();
      resolve({
        iceServers: join.iceServers.map((server) => ({ urls: server.urls })),
        version: join.serverVersion,
        region: join.serverRegion,
      });
    };
  });
}

/** One ask on a bare socket: join with the pass, ask to publish, leave. */
export async function askToPublish(
  pass: string,
  source: "MICROPHONE" | "CAMERA" | "SCREEN_SHARE_AUDIO" = "MICROPHONE",
  waitMs = 1200,
): Promise<Refusal> {
  const app = await ChangedApp.join(pass);
  const answer = await app.askToPublish(source, waitMs);
  app.close();
  return { ...answer };
}

/** What a token says, read without checking it: its grant and its times. */
export function read(token: string): { nbf: number; exp: number; video: Record<string, unknown> } {
  return JSON.parse(Buffer.from(token.split(".")[1], "base64url").toString()) as { nbf: number; exp: number; video: Record<string, unknown> };
}

/** The middle and the ends of a list of times, in whole milliseconds. */
export function spread(times: number[]): { n: number; min: number; median: number; p90: number; max: number } {
  const sorted = [...times].sort((a, b) => a - b);
  const at = (share: number) => Math.round(sorted[Math.min(sorted.length - 1, Math.floor(share * sorted.length))]);
  return { n: sorted.length, min: Math.round(sorted[0]), median: at(0.5), p90: at(0.9), max: Math.round(sorted[sorted.length - 1]) };
}

/** A line of the trial's own record: the numbers a run measured, kept beside the server's log. */
export function record(what: string, value: unknown): void {
  console.log(`# ${what}: ${clean(JSON.stringify(value))}`);
}
