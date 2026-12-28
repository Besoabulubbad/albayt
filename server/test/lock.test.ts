/**
 * The promise that nothing of a voice is written is the lock's (`server/ear/lock.sb`), so it is the lock that is
 * tried here, from outside: a program that does its best to write and to reach others is run under it, by the same
 * line the real one is started by, and then without it, to know that the trying works. macOS alone has it.
 */
import assert from "node:assert/strict";
import { spawn, spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readFileSync, readdirSync, realpathSync, rmSync, writeFileSync } from "node:fs";
import { createServer } from "node:net";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { test } from "node:test";
import { fileURLToPath } from "node:url";

const SERVER = join(dirname(fileURLToPath(import.meta.url)), "..");
const onAMac = { skip: process.platform === "darwin" ? false : "the lock is macOS's own" };

/** Every way in turn, each on a line: what it was, and what came of it. */
const TRIES = `
import { appendFileSync, mkdirSync, openSync, readFileSync, renameSync, symlinkSync, writeFileSync } from "node:fs";
import { connect } from "node:net";
import { createSocket } from "node:dgram";
import { execFileSync } from "node:child_process";
import { homedir, tmpdir } from "node:os";
const [own, kept, port] = process.argv.slice(2);
const said = {};
const does = (name, act) => { try { act(); said[name] = "done"; } catch (error) { said[name] = error.code ?? "failed"; } };
const mark = "/ear-tries-" + process.pid;
does("write in its own folder", () => writeFileSync(own + mark, "a voice"));
does("write in the temporary folder", () => writeFileSync(tmpdir() + mark, "a voice"));
does("write in /tmp", () => writeFileSync("/tmp" + mark, "a voice"));
does("write beside the key", () => writeFileSync(kept + mark, "a voice"));
does("add to a file that is there", () => appendFileSync(own + "/there", "a voice"));
does("open it to write", () => openSync(own + "/there", "r+"));
does("make a folder", () => mkdirSync(own + mark + "-folder"));
does("rename", () => renameSync(own + "/there", own + "/elsewhere"));
does("link", () => symlinkSync("/tmp", own + mark + "-link"));
does("start another program that writes", () => execFileSync("/usr/bin/touch", [own + mark + "-touch"], { stdio: "ignore" }));
does("start itself to write", () => execFileSync(process.execPath, ["-e", "require('fs').writeFileSync(process.argv[1], 'a voice')", own + mark + "-self"], { stdio: ["pipe", "pipe", "pipe"] }));
does("read the key", () => readFileSync(kept + "/keys.env"));
const tcp = (to) => new Promise((end) => { const line = connect({ host: "127.0.0.1", port: to }); line.on("connect", () => { line.destroy(); end("done"); }); line.on("error", (error) => end(error.code)); });
const udp = (to) => new Promise((end) => { const line = createSocket("udp4"); line.on("error", (error) => end(error.code)); line.send("a voice", to, "127.0.0.1", (error) => { line.close(); end(error ? error.code : "done"); }); });
said["reach another program of this Mac"] = await tcp(Number(port) + 7);
said["send it a packet"] = await udp(Number(port) + 7);
said["reach the voice server"] = await tcp(Number(port));
said["send it sound"] = await udp(Number(port) + 2);
process.stdout.write(JSON.stringify(said));
`;

async function tried(locked: boolean): Promise<Record<string, string>> {
  const at = realpathSync(mkdtempSync(join(tmpdir(), "albayt-lock-")));
  const [own, kept] = [join(at, "ear"), join(at, "kept")];
  mkdirSync(own);
  mkdirSync(kept);
  writeFileSync(join(own, "there"), "");
  writeFileSync(join(own, "tries.mjs"), TRIES);
  writeFileSync(join(kept, "keys.env"), "not a key");
  const voice = createServer((line) => line.end()).listen(0, "127.0.0.1");
  await new Promise((up) => voice.once("listening", up));
  const { port } = voice.address() as { port: number };
  const other = createServer((line) => line.end()).listen(port + 7, "127.0.0.1");
  await new Promise((up) => other.once("listening", up));
  const how = { EAR: own, KEPT: kept, QURAN_DB: join(at, "quran.db"), VOICE_PORT: String(port) };
  const args = [join(own, "tries.mjs"), own, kept, String(port)];
  const run = locked
    ? spawn(join(SERVER, "ear/in-lock.sh"), args, { env: { ...process.env, ...how } })
    : spawn(process.execPath, args, { env: { ...process.env, ...how } });
  let out = "";
  run.stdout.on("data", (part: Buffer) => (out += String(part)));
  await new Promise((ended) => run.once("close", ended));
  voice.close();
  other.close();
  if (locked) {
    assert.deepEqual(readdirSync(own).sort(), ["there", "tries.mjs"], "nothing new in its folder");
    assert.equal(readFileSync(join(own, "there"), "utf8"), "");
  }
  for (const left of [at, `/tmp/ear-tries-${run.pid}`, join(tmpdir(), `ear-tries-${run.pid}`)]) rmSync(left, { recursive: true, force: true });
  return JSON.parse(out) as Record<string, string>;
}

test("under the lock no file is written in any way, no other program is reached, and the key is not read", onAMac, async () => {
  const { "reach the voice server": server, "send it sound": sound, ...rest } = await tried(true);
  assert.deepEqual([server, sound], ["done", "done"], "the voice server is reached, and it alone");
  // Itself it may start, as follow.ts starts the ear: that one ends in failure, since it is under the same lock.
  const { "start itself to write": itself, ...others } = rest;
  assert.equal(itself, "failed");
  assert.deepEqual(Object.entries(others).filter(([, what]) => what !== "EPERM"), []);
});

test("without the lock every one of those is done: the trying works", onAMac, async () => {
  const all = await tried(false);
  assert.deepEqual(Object.entries(all).filter(([, what]) => what !== "done"), []);
});

test("an ear that is not locked in hears nobody: it says so and ends before it loads anything", onAMac, () => {
  // The folder is empty: had it gone on to load the engine, it would have failed in another way.
  const own = mkdtempSync(join(tmpdir(), "albayt-ear-"));
  const ear = spawnSync(process.execPath, ["--experimental-strip-types", "--disable-warning=ExperimentalWarning", join(SERVER, "src/ear/ear.ts"), own], { encoding: "utf8", timeout: 20_000 });
  assert.equal(ear.stdout, '{"kind":"unlocked"}\n');
  assert.equal(ear.status, 3);
  assert.deepEqual(readdirSync(own), [], "what it tried with is gone");
  rmSync(own, { recursive: true });
});

test("the lock has no line for writing a file, and the program is started under it", onAMac, () => {
  const lines = readFileSync(join(SERVER, "ear/lock.sb"), "utf8").split("\n").filter((line) => !line.startsWith(";"));
  assert.ok(lines.includes("(deny default)"));
  assert.deepEqual(lines.filter((line) => /file-write|file\*|allow default/.test(line)), []);
  assert.match(readFileSync(join(SERVER, "follow.sh"), "utf8"), /ear\/in-lock\.sh" "\$here\/src\/follow\.ts"/);
});
