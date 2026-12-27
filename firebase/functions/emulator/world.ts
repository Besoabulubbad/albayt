/**
 * The test program of the accounts' trial (docs/research/accounts-on-firebase.md, part 4, step 5): it is not the
 * app, it names no Firebase library, and it speaks to the emulators as anyone on the internet could, over HTTP.
 * Only what sets a scene up (an owners' list, a made-up live) is written as the administrator, which is the
 * emulator's `Bearer owner`.
 */
import assert from "node:assert/strict";
import { appendFileSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { createServer, type Server, type ServerResponse } from "node:http";

export const PROJECT = "demo-albayt";
export const REGION = "europe-west1";
const AUTH = "http://127.0.0.1:9109";
const STORE = "http://127.0.0.1:8180";
const FUNCTIONS = "http://127.0.0.1:5101";
export const HUB = "http://127.0.0.1:4410";
const BASE = `projects/${PROJECT}/databases/(default)/documents`;
const DOCS = `${STORE}/v1/${BASE}`;
const ADMIN = { Authorization: "Bearer owner" };
export const TRIAL_DIR = process.env.TRIAL_DIR ?? "../.trial";

if (PROJECT !== "demo-albayt" || !PROJECT.startsWith("demo-")) throw new Error("the trial runs under a made-up project");

/**
 * One request to an emulator. A connection the emulator did not take (this Mac runs other builds, and an emulator
 * under two hundred requests at once drops some) is tried again; an answer, whatever it says, never is. How often
 * that happened is said at the end, so that it is never a silent help.
 */
let retried = 0;
async function send(url: string, init?: RequestInit): Promise<Response> {
  for (let tries = 0; ; tries += 1) {
    try {
      return await fetch(url, init);
    } catch (error) {
      if (tries >= 5 || !(error instanceof TypeError)) throw error;
      retried += 1;
      await new Promise((resolve) => setTimeout(resolve, 200 * (tries + 1)));
    }
  }
}
process.on("exit", () => {
  if (retried > 0) console.log(`# ${retried} connection(s) to an emulator were not taken and were tried again`);
});

// What is a person's.

/** Everything of a person that a test makes up is noted, so that the emulators' output can be read for it after. */
export function personal(...values: (string | null | undefined)[]): void {
  mkdirSync(TRIAL_DIR, { recursive: true });
  for (const value of values) if (value) appendFileSync(`${TRIAL_DIR}/people.txt`, `${value}\n`);
}

// The database, as the administrator and as a phone.

type Value = Record<string, unknown>;

export function toValue(value: unknown): Value {
  if (value === null || value === undefined) return { nullValue: null };
  if (typeof value === "boolean") return { booleanValue: value };
  if (typeof value === "number") return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: value };
  if (typeof value === "string") return { stringValue: value };
  if (Array.isArray(value)) return { arrayValue: { values: value.map(toValue) } };
  return { mapValue: { fields: toFields(value as Record<string, unknown>) } };
}

export const toFields = (data: Record<string, unknown>): Record<string, Value> =>
  Object.fromEntries(Object.entries(data).map(([name, value]) => [name, toValue(value)]));

export function fromValue(value: Value): unknown {
  if ("nullValue" in value) return null;
  if ("booleanValue" in value) return value.booleanValue;
  if ("integerValue" in value) return Number(value.integerValue);
  if ("doubleValue" in value) return value.doubleValue;
  if ("stringValue" in value) return value.stringValue;
  // The database's own moment, as it writes it (`2026-12-28T00:00:00.000Z`).
  if ("timestampValue" in value) return value.timestampValue;
  if ("arrayValue" in value) {
    return (((value.arrayValue as { values?: Value[] }).values ?? []) as Value[]).map(fromValue);
  }
  if ("mapValue" in value) return fromFields((value.mapValue as { fields?: Record<string, Value> }).fields ?? {});
  throw new Error(`a kind of value the trial does not write: ${Object.keys(value).join(",")}`);
}

export const fromFields = (fields: Record<string, Value>): Record<string, unknown> =>
  Object.fromEntries(Object.entries(fields).map(([name, value]) => [name, fromValue(value)]));

/** Writes a document as the administrator. */
export async function put(path: string, data: Record<string, unknown>): Promise<void> {
  const answer = await send(`${DOCS}/${path}`, {
    method: "PATCH",
    headers: { ...ADMIN, "Content-Type": "application/json" },
    body: JSON.stringify({ fields: toFields(data) }),
  });
  assert.equal(answer.status, 200, `writing ${path} as the administrator`);
}

/** Changes some fields of a document as the administrator, and leaves the rest. */
export async function change(path: string, data: Record<string, unknown>): Promise<void> {
  const mask = Object.keys(data).map((field) => `updateMask.fieldPaths=${encodeURIComponent(field)}`).join("&");
  const answer = await send(`${DOCS}/${path}?${mask}`, {
    method: "PATCH",
    headers: { ...ADMIN, "Content-Type": "application/json" },
    body: JSON.stringify({ fields: toFields(data) }),
  });
  assert.equal(answer.status, 200, `changing ${path} as the administrator`);
}

/** Deletes a document as the administrator. */
export async function remove(path: string): Promise<void> {
  await send(`${DOCS}/${path}`, { method: "DELETE", headers: ADMIN });
}

/** Reads a document as the administrator: its fields, or null when it is not there. */
export async function look(path: string): Promise<Record<string, unknown> | null> {
  const answer = await send(`${DOCS}/${path}`, { headers: ADMIN });
  if (answer.status === 404) return null;
  assert.equal(answer.status, 200, `reading ${path} as the administrator`);
  return fromFields(((await answer.json()) as { fields?: Record<string, Value> }).fields ?? {});
}

/**
 * Everything the database holds, as the administrator: every document of every collection, at any depth, by its
 * path. A document that is not there but has documents under it is walked too.
 */
export async function everything(): Promise<Map<string, Record<string, unknown>>> {
  const all = new Map<string, Record<string, unknown>>();
  const walk = async (parent: string): Promise<void> => {
    const at = parent === "" ? DOCS : `${DOCS}/${parent}`;
    const listed = await send(`${at}:listCollectionIds`, { method: "POST", headers: ADMIN, body: "{}" });
    const ids = ((await listed.json()) as { collectionIds?: string[] }).collectionIds ?? [];
    for (const id of ids) {
      // A list comes in pages; every page is read, or "everything" would be a lie.
      for (let page = ""; ; ) {
        const answer = await send(`${at}/${id}?pageSize=300&showMissing=true${page}`, { headers: ADMIN });
        type Listed = { name: string; createTime?: string; fields?: Record<string, Value> };
        const listed = (await answer.json()) as { documents?: Listed[]; nextPageToken?: string };
        assert.equal(answer.status, 200, `listing ${id}`);
        for (const document of listed.documents ?? []) {
          const path = document.name.split("/documents/")[1];
          // A document with no fields is still a document; one that is only a place others hang under has no time.
          if (document.createTime !== undefined) all.set(path, fromFields(document.fields ?? {}));
          await walk(path);
        }
        if (!listed.nextPageToken) break;
        page = `&pageToken=${encodeURIComponent(listed.nextPageToken)}`;
      }
    }
  };
  await walk("");
  return all;
}

/** Empties both emulators. */
export async function empty(): Promise<void> {
  await send(`${STORE}/emulator/v1/${BASE}`, { method: "DELETE" });
  await send(`${AUTH}/emulator/v1/projects/${PROJECT}/accounts`, { method: "DELETE" });
}

const part = (value: object): string => Buffer.from(JSON.stringify(value)).toString("base64url");

/**
 * A sign-in's token as a phone would hold it, made here: the emulators take unsigned tokens, and nothing but an
 * emulator does. [claims] are what the sign-in carries, [more] changes a field of the token itself.
 */
export function token(id: string, claims: Record<string, unknown> = {}, more: Record<string, unknown> = {}): string {
  const now = Math.floor(Date.now() / 1000);
  const body = {
    iss: `https://securetoken.google.com/${PROJECT}`,
    aud: PROJECT,
    sub: id,
    user_id: id,
    iat: now,
    auth_time: now,
    exp: now + 3600,
    firebase: { sign_in_provider: "google.com", identities: {} },
    ...claims,
    ...more,
  };
  return `${part({ alg: "none", typ: "JWT" })}.${part(body)}.`;
}

const bearer = (as: string | null): Record<string, string> => (as === null ? {} : { Authorization: `Bearer ${as}` });

/** What a phone gets when it tries: the status alone says whether the rules let it. 200 is yes, 403 is no. */
export const phoneReads = async (path: string, as: string | null): Promise<number> =>
  (await send(`${DOCS}/${path}`, { headers: bearer(as) })).status;

/** A phone's reading with what came back. */
export async function phoneGets(path: string, as: string | null): Promise<Record<string, unknown> | null> {
  const answer = await send(`${DOCS}/${path}`, { headers: bearer(as) });
  if (answer.status !== 200) return null;
  return fromFields(((await answer.json()) as { fields?: Record<string, Value> }).fields ?? {});
}

/** A phone asks for documents of a collection [under] a parent ("" for the top) where a field equals a value. */
export async function phoneAsks(
  under: string,
  collection: string,
  as: string | null,
  where?: { field: string; op: string; value: unknown },
): Promise<number> {
  const structuredQuery: Record<string, unknown> = { from: [{ collectionId: collection }] };
  if (where !== undefined) {
    const value = Array.isArray(where.value) ? toValue(where.value) : toValue(where.value);
    structuredQuery.where = { fieldFilter: { field: { fieldPath: where.field }, op: where.op, value } };
  }
  const answer = await send(`${under === "" ? DOCS : `${DOCS}/${under}`}:runQuery`, {
    method: "POST",
    headers: { ...bearer(as), "Content-Type": "application/json" },
    body: JSON.stringify({ structuredQuery }),
  });
  return answer.status;
}

export type Writing = "create" | "update" | "delete";

/** A phone tries to write. */
export async function phoneWrites(path: string, how: Writing, as: string | null): Promise<number> {
  if (how === "delete") return (await send(`${DOCS}/${path}`, { method: "DELETE", headers: bearer(as) })).status;
  const exists = how === "update";
  const answer = await send(`${DOCS}/${path}?currentDocument.exists=${exists}`, {
    method: "PATCH",
    headers: { ...bearer(as), "Content-Type": "application/json" },
    body: JSON.stringify({ fields: toFields({ role: "TopOwner", name: "x", id: "x", state: "Sent" }) }),
  });
  return answer.status;
}

/** The program beside the voice server writes an order's answer, and no other field of it. */
export async function answers(path: string, as: string | null, answer = "Done"): Promise<number> {
  const written = await send(`${DOCS}/${path}?updateMask.fieldPaths=answer`, {
    method: "PATCH",
    headers: { ...bearer(as), "Content-Type": "application/json" },
    body: JSON.stringify({ fields: toFields({ answer }) }),
  });
  return written.status;
}

/** Which lines of the rules were reached since the emulator started: the emulator's own report. */
export async function ruleCoverage(): Promise<unknown> {
  const answer = await send(`${STORE}/emulator/v1/projects/${PROJECT}:ruleCoverage`);
  assert.equal(answer.status, 200);
  return answer.json();
}

// The sign-ins.

export interface Person {
  /** Firebase's id for the sign-in. */
  id: string;
  /** The provider's own lasting id. */
  sub: string;
  email: string;
  fullName: string;
  token: string;
  refresh: string;
}

let people = 0;

/**
 * A sign-in with a made-up Google answer: everything after Google's sheet. The emulator takes plain JSON in place
 * of Google's token. Every address is made up, on example.com.
 */
export async function signIn(given: { sub?: string; email?: string; fullName?: string; verified?: boolean } = {}): Promise<Person> {
  people += 1;
  const tag = `${process.pid}-${people}-${Math.random().toString(36).slice(2, 8)}`;
  const sub = given.sub ?? `google-${tag}`;
  const email = given.email ?? `person-${tag}@example.com`;
  const fullName = given.fullName ?? `Full Name ${tag}`;
  const google = {
    sub,
    email,
    email_verified: given.verified ?? true,
    name: fullName,
    picture: `https://example.com/photos/${tag}.png`,
  };
  const answer = await send(`${AUTH}/identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=made-up`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      postBody: `id_token=${encodeURIComponent(JSON.stringify(google))}&providerId=google.com`,
      requestUri: "http://localhost",
      returnSecureToken: true,
      returnIdpCredential: true,
    }),
  });
  const said = (await answer.json()) as { idToken?: string; refreshToken?: string; localId?: string };
  assert.equal(answer.status, 200, "the Authentication emulator takes a made-up Google answer");
  const person = { id: said.localId as string, sub, email, fullName, token: said.idToken as string, refresh: said.refreshToken as string };
  personal(person.id, sub, email, fullName, google.picture);
  return person;
}

/** Renews a sign-in's token, as a phone does. Null when the sign-in can no longer be renewed. */
export async function renew(person: Person): Promise<string | null> {
  const answer = await send(`${AUTH}/securetoken.googleapis.com/v1/token?key=made-up`, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: `grant_type=refresh_token&refresh_token=${encodeURIComponent(person.refresh)}`,
  });
  if (answer.status !== 200) return null;
  person.token = ((await answer.json()) as { id_token: string }).id_token;
  return person.token;
}

/** What a token says, read without checking it. */
export const said = (jwt: string): Record<string, unknown> =>
  JSON.parse(Buffer.from(jwt.split(".")[1], "base64url").toString()) as Record<string, unknown>;

/** A sign-in as the Authentication emulator keeps it, as the administrator. Null when it is gone. */
export async function signInKept(id: string): Promise<Record<string, unknown> | null> {
  const answer = await send(`${AUTH}/identitytoolkit.googleapis.com/v1/projects/${PROJECT}/accounts:lookup`, {
    method: "POST",
    headers: { ...ADMIN, "Content-Type": "application/json" },
    body: JSON.stringify({ localId: [id] }),
  });
  const users = ((await answer.json()) as { users?: Record<string, unknown>[] }).users;
  return users?.[0] ?? null;
}

// The functions, in the callable form over plain HTTP.

export interface Called {
  status: number;
  /** `{done}` or `{refused}`, when the function answered. */
  result?: { done?: Record<string, unknown>; refused?: string; why?: string | null } & Record<string, unknown>;
  /** The callable's own error, when it refused to answer at all. */
  error?: { status: string; message: string };
}

export async function call(name: string, as: string | null, data: Record<string, unknown>): Promise<Called> {
  const answer = await send(`${FUNCTIONS}/${PROJECT}/${REGION}/${name}`, {
    method: "POST",
    headers: { ...bearer(as), "Content-Type": "application/json" },
    body: JSON.stringify({ data }),
  });
  const body = (await answer.json()) as { result?: Called["result"]; error?: Called["error"] };
  return { status: answer.status, result: body.result, error: body.error };
}

/** The function answered, and granted. */
export async function did(name: string, as: string, data: Record<string, unknown>): Promise<Record<string, unknown>> {
  const called = await call(name, as, data);
  assert.ok(called.result?.done, `${name} ${String(data.ask)}: ${JSON.stringify(called)}`);
  return called.result.done;
}

/** The function answered, and refused: the rules' word. */
export async function refusal(name: string, as: string, data: Record<string, unknown>): Promise<string> {
  const called = await call(name, as, data);
  assert.ok(called.result?.refused, `${name} ${String(data.ask)} was not refused: ${JSON.stringify(called)}`);
  return called.result.refused;
}

/** A sign-in and its first request: a member with an account. */
export async function member(given: Parameters<typeof signIn>[0] = {}): Promise<Person> {
  const person = await signIn(given);
  const entered = await did("account", person.token, { ask: "enter" });
  personal((entered.account as { number: string }).number);
  return person;
}

export const KINDS = ["Visitor", "Member", "Reciter", "Moderator", "SeniorModerator", "Owner", "TopOwner"] as const;
export type Kind = (typeof KINDS)[number];

/**
 * The seven kinds of person, each made as it would be: the two owners by the owners' list at their sign-in, and the
 * rest by a role the top owner gives. Every token is renewed, so it carries the claim. The visitor is nobody.
 */
export async function cast(): Promise<Record<Kind, Person | null>> {
  const top = `top-${Math.random().toString(36).slice(2, 10)}@example.com`;
  const other = `owner-${Math.random().toString(36).slice(2, 10)}@example.com`;
  await put("private/owners", { top, others: [other] });
  const made: Record<Kind, Person | null> = {
    Visitor: null,
    Member: await member(),
    Reciter: await member(),
    Moderator: await member(),
    SeniorModerator: await member(),
    Owner: await member({ email: other }),
    TopOwner: await member({ email: top }),
  };
  for (const kind of ["Reciter", "Moderator", "SeniorModerator"] as const) {
    await did("house", (made.TopOwner as Person).token, { ask: "give", of: (made[kind] as Person).id, to: kind });
  }
  for (const kind of KINDS) if (made[kind] !== null) await renew(made[kind]);
  return made;
}

/** The voice server's key of this run, made up by `firebase/emulator.sh`. Noted, so the output is read for it. */
export function voiceKey(): { name: string; secret: string } {
  const lines = readFileSync(".secret.local", "utf8").split("\n");
  const value = (name: string): string => (lines.find((line) => line.startsWith(`${name}=`)) ?? "").split("=")[1];
  const key = { name: value("LIVEKIT_API_KEY"), secret: value("LIVEKIT_API_SECRET") };
  mkdirSync(TRIAL_DIR, { recursive: true });
  writeFileSync(`${TRIAL_DIR}/secrets.txt`, `${key.secret}\n`);
  return key;
}

/** A tick or a sweep at a moment the test names. */
export async function clock(ask: "tick" | "sweep", now: number): Promise<Record<string, number>> {
  const called = await call("trialClock", null, { ask, now });
  assert.equal(called.status, 200, JSON.stringify(called));
  return called.result as unknown as Record<string, number>;
}

/** The whole text of everything the database holds, paths and values, for looking a string up in all of it. */
export async function allText(): Promise<string> {
  return JSON.stringify([...(await everything()).entries()]);
}

// What would have been sent.

export interface Sent {
  to: { topic?: string; condition?: string; fid?: string };
  data: Record<string, string>;
  ttlMs: number;
  /** On a word a phone shows nothing for. */
  quiet?: true;
}

/**
 * Cloud Messaging has no emulator. The functions in the emulator hand every message to this listener, which keeps
 * it for the test to read and answers as Cloud Messaging would: an address that begins with `dead` is no longer
 * registered. Nothing is sent anywhere.
 */
export class Wire {
  /** The words to phones, one by one. */
  readonly sent: Sent[] = [];
  /** The words to the one subject there is (`house.ts`, `Moved`). They are apart: they are to nobody by name. */
  readonly toSubjects: Sent[] = [];
  /** Run as a word to a subject arrives, before it is answered: what a phone that hears it does at once. */
  atOnce: () => Promise<void> = async () => {};
  /** How Cloud Messaging answers a word to a subject. "never": it takes it and says nothing. */
  subjects: "sent" | "failed" | "never" | { afterMs: number } = "sent";
  private server: Server | undefined;

  async open(): Promise<void> {
    const port = Number(new URL(process.env.TRIAL_SINK ?? "http://127.0.0.1:9311").port);
    this.server = createServer((request, response) => {
      let body = "";
      request.on("data", (chunk) => (body += chunk));
      request.on("end", () => {
        const message = JSON.parse(body) as Sent;
        if (message.to.fid === undefined) void this.toASubject(message, response);
        else {
          this.sent.push(message);
          response.end(message.to.fid.startsWith("dead") ? "gone" : "sent");
        }
      });
    });
    await new Promise<void>((resolve) => (this.server as Server).listen(port, "127.0.0.1", resolve));
  }

  private async toASubject(message: Sent, response: ServerResponse): Promise<void> {
    this.toSubjects.push(message);
    await this.atOnce();
    if (this.subjects === "never") return;
    if (typeof this.subjects === "object") await new Promise((over) => setTimeout(over, (this.subjects as { afterMs: number }).afterMs));
    if (this.subjects === "failed") response.statusCode = 503;
    response.end("sent");
  }

  async close(): Promise<void> {
    const closed = new Promise((resolve) => (this.server as Server).close(resolve));
    (this.server as Server).closeAllConnections();
    await closed;
  }

  /** What was sent to phones since the last look, and forgets it. */
  take(): Sent[] {
    return this.sent.splice(0);
  }

  /** What was sent to a subject since the last look, and forgets it. */
  takeOfSubjects(): Sent[] {
    return this.toSubjects.splice(0);
  }
}

/** A phone's messaging address, made up. */
export function address(prefix = "fid"): string {
  const made = `${prefix}-${Math.random().toString(36).slice(2, 12)}${Math.random().toString(36).slice(2, 12)}`;
  personal(made);
  return made;
}
