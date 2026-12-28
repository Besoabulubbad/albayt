import assert from "node:assert/strict";
import { createHmac } from "node:crypto";
import { test } from "node:test";

import { PASS_LIVES_S, type PassFor, RECITER, claims, identity, signed } from "../src/accounts/token.ts";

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
  assert.equal((made.exp as number) - (made.nbf as number), PASS_LIVES_S);
  assert.equal(PASS_LIVES_S, 600);
});

test("leave to speak is the microphone alone, and never data", () => {
  for (const what of ["speaks", "recites"] as const) {
    const made = claims(key, "room", "person", what, 1) as { video: Record<string, unknown> };
    assert.deepEqual(made.video.canPublishSources, ["microphone"]);
    assert.equal(made.video.canPublish, true);
    assert.equal(made.video.canPublishData, false);
  }
});

test("the reciter's pass alone says who he is, in one word, and no pass lets a phone change what is said of its person", () => {
  const saidBy = (what: PassFor) => {
    const { video, ...made } = claims(key, "room", "person", what, 1) as { video: Record<string, unknown> } & Record<string, unknown>;
    assert.equal(video.canUpdateOwnMetadata, false, what);
    const { iss: _key, sub: _name, nbf: _from, exp: _until, ...said } = made;
    return said;
  };
  assert.deepEqual(saidBy("listens"), {});
  assert.deepEqual(saidBy("speaks"), {}, "nor is anybody in the room of a request a live's reciter");
  assert.deepEqual(saidBy("recites"), { metadata: RECITER });
});

test("what a person carries in the room is said by the pass, and a pass that carries nothing does not speak of it", () => {
  const carries = { portion: "Surah 67", set: "8 67:5 reciting 214" };
  const made = claims(key, "room", "person", true, 1, carries) as { attributes: object; video: Record<string, unknown> };
  assert.deepEqual(made.attributes, carries);
  assert.ok(!("canUpdateOwnMetadata" in made.video), "he is given no leave to write them");
  assert.ok(!("attributes" in claims(key, "room", "person", true, 1)));
});

test("who a person is to the voice server is not their id, and differs from room to room", () => {
  const one = identity("the-account-id", "room-1");
  assert.ok(!one.includes("the-account-id"));
  assert.equal(one, identity("the-account-id", "room-1"));
  assert.notEqual(one, identity("the-account-id", "room-2"));
  assert.notEqual(one, identity("another-account", "room-1"));
});
