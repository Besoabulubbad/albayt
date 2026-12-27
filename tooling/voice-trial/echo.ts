/**
 * What the voice library does about echo when somebody besides the reciter opens a microphone (docs/research/
 * voice-server.md, "Echo, when a listener speaks"), measured as far as one Mac allows: the same cleaning the app asks of
 * the library (WebRTC's, built into LiveKit's own library for this Mac, with all of its parts on), handed two made-up
 * rooms sample by sample. No room, no phone and no server is involved, so it says what the algorithm can do and not
 * what a phone's loudspeaker and microphone will.
 *
 *   node --experimental-strip-types tooling/voice-trial/echo.ts
 *
 * 1. **A phone hears itself:** a listener speaks while their own phone plays the reciter aloud. What their microphone
 *    takes of it, and how much of that is still sent.
 * 2. **Two phones in one room:** a listener speaks, the reciter's phone plays them aloud a moment later, and their own
 *    microphone takes that too. Their phone never played it, so the library has nothing to compare it with. What comes
 *    round again, and whether it dies away.
 *
 * The voice is this Mac's (`say`), counting.
 */
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { AudioSource } from "@livekit/rtc-node";
import { KEPT } from "./world.ts";

const RATE = 48_000;
const FRAME = RATE / 100; // the cleaning takes ten milliseconds at a time

/** The library's native part. LiveKit's client for Node has it, and no method of its own for the cleaning alone. */
interface Native {
  request: (ask: unknown) => unknown;
  retrievePtr: (data: Uint8Array) => bigint;
}
const native = (): Native => (globalThis as unknown as { _ffiClientInstance: Native })._ffiClientInstance;
// Its first use makes it.
void new AudioSource(RATE, 1);

/** The library's cleaning, all of it on as the app has it (`VoiceSettings.cleaning`), or all of it off. */
class Cleaning {
  private readonly handle: bigint;
  constructor(on: boolean) {
    const made = native().request({
      message: {
        case: "newApm",
        value: { echoCancellerEnabled: on, gainControllerEnabled: on, highPassFilterEnabled: on, noiseSuppressionEnabled: on },
      },
    }) as { apm: { handle: { id: bigint } } };
    this.handle = made.apm.handle.id;
  }
  private give(which: "apmProcessStream" | "apmProcessReverseStream", samples: Int16Array): void {
    const bytes = new Uint8Array(samples.buffer, samples.byteOffset, samples.byteLength);
    const said = native().request({
      message: {
        case: which,
        value: { apmHandle: this.handle, dataPtr: native().retrievePtr(bytes), size: bytes.length, sampleRate: RATE, numChannels: 1 },
      },
    }) as { error?: string };
    if (said.error) throw new Error(said.error);
  }
  /** What this phone is about to play. */
  plays = (samples: Int16Array): void => this.give("apmProcessReverseStream", samples);
  /** What its microphone took, cleaned in place: what is sent. */
  takes(samples: Int16Array): Int16Array {
    this.give("apmProcessStream", samples);
    return samples;
  }
}

/** Seconds of a voice counting, by the name of one of this Mac's voices. */
function voice(name: string, seconds: number): Float32Array {
  const file = join(KEPT, `echo-${name}.wav`);
  mkdirSync(KEPT, { recursive: true });
  if (!existsSync(file)) {
    const words = Array.from({ length: 40 }, (_, i) => String(i + 1)).join(" ");
    execFileSync("say", ["-v", name, "-o", file, "--data-format=LEI16@48000", words]);
  }
  const whole = readFileSync(file);
  const from = whole.indexOf("data") + 8;
  const out = new Float32Array(RATE * seconds);
  for (let i = 0; i < out.length && from + 2 * i + 1 < whole.length; i += 1) out[i] = whole.readInt16LE(from + 2 * i) / 32768;
  return out;
}

const db = (power: number): number => (power <= 1e-12 ? -120 : 10 * Math.log10(power));
function power(samples: Float32Array, fromS: number, toS: number): number {
  let sum = 0;
  const [a, b] = [Math.round(fromS * RATE), Math.min(Math.round(toS * RATE), samples.length)];
  for (let i = a; i < b; i += 1) sum += samples[i] ** 2;
  return sum / (b - a);
}
const ints = (from: Float32Array, at: number): Int16Array =>
  Int16Array.from({ length: FRAME }, (_, i) => Math.max(-32768, Math.min(32767, Math.round((from[at + i] ?? 0) * 32767))));

/** A small room: the sound straight across, then a tail that dies away in a fifth of a second. */
function room(): { after: number; share: number }[] {
  const out = [{ after: 0, share: 1 }];
  let seed = 7;
  const next = (): number => ((seed = (seed * 16807) % 2147483647) / 2147483647) * 2 - 1;
  for (let ms = 3; ms < 200; ms += 2.5) out.push({ after: Math.round((ms * RATE) / 1000), share: 0.35 * next() * Math.exp(-ms / 35) });
  return out;
}
const ROOM = room();

/** 1. The reciter's voice out of this phone's own loudspeaker, [loss] dB quieter at its microphone. */
function hearsItself(loss: number, late: number, on: boolean): { taken: number; sent: number } {
  const seconds = 20;
  const played = voice("Daniel", seconds);
  const cleaning = new Cleaning(on);
  const gain = 10 ** (-loss / 20);
  const lag = Math.round((late * RATE) / 1000);
  const taken = new Float32Array(played.length);
  for (let i = 0; i < taken.length; i += 1) {
    let sum = 0;
    for (const { after, share } of ROOM) sum += share * (played[i - lag - after] ?? 0);
    taken[i] = sum * gain + (Math.random() - 0.5) * 2e-4;
  }
  const sent = new Float32Array(played.length);
  for (let at = 0; at + FRAME <= played.length; at += FRAME) {
    cleaning.plays(ints(played, at));
    cleaning.takes(ints(taken, at)).forEach((sample, i) => (sent[at + i] = sample / 32768));
  }
  // The first five seconds are the library's to learn the room in.
  return { taken: db(power(taken, 5, seconds)), sent: db(power(sent, 5, seconds)) };
}

/**
 * 2. The listener says something for three seconds and is silent. The reciter's phone, in the same room, plays what it is
 * sent [late] ms after, and the listener's microphone takes that [loss] dB quieter than it was sent.
 */
function twoPhones(loss: number, late: number, on: boolean): { round: number[] } {
  const seconds = 12;
  const said = voice("Samantha", 3);
  const cleaning = new Cleaning(on);
  const gain = 10 ** (-loss / 20);
  const lag = Math.round((late * RATE) / 1000);
  const sent = new Float32Array(RATE * seconds);
  const silence = new Int16Array(FRAME);
  for (let at = 0; at + FRAME <= sent.length; at += FRAME) {
    const taken = new Float32Array(FRAME);
    for (let i = 0; i < FRAME; i += 1) {
      let sum = 0;
      for (const { after, share } of ROOM) sum += share * (sent[at + i - lag - after] ?? 0);
      taken[i] = 0.5 * (said[at + i] ?? 0) + sum * gain + (Math.random() - 0.5) * 2e-4;
    }
    // Its own loudspeaker has only the reciter, who is silent: nothing of this is known to it.
    cleaning.plays(silence);
    cleaning.takes(ints(taken, 0)).forEach((sample, i) => (sent[at + i] = sample / 32768));
  }
  const spoken = db(power(sent, 0.5, 3));
  return { round: [3.2, 4, 5, 6, 8, 10].map((s) => Math.round(db(power(sent, s, s + 0.5)) - spoken)) };
}

const row = (cells: (string | number)[]): void => console.log(cells.map((cell) => String(cell).padStart(11)).join(""));
console.log("1. A phone hears itself: dB below the loudest a sound can be, of the reciter's voice");
row(["loss", "late ms", "taken", "sent, off", "sent, on", "taken out"]);
for (const [loss, late] of [[20, 40], [10, 40], [0, 40], [10, 120], [10, 250]]) {
  const off = hearsItself(loss, late, false);
  const on = hearsItself(loss, late, true);
  row([loss, late, off.taken.toFixed(1), off.sent.toFixed(1), on.sent.toFixed(1), (off.sent - on.sent).toFixed(1)]);
}
console.log("2. Two phones in one room: what is still sent after the listener stopped, dB against their voice");
row(["loss", "late ms", "cleaning", "0.2 s", "1 s", "2 s", "3 s", "5 s", "7 s"]);
for (const [loss, late] of [[30, 200], [20, 200], [12, 200], [6, 200], [0, 200]]) {
  for (const on of [false, true]) row([loss, late, on ? "on" : "off", ...twoPhones(loss, late, on).round]);
}
process.exit(0);
