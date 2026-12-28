/**
 * The service's orders to the voice server, from outside (ADR 0059): what the program's sign-in may do in the
 * database, which is two things, and that everything else is refused it; who is handed that sign-in; and what an
 * order holds. No voice server is here: the program's own side is `tooling/voice-trial/orders.test.ts`.
 */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, test } from "node:test";
import { type Person, call, change, did, empty, everything, look, member, personal, phoneAsks, phoneReads, put, said, toFields, token } from "./world.ts";

const STORE = "http://127.0.0.1:8180/v1/projects/demo-albayt/databases/(default)/documents";
const AUTH = "http://127.0.0.1:9109/identitytoolkit.googleapis.com/v1";
const word = /^VOICE_PROGRAM_WORD=(.+)$/m.exec(readFileSync(".secret.local", "utf8"))?.[1] as string;
const [YES, NO] = [200, 403];
let someone: Person;
/** The program's sign-in, as Firebase makes it of what the function handed out. */
let program = "";

const asked = async (data: Record<string, unknown>) => call("voiceProgram", null, data);

async function entered(): Promise<string> {
  const given = (await asked({ ask: "enter", word })).result?.done as { signIn: string };
  const answer = await fetch(`${AUTH}/accounts:signInWithCustomToken?key=made-up`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ token: given.signIn, returnSecureToken: true }),
  });
  return ((await answer.json()) as { idToken: string }).idToken;
}

/** A write of [fields] to [path] as [as]: only the fields named by [mask] when there is one. The status alone. */
async function writes(path: string, fields: Record<string, unknown>, as: string | null, mask?: string[]): Promise<number> {
  const masked = (mask ?? []).map((field) => `updateMask.fieldPaths=${field}`).join("&");
  const answer = await fetch(`${STORE}/${path}?${masked}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json", ...(as === null ? {} : { Authorization: `Bearer ${as}` }) },
    body: JSON.stringify({ fields: toFields(fields) }),
  });
  return answer.status;
}
const deletes = async (path: string, as: string): Promise<number> =>
  (await fetch(`${STORE}/${path}`, { method: "DELETE", headers: { Authorization: `Bearer ${as}` } })).status;

const order = (more: Record<string, unknown> = {}) => ({ kind: "Mute", room: "r", who: "w", word: null, at: 1, answer: null, ...more });

before(async () => {
  await empty();
  someone = await member();
  program = await entered();
});
after(empty);

test("the word alone is given a sign-in, and that sign-in says what it is and when it ends", async () => {
  for (const wrong of [undefined, "", 5, "0".repeat(64), `${word}x`, word.slice(1), [word]]) {
    for (const ask of ["enter", "alive"]) {
      assert.deepEqual((await asked({ ask, word: wrong, since: 1 })).error, { message: "Word", status: "UNAUTHENTICATED" }, String(wrong));
    }
  }
  assert.equal((await asked({ ask: "else", word })).error?.status, "INVALID_ARGUMENT");
  assert.equal((await asked({ ask: "alive", word })).error?.status, "INVALID_ARGUMENT");
  // A person's sign-in is not the word, whoever they are.
  assert.equal((await call("voiceProgram", someone.token, { ask: "enter" })).error?.message, "Word");
  assert.equal(await look("private/voice"), null, "nothing was kept for any of them");
  const claims = said(program);
  assert.deepEqual([claims.user_id, claims.voice], ["voice-program", "orders"]);
  const lives = (claims.until as number) - Date.now();
  assert.ok(lives > 25 * 60_000 && lives <= 30 * 60_000, `${lives} ms`);
});

test("the program reads the orders and writes an order's answer, once, and nothing else of an order", async () => {
  await put("voiceOrders/1", order());
  await put("voiceOrders/2", order({ answer: "Done" }));
  assert.equal(await phoneReads("voiceOrders/1", program), YES);
  assert.equal(await phoneAsks("", "voiceOrders", program, { field: "answer", op: "EQUAL", value: null }), YES, "as it asks for them");
  assert.equal(await phoneAsks("", "voiceOrders", program), YES);
  // Every other writing, before the one that is allowed.
  const refused: [string, () => Promise<number>][] = [
    ["an order made", () => writes("voiceOrders/3", order(), program)],
    ["an order made with its answer", () => writes("voiceOrders/3", order({ answer: "Done" }), program)],
    ["an answer to no order", () => writes("voiceOrders/3", { answer: "Done" }, program, ["answer"])],
    ["an order deleted", () => deletes("voiceOrders/1", program)],
    ["a word the rules do not know", () => writes("voiceOrders/1", { answer: "Maybe" }, program, ["answer"])],
    ["an answer that is no word", () => writes("voiceOrders/1", { answer: true }, program, ["answer"])],
    ["no answer at all", () => writes("voiceOrders/1", { answer: null, x: 1 }, program, ["answer", "x"])],
    ["an answered order answered again", () => writes("voiceOrders/2", { answer: "NotDone" }, program, ["answer"])],
    ["an answer taken back", () => writes("voiceOrders/2", { answer: null }, program, ["answer"])],
    ["an order replaced whole", () => writes("voiceOrders/1", { answer: "Done" }, program)],
    ["something under an order", () => writes("voiceOrders/1/more/x", { a: 1 }, program)],
  ];
  // Changing what was ordered, one field at a time and with the answer.
  for (const [field, value] of Object.entries({ kind: "GiveLeave", room: "other", who: "another", word: 7, at: 2, more: 1 })) {
    refused.push([`${field} changed`, () => writes("voiceOrders/1", { [field]: value }, program, [field])]);
    refused.push([`${field} changed with the answer`, () => writes("voiceOrders/1", { [field]: value, answer: "Done" }, program, [field, "answer"])]);
  }
  for (const [what, tried] of refused) assert.equal(await tried(), NO, what);
  assert.deepEqual(await look("voiceOrders/1"), order());
  assert.deepEqual(await look("voiceOrders/2"), order({ answer: "Done" }));
  assert.equal(await look("voiceOrders/3"), null);
  for (const answer of ["Done", "TooOld", "NotDone"]) {
    await put("voiceOrders/4", order());
    assert.equal(await writes("voiceOrders/4", { answer }, program, ["answer"]), YES, answer);
    assert.deepEqual(await look("voiceOrders/4"), order({ answer }));
  }
});

test("the program's sign-in reads no account and nothing else of the house, and writes nowhere else", async () => {
  // One document of every collection the service keeps, and a few it might one day.
  const id = someone.id;
  await put("private/owners", { top: "top@example.com", others: [] });
  await put("private/voice", { heard: 1, since: 1 });
  await put(`requests/${id}`, { state: "Sent", since: 1, roomOpen: false });
  await put(`requests/${id}/said/line`, { side: "person", text: "x", at: 1 });
  for (const path of ["record/line", "plans/live", "lives/live", "liveStates/live", "addresses/a", "anything/else"]) await put(path, { a: 1 });
  await put(`plans/live/reminded/${id}`, { at: 1 });
  for (const under of ["phones/p", "blocked/b", "questions/q"]) await put(`accounts/${id}/${under}`, { a: 1 });
  // And one under the program's own name, which a person of that name would read.
  for (const own of ["accounts", "requests"]) await put(`${own}/voice-program`, { state: "Sent", role: "TopOwner" });
  const kept = [...(await everything()).keys()].filter((path) => !path.startsWith("voiceOrders/"));
  assert.ok(kept.length >= 18, `${kept.length} documents`);
  const collections = [...new Set(kept.map((path) => path.split("/")[0]))];
  for (const path of kept) {
    assert.equal(await phoneReads(path, program), NO, `reads ${path}`);
    assert.equal(await writes(path, { answer: "Done" }, program, ["answer"]), NO, `writes ${path}`);
    assert.equal(await writes(`${path}-new`, { answer: "Done" }, program), NO, `makes ${path}-new`);
    assert.equal(await deletes(path, program), NO, `deletes ${path}`);
  }
  for (const each of collections) assert.equal(await phoneAsks("", each, program), NO, `lists ${each}`);
});

test("nobody else reads an order or answers one, and the program's claims are no use under another name or after their end", async () => {
  await put("voiceOrders/5", order());
  const now = Date.now();
  const claims = { voice: "orders", until: now + 60_000 };
  await put("private/owners", { top: "voice-top@example.com", others: [] });
  const owner = await member({ email: "voice-top@example.com" });
  const others: [string, string | null][] = [
    ["nobody", null],
    ["a member", someone.token],
    ["the top owner", owner.token],
    ["the claims under a person's name", token(someone.id, claims)],
    ["the name with no claim", token("voice-program")],
    ["the name with another claim", token("voice-program", { ...claims, voice: "other" })],
    ["the name with no end", token("voice-program", { voice: "orders" })],
    ["a sign-in past its end", token("voice-program", { ...claims, until: now - 1000 })],
  ];
  for (const [who, as] of others) {
    assert.equal(await phoneReads("voiceOrders/5", as), NO, `${who} reads one`);
    assert.equal(await phoneAsks("", "voiceOrders", as), NO, `${who} lists them`);
    assert.equal(await writes("voiceOrders/5", { answer: "Done" }, as, ["answer"]), NO, `${who} answers one`);
    assert.equal(await writes("voiceOrders/6", order(), as), NO, `${who} writes one`);
  }
  assert.equal(await phoneReads("voiceOrders/5", token("voice-program", claims)), YES, "the same with all three is the program");
});

test("the program is no person to any function: it is given no account, no page and no pass", async () => {
  const asks: [string, Record<string, unknown>][] = [
    ["account", { ask: "enter" }],
    ["account", { ask: "phone", address: "a" }],
    ["house", { ask: "schedule" }],
    ["house", { ask: "open" }],
    ["voicePass", { ask: "live", live: "live", phone: "p" }],
  ];
  await change("private/owners", { top: "nobody@example.com" });
  const before = [...(await everything()).keys()].sort();
  for (const [name, data] of asks) {
    // Its own sign-in, the name alone, and a custom sign-in under any other name.
    for (const as of [program, token("voice-program"), token("x", {}, { firebase: { sign_in_provider: "custom", identities: {} } })]) {
      assert.deepEqual((await call(name, as, data)).error, { message: "NeedsAccount", status: "UNAUTHENTICATED" }, `${name} ${String(data.ask)}`);
    }
  }
  assert.deepEqual([...(await everything()).keys()].sort(), before, "nothing was made for it");
});

test("an order names the room and the person as the pass does, and holds no account", async () => {
  await empty();
  const [who, live] = [await member(), "live-of-this-test"];
  personal(live);
  const asking = call("trialVoice", null, { ask: "carryOut", room: live, orders: [{ kind: "GiveLeave", person: who.id }, { kind: "SetPlace", person: who.id, place: "1 2:255 reciting 7" }, { kind: "SetWord", number: 7 }] });
  let written: [string, Record<string, unknown>][] = [];
  for (const until = Date.now() + 3000; written.length < 3 && Date.now() < until; ) {
    written = [...(await everything()).entries()].filter(([path]) => path.startsWith("voiceOrders/")).sort(([a], [b]) => (a < b ? -1 : 1));
  }
  assert.deepEqual(written.map(([, order]) => [order.kind, order.word, order.answer]), [["GiveLeave", null, null], ["SetPlace", null, null], ["SetWord", 7, null]]);
  for (const [path, order] of written) {
    assert.match(path, /^voiceOrders\/\d{23}$/);
    const place = order.kind === "SetPlace" ? ["place"] : [];
    assert.deepEqual(Object.keys(order).sort(), ["answer", "at", "kind", ...place, "room", "who", "word"]);
    assert.ok(!JSON.stringify([path, order]).includes(who.id), "no account's id is in an order");
  }
  // Nobody is there to answer: it is not said to be done, and what was asked for is taken away with the leave undone.
  assert.deepEqual((await asking).result, { carried: false, why: "NotAnswered" });
  const left = [...(await everything()).entries()].filter(([path]) => path.startsWith("voiceOrders/")).map(([, order]) => order.kind);
  assert.deepEqual(left, ["TakeLeave"]);
  await did("account", who.token, { ask: "enter" });
});
