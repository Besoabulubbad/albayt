/**
 * The program that hears the reciter (`server/follow.sh`), started for a trial: the real one, under its own lock, over
 * the voice server of `server.sh`. Its window is where everything it says is read. In the engine's place stands
 * `pitch-engine/`, unless ENGINE names a folder with the real one.
 */
import { type ChildProcess, execFileSync, spawn } from "node:child_process";
import { cpSync, mkdirSync, mkdtempSync, openSync, realpathSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { PORT, key, until } from "./world.ts";

const HERE = dirname(fileURLToPath(import.meta.url));
const REPO = join(HERE, "../..");

/** The ear's folder: the voice client, and the engine that names pitches as ayahs of الفاتحة. It is taken away at the end. */
export function anEar(): { ear: string; gone: () => void } {
  const ear = realpathSync(mkdtempSync(join(tmpdir(), "albayt-ear-")));
  mkdirSync(join(ear, "kept"));
  cpSync(join(HERE, "node_modules"), join(ear, "node_modules"), { recursive: true });
  cpSync(join(HERE, "pitch-engine"), join(ear, "node_modules/@tilawa/core"), { recursive: true });
  return { ear, gone: () => rmSync(ear, { recursive: true, force: true }) };
}

export class Program {
  readonly lines: string[] = [];
  readonly run: ChildProcess;

  /** [wheel], [run]: as with `--wheel` and `--run`. [record]: as with `--times`, to that file. [kept]: the key's folder. */
  constructor(ear: string, { wheel = false, run = false, record, kept: keys = join(ear, "kept") }: { wheel?: boolean; run?: boolean; record?: string; kept?: string } = {}) {
    const { name, secret } = key();
    const env = {
      ...process.env,
      ...{ LIVEKIT_API_KEY: name, LIVEKIT_API_SECRET: secret, VOICE_PORT: String(PORT), EAR: ear, KEPT: keys },
      QURAN_DB: join(REPO, "core/quran/build/generated/quran/composeResources/files/quran.db"),
      ...{ WHEEL: wheel ? "yes" : "no", RUN: run ? "yes" : "no", TIMES: record === undefined ? "no" : "yes" },
    };
    const kept = record === undefined ? "ignore" : openSync(record, "a", 0o600);
    this.run = spawn(join(REPO, "server/ear/in-lock.sh"), [join(REPO, "server/src/follow.ts")], { env, stdio: ["pipe", "pipe", "pipe", kept] });
    this.run.stdout?.on("data", (part: Buffer) => this.lines.push(...String(part).split("\n").filter((line) => line !== "")));
    this.run.stderr?.on("data", (part: Buffer) => this.lines.push(`FAILED ${String(part)}`));
  }

  says(what: string, since = 0): boolean {
    return this.lines.slice(since).some((line) => line.includes(what));
  }

  async tells(what: string, since = 0, limitMs = 8000): Promise<void> {
    await until(what, () => this.says(what, since), limitMs).catch((error) => {
      throw new Error(`${String(error)}\n${this.lines.join("\n")}`);
    });
  }

  /** The ear's own process. */
  ear(): number {
    return Number(execFileSync("/usr/bin/pgrep", ["-P", String(this.run.pid)], { encoding: "utf8" }).trim());
  }

  /** Enter, pressed at the Mac. */
  enter(): void {
    this.run.stdin?.write("\n");
  }

  /** Ctrl-C at the Mac; or, by [how], an end nobody asked for. */
  async end(how: NodeJS.Signals = "SIGINT"): Promise<void> {
    if (this.run.exitCode !== null || this.run.signalCode !== null) return;
    const over = new Promise((resolve) => this.run.once("exit", resolve));
    this.run.kill(how);
    await over;
  }
}
