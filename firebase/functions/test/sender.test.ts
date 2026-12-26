import assert from "node:assert/strict";
import { test } from "node:test";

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

test("an address the service says is no longer registered is gone, by either of its two codes; anything else failed", () => {
  assert.equal(refusedAs("messaging/installation-id-not-registered"), "gone");
  assert.equal(refusedAs("messaging/registration-token-not-registered"), "gone");
  for (const code of ["messaging/server-unavailable", "messaging/internal-error", "messaging/invalid-argument", undefined, 404]) {
    assert.equal(refusedAs(code), "failed");
  }
});
