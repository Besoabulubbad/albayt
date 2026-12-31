/**
 * "Only the reciter is heard", held by the voice server (docs/testing/live.md, layer 3; the trial's question 2).
 *
 * Speakers send a known tone, each at its own pitch; a listener measures what reaches it. Whoever may speak is
 * what `:core:live` says (live-rules.md, "The stage"): in تلاوة the reciter alone; in a break, those given the
 * microphone. The pass is `voicePass`'s own; leave given and taken in the middle is asked of the server by the
 * service. Every refusal here is the server's own answer, read from the server.
 *
 * It needs the server of `server.sh` running on this Mac.
 */
import assert from "node:assert/strict";
import { after, afterEach, test } from "node:test";
import { TrackSource } from "@livekit/rtc-node";
import { RECITER as SAID_OF_HIM, type VoiceKey, claims, signed } from "../../firebase/functions/src/accounts/token.ts";
import { VoiceServer } from "../../server/src/voice-server.ts";
import {
  ChangedApp,
  PORT,
  Phone,
  REMOVED_AHEAD_S,
  aRoom,
  asService,
  askToPublish,
  identity,
  key,
  makeRoom,
  mute,
  now,
  passFor,
  people,
  read,
  record,
  remove,
  setLeave,
  sleep,
  spread,
  until,
} from "./world.ts";

/** Seen on LiveKit 1.14.1, 26 December 2026: a token saved less than a minute before the leave was taken still publishes. */
const PLAIN_WAY_LETS_A_SAVED_TOKEN_PUBLISH = true;
const RECITER = 400;
const MEMBER = 700;
const phones: Phone[] = [];
const join = async (pass: string): Promise<Phone> => {
  const phone = await Phone.join(pass);
  phones.push(phone);
  return phone;
};
afterEach(async () => {
  await Promise.all(phones.splice(0).map((phone) => phone.leave()));
});
// LiveKit's client keeps its own thread; the test program ends when the tests have.
after(() => void setTimeout(() => process.exit(process.exitCode ?? 0), 200));

/** A live in تلاوة: its reciter speaking, one listener, and one person of the stage whose pass is a listener's. */
async function aLive(what: string, carries?: Record<string, string>) {
  const room = aRoom(what);
  await makeRoom(room);
  const his = signed(claims(key(), room, "reciter", "recites", Math.floor(Date.now() / 1000), carries), key().secret);
  const reciter = await join(his);
  const listener = await join(passFor(room, "listener", false));
  const member = await join(passFor(room, "member", false));
  await reciter.speak(RECITER);
  const ids = { reciter: identity("reciter", room), listener: identity("listener", room), member: identity("member", room) };
  await until("the reciter is heard", () => listener.lastHeard(ids.reciter, RECITER) !== undefined);
  return { room, reciter, listener, member, ids };
}

test("in تلاوة the listener hears the reciter only, and a phone made to send sound is refused by the server", async () => {
  const { room, listener, member, ids } = await aLive("reciting");

  // A changed app: a bare socket with a listener's pass asks the server to take a microphone track.
  const bare = await askToPublish(passFor(room, "another", false));
  record("a publish without leave, asked on a bare socket", bare);
  assert.ok(bare.opened && bare.kinds.includes("join"), "a listener's pass does open the room");
  assert.equal(bare.reason, "NOT_ALLOWED", "the server's own answer");
  assert.equal(bare.published, false);

  // LiveKit's own client, asked to publish with a listener's pass.
  const began = now();
  await assert.rejects(member.speak(MEMBER), (error: Error) => {
    record("a publish without leave, through LiveKit's own client", String(error));
    return /NOT_ALLOWED/.test(String(error));
  });

  // Three seconds of what the listener hears: the reciter at the reciter's pitch, and nothing else.
  await sleep(3000);
  assert.deepEqual(listener.hears(began), { [ids.reciter]: [RECITER] });
  const inRoom = (await people(room)).body.participants as { identity: string; tracks?: unknown[] }[];
  assert.deepEqual(
    inRoom.filter((person) => (person.tracks ?? []).length > 0).map((person) => person.identity),
    [ids.reciter],
    "the server holds one track, the reciter's",
  );
});

test("a person given the microphone is heard, and leave taken away in the middle lands within a second", async () => {
  const { room, listener, member, ids } = await aLive("break");
  const given: number[] = [];
  const taken: number[] = [];
  const unpublished: number[] = [];
  for (let round = 0; round < 10; round += 1) {
    // The break: the service gives the stage's person the microphone, and the person opens it.
    const gave = await setLeave(room, ids.member, true);
    assert.equal(gave.status, 200, JSON.stringify(gave.body));
    listener.clearEar();
    const opened = now();
    await member.speakOnceGiven(MEMBER);
    await until("the member is heard", () => listener.firstHeard(ids.member, MEMBER) !== undefined);
    given.push(now() - opened);
    await sleep(400);
    assert.deepEqual(listener.hears(now() - 300), { [ids.reciter]: [RECITER], [ids.member]: [MEMBER] }, "in the break, exactly the open microphones");

    // Play: the service takes the leave away. The member's phone goes on sending; nobody asks it to stop.
    const asked = now();
    const took = await setLeave(room, ids.member, false);
    assert.equal(took.status, 200, JSON.stringify(took.body));
    await sleep(1500);
    const last = listener.lastHeard(ids.member, MEMBER)!;
    taken.push(Math.max(0, last - asked));
    const event = listener.events.findLast((e) => e.what === "unpublished" && e.who === ids.member);
    assert.ok(event && event.at >= asked, "the server took the track down");
    unpublished.push(event.at - asked);
    assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] }, "the reciter alone again");
    // And the phone that lost its leave cannot open the microphone again.
    await assert.rejects(member.speak(MEMBER), /NOT_ALLOWED/);
  }
  record("milliseconds from the service giving the microphone to the listener hearing the member", spread(given));
  record("milliseconds the member was still heard after the service took the leave away", spread(taken));
  record("milliseconds until the listener was told the track is gone", spread(unpublished));
  assert.ok(Math.max(...taken) < 1000, `the leave taken away lands within a second: ${JSON.stringify(spread(taken))}`);
});

test("a moderator's mute lands within a second, the person may open the microphone again, and nobody opens it for them", async () => {
  const { room, listener, member, ids } = await aLive("mute");
  await setLeave(room, ids.member, true);
  const publication = await member.speakOnceGiven(MEMBER);
  await until("the member is heard", () => listener.lastHeard(ids.member, MEMBER) !== undefined);
  const track = publication.sid!;
  const landed: number[] = [];
  for (let round = 0; round < 10; round += 1) {
    await sleep(500);
    const asked = now();
    const muted = await mute(room, ids.member, track, true);
    assert.equal(muted.status, 200, JSON.stringify(muted.body));
    await sleep(1500);
    landed.push(Math.max(0, listener.lastHeard(ids.member, MEMBER)! - asked));
    assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] });

    // The service cannot open a person's microphone: the server's own answer.
    const forced = await mute(room, ids.member, track, false);
    if (round === 0) record("the service asks the server to open a muted microphone", forced);
    assert.notEqual(forced.status, 200, "a microphone is not opened from outside");
    await sleep(300);
    assert.deepEqual(listener.hears(now() - 250), { [ids.reciter]: [RECITER] });

    // Its own person opens it again (live-rules.md: "a muted person can open the microphone again").
    listener.clearEar();
    member.openAgain();
    await until("the member is heard again", () => listener.firstHeard(ids.member, MEMBER) !== undefined, 3000);
  }
  record("milliseconds a muted person was still heard after the mute was asked", spread(landed));
  assert.ok(Math.max(...landed) < 1000, `a mute lands within a second: ${JSON.stringify(spread(landed))}`);
});

test("a removed person is out within a second and the old pass no longer opens the room", async () => {
  const { room, listener, ids } = await aLive("removal");
  const pass = passFor(room, "speaker", false);
  const speaker = await join(pass);
  const who = identity("speaker", room);
  await setLeave(room, who, true);
  await speaker.speakOnceGiven(MEMBER);
  await until("the speaker is heard", () => listener.lastHeard(who, MEMBER) !== undefined);
  await sleep(300);
  const asked = now();
  assert.equal((await remove(room, who, REMOVED_AHEAD_S)).status, 200);
  // One the service gave them in that same moment, before it had kept that they are removed, is refused as well.
  assert.equal((await askToPublish(passFor(room, "speaker", false))).status, 401);
  await sleep(1500);
  const still = Math.max(0, listener.lastHeard(who, MEMBER)! - asked);
  record("milliseconds a removed person was still heard", Math.round(still));
  assert.ok(still < 1000);
  assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] });

  // The same pass, still inside its ten minutes, asked again by a bare socket and by LiveKit's client.
  const again = await askToPublish(pass);
  record("a removed person's pass, used again", again);
  assert.equal(again.opened, false, "the pass no longer opens the room");
  assert.equal(again.status, 401);
  await assert.rejects(Phone.join(pass));
  // A pass made after the removal would open it: who is given one is the rules' `voiceRefusal`, not the server's.
});

test("leave taken away is not kept in a token the phone saved", async () => {
  const { room, ids } = await aLive("saved-token");
  // A changed app on the stage, with a listener's pass. In the break the service gives it the microphone.
  const pass = passFor(room, "cheat", false);
  const who = identity("cheat", room);
  const app = await ChangedApp.join(pass);
  assert.equal((await setLeave(room, who, true)).status, 200);
  await until("the server hands it a token that may publish", () => app.tokens.some((token) => read(token).video.canPublish === true));
  const saved = app.tokens.findLast((token) => read(token).video.canPublish === true)!;
  record("the token the server hands a person given the microphone", { livesSeconds: read(saved).exp - read(saved).nbf, grant: read(saved).video });

  // Play, the plain way: the leave is taken with UpdateParticipant, and the app leaves and comes back with what it saved.
  await sleep(1100);
  assert.equal((await setLeave(room, who, false)).status, 200);
  app.close();
  await sleep(300);
  const back = await ChangedApp.join(saved);
  const plain = { ...(await back.askToPublish()) };
  back.close();
  record("the saved token, after the leave was taken with UpdateParticipant alone", { opened: plain.opened, status: plain.status, reason: plain.reason, published: plain.published });

  // Play, so that it holds: the person is put out and every token of the server's own up to this second is refused.
  assert.equal((await remove(room, who)).status, 200);
  assert.ok(app.tokens.includes(saved));
  for (const old of app.tokens) {
    const tried = await askToPublish(old, "MICROPHONE", 300);
    assert.equal(tried.opened, false, "no token from before opens the room");
    assert.equal(tried.status, 401);
  }
  // What the service gives them is a listener's pass: it opens the room at once and may not publish. So does the one
  // they came with, where it was made a moment before.
  const fresh = await askToPublish(passFor(room, "cheat", false));
  assert.ok(fresh.opened);
  assert.equal(fresh.reason, "NOT_ALLOWED");
  const first = await askToPublish(pass);
  assert.ok(first.opened ? first.reason === "NOT_ALLOWED" : first.status === 401);
  const withTracks = ((await people(room)).body.participants as { identity: string; tracks?: unknown[] }[])
    .filter((person) => (person.tracks ?? []).length > 0)
    .map((person) => person.identity);
  assert.deepEqual(withTracks, [ids.reciter]);
  // What the plain way let through is written down as it was seen, so that a change in the server shows here.
  assert.equal(plain.published, PLAIN_WAY_LETS_A_SAVED_TOKEN_PUBLISH, "see docs/research/voice-server.md, question 2");
});

test("whoever is let down from speaking is back at once and hears the reciter, at any moment of a second", async () => {
  const { room, listener, ids } = await aLive("let-down");
  const back: number[] = [];
  const who = ids.member;
  for (let round = 0; round < 8; round += 1) {
    // The second in which their leave is taken is what the voice server counts by, so the rounds fall across it.
    await sleep((1000 - (Date.now() % 1000) + round * 125) % 1000);
    const asked = now();
    assert.equal((await remove(room, who)).status, 200);
    const phone = await join(passFor(room, "member", false));
    await until("the reciter is heard again", () => phone.lastHeard(ids.reciter, RECITER) !== undefined, 3000);
    back.push(now() - asked);
  }
  record("milliseconds until whoever was let down heard the reciter again, their pass there at once", spread(back));
  assert.ok(Math.max(...back) < 1000, `back within the second that is refused: ${JSON.stringify(spread(back))}`);
  assert.deepEqual(listener.hears(now() - 400), { [ids.reciter]: [RECITER] });
});

test("a pass opens its own room for its own time, and nothing else", async () => {
  const room = aRoom("passes");
  await makeRoom(room);
  const nowS = Math.floor(Date.now() / 1000);
  const tries: [string, string, number | "opens"][] = [
    ["a listener's pass", passFor(room, "a", false), "opens"],
    // The server allows a clock a minute's difference, so a pass opens the room for up to a minute past its end.
    ["a pass a few seconds past its ten minutes", passFor(room, "b2", false, nowS - 605), "opens"],
    ["a pass past its ten minutes", passFor(room, "b", false, nowS - 600 - 90), 401],
    ["a pass signed with another secret", passFor(room, "c", false, nowS, { name: key().name, secret: "0".repeat(64) } satisfies VoiceKey), 401],
    ["a pass under a key the server does not hold", passFor(room, "d", false, nowS, { name: "another", secret: key().secret }), 401],
    ["a pass for a room nobody made", passFor(`${room}-never-made`, "e", false), 404],
  ];
  for (const [what, pass, expected] of tries) {
    const answer = await askToPublish(pass, "MICROPHONE", 300);
    record(what, answer.opened ? "opens" : { status: answer.status, words: answer.message });
    if (expected === "opens") assert.ok(answer.opened, what);
    else assert.equal(answer.status, expected, what);
  }

  // A pass is not a key to the server's own API: no phone gives itself leave, lists the room or makes one.
  const listeners = passFor(room, "a", false);
  const who = identity("a", room);
  const phone = await join(listeners);
  for (const [method, body] of [
    ["UpdateParticipant", { room, identity: who, permission: { can_publish: true, can_subscribe: true } }],
    ["ListParticipants", { room }],
    ["MutePublishedTrack", { room, identity: who, track_sid: "TR_any", muted: false }],
    ["RemoveParticipant", { room, identity: who }],
    ["CreateRoom", { name: `${room}-mine` }],
    ["SendData", { room, data: "e30=", kind: "RELIABLE" }],
    ["UpdateRoomMetadata", { room, metadata: "{}" }],
  ] as [string, Record<string, unknown>][]) {
    const answer = await asService(method, body, {}, "RoomService", listeners);
    assert.ok(answer.status === 401 || answer.status === 403, `${method} with a phone's pass: ${answer.status}`);
    if (method === "UpdateParticipant") record("a phone asks the server's API for leave to speak, with its own pass", answer);
  }
  const still = (await people(room)).body.participants as { identity: string; permission: { can_publish: boolean } }[];
  assert.equal(still.find((person) => person.identity === who)?.permission.can_publish, false);
  await phone.leave();
});

test("who the reciter is his pass alone says: no phone can say it of itself, and of him the room is told three words of the place and nothing else", async () => {
  const place = { portion: "Surah 67", set: "8 67:5 reciting 214" };
  const { room, listener, member, ids } = await aLive("the-reciter", place);
  // The program on the Mac, which hears nobody but whom this names (server/src/ear/who.ts).
  const program = new VoiceServer(`http://127.0.0.1:${PORT}`, key(), Date.now);
  const reciters = async () => (await program.people(room))!.filter(({ recites }) => recites).map(({ name }) => name);
  assert.deepEqual(await reciters(), [ids.reciter]);

  // The third is the Mac's, with the voice server's key: the ayah it heard.
  const heard = "8 67:6 Following 41";
  const ITS_OWN = { set: "9 2:255 reciting 999", heard: "9 2:255 Following 99" };
  assert.ok(await program.write(room, ids.reciter, "heard", heard));

  // What everyone in the room is handed of each of the others. What begins with `lk.` the server says by itself.
  await until("the listener is told of both", () => listener.room.remoteParticipants.size === 2, 15_000);
  const isTold = () => [...listener.room.remoteParticipants.values()].map(({ identity: who, name, metadata, attributes }) => {
    const own = Object.entries(attributes).filter(([one]) => !one.startsWith("lk."));
    return { who, name, metadata, more: Object.fromEntries(own) };
  });
  await until("the listener is told of the ayah", () => isTold().some(({ more }) => more.heard === heard));
  record("what the room is told of the reciter and of a listener", isTold());
  const told = isTold();
  assert.deepEqual(told.sort((a, b) => a.metadata.length - b.metadata.length), [
    { who: ids.member, name: "", metadata: "", more: {} },
    { who: ids.reciter, name: "", metadata: SAID_OF_HIM, more: { ...place, heard } },
  ]);

  // A person of the stage who was given the leave to speak, by the program's own order, through LiveKit's own client.
  assert.ok(await program.carryOut({ kind: "GiveLeave", room, who: ids.member, word: null, place: null, at: Date.now() }));
  await member.speakOnceGiven(MEMBER);
  await member.room.localParticipant!.updateMetadata(SAID_OF_HIM).catch(() => {});
  await member.room.localParticipant!.setAttributes(ITS_OWN).catch(() => {});
  // A changed app, by either way there is: once it is in, and as it joins.
  const cheats = passFor(room, "cheat", false);
  const cheat = await ChangedApp.join(cheats);
  assert.equal((await cheat.askToBeCalled(SAID_OF_HIM)).reason, "NOT_ALLOWED");
  cheat.close();
  const joining = (await ChangedApp.join(cheats, SAID_OF_HIM)).answer;
  record("a phone that says as it joins that it is the reciter", { status: joining.status, words: joining.message });
  assert.deepEqual([joining.opened, joining.status], [false, 401]);
  const carrying = (await ChangedApp.join(cheats, ITS_OWN)).answer;
  record("a phone that joins with a place of its own", { status: carrying.status, words: carrying.message });
  assert.deepEqual([carrying.opened, carrying.status], [false, 401]);
  await sleep(500);
  assert.deepEqual(await reciters(), [ids.reciter]);
  const words = Object.fromEntries((await program.people(room))!.map((one) => [one.name, one.words]));
  assert.deepEqual(Object.keys(words[ids.member]).filter((one) => !one.startsWith("lk.")), [], "nor can a phone write one of the three on itself");
  assert.equal(words[ids.reciter].heard, heard);

  // Only the pass stands between: the same two asks go through with one that allows them, which the service never makes.
  const made = claims(key(), room, "allowed", "listens", Math.floor(Date.now() / 1000)) as { video: object };
  const allows = signed({ ...made, video: { ...made.video, canUpdateOwnMetadata: true } }, key().secret);
  for (const says of [SAID_OF_HIM, null]) {
    const allowed = await ChangedApp.join(allows, says);
    if (says === null) assert.equal((await allowed.askToBeCalled(SAID_OF_HIM)).reason, "OK");
    await sleep(300);
    assert.deepEqual((await reciters()).sort(), [ids.reciter, identity("allowed", room)].sort());
    allowed.close();
    await remove(room, identity("allowed", room), null);
  }
});

test("voice only: the reciter's pass publishes the microphone and no other source, and no phone sends data", async () => {
  const { room, reciter, listener } = await aLive("voice-only");
  for (const source of ["CAMERA", "SCREEN_SHARE_AUDIO"] as const) {
    const answer = await askToPublish(passFor(room, "reciter-again", true), source);
    record(`the reciter's pass asks to publish ${source}`, { reason: answer.reason, published: answer.published });
    assert.equal(answer.reason, "NOT_ALLOWED");
    assert.equal(answer.published, false);
  }
  await assert.rejects(reciter.speak(1000, TrackSource.SOURCE_SCREENSHARE_AUDIO), /NOT_ALLOWED/);
  // Data from a phone: the pass says no (`canPublishData: false`), for the reciter's too.
  const before = listener.told.length;
  await reciter.room.localParticipant!.publishData(new TextEncoder().encode("{}"), { reliable: true, topic: "live" }).catch(() => {});
  await sleep(700);
  assert.equal(listener.told.length, before, "nothing a phone sends as data reaches another phone");
});

test("the sound's delay and the time to join, between this Mac's own programs", async () => {
  const room = aRoom("delay");
  await makeRoom(room);
  const reciter = await join(passFor(room, "reciter", true));
  const listener = await join(passFor(room, "listener", false));
  const who = identity("reciter", room);
  await reciter.speak(0);
  await sleep(1000);
  const delays: number[] = [];
  for (let round = 0; round < 20; round += 1) {
    reciter.tone(0);
    // Silence until nothing of the last tone is on its way.
    await sleep(300);
    await until("silence", () => now() - (listener.lastHeard(who, RECITER) ?? 0) > 400);
    listener.clearEar();
    reciter.tone(RECITER);
    await until("the tone", () => listener.firstHeard(who, RECITER) !== undefined);
    delays.push(listener.firstHeard(who, RECITER)! - reciter.pitchSince);
  }
  record("milliseconds from a tone handed to the speaker's client to the listener's client giving it", spread(delays));
  const joins: number[] = [];
  for (let round = 0; round < 20; round += 1) {
    const phone = await Phone.join(passFor(room, `joiner-${round}`, false));
    const heardIn = await until("the newcomer hears the reciter", () => phone.lastHeard(who, RECITER) !== undefined);
    joins.push(phone.joinMs + heardIn);
    await phone.leave();
  }
  record("milliseconds from asking to join to hearing the reciter", spread(joins));
  assert.ok(Math.max(...joins) < 3000, "joining takes under three seconds");
});
