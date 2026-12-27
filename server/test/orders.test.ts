/** An order is carried out once, in its turn and never late (ADR 0059), with no service and no voice server. */
import assert from "node:assert/strict";
import { mkdtempSync, readFileSync, statSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { Journal, Orders } from "../src/orders.ts";
import type { Order } from "../src/rules.ts";

const AT = 1_800_000_000_000;
const number = (place: number, at = AT): string => `${String(at).padStart(15, "0")}${String(place).padStart(8, "0")}`;
const written = (more: Record<string, unknown> = {}) => ({ kind: "SetWord", room: "r", who: null, word: 1, at: AT, answer: null, ...more });
const file = (): string => join(mkdtempSync(join(tmpdir(), "albayt-orders-")), "done.txt");

/** The voice server, as a test says it does. */
class Hands {
  readonly done: Order[] = [];
  does: (order: Order) => Promise<boolean> = async () => true;
  carryOut(order: Order): Promise<boolean> {
    this.done.push(order);
    return this.does(order);
  }
}

test("one fetched twice, at once or later, is carried out once and answered the same", async () => {
  const hands = new Hands();
  const orders = new Orders(hands, new Journal(file(), AT), () => AT);
  const both = await Promise.all([orders.answer(number(1), written()), orders.answer(number(1), written())]);
  assert.deepEqual([...both, await orders.answer(number(1), written())], ["Done", "Done", "Done"]);
  assert.equal(hands.done.length, 1);
});

test("what was done outlives a restart, and one stopped in the middle is never tried again", async () => {
  const [kept, hands] = [file(), new Hands()];
  const first = new Orders(hands, new Journal(kept, AT), () => AT);
  hands.does = async (order) => order.word !== 2;
  assert.equal(await first.answer(number(1), written()), "Done");
  assert.equal(await first.answer(number(2), written({ word: 2 })), "NotDone");
  // The third is under way when the program ends.
  hands.does = () => new Promise(() => {});
  void first.answer(number(3), written({ word: 3 }));
  await new Promise((resolve) => setTimeout(resolve, 5));
  const second = new Orders(hands, new Journal(kept, AT + 1000), () => AT);
  hands.does = async () => true;
  assert.deepEqual(await Promise.all([1, 2, 3].map((n) => second.answer(number(n), written()))), ["Done", "NotDone", "NotDone"]);
  assert.equal(hands.done.length, 3);
  // The file holds numbers and answers, is its owner's alone, and forgets what is an hour old.
  assert.equal(readFileSync(kept, "utf8"), `${number(1)} Done\n${number(2)} NotDone\n${number(3)}\n`);
  assert.equal(statSync(kept).mode & 0o077, 0);
  void new Journal(kept, AT + 2 * 60 * 60 * 1000);
  assert.equal(readFileSync(kept, "utf8"), "");
});

test("one too old is refused, by the service's clock, and one that is no order is not done", async () => {
  const hands = new Hands();
  let now = AT + 4000;
  const orders = new Orders(hands, new Journal(file(), AT), () => now);
  assert.equal(await orders.answer(number(1), written()), "Done");
  now += 1;
  assert.equal(await orders.answer(number(2), written()), "TooOld");
  now = AT;
  const none = [{ kind: "Record" }, { kind: "toString" }, { room: "" }, { word: null }, { word: 1.5 }, { at: "x" }, { kind: "Mute" }, { kind: "Mute", who: "" }];
  for (const [index, more] of none.entries()) assert.equal(await orders.answer(number(10 + index), written(more)), "NotDone", JSON.stringify(more));
  assert.equal(hands.done.length, 1);
});

test("those of one room are carried out one after another, and one room does not wait for another", async () => {
  const hands = new Hands();
  const orders = new Orders(hands, new Journal(file(), AT), () => AT);
  let let_go = (): void => {};
  hands.does = (order) => (order.word === 1 ? new Promise((resolve) => (let_go = () => resolve(true))) : Promise.resolve(true));
  const first = orders.answer(number(1), written({ word: 1 }));
  const second = orders.answer(number(2), written({ word: 2 }));
  assert.equal(await orders.answer(number(3), written({ word: 3, room: "another" })), "Done");
  assert.deepEqual(hands.done.map((order) => order.word), [1, 3]);
  let_go();
  assert.deepEqual(await Promise.all([first, second]), ["Done", "Done"]);
  assert.deepEqual(hands.done.map((order) => order.word), [1, 3, 2]);
  // One that fails in the voice server's hands is not done, and the next is carried out all the same.
  hands.does = async () => Promise.reject(new Error("no answer"));
  assert.equal(await orders.answer(number(4), written({ word: 4 })), "NotDone");
  hands.does = async () => true;
  assert.equal(await orders.answer(number(5), written({ word: 5 })), "Done");
});
