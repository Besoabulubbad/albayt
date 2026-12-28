/**
 * A voice in the microphone of an Android emulator (docs/testing/live.md, layer 5): the emulator's own way in for a
 * sound, `injectAudio` of its `EmulatorController`, so that an app on it that opens the microphone sends something a
 * listener can tell from silence. Without it an emulator's microphone sends silence, and with the Mac's own it would
 * send whatever is said in the room.
 *
 * The voice is this Mac's (`say`), counting: no verse, and nobody's. The emulator is started with a port of its own for
 * this (`emulator -avd <name> -port 5556 -no-audio -grpc 18556 …`): given one by hand, it asks this Mac's programs for no word.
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

/** A minute of a voice counting, 48,000 samples a second in one channel, made once; or [given], a file of that form. */
function voice(given?: string): Buffer {
  const file = given ?? join(KEPT, "counting.wav");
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
  private readonly sound: Buffer;
  private readonly client: { injectAudio: (ended: (error: Error | null) => void) => Way };

  /**
   * [port]: the emulator's own for its controller (`-grpc`). It throws for an emulator that has the Mac's sound.
   * [given]: another voice than the one that counts, brought by hand and kept outside the repository.
   */
  constructor(port: number, given?: string) {
    this.sound = voice(given);
    const process = execFileSync("lsof", ["-nP", "-t", `-iTCP:${port}`, "-sTCP:LISTEN"], { encoding: "utf8" }).trim().split("\n")[0];
    const command = execFileSync("ps", ["-o", "command=", "-p", process], { encoding: "utf8" });
    if (!command.includes(" -no-audio ")) throw new Error("start the emulator with -no-audio: a voice for it opens this Mac's own microphone otherwise");
    const grpc = packages("@grpc/grpc-js");
    const loader = packages("@grpc/proto-loader");
    const lib = join(homedir(), "Library/Android/sdk/emulator/lib");
    const read = loader.loadSync("emulator_controller.proto", { includeDirs: [lib], enums: String, longs: Number });
    const controller = grpc.loadPackageDefinition(read).android.emulation.control.EmulatorController;
    this.client = new controller(`127.0.0.1:${port}`, grpc.credentials.createInsecure());
  }

  /**
   * A voice from now on, whether or not an app goes on listening. **Ask for it only while an app has the microphone
   * open:** the emulator (37.2.13) ends when a voice begins that nobody takes. So nothing here begins one by itself,
   * not even after one that ended. **And only on an emulator started with `-no-audio`:** on any other this turns the
   * Mac's own microphone on with it, and the room it stands in is heard.
   *
   * [fromMs]: how far into the voice it begins.
   */
  async speak(fromMs = 0): Promise<void> {
    this.quiet();
    await new Promise((resolve) => setTimeout(resolve, 300));
    void this.send(Math.round(fromMs / 20));
  }

  /** The microphone is given nothing more. */
  quiet(): void {
    const way = this.way;
    this.way = null;
    way?.end();
  }

  /** The emulator takes packets as its microphone is read, and holds three tenths of a second. */
  private async send(first: number): Promise<void> {
    const format = { samplingRate: RATE, channels: "Mono", format: "AUD_FMT_S16", mode: "MODE_REAL_TIME" };
    const way = this.client.injectAudio((error) => {
      if (this.way !== way) return;
      this.way = null;
      if (error !== null) console.log(`# the emulator's microphone ended: ${error.message}`);
    });
    this.way = way;
    const began = performance.now();
    for (let sent = 0; this.way === way; sent += 1) {
      const ahead = sent * 20 - (performance.now() - began);
      if (ahead > 60) await new Promise((resolve) => setTimeout(resolve, ahead - 40));
      const at = ((first + sent) * PACKET) % (this.sound.length - PACKET);
      if (this.way === way) way.write({ format, timestamp: Date.now() * 1000, audio: this.sound.subarray(at - (at % 2), at - (at % 2) + PACKET) });
    }
  }
}
