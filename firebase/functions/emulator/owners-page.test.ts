/**
 * What is left of the owner's page, from outside (O4's «مفتوح له», O6 to O8): one person's switch on a part, the
 * people a part is open for, the record's lines about a part, the question subjects, and the announcement line.
 * The oracle of every row is `:core:live` itself: the same built package the functions import, asked here directly.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { type Kind, type Person, KINDS, Wire, call, cast, did, empty, look, member, phoneReads, refusal, remove } from "./world.ts";

let people: Record<Kind, Person | null>;
const SIGNED_IN = KINDS.filter((kind) => kind !== "Visitor");
const person = (kind: Kind): Person => people[kind] as Person;

type Part = { access: string; people: string[] };
type Line = { by: string; part: string; step: string; of: string | null; at: number; byName: unknown; ofName: unknown };

const partsRead = async (as: string): Promise<Record<string, Part>> =>
  (await did("house", as, { ask: "parts" })).parts as Record<string, Part>;
const partLines = async (as: string): Promise<Line[]> => (await did("house", as, { ask: "record" })).parts as Line[];
const openFor = async (as: string): Promise<unknown> => (await did("house", as, { ask: "open" })).open;
const lineFor = async (as: string): Promise<unknown> => (await did("house", as, { ask: "open" })).line;

before(async () => {
  await empty();
  people = await cast();
});

after(async () => {
  await empty();
});

test("what an owner sets is given to the roles the rules name, and to no other", async () => {
  const someone = person("Member").id;
  const read = (await did("house", person("Owner").token, { ask: "settings" })).subjects;
  const asks: [string, Record<string, unknown>][] = [
    ["ReadParts", { ask: "chosen", part: "study" }],
    ["SetPart", { ask: "partFor", part: "furqan", person: someone, open: false }],
    ["ReadSubjects", { ask: "settings" }],
    ["SetSubjects", { ask: "setSubjects", read, to: read }],
    ["SetAnnouncement", { ask: "setAnnouncement", text: "", shown: false }],
  ];
  for (const kind of SIGNED_IN) {
    for (const [ask, data] of asks) {
      const oracle = rules.houseRefusal(kind, ask) ?? null;
      const called = await call("house", person(kind).token, data);
      const what = `${kind} asks ${JSON.stringify(data)}`;
      if (oracle === null) assert.ok(called.result?.done, `${what}: ${JSON.stringify(called)}`);
      else assert.equal(called.result?.refused, oracle, what);
    }
  }
  for (const [, data] of asks) assert.equal((await call("house", null, data)).error?.message, "NeedsAccount");
  // No phone reads what the owner sets from the database, in any role: it is asked of the function.
  for (const kind of SIGNED_IN) {
    for (const path of ["house/subjects", "house/announcement", "private/parts"]) {
      assert.equal(await phoneReads(path, person(kind).token), 403, `${kind} reads ${path}`);
    }
  }
});

test("one person's switch opens a part for them and for no other, and each change is a line of the record", async () => {
  const owner = person("Owner");
  const [named, other] = [person("Member"), person("Reciter")];
  await remove("house/parts");
  await remove("private/parts");
  const before = (await partLines(owner.token)).length;
  // Open for everyone, there is nothing to choose for one person.
  assert.equal(await refusal("house", owner.token, { ask: "partFor", part: "study", person: named.id, open: true }), "OpenForEveryone");
  // On a closed part the switch opens it for that person alone.
  await did("house", owner.token, { ask: "partFor", part: "furqan", person: named.id, open: true });
  assert.deepEqual((await partsRead(owner.token)).furqan, { access: "Chosen", people: [named.id] });
  assert.deepEqual(await openFor(named.token), ["furqan", "study"]);
  assert.deepEqual(await openFor(other.token), ["study"]);
  await did("house", owner.token, { ask: "partFor", part: "furqan", person: other.id, open: true });
  assert.deepEqual(await openFor(other.token), ["furqan", "study"]);
  assert.deepEqual(((await look(`accounts/${other.id}`)) as { open: string[] }).open, ["furqan"]);
  const chosen = (await did("house", owner.token, { ask: "chosen", part: "furqan" })).people as { id: string; email?: string }[];
  assert.deepEqual(chosen.map((row) => row.id).sort(), [named.id, other.id].sort());
  assert.ok(chosen.every((row) => "email" in row), "an owner is shown a person as an owner sees them");
  // What is so already is done, and writes nothing.
  const written = (await partLines(owner.token)).length;
  await did("house", owner.token, { ask: "partFor", part: "furqan", person: other.id, open: true });
  await did("house", owner.token, { ask: "partFor", part: "diyaa", person: other.id, open: false });
  await did("house", owner.token, { ask: "setPart", part: "study", access: "Everyone" });
  assert.equal((await partLines(owner.token)).length, written);
  // One switch off leaves the other person as they were; the last one off leaves a part for nobody named.
  await did("house", owner.token, { ask: "partFor", part: "furqan", person: named.id, open: false });
  assert.deepEqual(await openFor(named.token), ["study"]);
  assert.deepEqual(await openFor(other.token), ["furqan", "study"]);
  await did("house", owner.token, { ask: "partFor", part: "furqan", person: other.id, open: false });
  assert.deepEqual((await partsRead(owner.token)).furqan, { access: "Chosen", people: [] });
  assert.deepEqual((await did("house", owner.token, { ask: "chosen", part: "furqan" })).people, []);
  await did("house", owner.token, { ask: "setPart", part: "furqan", access: "Closed" });
  // The record: newest first, who did what for whom, and no line of a part among the lines of roles.
  const lines = (await partLines(owner.token)).slice(0, -before || undefined);
  assert.deepEqual(
    lines.map((line) => [line.part, line.step, line.of]),
    [
      ["furqan", "Closed", null],
      ["furqan", "ClosedForOne", other.id],
      ["furqan", "ClosedForOne", named.id],
      ["furqan", "OpenedForOne", other.id],
      ["furqan", "OpenedForOne", named.id],
    ],
  );
  assert.ok(lines.every((line) => line.by === owner.id));
  const roles = (await did("house", owner.token, { ask: "record" })).lines as Record<string, unknown>[];
  assert.ok(roles.every((line) => !("part" in line) && "from" in line), "an older app reads the record it knows");
  // Refused, each with the rules' reason.
  const ask = (data: Record<string, unknown>) => refusal("house", owner.token, data);
  assert.equal(await ask({ ask: "partFor", part: "no-such", person: named.id, open: true }), "NoSuchPart");
  assert.equal(await ask({ ask: "partFor", part: "furqan", person: "nobody-at-all", open: true }), "NoSuchPerson");
  assert.equal(await ask({ ask: "chosen", part: "no-such" }), "NoSuchPart");
  for (const data of [{ part: 1, person: named.id, open: true }, { part: "furqan", person: "a/b", open: true }, { part: "furqan", person: named.id }]) {
    assert.equal((await call("house", owner.token, { ask: "partFor", ...data })).error?.status, "INVALID_ARGUMENT");
  }
});

test("three hundred random asks of two parts among three people: what is open is what the rules would have opened", async (t) => {
  const owner = person("TopOwner");
  const three = await Promise.all([member(), member(), member()]);
  const ids = three.map((each) => each.id);
  await remove("house/parts");
  await remove("private/parts");
  let seed = 20261227;
  const random = (below: number): number => {
    seed = (seed * 1664525 + 1013904223) % 4294967296;
    return Math.floor((seed / 4294967296) * below);
  };
  const model: Record<string, Part> = { diyaa: { access: "Closed", people: [] }, furqan: { access: "Closed", people: [] } };
  const states = ["Closed", "Chosen", "Everyone"];
  let changed = 0;
  let same = 0;
  let refused = 0;
  for (let step = 0; step < 300; step += 1) {
    const part = random(2) === 0 ? "diyaa" : "furqan";
    const whole = random(3) === 0;
    const who = random(4) === 3 ? "nobody-at-all" : ids[random(3)];
    const access = states[random(3)];
    const named = access === "Chosen" ? ids.filter(() => random(2) === 0) : [];
    const ask = whole ? { to: { access, people: named } } : { person: who, open: random(2) === 0 };
    const accounts = (whole ? named : "open" in ask && ask.open ? [who] : []).filter((id) => ids.includes(id));
    const oracle = JSON.parse(
      rules.changePart(owner.id, "TopOwner", part, JSON.stringify(model[part]), JSON.stringify(ask), 1, accounts),
    ) as { refused?: string; same?: boolean; access?: Part };
    const data = whole ? { ask: "setPart", part, access, people: named } : { ask: "partFor", part, ...ask };
    const called = await call("house", owner.token, data);
    const what = `${JSON.stringify(data)} of ${JSON.stringify(model[part])}`;
    if (oracle.refused !== undefined) {
      assert.equal(called.result?.refused, oracle.refused, what);
      refused += 1;
    } else {
      assert.ok(called.result?.done, `${what}: ${JSON.stringify(called)}`);
      if (oracle.access !== undefined) {
        model[part] = oracle.access;
        changed += 1;
      } else same += 1;
    }
    if (step % 20 !== 19) continue;
    // The database says what the model says: for the owner who reads the parts, and for each person asking of themselves.
    const kept = await partsRead(owner.token);
    for (const name of ["diyaa", "furqan"]) {
      assert.equal(kept[name].access, model[name].access, what);
      if (model[name].access === "Chosen") assert.deepEqual([...kept[name].people].sort(), [...model[name].people].sort(), what);
    }
    for (const each of three) {
      const expected = ["diyaa", "furqan"].filter(
        (name) => model[name].access === "Everyone" || (model[name].access === "Chosen" && model[name].people.includes(each.id)),
      );
      assert.deepEqual(await openFor(each.token), [...expected, "study"].sort(), what);
    }
  }
  assert.ok(changed > 50 && same > 10 && refused > 10, `${changed} changed, ${same} the same, ${refused} refused`);
  t.diagnostic(`300 asks: ${changed} changed a part, ${same} were so already, ${refused} refused with the rules' reason`);
  for (const name of ["diyaa", "furqan"]) await did("house", owner.token, { ask: "setPart", part: name, access: "Closed" });
});

test("the question subjects are an owner's to set, two to six, and nothing is written over another's change", async () => {
  const [owner, top] = [person("Owner"), person("TopOwner")];
  type Subject = { id: string | null; name: string; about: string };
  await remove("house/subjects");
  const read = (await did("house", owner.token, { ask: "settings" })).subjects as Subject[];
  // The board's four, without the one that is the owner's to say (the map of stage 5, point 26).
  assert.deepEqual(read.map((one) => one.name), ["شرح كلمات", "آيات متصلة", "التلاوة"]);
  const added = (await did("house", owner.token, { ask: "setSubjects", read, to: [...read, { id: null, name: "  تدبّر ", about: " في  المعنى " }] }))
    .subjects as Subject[];
  assert.deepEqual(added.slice(0, 3), read);
  assert.deepEqual([added[3].name, added[3].about], ["تدبّر", "في المعنى"]);
  assert.ok(typeof added[3].id === "string" && !read.some((one) => one.id === added[3].id));
  assert.deepEqual((await did("house", top.token, { ask: "settings" })).subjects, added, "every owner reads them");
  // Renamed and reordered, a subject keeps its id.
  const moved = [...added].reverse().map((one, index) => (index === 0 ? { ...one, name: "تدبّر الآية" } : one));
  const now = (await did("house", top.token, { ask: "setSubjects", read: added, to: moved })).subjects as Subject[];
  assert.deepEqual(now.map((one) => one.id), [...added].reverse().map((one) => one.id));
  assert.equal(now[0].name, "تدبّر الآية");
  // The first owner's page still shows the list before: nothing of the other's change is written over.
  assert.equal(await refusal("house", owner.token, { ask: "setSubjects", read: added, to: read }), "ChangedElsewhere");
  // Every list the rules refuse is refused with their reason, and changes nothing.
  const lists: Subject[][] = [
    now.slice(0, 1),
    [...now, ...[1, 2, 3, 4].map((n) => ({ id: null, name: `موضوع ${n}`, about: "" }))],
    [...now, { id: null, name: " ", about: "" }],
    [...now, { id: null, name: "س".repeat(25), about: "" }],
    [...now, { id: null, name: "جديد", about: "س".repeat(49) }],
    [...now, { id: null, name: now[0].name, about: "" }],
    [...now, now[0]],
    [...now, { id: "no-such-subject", name: "غريب", about: "" }],
  ];
  const reasons = new Set<string>();
  for (const to of lists) {
    const oracle = rules.subjectsRefusal("Owner", JSON.stringify(now), JSON.stringify(now), JSON.stringify(to));
    assert.ok(oracle, JSON.stringify(to));
    assert.equal(await refusal("house", top.token, { ask: "setSubjects", read: now, to }), oracle, JSON.stringify(to));
    reasons.add(oracle);
  }
  assert.deepEqual([...reasons].sort(), ["AboutTooLong", "NameMissing", "NameTooLong", "NotTheSubjects", "SameNameTwice", "TooFew", "TooMany"]);
  assert.deepEqual((await did("house", top.token, { ask: "settings" })).subjects, now);
  // Removed, down to two.
  const two = (await did("house", top.token, { ask: "setSubjects", read: now, to: now.slice(0, 2) })).subjects;
  assert.deepEqual(two, now.slice(0, 2));
  // What is not a list of subjects is no request at all.
  for (const bad of [{ read: "x", to: [] }, { read: two, to: [{ id: null, name: 1, about: "" }] }, { read: [{ id: null, name: "a", about: "" }], to: two }]) {
    assert.equal((await call("house", top.token, { ask: "setSubjects", ...bad })).error?.status, "INVALID_ARGUMENT");
  }
});

test("the announcement line is an owner's to write, and others are shown it only while it is on", async () => {
  const owner = person("Owner");
  const reader = person("Member");
  await remove("house/announcement");
  assert.equal(await lineFor(reader.token), null);
  assert.deepEqual((await did("house", owner.token, { ask: "settings" })).announcement, { text: "", shown: false, told: false, last: null });
  const written = (await did("house", owner.token, { ask: "setAnnouncement", text: "  بث جديد غدًا\nبعد الفجر ", shown: true })).announcement;
  assert.deepEqual(written, { text: "بث جديد غدًا بعد الفجر", shown: true, told: false, last: null });
  for (const kind of SIGNED_IN) assert.equal(await lineFor(person(kind).token), "بث جديد غدًا بعد الفجر", kind);
  // Hidden, it keeps its words for the owner, and nobody is shown it.
  await did("house", owner.token, { ask: "setAnnouncement", text: "بث جديد غدًا بعد الفجر", shown: false });
  assert.equal(await lineFor(reader.token), null);
  assert.ok(!JSON.stringify(await call("house", reader.token, { ask: "open" })).includes("بث جديد"), "a hidden line is sent to nobody but an owner");
  assert.deepEqual((await did("house", person("TopOwner").token, { ask: "settings" })).announcement, { text: "بث جديد غدًا بعد الفجر", shown: false, told: false, last: null });
  // Every line the rules refuse is refused with their reason, and changes nothing.
  const lines: [string, boolean][] = [["س".repeat(81), false], ["انظر https://example.com", false], ["example.com", true], ["   ", true]];
  for (const [text, shown] of lines) {
    const oracle = rules.announcementRefusal("Owner", text, shown);
    assert.ok(oracle, text);
    assert.equal(await refusal("house", owner.token, { ask: "setAnnouncement", text, shown }), oracle, text);
  }
  assert.deepEqual((await look("house/announcement")) as unknown, { text: "بث جديد غدًا بعد الفجر", shown: false });
  for (const bad of [{ text: 1, shown: true }, { text: "سطر" }, { text: "س".repeat(501), shown: false }]) {
    assert.equal((await call("house", owner.token, { ask: "setAnnouncement", ...bad })).error?.status, "INVALID_ARGUMENT");
  }
});

test("the line is sent to the phones by its own press: a word that says nothing, once for the same words, one a day", async () => {
  const wire = new Wire();
  await wire.open();
  try {
    const owner = person("Owner");
    const reader = person("Member");
    const DAY = 24 * 60 * 60_000;
    const at = Date.UTC(2027, 0, 1, 15, 0);
    const set = (text: string, shown = true) => did("house", owner.token, { ask: "setAnnouncement", text, shown });
    const tell = (read: string, now: number) => ({ ask: "tellLine", read, trial: { now } });
    const toldTo = async (who: Person) => (await did("house", who.token, { ask: "open" })).told;
    await remove("house/announcement");
    await set("بث جديد غدًا");
    assert.deepEqual(wire.takeOfSubjects(), [], "writing a line tells nobody");
    assert.equal(await toldTo(reader), null);
    for (const kind of KINDS) {
      if (kind === "Owner" || kind === "TopOwner") continue;
      const answer = await call("house", people[kind]?.token ?? null, tell("بث جديد غدًا", at));
      if (kind === "Visitor") assert.equal(answer.error?.message, "NeedsAccount");
      else assert.equal(answer.result?.refused, rules.tellingRefusal(kind, "بث جديد غدًا", true, "بث جديد غدًا", null, 0, at), kind);
    }
    assert.equal(await refusal("house", owner.token, tell("غيره", at)), "ChangedElsewhere");

    // Cloud Messaging did not take the word: it was not sent, and the same press can be made again.
    wire.subjects = "failed";
    assert.equal((await call("house", owner.token, tell("بث جديد غدًا", at))).error?.status, "UNAVAILABLE");
    assert.equal(await toldTo(reader), null);
    wire.subjects = "sent";
    wire.takeOfSubjects();

    // Two owners who press together send one.
    const both = await Promise.all([owner, person("TopOwner")].map((who) => call("house", who.token, tell("بث جديد غدًا", at))));
    assert.equal(both.filter((one) => JSON.stringify(one).includes("ToldAlready")).length, 1);
    // Every field of the word, so that one more is seen here: not the line, and not who sent it.
    assert.deepEqual(wire.takeOfSubjects(), [{ to: { topic: "lives" }, data: { kind: "line-told" }, ttlMs: DAY, quiet: true }]);
    assert.equal(await toldTo(reader), at);
    assert.deepEqual((await did("house", owner.token, { ask: "settings" })).announcement, { text: "بث جديد غدًا", shown: true, told: true, last: at });

    // Hidden, or other words: a phone that hears late is not told that they were sent.
    await set("بث جديد غدًا", false);
    assert.equal(await toldTo(reader), null);
    assert.equal(await refusal("house", owner.token, tell("بث جديد غدًا", at + 2 * DAY)), "NotShown");
    // Other words keep when a line was last sent: the page says from when another may be.
    assert.deepEqual((await set("بث جديد الليلة")).announcement, { text: "بث جديد الليلة", shown: true, told: false, last: at });
    assert.equal(await toldTo(reader), null);
    assert.equal(await refusal("house", owner.token, tell("بث جديد الليلة", at + DAY - 1)), "TooSoon");
    // A failure after a line was sent puts that one back as the last.
    wire.subjects = "failed";
    assert.equal((await call("house", owner.token, tell("بث جديد الليلة", at + DAY))).error?.status, "UNAVAILABLE");
    wire.subjects = "sent";
    assert.equal(await refusal("house", owner.token, tell("بث جديد الليلة", at + DAY - 1)), "TooSoon");
    wire.takeOfSubjects();
    await did("house", owner.token, tell("بث جديد الليلة", at + DAY));
    assert.equal(wire.takeOfSubjects().length, 1);
    for (const read of [1, null, "س".repeat(501)]) {
      assert.equal((await call("house", owner.token, { ask: "tellLine", read })).error?.status, "INVALID_ARGUMENT");
    }
  } finally {
    await wire.close();
  }
});
