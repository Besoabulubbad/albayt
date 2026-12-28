/**
 * The pass into the voice server, its shape only (part 4, step 6). The test writes a made-up live as the service keeps
 * one, and the function asks the rules' `voiceRefusal` over it.
 */
import assert from "node:assert/strict";
import { createHmac } from "node:crypto";
import { after, before, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { LISTENS_AHEAD_S } from "../src/accounts/token.ts";
import { type Person, call, change, did, empty, member, put, refusal, voiceKey } from "./world.ts";

let listener: Person;
let reciter: Person;
let removed: Person;
let outside: Person;
const answers: string[] = [];
const key = voiceKey();

const NOW = 1_800_000_000_000;
const [there, gone] = [{ since: NOW, lostAt: null, lost: false }, { since: NOW, lostAt: NOW, lost: true }];
const PLAN = { title: "تلاوة", portion: { kind: "Surah", number: 67 }, day: 20_800, minute: 900, repeat: "Once", days: [], moderators: [] };

/** A live whole, as the service keeps one: the reciter's pass carries its place, which nobody has moved yet. */
const live = (phase: string) => ({
  ...PLAN,
  id: `room-${phase}`,
  ...{ at: NOW, asOf: NOW, openedAt: NOW, beganAt: NOW, endedAt: null, endReason: null, reciterLostAt: null, moderatorsLeftAt: null },
  ...{ number: 5, reciterHolds: true, subjects: [], stage: [], hands: [], place: null, placeCount: 0, chosen: null, shown: null },
  ...{ everShown: [], questions: [], nudges: [], chat: { open: false, messages: [], stopped: [], reportedPeople: {}, lately: {} } },
  phase,
  reciter: reciter.id,
  removed: [removed.id],
  people: {
    [listener.id]: { role: "Member", phones: { "phone-a": { way: "Inside", ...there }, "phone-b": { way: "Card", ...gone } } },
    [reciter.id]: { role: "Reciter", phones: { "phone-r": { way: "Inside", ...there } } },
    [removed.id]: { role: "Member", phones: { "phone-x": { way: "Inside", ...there } } },
  },
});

const ask = async (who: Person, room: string, phone: string) => {
  const called = await call("voicePass", who.token, { ask: "live", live: room, phone });
  answers.push(JSON.stringify(called));
  return called;
};

before(async () => {
  await empty();
  [listener, reciter, removed, outside] = await Promise.all([member(), member(), member(), member()]);
  await change(`accounts/${reciter.id}`, { role: "Reciter" });
  for (const phase of ["Scheduled", "AboutToBegin", "Reciting", "Break", "ReciterAway", "AfterChat", "Ended"]) {
    await put(`liveStates/room-${phase}`, live(phase));
  }
});

after(empty);

const opened = (pass: string): { header: Record<string, unknown>; claims: Record<string, unknown>; signature: string; body: string } => {
  const [header, claims, signature] = pass.split(".");
  const read = (part: string) => JSON.parse(Buffer.from(part, "base64url").toString()) as Record<string, unknown>;
  return { header: read(header), claims: read(claims), signature, body: `${header}.${claims}` };
};

test("a listener's pass is for one room, one person and ten minutes, and says outright that it may not publish", async () => {
  const before = Math.floor(Date.now() / 1000);
  const called = await ask(listener, "room-Reciting", "phone-a");
  const given = called.result?.done as { pass: string; room: string; until: number };
  assert.ok(given, JSON.stringify(called));
  const { header, claims, signature, body } = opened(given.pass);
  assert.deepEqual(header, { alg: "HS256", typ: "JWT" });
  assert.equal(signature, createHmac("sha256", key.secret).update(body).digest("base64url"), "signed with the voice server's secret");
  assert.equal(claims.iss, key.name, "its issuer is the key's name");
  assert.deepEqual(claims.video, {
    room: "room-Reciting",
    roomJoin: true,
    canSubscribe: true,
    canPublish: false,
    canPublishData: false,
    canUpdateOwnMetadata: false,
  });
  const madeAt = (claims.exp as number) - 600;
  assert.ok(madeAt >= before && madeAt <= before + 5);
  assert.equal(claims.nbf, madeAt + LISTENS_AHEAD_S, "good from a moment ahead, so that whoever was let down from speaking is back at once");
  assert.equal(given.until, (claims.exp as number) * 1000);
  assert.deepEqual(Object.keys(claims).sort(), ["exp", "iss", "nbf", "sub", "video"]);
  // Who the person is to the voice server says nothing of them, and is not the same in another room.
  assert.ok(!(claims.sub as string).includes(listener.id) && !given.pass.includes(listener.id));
  const other = opened(((await ask(listener, "room-Break", "phone-a")).result?.done as { pass: string }).pass);
  assert.notEqual(other.claims.sub, claims.sub);
  assert.equal((other.claims.video as { room: string }).room, "room-Break");
});

test("only the live's reciter is given leave to speak by the pass itself, and only his says that he is the reciter", async () => {
  const given = (await ask(reciter, "room-Reciting", "phone-r")).result?.done as { pass: string };
  const { claims } = opened(given.pass);
  assert.deepEqual(claims.video, {
    room: "room-Reciting",
    roomJoin: true,
    canSubscribe: true,
    canPublish: true,
    canPublishData: false,
    canUpdateOwnMetadata: false,
    canPublishSources: ["microphone"],
  });
  assert.deepEqual(Object.keys(claims).sort(), ["attributes", "exp", "iss", "metadata", "nbf", "sub", "video"]);
  assert.equal(claims.metadata, "reciter", "one word of who he is");
  assert.ok(!JSON.stringify(claims).includes(reciter.id));
  // And he alone carries the live's place in the room, for everybody in it to read; no leave to write it is his.
  assert.deepEqual(opened(given.pass).claims.attributes, { portion: "Surah 67", set: "0 - reciting 5" });
  const listens = (await ask(listener, "room-Reciting", "phone-a")).result?.done as { pass: string };
  assert.equal(opened(listens.pass).claims.attributes, undefined);
  const rests = (await ask(reciter, "room-Break", "phone-r")).result?.done as { pass: string };
  assert.deepEqual(opened(rests.pass).claims.attributes, { portion: "Surah 67", set: "0 - break 5" });
});

test("a live whose place cannot be said still gives its reciter a pass that may speak", async () => {
  // As a live is kept whose portion this service cannot read, and one of which nothing of the place is kept.
  const { portion: _, place: __, placeCount: ___, ...rest } = live("Reciting");
  await put("liveStates/room-NoPlace", rest);
  await put("liveStates/room-Unread", { ...live("Reciting"), portion: { kind: "Page", number: 5 } });
  for (const room of ["room-NoPlace", "room-Unread"]) {
    const { claims } = opened(((await ask(reciter, room, "phone-r")).result?.done as { pass: string }).pass);
    assert.deepEqual(Object.keys(claims).sort(), ["exp", "iss", "metadata", "nbf", "sub", "video"], `${room}: carries nothing`);
    assert.equal(claims.metadata, "reciter");
    assert.equal((claims.video as { canPublish: boolean }).canPublish, true);
    assert.equal((claims.video as { room: string }).room, room);
  }
});

test("a pass is refused with the rules' reason: before it begins, after it ends, to a removed person, to a phone the live does not hold", async () => {
  const tries: [Person, string, string, string | null][] = [
    [listener, "Scheduled", "phone-a", "NotBegun"],
    [listener, "AboutToBegin", "phone-a", "NotBegun"],
    [listener, "Reciting", "phone-a", null],
    [listener, "Break", "phone-a", null],
    [listener, "ReciterAway", "phone-a", null],
    [listener, "AfterChat", "phone-a", "LiveEnded"],
    [listener, "Ended", "phone-a", "LiveEnded"],
    [removed, "Reciting", "phone-x", "Removed"],
    [removed, "Scheduled", "phone-x", "Removed"],
    [listener, "Reciting", "phone-b", "NotInTheLive"],
    [listener, "Reciting", "phone-of-another", "NotInTheLive"],
    [outside, "Reciting", "phone-a", "NotInTheLive"],
    [outside, "Break", "phone-r", "NotInTheLive"],
  ];
  for (const [who, phase, phone, expected] of tries) {
    const role = who === reciter ? "Reciter" : "Member";
    const oracle = rules.voiceRefusal(JSON.stringify(live(phase)), who.id, role, phone) ?? null;
    assert.equal(oracle, expected, `the rules' own answer for ${phase}, ${phone}`);
    const called = await ask(who, `room-${phase}`, phone);
    if (expected === null) assert.ok(called.result?.done, JSON.stringify(called));
    else assert.equal(called.result?.refused, expected, `${phase}, ${phone}`);
  }
  assert.equal(await refusal("voicePass", listener.token, { ask: "live", live: "no-such-room", phone: "phone-a" }), "LiveEnded");
  assert.deepEqual((await call("voicePass", null, { ask: "live", live: "room-Reciting", phone: "phone-a" })).error, {
    message: "NeedsAccount",
    status: "UNAUTHENTICATED",
  });
  for (const bad of [{ live: "a/b", phone: "p" }, { live: "room-Reciting" }, { live: 5, phone: "p" }]) {
    assert.equal((await call("voicePass", listener.token, { ask: "live", ...bad })).error?.status, "INVALID_ARGUMENT");
  }
});

test("the room of a request to recite is entered by its person and those who answer, while it is open", async () => {
  await put("private/owners", { top: "pass-top@example.com", others: [] });
  const top = await member({ email: "pass-top@example.com" });
  const moderator = await member();
  await did("house", top.token, { ask: "give", of: moderator.id, to: "Moderator" });
  const room = (who: Person) => call("voicePass", who.token, { ask: "request", person: outside.id });
  assert.equal((await room(outside)).result?.refused, "NoRequest");
  await did("house", outside.token, { ask: "request", step: "Start" });
  await did("house", outside.token, { ask: "request", step: "Send" });
  assert.equal((await room(outside)).result?.refused, "RoomClosed");
  assert.equal((await room(top)).result?.refused, "RoomClosed");
  await did("house", top.token, { ask: "request", step: "OpenRoom", person: outside.id });
  for (const who of [outside, top]) {
    const called = await room(who);
    answers.push(JSON.stringify(called));
    const { claims, signature, body } = opened((called.result?.done as { pass: string }).pass);
    assert.equal(signature, createHmac("sha256", key.secret).update(body).digest("base64url"));
    // Both sides are heard there: it is how a person who asks to recite is listened to.
    assert.deepEqual(claims.video, {
      room: `request-${outside.id}`,
      roomJoin: true,
      canSubscribe: true,
      canPublish: true,
      canPublishData: false,
      canUpdateOwnMetadata: false,
      canPublishSources: ["microphone"],
    });
    assert.deepEqual(Object.keys(claims).sort(), ["exp", "iss", "nbf", "sub", "video"], "nobody there is a live's reciter");
  }
  assert.equal((await room(moderator)).result?.refused, "NotYours");
  assert.equal((await room(listener)).result?.refused, "NotYours");
  assert.equal((await call("voicePass", null, { ask: "request", person: outside.id })).error?.message, "NeedsAccount");
  // Closed, no pass is given any more.
  await did("house", top.token, { ask: "request", step: "CloseRoom", person: outside.id });
  assert.equal((await room(outside)).result?.refused, "RoomClosed");
  // Its own person may leave the person out: the room is theirs.
  assert.equal((await call("voicePass", outside.token, { ask: "request" })).result?.refused, "RoomClosed");
});

test("the voice server's secret is in no answer and in nothing the database holds", async () => {
  assert.ok(key.secret.length >= 32 && answers.length > 10);
  for (const answer of answers) assert.ok(!answer.includes(key.secret));
  const everything = JSON.stringify([...(await (await import("./world.ts")).everything()).entries()]);
  assert.ok(!everything.includes(key.secret) && !everything.includes(key.name));
  await did("account", listener.token, { ask: "enter" });
});
