/**
 * A voice in the microphone of an Android emulator (docs/testing/live.md, layer 5): the emulator's own way in for a
 * sound, `injectAudio` of its `EmulatorController`, so that an app on it that opens the microphone sends something a
 * listener can tell from silence. Without it an emulator's microphone sends silence, and with the Mac's own it would
 * send whatever is said in the room.
 *
 * The voice is this Mac's (`say`), counting: no verse, and nobody's. The emulator's address and the word it asks for
 * are read from the file it writes about itself while it runs.
 */
import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, readdirSync } from "node:fs";
import { createRequire } from "node:module";
import { homedir } from "node:os";
import { join } from "node:path";
import { KEPT } from "./world.ts";

// The functions' own packages hold a gRPC client already: nothing is added for this one program.
const packages = createRequire(join(import.meta.dirname, "../../firebase/functions/package.json"));
const RATE = 48_000;
const PACKET = (RATE / 50) * 2; // twenty milliseconds of one channel, two bytes each

/** What a running emulator writes of itself: its console's port, its gRPC port, and the word for it. */
function running(port: number): { grpc: number; token: string } {
  const folders = [join(homedir(), "Library/Caches/TemporaryItems/avd/running"), join(process.env.TMPDIR ?? "/tmp", "avd/running")];
  for (const folder of folders.filter(existsSync)) {
    for (const file of readdirSync(folder).filter((name) => name.endsWith(".ini"))) {
      const said = Object.fromEntries(readFileSync(join(folder, file), "utf8").split("\n").map((line) => line.split(/=(.*)/s).slice(0, 2)));
      if (Number(said["port.serial"]) === port) return { grpc: Number(said["grpc.port"]), token: said["grpc.token"] ?? "" };
    }
  }
  throw new Error(`no emulator says that it runs at port ${port}`);
}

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

export class EmulatorMicrophone {
  private stream: { write: (packet: object) => boolean; end: () => void; once: (what: string, then: () => void) => void } | null = null;
  private speaks = false;
  private at = 0;
  private readonly sound = voice();

  /** [port]: the emulator's console port, as in `emulator-5556`. */
  constructor(port: number) {
    const grpc = packages("@grpc/grpc-js");
    const loader = packages("@grpc/proto-loader");
    const lib = join(homedir(), "Library/Android/sdk/emulator/lib");
    const read = loader.loadSync("emulator_controller.proto", { includeDirs: [lib], enums: String, longs: Number });
    const at = running(port);
    const controller = grpc.loadPackageDefinition(read).android.emulation.control.EmulatorController;
    const client = new controller(`127.0.0.1:${at.grpc}`, grpc.credentials.createInsecure());
    const word = new grpc.Metadata();
    if (at.token) word.add("authorization", `Bearer ${at.token}`);
    this.stream = client.injectAudio(word, (error: Error | null) => {
      if (error !== null && this.stream !== null) console.log(`# the emulator's microphone ended: ${error.message}`);
      this.stream = null;
    });
    void this.run();
  }

  /** A voice, or silence, from the next twenty milliseconds on. It goes on whether or not an app listens. */
  speak(on: boolean): void {
    this.speaks = on;
  }

  /** The emulator takes packets as fast as its microphone is read, and holds three tenths of a second. */
  private async run(): Promise<void> {
    const format = { samplingRate: RATE, channels: "Mono", format: "AUD_FMT_S16", mode: "MODE_REAL_TIME" };
    const began = performance.now();
    for (let sent = 0; this.stream !== null; ) {
      while (this.stream !== null && sent * 20 < performance.now() - began + 40) {
        const audio = this.speaks ? this.sound.subarray(this.at, this.at + PACKET) : Buffer.alloc(PACKET);
        if (this.speaks) this.at = this.at + 2 * PACKET > this.sound.length ? 0 : this.at + PACKET;
        this.stream.write({ format, timestamp: Date.now() * 1000, audio });
        sent += 1;
      }
      await new Promise((resolve) => setTimeout(resolve, 10));
    }
  }

  close(): void {
    const stream = this.stream;
    this.stream = null;
    stream?.end();
  }
}
