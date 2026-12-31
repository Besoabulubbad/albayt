import assert from "node:assert/strict";
import { test } from "node:test";

import { type House, type LineTold, type Moved, LIVES, MOVED_WAITS_MS, tellMoved } from "../src/accounts/house.ts";
import { asSent, refusedAs } from "../src/accounts/sender.ts";

test("a word to a phone is a data message to that phone's address alone, urgent unless it is quiet", () => {
  const sent = asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "request-accepted" }, ttlMs: 86_400_000 });
  assert.deepEqual(sent, {
    fid: "fid-aaaaaaaa",
    data: { kind: "request-accepted" },
    android: { priority: "high", ttl: 86_400_000 },
  });
  const quiet = asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "role-taken" }, ttlMs: 1000, quiet: true });
  assert.deepEqual(quiet, { fid: "fid-aaaaaaaa", data: { kind: "role-taken" }, android: { priority: "normal", ttl: 1000 } });
});

test("no message has a part Android would show by itself: the words are the app's", () => {
  for (const message of [
    asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "role-given", role: "Reciter" }, ttlMs: 1 }),
    asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "live-soon", live: "one" }, ttlMs: 1 }),
    asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "live-began", live: "one" }, ttlMs: 1 }),
    asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "live-off", live: "one" }, ttlMs: 1, quiet: true }),
  ]) {
    assert.ok(!("notification" in message));
    assert.ok(!("notification" in (message.android ?? {})));
  }
  assert.deepEqual(asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "role-given", role: "Reciter" }, ttlMs: 1 }).data, {
    kind: "role-given",
    role: "Reciter",
  });
  // A live's word goes to one phone's address, as an account's does: to no subject a phone could join by itself.
  assert.deepEqual(asSent({ to: { fid: "fid-aaaaaaaa" }, data: { kind: "live-soon", live: "one" }, ttlMs: 600_000 }), {
    fid: "fid-aaaaaaaa",
    data: { kind: "live-soon", live: "one" },
    android: { priority: "high", ttl: 600_000 },
  });
});

const LINE: LineTold = { to: { topic: LIVES }, data: { kind: "line-told" }, ttlMs: 86_400_000, quiet: true };

test("the word that the announcement line was sent does not hold the line, wakes no phone and takes no other word's place", () => {
  assert.deepEqual(asSent(LINE), {
    topic: "lives",
    data: { kind: "line-told" },
    android: { priority: "normal", ttl: 86_400_000, collapseKey: "line-told" },
  });
});

const MOVED: Moved = { to: { topic: LIVES }, data: { kind: "lives-moved" }, ttlMs: 60_000, quiet: true };

test("the one word that goes to a subject says that the schedule moved and nothing else, and wakes no phone", () => {
  // Every field of it, so that one more is seen here: no live, no title, no person, no time.
  assert.deepEqual(asSent(MOVED), {
    topic: "lives",
    data: { kind: "lives-moved" },
    android: { priority: "normal", ttl: 60_000, collapseKey: "lives-moved" },
  });
});

test("the word fails nothing and is waited for no longer than its limit, whatever Cloud Messaging does", async () => {
  const said: unknown[] = [];
  const telling = async (tell: House["tell"]): Promise<number> => {
    const from = performance.now();
    await tellMoved({ tell: (message) => (said.push(message), tell(message)) } as House);
    return performance.now() - from;
  };
  const never = new Promise<never>(() => {});
  for (const [how, tell, longest] of [
    ["taken", async () => "sent" as const, 100],
    ["not taken", async () => "failed" as const, 100],
    ["broken", () => Promise.reject(new Error("no way out")), 100],
    ["never answered", () => never, MOVED_WAITS_MS + 100],
  ] as [string, House["tell"], number][]) {
    const took = await telling(tell);
    assert.ok(took < longest, `${how}: ${Math.round(took)} ms`);
  }
  assert.deepEqual(said, [MOVED, MOVED, MOVED, MOVED], "each time the same word, and once");
});

test("an address the service says is no longer registered is gone, by either of its two codes; anything else failed", () => {
  assert.equal(refusedAs("messaging/installation-id-not-registered"), "gone");
  assert.equal(refusedAs("messaging/registration-token-not-registered"), "gone");
  for (const code of ["messaging/server-unavailable", "messaging/internal-error", "messaging/invalid-argument", undefined, 404]) {
    assert.equal(refusedAs(code), "failed");
  }
});
