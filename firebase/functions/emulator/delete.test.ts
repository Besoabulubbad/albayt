/**
 * An account deleted, with nothing left (part 4, step 8; ADR 0054's confirmation). The test makes a person with
 * everything a person can have, deletes the account, and then reads the whole of both emulators.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { type Person, Wire, address, call, change, did, empty, everything, look, member, personal, put } from "./world.ts";
import { refusal, renew, signInKept } from "./world.ts";

const wire = new Wire();
let top: Person;

before(async () => {
  await empty();
  await wire.open();
  await put("private/owners", { top: "delete-top@example.com", others: ["delete-owner@example.com"] });
  top = await member({ email: "delete-top@example.com" });
});

after(async () => {
  await wire.close();
  await empty();
});

interface Full {
  person: Person;
  number: string;
  /** Everything that is this person's and nobody else's: if any of it is read anywhere afterwards, it was left. */
  theirs: string[];
}

/** A person with everything a person can have. */
async function someoneWithEverything(tag: string): Promise<Full> {
  const person = await member({ fullName: `Whole Person ${tag}` });
  const number = ((await look(`accounts/${person.id}`)) as { number: string }).number;
  const name = `اسم ${tag}`;
  personal(name);
  await did("account", person.token, { ask: "name", name });
  await did("account", person.token, { ask: "picture", picture: 7 });
  const phones = [address(), address()];
  for (const fid of phones) await did("account", person.token, { ask: "phone", address: fid });
  // A role given, used and taken, so that the record names them as the one who gave and the one who was given.
  const other = await member();
  await did("house", top.token, { ask: "give", of: person.id, to: "SeniorModerator" });
  await did("house", person.token, { ask: "give", of: other.id, to: "Reciter" });
  await did("house", top.token, { ask: "give", of: person.id, to: "Member" });
  // A request with a conversation, both sides.
  const said = [`طلب ${tag}`, `سطر ${tag}`];
  await did("house", person.token, { ask: "request", step: "Start", form: { what: said[0] } });
  await did("house", person.token, { ask: "request", step: "Send" });
  await did("house", person.token, { ask: "request", step: "Write", text: said[1] });
  await did("house", top.token, { ask: "request", step: "Write", person: person.id, text: "ردّ" });
  // A part opened for them by name; what a later version keeps under an account; a live they set and never began.
  await did("house", top.token, { ask: "setPart", part: "furqan", access: "Chosen", people: [person.id, other.id] });
  // And one opened for them by their own switch (O4), which the record names them in.
  await did("house", top.token, { ask: "setPart", part: "diyaa", access: "Closed" });
  await did("house", top.token, { ask: "partFor", part: "diyaa", person: person.id, open: true });
  await put(`accounts/${person.id}/blocked/${other.id}`, { since: 1 });
  await put(`accounts/${person.id}/questions/q1`, { ayah: "2:255", subject: "s" });
  await put(`accounts/${person.id}/questions/q1/more/deep`, { x: 1 });
  await put(`plans/set-by-${tag}`, { id: `set-by-${tag}`, title: "x", phase: "Scheduled", at: 1, reciter: person.id, zone: "Asia/Amman" });
  await put(`plans/set-by-${tag}/reminded/${other.id}`, { at: 1 });
  // A reminder of their own, of a live someone else set; and "tell me of every live".
  await put(`plans/another-${tag}`, { id: `another-${tag}`, title: "y", phase: "Scheduled", at: 1, reciter: other.id, zone: "UTC" });
  await put(`plans/another-${tag}/reminded/${person.id}`, { at: 1 });
  await did("house", person.token, { ask: "everyLive", on: true });
  wire.take();
  return { person, number, theirs: [person.id, person.sub, person.email, person.fullName, name, ...phones, ...said] };
}

/** Reads the whole of both emulators for anything of the person. */
async function nothingIsLeft(full: Full): Promise<void> {
  const { person, number, theirs } = full;
  assert.equal(await signInKept(person.id), null, "the sign-in is gone");
  assert.equal(await renew(person), null, "and cannot be renewed");
  const all = await everything();
  for (const [path, fields] of all) {
    const text = `${path} ${JSON.stringify(fields)}`;
    for (const each of theirs) assert.ok(!text.includes(each), `${path} still holds something of the person`);
    if (path !== `numbers/${number}`) assert.ok(!text.includes(number), `${path} still holds their number`);
  }
  // What remains, and names nobody: the number, taken; the record's lines, with the mark in the person's place.
  assert.deepEqual(all.get(`numbers/${number}`), {}, "the number is taken and belongs to nobody");
  const lines = [...all.entries()].filter(([path]) => path.startsWith("record/")).map(([, line]) => line);
  assert.ok(lines.some((line) => line.by === "(deleted)" && line.to === "Reciter"), "the line of what they gave stays");
  assert.ok(lines.some((line) => line.of === "(deleted)" && line.to === "SeniorModerator"), "the line of what they were given stays");
  assert.ok(lines.some((line) => line.of === "(deleted)" && line.to === "Member" && line.quiet === true));
}

test("deleting an account leaves nothing behind: every collection of the database and the sign-ins are read", async (t) => {
  const full = await someoneWithEverything("one");
  const before = await everything();
  const held = [...before.entries()].filter(([path, fields]) => `${path} ${JSON.stringify(fields)}`.includes(full.person.id));
  assert.ok(held.length >= 12, `before deletion ${held.length} documents hold the person`);

  assert.deepEqual(await did("account", full.person.token, { ask: "delete" }), {});
  await nothingIsLeft(full);
  assert.deepEqual(wire.take(), [], "nobody is told");
  t.diagnostic(`before: ${held.length} of ${before.size} documents held the person; after: none of ${(await everything()).size}`);

  // The record as an owner reads it: the lines stand, without the name.
  const record = (await did("house", top.token, { ask: "record" })).lines as Record<string, unknown>[];
  const theirs = record.filter((line) => line.by === "(deleted)" || line.of === "(deleted)");
  assert.equal(theirs.length, 3);
  for (const line of theirs) assert.equal(line.by === "(deleted)" ? line.byName : line.ofName, null);
  // The record's lines about a part stand too, without the person: the switch turned for them names nobody now.
  const parts = (await did("house", top.token, { ask: "record" })).parts as Record<string, unknown>[];
  const switched = parts.filter((line) => line.of === "(deleted)");
  assert.equal(switched.length, 1);
  assert.deepEqual([switched[0].part, switched[0].step, switched[0].ofName], ["diyaa", "OpenedForOne", null]);
  assert.deepEqual(((await look("private/parts")) as { chosen: Record<string, string[]> }).chosen.diyaa, []);
  // The part's list lost one name and kept the other.
  assert.equal(((await look("private/parts")) as { chosen: Record<string, string[]> }).chosen.furqan.length, 1);
});

test("an old token gets nothing once its account is deleted", async () => {
  const full = await someoneWithEverything("two");
  const old = full.person.token;
  await did("account", old, { ask: "delete" });
  const gone = { message: "NoAccount", status: "UNAUTHENTICATED" };
  for (const data of [{ ask: "enter" }, { ask: "name", name: "عائد" }, { ask: "phone", address: "fid-aaaaaaaa" }, { ask: "delete" }]) {
    assert.deepEqual((await call("account", old, data)).error, gone, JSON.stringify(data));
  }
  for (const data of [{ ask: "browse" }, { ask: "give", of: top.id, to: "Member" }, { ask: "request", step: "Start" }]) {
    assert.deepEqual((await call("house", old, data)).error, gone, JSON.stringify(data));
  }
  assert.deepEqual((await call("voicePass", old, { ask: "live", live: "any", phone: "any" })).error, gone);
  // Nothing was made again by asking.
  await nothingIsLeft(full);
});

test("a deletion stopped after any of its seven steps finishes when it is asked again", async () => {
  for (let stopAfter = 0; stopAfter <= 6; stopAfter += 1) {
    const full = await someoneWithEverything(`stopped-${stopAfter}`);
    const stopped = await did("account", full.person.token, { ask: "delete", trial: { stopAfter } });
    assert.deepEqual(stopped, { stopped: stopAfter });
    assert.ok(await signInKept(full.person.id), "a deletion cut short has not taken the sign-in");
    assert.deepEqual(await did("account", full.person.token, { ask: "delete" }), {}, `after ${stopAfter} steps`);
    await nothingIsLeft(full);
  }
});

test("an owner's account is not deleted from the app, and a visitor has none to delete", async () => {
  const owner = await member({ email: "delete-owner@example.com" });
  for (const each of [owner, top]) {
    const before = await everything();
    assert.equal(await refusal("account", each.token, { ask: "delete" }), "AnOwnerStays");
    assert.deepEqual(await everything(), before, "a refusal changes nothing");
    assert.ok(await signInKept(each.id));
  }
  assert.deepEqual((await call("account", null, { ask: "delete" })).error, { message: "NeedsAccount", status: "UNAUTHENTICATED" });
  // Ownership given up first, then the account goes like any other.
  await did("house", top.token, { ask: "give", of: owner.id, to: "Member" });
  assert.deepEqual(await did("account", owner.token, { ask: "delete" }), {});
  assert.equal(await signInKept(owner.id), null);
});

test("a number is not given again after its account is deleted", async () => {
  const first = await member();
  const number = ((await look(`accounts/${first.id}`)) as { number: string }).number;
  await did("account", first.token, { ask: "delete" });
  const next = await (await import("./world.ts")).signIn();
  const made = await did("account", next.token, { ask: "enter", trial: { draws: [Number(number), 27182818] } });
  assert.equal((made.account as { number: string }).number, "27182818");
  assert.deepEqual(await look(`numbers/${number}`), {});
  await change(`accounts/${next.id}`, { name: null });
});
