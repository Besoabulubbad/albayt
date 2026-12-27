/**
 * A voice in the microphone of an Android emulator (docs/testing/live.md, layer 5): the emulator's own way in for a
 * sound, `injectAudio` of its `EmulatorController`, so that an app on it that opens the microphone sends something a
 * listener can tell from silence. Without it an emulator's microphone sends silence, and with the Mac's own it would
 * send whatever is said in the room.
 *
 * The voice is this Mac's (`say`), counting: no verse, and nobody's. The emulator is started with a port of its own for
 * this (`emulator -avd <name> -port 5556 -grpc 18556 …`): given one by hand, it asks this Mac's programs for no word.
 */
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync } from "node:fs";
import { createRequire } from "node:module";
import { homedir } from "node:os";
import { join } from "node:path";
import { KEPT } from "./world.ts";

// The functions' own packages hold a gRPC client already: nothing is added for this one program.
const packages = createRequire(join(import.meta.dirname, "../../firebase/functions/package.json"));
const RATE = 48_000;
const PACKET = (RATE / 50) * 2; // twenty milliseconds of one channel, two bytes each

/** A minute of a voice counting, 48,000 samples a second in one channel, made once. */
function voice(): Buffer {
  const file = join(KEPT, "counting.wav");
  if (!existsSync(file)) {
    mkdirSync(KEPT, { recursive: true });
    const words = Array.from({ length: 60 }, (_, i) => String(i + 1)).join(" ");
    execFileSync("say", ["-o", file, "--data-format=LEI16@48000", words]);
  }
  const whole = readFileSync(file);
  return whole.subarray(whole.indexOf("data") + 8);
}

/** The part of a gRPC stream used here. */
interface Way {
  write: (packet: object) => boolean;
  end: () => void;
}

export class EmulatorMicrophone {
  private way: Way | null = null;
  private speaks = false;
  private closed = false;
  private at = 0;
  private readonly sound = voice();
  private readonly client: { injectAudio: (ended: (error: Error | null) => void) => Way };

  /** [port]: the emulator's own for its controller (`-grpc`). */
  constructor(port: number) {
    const grpc = packages("@grpc/grpc-js");
    const loader = packages("@grpc/proto-loader");
    const lib = join(homedir(), "Library/Android/sdk/emulator/lib");
    const read = loader.loadSync("emulator_controller.proto", { includeDirs: [lib], enums: String, longs: Number });
    const controller = grpc.loadPackageDefinition(read).android.emulation.control.EmulatorController;
    this.client = new controller(`127.0.0.1:${port}`, grpc.credentials.createInsecure());
    void this.run();
  }

  /** A voice, or silence, from the next twenty milliseconds on. It goes on whether or not an app listens. */
  speak(on: boolean): void {
    this.speaks = on;
  }

  /** The emulator takes packets as its microphone is read, and holds three tenths of a second. */
  private async run(): Promise<void> {
    const format = { samplingRate: RATE, channels: "Mono", format: "AUD_FMT_S16", mode: "MODE_REAL_TIME" };
    while (!this.closed) {
      // One that ended (the emulator was not up yet, or let it go) is opened again.
      const way = this.client.injectAudio((error) => {
        if (error !== null && !this.closed) console.log(`# the emulator's microphone ended, and is opened again: ${error.message}`);
        this.way = null;
      });
      this.way = way;
      const began = performance.now();
      for (let sent = 0; this.way !== null; sent += 1) {
        const ahead = sent * 20 - (performance.now() - began);
        if (ahead > 60) await new Promise((resolve) => setTimeout(resolve, ahead - 40));
        const audio = this.speaks ? this.sound.subarray(this.at, this.at + PACKET) : Buffer.alloc(PACKET);
        if (this.speaks) this.at = this.at + 2 * PACKET > this.sound.length ? 0 : this.at + PACKET;
        way.write({ format, timestamp: Date.now() * 1000, audio });
      }
      await new Promise((resolve) => setTimeout(resolve, 2000));
    }
  }

  close(): void {
    this.closed = true;
    const way = this.way;
    this.way = null;
    way?.end();
  }
}
