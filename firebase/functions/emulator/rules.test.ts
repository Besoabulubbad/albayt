/**
 * The database's rules, from outside (part 4, step 5, first half): every kind of person tries to write every
 * document the plan names and is refused; every kind tries to read each and is allowed exactly where the plan says.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { type Kind, type Person, type Writing, KINDS, cast, change, did, empty, member, put } from "./world.ts";
import { answers, phoneAsks, phoneReads, phoneWrites, renew, ruleCoverage, token } from "./world.ts";

/** The program's sign-in (`voice-orders.test.ts` holds what it may do; here its lines of the rules are reached). */
const theProgram = (): string => token("voice-program", { voice: "orders", until: Date.now() + 60_000 });

const YES = 200;
const NO = 403;
const ANSWERS: Kind[] = ["SeniorModerator", "Owner", "TopOwner"];

let people: Record<Kind, Person | null>;
/** A member whose request is still being written. */
let drafting: Person;
let checks = 0;

const tokenOf = (kind: Kind): string | null => people[kind]?.token ?? null;
const idOf = (kind: Kind): string => people[kind]?.id ?? "nobody";

async function expectRead(path: string, kind: Kind, allowed: boolean): Promise<void> {
  assert.equal(await phoneReads(path, tokenOf(kind)), allowed ? YES : NO, `${kind} reads ${path}`);
  checks += 1;
}

/** Everything under one person that the plan names. */
async function everythingUnder(id: string, state: string): Promise<void> {
  await put(`accounts/${id}/phones/phone-of-${id}`, { seen: 1 });
  await put(`accounts/${id}/blocked/someone`, { since: 1 });
  await put(`accounts/${id}/questions/q1`, { ayah: "2:255" });
  await put(`requests/${id}`, { state, since: 1, roomOpen: false, form: { what: "x" } });
  await put(`requests/${id}/said/line1`, { side: "person", text: "x", at: 1 });
}

before(async () => {
  await empty();
  people = await cast();
  drafting = await member();
  for (const kind of KINDS) if (people[kind] !== null) await everythingUnder(idOf(kind), "Sent");
  await everythingUnder(drafting.id, "BeingWritten");
  await put("numbers/12345678", { id: idOf("Member") });
  await put("private/parts", { chosen: { furqan: [idOf("Member")] } });
  await put("record/line1", { by: idOf("Owner"), of: idOf("Member"), from: "Member", to: "Reciter", at: 1, quiet: false });
  await put("house/parts", { parts: { study: "Everyone", furqan: "Chosen" } });
  await put("lives/live1", { title: "x", phase: "Scheduled", at: 1 });
  await put("told/live1-soon", { live: "live1", kind: "soon", at: 1 });
  await put("liveStates/live1", { phase: "Scheduled", reciter: idOf("Reciter") });
  await put("plans/live1", { phase: "Scheduled", reciter: idOf("Reciter"), zone: "Asia/Amman" });
  await put(`plans/live1/reminded/${idOf("Member")}`, { at: 1 });
  await put("voiceOrders/1", { kind: "Mute", room: "r", who: "w", word: null, at: 1, answer: null });
  await put("private/voice", { heard: 1, since: 1 });
  await put("anything/else", { a: 1 });
});

after(async () => {
  await empty();
});

/** Every document the plan names, and one it does not. `{id}` is each person in turn. */
const NAMED = [
  "accounts/{id}",
  "accounts/{id}/phones/phone-of-{id}",
  "accounts/{id}/blocked/someone",
  "accounts/{id}/questions/q1",
  "requests/{id}",
  "requests/{id}/said/line1",
  "numbers/12345678",
  "private/owners",
  "private/parts",
  "record/line1",
  "house/parts",
  "lives/live1",
  "told/live1-soon",
  "liveStates/live1",
  "plans/live1",
  "plans/live1/reminded/someone",
  "voiceOrders/1",
  "private/voice",
  "anything/else",
];

test("nothing is written from a phone: every kind of person, every document, made, changed and deleted", async () => {
  const owners = KINDS.filter((kind) => people[kind] !== null).map(idOf);
  for (const kind of KINDS) {
    for (const named of NAMED) {
      // A person's own documents, and another person's.
      const whose = named.includes("{id}") ? [...new Set([idOf(kind), owners[0], owners[5]])] : [""];
      for (const id of whose.filter((each) => each !== "nobody")) {
        const path = named.replaceAll("{id}", id);
        for (const how of ["update", "delete", "create"] as Writing[]) {
          const target = how === "create" ? `${path}-new` : path;
          assert.equal(await phoneWrites(target, how, tokenOf(kind)), NO, `${kind} must not ${how} ${target}`);
          checks += 1;
        }
      }
    }
  }
});

test("a person reads their own account and what hangs under it for them, and nobody else's", async () => {
  for (const kind of KINDS) {
    for (const whose of KINDS.filter((each) => each !== "Visitor")) {
      const mine = kind === whose;
      await expectRead(`accounts/${idOf(whose)}`, kind, mine);
      await expectRead(`accounts/${idOf(whose)}/blocked/someone`, kind, mine);
      await expectRead(`accounts/${idOf(whose)}/questions/q1`, kind, mine);
      // The phones' addresses are read by nobody, their own person neither.
      await expectRead(`accounts/${idOf(whose)}/phones/phone-of-${idOf(whose)}`, kind, false);
    }
    assert.equal(await phoneAsks("", "accounts", tokenOf(kind)), NO, `${kind} lists the accounts`);
    assert.equal(await phoneAsks(`accounts/${idOf("Member")}`, "phones", tokenOf(kind)), NO, `${kind} lists phones`);
    checks += 2;
  }
});

test("what is open is read by everyone, signed out too, and a live's card by nobody", async () => {
  for (const kind of KINDS) {
    await expectRead("house/parts", kind, true);
    // The schedule is what a function answers a person who is signed in (docs/specs/realtime.md).
    await expectRead("lives/live1", kind, false);
    assert.equal(await phoneAsks("", "lives", tokenOf(kind)), NO, `${kind} lists the lives`);
    assert.equal(await phoneAsks("", "house", tokenOf(kind)), NO, `${kind} lists the house`);
    checks += 2;
  }
});

test("the numbers, the owners, the record, the named people, the marks and anything unnamed are read by nobody", async () => {
  const closed = ["numbers/12345678", "private/owners", "private/parts", "record/line1", "told/live1-soon", "voiceOrders/1", "private/voice"];
  for (const kind of KINDS) {
    // A live as the service keeps it, with its reciter's time zone and who asked to be reminded of it, is the
    // service's alone: a person reads their own reminders in the schedule a function answers.
    const kept = ["liveStates/live1", "plans/live1", `plans/live1/reminded/${idOf("Member")}`];
    for (const path of [...closed, ...kept, "anything/else"]) await expectRead(path, kind, false);
    assert.equal(await phoneAsks("plans/live1", "reminded", tokenOf(kind)), NO, `${kind} lists who asked to be reminded`);
    checks += 1;
    for (const collection of ["numbers", "private", "record", "told", "liveStates", "plans", "voiceOrders", "anything"]) {
      assert.equal(await phoneAsks("", collection, tokenOf(kind)), NO, `${kind} lists ${collection}`);
      checks += 1;
    }
  }
});

test("a request and its conversation are read by its person, and by an owner or a «مشرف أول» once it is sent", async () => {
  const sent = { field: "state", op: "IN", value: ["Sent", "InConversation", "Accepted", "Declined"] };
  for (const kind of KINDS) {
    const answers = ANSWERS.includes(kind);
    for (const whose of KINDS.filter((each) => each !== "Visitor")) {
      const allowed = kind === whose || answers;
      await expectRead(`requests/${idOf(whose)}`, kind, allowed);
      await expectRead(`requests/${idOf(whose)}/said/line1`, kind, allowed);
      const listed = await phoneAsks(`requests/${idOf(whose)}`, "said", tokenOf(kind));
      assert.equal(listed, allowed ? YES : NO, `${kind} lists the conversation of ${whose}`);
      checks += 1;
    }
    // A request still being written is its person's alone.
    await expectRead(`requests/${drafting.id}`, kind, false);
    // The requests to answer, as a list: those that were sent, for those who answer; never all of them.
    assert.equal(await phoneAsks("", "requests", tokenOf(kind), sent), answers ? YES : NO, `${kind} lists sent requests`);
    assert.equal(await phoneAsks("", "requests", tokenOf(kind)), NO, `${kind} lists every request`);
    checks += 2;
  }
  assert.equal(await phoneReads(`requests/${drafting.id}`, drafting.token), YES, "its person reads a draft");
  checks += 1;
});

test("the claim and the record must both say so: one without the other reads no request", async () => {
  const request = `requests/${idOf("Reciter")}`;
  const lines = `requests/${idOf("Reciter")}/said/line1`;
  const tries: [string, string][] = [
    ["an owner's claim on a member's record", token(idOf("Member"), { role: "Owner" })],
    ["a top owner's claim on a member's record", token(idOf("Member"), { role: "TopOwner" })],
    ["an owner's record and no claim", token(idOf("Owner"))],
    ["an owner's record and a member's claim", token(idOf("Owner"), { role: "Member" })],
    ["an owner's record and a «مشرف أول»'s claim", token(idOf("Owner"), { role: "SeniorModerator" })],
    ["an owner's claim and no account at all", token("nobody-at-all", { role: "Owner" })],
  ];
  for (const [what, as] of tries) {
    assert.equal(await phoneReads(request, as), NO, what);
    assert.equal(await phoneReads(lines, as), NO, what);
    checks += 2;
  }
});

test("a role that was taken reads no request from that moment, though the old token still says the role", async () => {
  const senior = people.SeniorModerator as Person;
  const request = `requests/${idOf("Reciter")}`;
  assert.equal(await phoneReads(request, senior.token), YES);
  await did("house", (people.Owner as Person).token, { ask: "give", of: senior.id, to: "Member" });
  // The old token is not renewed: it still carries the claim.
  assert.equal(await phoneReads(request, senior.token), NO, "refused at once");
  assert.equal(await phoneReads(`${request}/said/line1`, senior.token), NO, "its conversation too");
  // Given back, the old claim and the record agree again.
  await change(`accounts/${senior.id}`, { role: "SeniorModerator" });
  assert.equal(await phoneReads(request, senior.token), YES);
  await renew(senior);
  checks += 4;
});

test("the program beside the voice server reads an order and answers it", async () => {
  assert.equal(await phoneReads("voiceOrders/1", theProgram()), YES);
  assert.equal(await phoneWrites("voiceOrders/1", "update", theProgram()), NO, "what is no answer");
  assert.equal(await answers("voiceOrders/1", theProgram()), YES);
  assert.equal(await answers("voiceOrders/1", theProgram()), NO, "once");
  checks += 4;
});

test("every line of the rules was reached", async (t) => {
  interface Reached {
    sourcePosition?: { line?: number; column?: number };
    values?: { count?: number }[];
    children?: Reached[];
  }
  const report = ((await ruleCoverage()) as { report: Reached[] }).report;
  let expressions = 0;
  const unreached: string[] = [];
  const walk = (node: Reached): void => {
    expressions += 1;
    const times = (node.values ?? []).reduce((sum, value) => sum + (value.count ?? 0), 0);
    if (times === 0) unreached.push(`line ${node.sourcePosition?.line}, column ${node.sourcePosition?.column}`);
    for (const child of node.children ?? []) walk(child);
  };
  for (const node of report) walk(node);
  assert.deepEqual(unreached, [], "expressions of the rules that no test reached");
  assert.ok(expressions > 20, `the report holds ${expressions} expressions`);
  t.diagnostic(`rules: ${checks} checks from outside; ${expressions} expressions of the rules, none unreached`);
});
