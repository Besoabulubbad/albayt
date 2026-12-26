/**
 * The request to become a reciter, with its conversation and its answers (ADR 0054), from outside. Every step is
 * the rules' `decideRequest`; what is kept, and for how long, is the functions'.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { type Kind, type Person, Wire, address, allText, call, cast, clock, did, empty, everything, look } from "./world.ts";
import { member, phoneGets, phoneReads, put, refusal, renew, said } from "./world.ts";

let people: Record<Kind, Person | null>;
const wire = new Wire();
const person = (kind: Kind): Person => people[kind] as Person;
const phones = new Map<string, string>();
const DAY = 86_400_000;
const FORM = { what: "جزء عمّ", seeking: "أن أقرأ لمن يستمع", before: "في المسجد", times: "بعد الفجر", zone: "Asia/Amman" };

const ask = (as: Person, step: string, more: Record<string, unknown> = {}) =>
  call("house", as.token, { ask: "request", step, ...more });
const step = async (as: Person, name: string, more: Record<string, unknown> = {}): Promise<string> => {
  const called = await ask(as, name, more);
  assert.ok(called.result?.done, `${name}: ${JSON.stringify(called)}`);
  return called.result.done.state as string;
};
const refusedStep = async (as: Person, name: string, more: Record<string, unknown> = {}): Promise<string> => {
  const called = await ask(as, name, more);
  assert.ok(called.result?.refused, `${name} was not refused: ${JSON.stringify(called)}`);
  return called.result.refused;
};
const QUIET = ["requests-taken-back"];
/**
 * Who was told since the last look, by the kinds of the cast, and that each was told the kind and nothing more, for
 * a day, and urgently unless the phone shows nothing for it.
 */
const told = (): string[] =>
  wire.take().map((message) => {
    assert.deepEqual(Object.keys(message.data), ["kind"], "a message carries its kind and nothing else");
    assert.equal(message.ttlMs, DAY);
    assert.equal(message.quiet, QUIET.includes(message.data.kind) ? true : undefined);
    return `${phones.get(message.to.fid as string)}:${message.data.kind}`;
  }).sort();
const answering = (kind: string): string[] => ["Owner", "SeniorModerator", "TopOwner"].map((who) => `${who}:${kind}`);

async function withAPhone(who: Person, name: string): Promise<Person> {
  const fid = address();
  phones.set(fid, name);
  await did("account", who.token, { ask: "phone", address: fid });
  return who;
}

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  for (const kind of ["Member", "Reciter", "Moderator", "SeniorModerator", "Owner", "TopOwner"] as Kind[]) {
    await withAPhone(person(kind), kind);
  }
  wire.take();
});

after(async () => {
  await wire.close();
  await empty();
});

test("a request is written, sent and talked over, and only its person and those who answer are told and read it", async () => {
  const asker = await withAPhone(await member(), "asker");
  wire.take();
  assert.equal(await step(asker, "Start", { form: FORM }), "BeingWritten");
  assert.deepEqual(told(), [], "a request being written is told to nobody");
  assert.equal(await refusedStep(asker, "Start"), "OneAtATime");
  // Still being written: its person's alone, for the functions and for the database's rules.
  assert.equal(await refusedStep(person("Owner"), "Write", { person: asker.id, text: "سلام" }), "NotSent");
  assert.equal(await phoneReads(`requests/${asker.id}`, person("Owner").token), 403);
  assert.equal(await refusedStep(asker, "Write", { text: "سلام" }), "NotSent");

  assert.equal(await step(asker, "Send", { form: { ...FORM, times: "بعد العشاء" } }), "Sent");
  assert.deepEqual(told(), answering("requests-new"), "a new request is told to those who answer, and to nobody else");
  assert.equal(await refusedStep(asker, "Send"), "AlreadySo");
  const kept = (await phoneGets(`requests/${asker.id}`, person("SeniorModerator").token)) as Record<string, unknown>;
  assert.deepEqual(kept.form, { ...FORM, times: "بعد العشاء" });
  assert.equal(kept.state, "Sent");

  // The conversation: text, either side, each told only that there is a message.
  assert.equal(await step(asker, "Write", { text: "  السلام عليكم  " }), "InConversation");
  assert.deepEqual(told(), answering("requests-message"));
  assert.equal(await step(person("SeniorModerator"), "Write", { person: asker.id, text: "وعليكم السلام" }), "InConversation");
  assert.deepEqual(told(), ["asker:request-message"], "the house wrote: its person is told, and not the others who answer");
  const lines = [...(await everything()).entries()].filter(([path]) => path.startsWith(`requests/${asker.id}/said/`));
  assert.deepEqual(lines.map(([, line]) => [line.side, line.text]).sort(), [["answer", "وعليكم السلام"], ["person", "السلام عليكم"]]);
  // A line names a side and never a person: nothing is left to take out when an account is deleted.
  for (const [, line] of lines) assert.deepEqual(Object.keys(line).sort(), ["at", "side", "text"]);

  // Everyone else is refused everything, whatever the state, by the functions as by the rules of the database.
  for (const kind of ["Member", "Reciter", "Moderator"] as Kind[]) {
    for (const each of ["Write", "Accept", "Decline", "OpenRoom", "CloseRoom", "EnterRoom", "TakeBack", "Send"]) {
      assert.equal(await refusedStep(person(kind), each, { person: asker.id, text: "x" }), "NotYours", `${kind} ${each}`);
    }
    assert.equal(await phoneReads(`requests/${asker.id}`, person(kind).token), 403);
  }
  assert.equal((await ask(asker, "Read")).error?.status, "INVALID_ARGUMENT", "reading is an ask of its own");
  assert.equal((await ask(asker, "Write", { text: "   " })).error?.status, "INVALID_ARGUMENT");
  assert.equal((await ask(asker, "Write", { text: "x".repeat(1001) })).error?.status, "INVALID_ARGUMENT");
  assert.equal((await ask(asker, "Start", { form: { what: 5 } })).error?.status, "INVALID_ARGUMENT");
  assert.equal((await call("house", null, { ask: "request", step: "Start" })).error?.message, "NeedsAccount");

  // The room is opened and closed by those who answer, and entered by them and the person alone.
  assert.equal(await refusedStep(asker, "OpenRoom"), "OnlyThoseWhoAnswer");
  assert.equal(await refusedStep(asker, "EnterRoom"), "RoomClosed");
  await step(person("Owner"), "OpenRoom", { person: asker.id });
  assert.deepEqual(told(), [], "the room's word joins with the room: no phone is told of it yet");
  assert.equal(await refusedStep(person("TopOwner"), "OpenRoom", { person: asker.id }), "AlreadySo");
  await step(asker, "EnterRoom");
  await step(person("SeniorModerator"), "EnterRoom", { person: asker.id });
  assert.equal(await refusedStep(person("Moderator"), "EnterRoom", { person: asker.id }), "NotYours");
  await step(person("TopOwner"), "CloseRoom", { person: asker.id });
  assert.deepEqual(told(), []);

  // Accepted: the role is given through the rule that gives any role, so it is in the record of changes.
  assert.equal(await step(person("SeniorModerator"), "Accept", { person: asker.id }), "Accepted");
  assert.equal(((await look(`accounts/${asker.id}`)) as { role: string }).role, "Reciter");
  assert.equal(said((await renew(asker)) as string).role, "Reciter");
  assert.deepEqual(told(), ["asker:request-accepted"], "one message: the answer, and not the role a second time");
  const record = (await did("house", person("Owner").token, { ask: "record" })).lines as Record<string, unknown>[];
  assert.deepEqual(
    [record[0].by, record[0].of, record[0].from, record[0].to],
    [person("SeniorModerator").id, asker.id, "Member", "Reciter"],
  );
  assert.equal(await refusedStep(person("Owner"), "Decline", { person: asker.id }), "Over");
  assert.equal(await refusedStep(asker, "Start"), "HoldsARole", "only a member asks");
});

test("a decline carries its sentence, and asking again waits a week", async () => {
  const asker = await withAPhone(await member(), "second");
  const now = Date.now();
  await step(asker, "Start", { form: FORM });
  await step(asker, "Send");
  told();
  assert.equal(await step(person("Owner"), "Decline", { person: asker.id, text: "ليس الآن", trial: { now } }), "Declined");
  assert.deepEqual(told(), ["second:request-declined"]);
  const kept = (await phoneGets(`requests/${asker.id}`, asker.token)) as Record<string, unknown>;
  assert.equal(kept.sentence, "ليس الآن");
  assert.equal(((await look(`accounts/${asker.id}`)) as { role: string }).role, "Member");
  assert.equal(await refusedStep(asker, "Start", { trial: { now: now + 7 * DAY - 1 } }), "NotYet");
  assert.equal(await refusedStep(asker, "Write", { text: "لماذا" }), "Over");
  assert.equal(await step(asker, "Start", { form: FORM, trial: { now: now + 7 * DAY } }), "BeingWritten");
});

test("a request taken back is deleted at once, with its conversation", async () => {
  const asker = await withAPhone(await member({ fullName: "Takes It Back" }), "third");
  await step(asker, "Start", { form: { ...FORM, what: "نصّ يُحذف" } });
  await step(asker, "Send");
  await step(asker, "Write", { text: "سطر يُحذف" });
  await step(person("Owner"), "Write", { person: asker.id, text: "ردّ يُحذف" });
  told();
  assert.equal(await step(asker, "TakeBack"), "TakenBack");
  assert.deepEqual(told(), answering("requests-taken-back"), "quietly, so that a list on screen follows");
  const text = await allText();
  for (const gone of [`requests/${asker.id}`, "نصّ يُحذف", "سطر يُحذف", "ردّ يُحذف"]) {
    assert.ok(!text.includes(gone), `${gone} is still kept`);
  }
  assert.equal(await refusedStep(person("Owner"), "Write", { person: asker.id, text: "x" }), "NoRequest");
  // At once after taking one back, another may be begun.
  assert.equal(await step(asker, "Start"), "BeingWritten");
  // One never sent leaves without a word to anyone.
  assert.equal(await step(asker, "TakeBack"), "TakenBack");
  assert.deepEqual(told(), []);
});

test("a request that was answered is kept thirty days, and then nothing of it is", async () => {
  const asker = await member();
  const now = Date.now();
  await step(asker, "Start", { form: FORM });
  await step(asker, "Send");
  await step(asker, "Write", { text: "سطر" });
  await step(person("Owner"), "Decline", { person: asker.id, trial: { now } });
  await clock("sweep", now + 30 * DAY - 1);
  assert.ok(await look(`requests/${asker.id}`), "kept so that the person can read why");
  assert.ok([...(await everything()).keys()].some((path) => path.startsWith(`requests/${asker.id}/said/`)));
  const swept = await clock("sweep", now + 30 * DAY);
  assert.ok(swept.requests >= 1);
  assert.ok(![...(await everything()).keys()].some((path) => path.startsWith(`requests/${asker.id}`)));
  // An open request is not swept, however old.
  const open = await member();
  await step(open, "Start");
  await step(open, "Send", { trial: { now: now - 400 * DAY } });
  await clock("sweep", now + 31 * DAY);
  assert.ok(await look(`requests/${open.id}`));
});

test("nobody answers their own request, and a role the rule of roles would not give is not given by accepting", async () => {
  // A «مشرف أول» who was a member when they asked: once they hold a role, accepting gives nothing new.
  const asker = await member();
  await step(asker, "Start");
  await step(asker, "Send");
  assert.equal(await refusedStep(asker, "Accept"), "OnlyThoseWhoAnswer");
  await did("house", person("Owner").token, { ask: "give", of: asker.id, to: "Reciter" });
  const called = await ask(person("Owner"), "Accept", { person: asker.id });
  assert.deepEqual([called.result?.refused, called.result?.why], ["RoleNotGiven", "AlreadySo"]);
  assert.equal(((await look(`requests/${asker.id}`)) as { state: string }).state, "Sent", "a refusal changes nothing");
});

/** A step that is granted, and the request as it then is, which the step's answer carries. */
const pageAfter = async (as: Person, name: string, more: Record<string, unknown> = {}) => {
  const called = await ask(as, name, more);
  assert.ok(called.result?.done, `${name}: ${JSON.stringify(called)}`);
  return called.result.done.page as { state: string; form: unknown; said: unknown[]; sentence: unknown };
};

/** What [as] may read of the requests, as a phone asks it. */
const reads = async (as: Person, more: Record<string, unknown> = {}) =>
  (await did("house", as.token, { ask: "requests", ...more })) as {
    mine: Record<string, unknown> | null;
    toAnswer: Record<string, unknown>[] | null;
  };

test("a phone asks what it may read: its own request whole, and for those who answer every one that was sent", async () => {
  const now = Date.now();
  const first = await member({ fullName: "First Asker" });
  const second = await member();
  const drafting = await member();
  await did("account", first.token, { ask: "name", name: "سلمى" });
  await did("account", first.token, { ask: "picture", picture: 14 });
  await step(first, "Start", { form: FORM, trial: { now } });
  await step(first, "Send", { trial: { now: now + 1 } });
  await step(second, "Start", { trial: { now: now + 2 } });
  await step(second, "Send", { form: { what: "سورة الكهف" }, trial: { now: now + 3 } });
  await step(drafting, "Start", { form: { what: "مسودة" } });
  // A step answers with the request as it now is, so that a phone shows it without asking again.
  const written = await pageAfter(first, "Write", { text: "السلام عليكم", trial: { now: now + 4 } });
  assert.deepEqual(written.said, [{ side: "person", text: "السلام عليكم", at: now + 4 }]);
  await step(person("Owner"), "Write", { person: first.id, text: "وعليكم السلام", trial: { now: now + 5 } });

  // Its person: everything of it, the conversation oldest first, and nothing to answer.
  const own = await reads(first);
  assert.equal(own.toAnswer, null);
  assert.deepEqual(own.mine, {
    person: first.id,
    name: "سلمى",
    picture: 14,
    memberSince: ((await look(`accounts/${first.id}`)) as { since: number }).since,
    state: "InConversation",
    since: now + 5,
    roomOpen: false,
    form: FORM,
    said: [
      { side: "person", text: "السلام عليكم", at: now + 4 },
      { side: "answer", text: "وعليكم السلام", at: now + 5 },
    ],
    sentence: null,
  });
  // No full name, no email and no account number is in what is given of a person.
  assert.ok(!JSON.stringify(own).includes("First Asker"));
  // A request still being written is read by its person, and by nobody else.
  assert.equal((await reads(drafting)).mine?.state, "BeingWritten");

  // Those who answer: every request that was sent, the newest first, and never one being written.
  for (const kind of ["SeniorModerator", "Owner", "TopOwner"] as Kind[]) {
    const seen = await reads(person(kind));
    assert.equal(seen.mine, null, kind);
    const theirs = (seen.toAnswer ?? []).filter((page) => [first.id, second.id, drafting.id].includes(page.person as string));
    assert.deepEqual(theirs.map((page) => page.person), [first.id, second.id], kind);
    assert.deepEqual(theirs[0], own.mine, `${kind} reads the same request its person does`);
    assert.deepEqual(theirs[1].form, { what: "سورة الكهف" });
  }
  // Everyone else answers none, and reads nothing of anyone.
  for (const kind of ["Member", "Reciter", "Moderator"] as Kind[]) {
    assert.deepEqual(await reads(person(kind)), { mine: null, toAnswer: null }, kind);
  }
  assert.equal((await call("house", null, { ask: "requests" })).error?.message, "NeedsAccount");

  // Declined, its sentence is read by both sides; taken back, it is on no list.
  await step(person("Owner"), "Decline", { person: second.id, text: "ليس الآن", trial: { now: now + 6 } });
  assert.equal((await reads(second)).mine?.sentence, "ليس الآن");
  const after = (await reads(person("SeniorModerator"))).toAnswer ?? [];
  assert.deepEqual(after.filter((page) => page.person === second.id).map((page) => [page.state, page.sentence]), [["Declined", "ليس الآن"]]);
  await step(first, "TakeBack");
  assert.equal((await reads(first)).mine, null);
  assert.ok(!((await reads(person("Owner"))).toAnswer ?? []).some((page) => page.person === first.id));
});

test("a line sent twice under one name is one line, and a request begun anew holds nothing of the last", async () => {
  const asker = await withAPhone(await member(), "twice");
  const now = Date.now();
  await step(asker, "Start", { form: FORM });
  await step(asker, "Send");
  told();
  const line = { text: "مساء الجمعة", id: "line-0123456789abcdef" };
  assert.equal(await step(asker, "Write", line), "InConversation");
  assert.deepEqual(told(), answering("requests-message"));
  // Its answer was lost on the way, and the phone sends it again: nothing is written, and nobody is told twice.
  const again = await pageAfter(asker, "Write", line);
  assert.equal(again.state, "InConversation");
  assert.deepEqual(told(), []);
  assert.deepEqual((await reads(asker)).mine?.said, again.said);
  assert.equal(((await reads(asker)).mine?.said as unknown[]).length, 1);
  // The same words under another name are another line: the person said them twice.
  await step(asker, "Write", { text: "مساء الجمعة", id: "line-fedcba9876543210" });
  assert.equal(((await reads(asker)).mine?.said as unknown[]).length, 2);
  // A name that could be a path, or is too short to be one, is no request at all.
  for (const id of ["a/b/c/d/e/f", "short", 5, "x".repeat(65)]) {
    assert.equal((await ask(asker, "Write", { text: "x", id })).error?.status, "INVALID_ARGUMENT", String(id));
  }
  // Someone else cannot learn from a name whether a line exists: the rules answer first.
  assert.equal(await refusedStep(person("Moderator"), "Write", { person: asker.id, ...line }), "NotYours");

  // Declined; a week later a new request is begun: the old form, sentence and conversation are gone.
  await step(person("Owner"), "Decline", { person: asker.id, text: "ليس الآن", trial: { now } });
  const begun = await pageAfter(asker, "Start", { trial: { now: now + 7 * DAY } });
  assert.deepEqual([begun.state, begun.form, begun.said, begun.sentence], ["BeingWritten", {}, [], null]);
  assert.ok(![...(await everything()).keys()].some((path) => path.startsWith(`requests/${asker.id}/said/`)));
  const text = await allText();
  assert.ok(!text.includes("مساء الجمعة"), "a line of the old conversation is still kept");
});

test("the app names no riwayah: the old field is taken and not kept, and one kept before is never given", async () => {
  // A phone that has not updated still sends the answer to a question the page no longer asks.
  const old = { ...FORM, riwayah: "an answer to the struck question" };
  const asker = await member();
  const begun = await pageAfter(asker, "Start", { form: old });
  assert.deepEqual(begun.form, FORM, "taken, and the field is not in what is given back");
  assert.deepEqual(((await look(`requests/${asker.id}`)) as { form: unknown }).form, FORM, "nor in what is kept");
  const sent = await pageAfter(asker, "Send", { form: old });
  assert.deepEqual(sent.form, FORM);
  assert.deepEqual(((await look(`requests/${asker.id}`)) as { form: unknown }).form, FORM);

  // A request kept before the ruling holds the field in the database. It is given to nobody: not to its person,
  // not to those who answer, not in a step's answer.
  const earlier = await member();
  await put(`requests/${earlier.id}`, { state: "Sent", since: Date.now(), roomOpen: false, form: old });
  assert.deepEqual((await reads(earlier)).mine?.form, FORM);
  const listed = ((await reads(person("Owner"))).toAnswer ?? []).filter((page) => page.person === earlier.id);
  assert.deepEqual(listed.map((page) => page.form), [FORM]);
  assert.deepEqual((await pageAfter(person("Owner"), "Write", { person: earlier.id, text: "سلام" })).form, FORM);
  for (const given of [await reads(earlier), await reads(person("Owner"))]) {
    assert.ok(!JSON.stringify(given).includes("riwayah") && !JSON.stringify(given).includes("struck question"));
  }
  // It goes with its request: taken back, nothing of it is kept.
  await step(earlier, "TakeBack");
  assert.ok(!(await allText()).includes("struck question"));
});

test("a word about a request names nobody and quotes nothing, and goes to no phone but its person's or the answerers'", async () => {
  const asker = await withAPhone(await member({ fullName: "Never In A Word" }), "named");
  await did("account", asker.token, { ask: "name", name: "اسم لا يُرسل" });
  const bystander = await withAPhone(await member(), "bystander");
  wire.take();
  await step(asker, "Start", { form: { ...FORM, what: "نصّ الطلب" } });
  await step(asker, "Send");
  await step(asker, "Write", { text: "رسالة لا تُقتبس" });
  await step(person("Owner"), "Write", { person: asker.id, text: "ردّ لا يُقتبس" });
  await step(person("Owner"), "Decline", { person: asker.id, text: "جملة الاعتذار" });
  const sent = wire.take();
  assert.equal(sent.length, 3 + 3 + 1 + 1);
  const never = ["نصّ", "رسالة", "ردّ", "جملة", "اسم", "Never", asker.id, person("Owner").id, bystander.id, "title", "body"];
  for (const message of sent) {
    assert.deepEqual(Object.keys(message).sort(), ["data", "to", "ttlMs"]);
    assert.deepEqual(Object.keys(message.to), ["fid"]);
    const text = JSON.stringify(message.data);
    for (const word of never) assert.ok(!text.includes(word), `a word holds ${word}`);
    assert.notEqual(phones.get(message.to.fid as string), "bystander");
  }
  // The one who wrote for the house, and the one who answered, are not told of their own doing.
  const kinds = sent.map((message) => `${phones.get(message.to.fid as string)}:${message.data.kind}`);
  assert.ok(!kinds.includes("named:requests-message") && !kinds.includes("Owner:request-message"));
});

test("those who answer are told on every phone of theirs, and a phone signed out of is told nothing", async () => {
  const senior = person("SeniorModerator");
  const second = address();
  phones.set(second, "SeniorModerator-2");
  await did("account", senior.token, { ask: "phone", address: second });
  const owners = [...phones.entries()].find(([, name]) => name === "Owner")?.[0] as string;
  await did("account", person("Owner").token, { ask: "leave", address: owners });
  const asker = await withAPhone(await member(), "fourth");
  wire.take();
  await step(asker, "Start", { form: FORM });
  await step(asker, "Send");
  assert.deepEqual(told(), ["SeniorModerator-2:requests-new", "SeniorModerator:requests-new", "TopOwner:requests-new"]);
  await did("account", person("Owner").token, { ask: "phone", address: owners });
  await step(asker, "TakeBack");
  told();
});
