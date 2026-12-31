/** Whom the voice server was told to refuse, it is told again after it was started again (docs/specs/realtime.md). */
import assert from "node:assert/strict";
import { appendFileSync, mkdirSync, mkdtempSync, readFileSync, readdirSync, rmSync, statSync, writeFileSync } from "node:fs";
import { createServer } from "node:http";
import type { AddressInfo } from "node:net";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, before, beforeEach, mock, test } from "node:test";
import { Refusals, STANDS_S } from "../src/refusals.ts";
import type { Order, OrderKind } from "../src/rules.ts";
import { VoiceServer } from "../src/voice-server.ts";

/** The moment of each test's beginning, in seconds, on every clock there is. */
const AT = 1_800_000_000;
const passes = (seconds: number): void => mock.timers.setTime((AT + seconds) * 1000);

/** The voice server as far as a refusal goes. As LiveKit's, it takes no moment more than a minute from its own clock. */
let refused: { room: string; who: string; until: number }[] = [];
let answers = true;
let whenAsked = (): void => {};
const server = createServer((request, response) => {
  let body = "";
  request.on("data", (chunk) => (body += chunk));
  request.on("end", () => {
    const { room, identity: who, revoke_token_ts } = JSON.parse(body) as Record<string, string>;
    const until = Number(revoke_token_ts);
    const refuses = request.url?.endsWith("/RemoveParticipant") === true;
    whenAsked();
    response.statusCode = !answers ? 503 : refuses && Math.abs(until - Math.floor(Date.now() / 1000)) > 60 ? 400 : 200;
    if (refuses && response.statusCode === 200) refused.push({ room, who, until });
    response.end("{}");
  });
});

const file = (): string => join(mkdtempSync(join(tmpdir(), "albayt-refusals-")), "refused.txt");
/** A program that begins, beside a voice server that knows nothing. */
function program(kept: string): Refusals {
  refused = [];
  const address = `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
  return new Refusals(new VoiceServer(address, { name: "a-name", secret: "a-word" }, () => Date.now()), kept);
}
const order = (kind: OrderKind, who: string | null, room = "r"): Order => ({ kind, room, who, word: null, place: null, at: AT * 1000 });

before(() => new Promise<void>((resolve) => server.listen(0, "127.0.0.1", resolve)));
beforeEach(() => {
  mock.timers.reset();
  mock.timers.enable({ apis: ["Date"], now: AT * 1000 });
  answers = true;
  whenAsked = () => {};
});
after(() => new Promise((resolve) => server.close(resolve)));

test("a leave taken and a removal are told again by the next program, to the same second, and nothing else is", async () => {
  const kept = file();
  const first = program(kept);
  assert.equal(await first.tellAgain(), true);
  assert.deepEqual(refused, [], "there was no program before it");
  const orders = [order("GiveLeave", "a"), order("TakeLeave", "a"), order("Mute", "b"), order("Remove", "c", "another"), order("CloseRoom", null)];
  for (const each of orders) assert.equal(await first.carryOut(each), true, each.kind);
  // What was made for a removed person in the same moments is refused too.
  const told = [{ room: "r", who: "a", until: AT + 1 }, { room: "another", who: "c", until: AT + 50 }];
  assert.deepEqual(refused, told);
  await first.tellAgain();
  assert.deepEqual(refused, told, "this voice server was told by this program");
  // One stopped a second time has forgotten them a second time. A pass they were given meanwhile is as good as it was.
  for (const later of [20, 40]) {
    passes(later);
    assert.equal(await program(kept).tellAgain(), true);
    assert.deepEqual(refused, told);
  }
});

test("a second that is long past is told as the oldest the voice server takes, which refuses no less", async () => {
  const kept = file();
  await program(kept).carryOut(order("Remove", "c"));
  for (const later of [109, 110, 300, 700]) {
    passes(later);
    assert.equal(await program(kept).tellAgain(), true, `${later}`);
    assert.deepEqual(refused, [{ room: "r", who: "c", until: Math.max(AT + 50, AT + later - 59) }]);
  }
});

test("a line holds three things, is its owner's alone, and is gone when it can refuse nothing any more", async () => {
  const kept = file();
  const alone = () => assert.deepEqual([statSync(kept).mode & 0o777, readdirSync(dirname(kept))], [0o600, ["refused.txt"]]);
  const running = program(kept);
  await running.carryOut(order("TakeLeave", "a"));
  passes(10);
  await running.carryOut(order("TakeLeave", "b"));
  assert.equal(readFileSync(kept, "utf8"), `${AT + 1} r a\n${AT + 11} r b\n`);
  alone();
  // While the program runs, each as it runs out.
  passes(STANDS_S);
  running.forget();
  assert.equal(readFileSync(kept, "utf8").split("\n").length, 3);
  passes(STANDS_S + 1);
  running.forget();
  assert.equal(readFileSync(kept, "utf8"), `${AT + 11} r b\n`);
  alone();
  // And at a start, whatever ran out while no program was there.
  passes(STANDS_S + 11);
  assert.equal(await program(kept).tellAgain(), true);
  assert.deepEqual([refused, readFileSync(kept, "utf8")], [[], ""]);
  alone();
});

test("a disk that takes nothing ends no live, and is tidied the next time", async () => {
  const kept = file();
  const running = program(kept);
  for (const [at, who] of [[0, "a"], [10, "b"]] as const) {
    passes(at);
    await running.carryOut(order("TakeLeave", who));
  }
  passes(STANDS_S + 1);
  rmSync(dirname(kept), { recursive: true });
  running.forget();
  mkdirSync(dirname(kept));
  running.forget();
  assert.equal(readFileSync(kept, "utf8"), `${AT + 11} r b\n`);
});

test("a line that names nobody does not keep the program from listening for ever", async () => {
  const kept = file();
  writeFileSync(kept, `${AT} r\n\nnot a line of ours\n${AT}  c\n${AT} r c\n`);
  assert.equal(await program(kept).tellAgain(), true);
  assert.deepEqual(refused, [{ room: "r", who: "c", until: AT }]);
});

test("a file that others could read is its owner's alone again at the next start", () => {
  const kept = file();
  writeFileSync(kept, `${AT} r c\n`, { mode: 0o644 });
  program(kept);
  assert.deepEqual([statSync(kept).mode & 0o777, readFileSync(kept, "utf8")], [0o600, `${AT} r c\n`]);
});

test("one is kept before the voice server is asked, and is not lost with a Mac that goes out in the middle", async () => {
  const kept = file();
  let atThatMoment = "";
  whenAsked = () => (atThatMoment = readFileSync(kept, "utf8"));
  await program(kept).carryOut(order("Remove", "c"));
  assert.equal(atThatMoment, `${AT + 50} r c\n`);
  // The next line was not written to its end.
  appendFileSync(kept, `${AT + 1} r som`);
  assert.equal(await program(kept).tellAgain(), true);
  assert.deepEqual(refused.map((each) => each.who), ["c"]);
});

test("until the voice server took every one it is not said that it did", async () => {
  const kept = file();
  const first = program(kept);
  for (const who of ["a", "b"]) await first.carryOut(order("TakeLeave", who));
  const next = program(kept);
  answers = false;
  assert.equal(await next.tellAgain(), false);
  // It takes the first, and is gone before the second.
  answers = true;
  whenAsked = () => (answers = refused.length === 0);
  assert.equal(await next.tellAgain(), false);
  whenAsked = () => (answers = true);
  refused = [];
  assert.equal(await next.tellAgain(), true);
  assert.deepEqual(refused.map((each) => each.who), ["a", "b"]);
  // Nobody there at all.
  const nobody = new VoiceServer("http://127.0.0.1:9", { name: "a-name", secret: "a-word" }, () => Date.now());
  assert.equal(await new Refusals(nobody, kept).tellAgain(), false);
});
