/** Whom the voice server was told to refuse, it is told again after it was started again (docs/specs/realtime.md). */
import assert from "node:assert/strict";
import { appendFileSync, mkdtempSync, readFileSync, readdirSync, statSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { test } from "node:test";
import { Refusals, STANDS_MS } from "../src/refusals.ts";
import type { Order, OrderKind } from "../src/rules.ts";

const AT = 1_800_000_000_000;
const file = (): string => join(mkdtempSync(join(tmpdir(), "albayt-refusals-")), "refused.txt");
const order = (kind: OrderKind, who: string | null, room = "r"): Order => ({ kind, room, who, word: null, at: AT - 40 });
const said = (orders: Order[]): string[] => orders.map(({ kind, room, who }) => `${kind} ${room} ${who}`);

/** The voice server, as a test says it does. */
class Hands {
  readonly done: Order[] = [];
  does: (order: Order) => Promise<boolean> = async () => true;
  carryOut(each: Order): Promise<boolean> {
    this.done.push(each);
    return this.does(each);
  }
}

test("a leave taken and a removal are told again by the next program, and nothing else is", async () => {
  const [kept, first] = [file(), new Hands()];
  const program = new Refusals(first, kept, () => AT);
  assert.equal(await program.tellAgain(), true);
  assert.deepEqual(first.done, [], "there was no program before it");
  const orders = [order("GiveLeave", "a"), order("TakeLeave", "a"), order("Mute", "b"), order("Remove", "c", "another"), order("CloseRoom", null)];
  for (const each of orders) assert.equal(await program.carryOut(each), true);
  assert.deepEqual(first.done, orders, "each is carried out as it was");
  await program.tellAgain();
  assert.equal(first.done.length, orders.length, "this voice server was told by this program");

  // One stopped a second time has forgotten them a second time.
  for (const later of [60_000, 120_000]) {
    const again = new Hands();
    assert.equal(await new Refusals(again, kept, () => AT + later).tellAgain(), true);
    assert.deepEqual(said(again.done), ["TakeLeave r a", "Remove another c"]);
  }
});

test("a line holds four things, is its owner's alone, and is gone when it can refuse nothing any more", async () => {
  const kept = file();
  let now = AT;
  const program = new Refusals(new Hands(), kept, () => now);
  await program.carryOut(order("Remove", "c"));
  now += 1000;
  await program.carryOut(order("TakeLeave", "a"));
  assert.equal(readFileSync(kept, "utf8"), `${AT} Remove r c\n${AT + 1000} TakeLeave r a\n`);
  const alone = () => assert.deepEqual([statSync(kept).mode & 0o777, readdirSync(dirname(kept))], [0o600, ["refused.txt"]]);
  alone();
  // While the program runs, each as it runs out.
  now = AT + STANDS_MS - 1;
  program.forget();
  assert.equal(readFileSync(kept, "utf8").split("\n").length, 3);
  now += 1;
  program.forget();
  assert.equal(readFileSync(kept, "utf8"), `${AT + 1000} TakeLeave r a\n`);
  alone();
  // And at a start, whatever ran out while no program was there.
  now += 1000;
  const next = new Hands();
  assert.equal(await new Refusals(next, kept, () => now).tellAgain(), true);
  assert.deepEqual([next.done, readFileSync(kept, "utf8")], [[], ""]);
  alone();
});

test("a file that others could read is its owner's alone again at the next start", () => {
  const kept = file();
  writeFileSync(kept, `${AT} Remove r c\n`, { mode: 0o644 });
  void new Refusals(new Hands(), kept, () => AT);
  assert.deepEqual([statSync(kept).mode & 0o777, readFileSync(kept, "utf8")], [0o600, `${AT} Remove r c\n`]);
});

test("one is kept before the voice server is asked, and is not lost with a Mac that goes out in the middle", async () => {
  const [kept, hands] = [file(), new Hands()];
  hands.does = () => new Promise(() => {});
  void new Refusals(hands, kept, () => AT).carryOut(order("Remove", "c"));
  // The next line was not written to its end.
  appendFileSync(kept, `${AT} TakeLeave r`);
  const next = new Hands();
  assert.equal(await new Refusals(next, kept, () => AT + 1000).tellAgain(), true);
  assert.deepEqual(said(next.done), ["Remove r c"]);
});

test("until the voice server took every one it is not said that it did", async () => {
  const kept = file();
  const first = new Refusals(new Hands(), kept, () => AT);
  for (const who of ["a", "b"]) await first.carryOut(order("TakeLeave", who));
  const hands = new Hands();
  const next = new Refusals(hands, kept, () => AT + 1000);
  hands.does = () => Promise.reject(new Error("not there yet"));
  assert.equal(await next.tellAgain(), false);
  hands.does = async (each) => each.who !== "b";
  assert.equal(await next.tellAgain(), false);
  hands.does = async () => true;
  assert.equal(await next.tellAgain(), true);
  assert.deepEqual(said(hands.done.slice(-2)), ["TakeLeave r a", "TakeLeave r b"]);
});
