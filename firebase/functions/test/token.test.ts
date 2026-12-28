import assert from "node:assert/strict";
import { createHmac } from "node:crypto";
import { test } from "node:test";

import { LISTENS_AHEAD_S, PASS_LIVES_S, type PassFor, RECITER, claims, identity, signed } from "../src/accounts/token.ts";

const key = { name: "trial-key", secret: "a-made-up-secret-of-the-test" };
const open = (part: string) => JSON.parse(Buffer.from(part, "base64url").toString()) as Record<string, unknown>;

test("a pass is a JWT signed with the voice server's secret, and one changed letter breaks it", () => {
  const pass = signed(claims(key, "room", "person", "listens", 1_800_000_000), key.secret);
  const [header, body, signature] = pass.split(".");
  assert.deepEqual(open(header), { alg: "HS256", typ: "JWT" });
  assert.equal(signature, createHmac("sha256", key.secret).update(`${header}.${body}`).digest("base64url"));
  assert.notEqual(signature, createHmac("sha256", "another").update(`${header}.${body}`).digest("base64url"));
  assert.ok(!pass.includes(key.secret));
});

test("a listener's pass says outright that it may not publish, and lasts ten minutes", () => {
  const made = claims(key, "room", "person", "listens", 1_800_000_000) as Record<string, unknown>;
  const video = { room: "room", roomJoin: true, canSubscribe: true, canPublish: false, canPublishData: false, canUpdateOwnMetadata: false };
  assert.deepEqual(made.video, video);
  assert.equal(made.iss, "trial-key");
  assert.equal(made.exp, 1_800_000_000 + PASS_LIVES_S);
  assert.equal(PASS_LIVES_S, 600);
});

test("only the pass that can do nothing but listen is dated ahead of its moment, and none is good for longer by it", () => {
  const made = (what: PassFor, carries?: Record<string, string>) => {
    const { nbf, exp } = claims(key, "room", "person", what, 1_800_000_000, carries) as { nbf: number; exp: number };
    return [nbf - 1_800_000_000, exp - 1_800_000_000];
  };
  assert.deepEqual(made("listens"), [LISTENS_AHEAD_S, PASS_LIVES_S]);
  // What the taking of a leave has to refuse is dated by the moment it was made.
  assert.deepEqual(made("speaks"), [0, PASS_LIVES_S]);
  assert.deepEqual(made("recites"), [0, PASS_LIVES_S]);
  // Nor does what a person carries change it.
  assert.deepEqual(made("recites", { set: "8 67:5 reciting 214" }), [0, PASS_LIVES_S]);
  assert.deepEqual(made("listens", { set: "8 67:5 reciting 214" }), [LISTENS_AHEAD_S, PASS_LIVES_S]);
});

test("leave to speak is the microphone alone, and never data", () => {
  for (const what of ["speaks", "recites"] as const) {
    const made = claims(key, "room", "person", what, 1) as { video: Record<string, unknown> };
    assert.deepEqual(made.video.canPublishSources, ["microphone"]);
    assert.equal(made.video.canPublish, true);
    assert.equal(made.video.canPublishData, false);
  }
});

test("the reciter's pass alone says who he is, in one word, and where his live's place stands, in two; no pass lets a phone change what is said of its person", () => {
  const saidBy = (what: PassFor, carries?: Record<string, string>) => {
    const { video, ...made } = claims(key, "room", "person", what, 1, carries) as { video: Record<string, unknown> } & Record<string, unknown>;
    assert.equal(video.canUpdateOwnMetadata, false, what);
    const { iss: _key, sub: _name, nbf: _from, exp: _until, ...said } = made;
    return said;
  };
  assert.deepEqual(saidBy("listens"), {});
  assert.deepEqual(saidBy("speaks"), {}, "nor is anybody in the room of a request a live's reciter");
  assert.deepEqual(saidBy("recites"), { metadata: RECITER });
  const place = { portion: "Surah 67", set: "8 67:5 reciting 214" };
  assert.deepEqual(saidBy("recites", place), { metadata: RECITER, attributes: place });
});

test("who a person is to the voice server is not their id, and differs from room to room", () => {
  const one = identity("the-account-id", "room-1");
  assert.ok(!one.includes("the-account-id"));
  assert.equal(one, identity("the-account-id", "room-1"));
  assert.notEqual(one, identity("the-account-id", "room-2"));
  assert.notEqual(one, identity("another-account", "room-1"));
});
