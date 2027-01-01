/**
 * `house`: what is asked of the owner's page («إدارة البيت», ADR 0040, ADR 0041, ADR 0054). Who may ask what is
 * `houseRefusal`'s, and who may give which role is `changeRole`'s: both are the rules' own (`rules.ts`). Who asks is
 * read from the checked sign-in and their role from their account's record at that moment, never from the request.
 */
import { type DocumentSnapshot, FieldValue } from "firebase-admin/firestore";
import { type AccountRecord, type Answer, type House, type LineTold, Failed, GONE, LIVES, SERVER } from "./house.js";
import { accountOf, claim, done, nameKey, refused, tellPhones } from "./house.js";
import { roleChanged } from "./onair.js";
import * as rules from "./rules.js";
import { subjectsKept } from "./subjects.js";

/** A person as the asker's role may see them: the full name to an owner and a «مشرف أول», the email to an owner. */
export interface PersonRow {
  id: string;
  name: string | null;
  picture: number | null;
  number: string;
  role: rules.Role;
  since: number;
  fullName?: string | null;
  email?: string | null;
  canBe: rules.Role[];
}

const AT_ONCE = 100;

async function rows(house: House, by: rules.Holder, people: Map<string, AccountRecord>): Promise<PersonRow[]> {
  const ids = [...people.keys()];
  // The email is asked of Authentication, where alone it is kept, and only for an asker who may see it.
  const emails = new Map<string, string | null>();
  if (rules.seesEmails(by.role)) {
    for (let from = 0; from < ids.length; from += AT_ONCE) {
      const found = await house.auth.getUsers(ids.slice(from, from + AT_ONCE).map((uid) => ({ uid })));
      for (const user of found.users) emails.set(user.uid, user.email ?? null);
    }
  }
  return ids.map((id) => {
    const kept = people.get(id) as AccountRecord;
    const row: PersonRow = {
      id,
      name: kept.name,
      picture: kept.picture,
      number: kept.number,
      role: kept.role,
      since: kept.since,
      canBe: rules.canBe(by, { id, role: kept.role }),
    };
    // Who is shown the full name is the rules' to say (`seesFullNames`), never this function's.
    if (rules.seesFullNames(by.role)) row.fullName = kept.fullName ?? null;
    if (rules.seesEmails(by.role)) row.email = emails.get(id) ?? null;
    return row;
  });
}

/** Gives [of] the role [to]; taking a role away is giving "Member". */
export async function give(
  house: House,
  by: string,
  of: unknown,
  to: unknown,
  at: number,
  failClaim = false,
): Promise<Answer<{ line: rules.RoleLine; quiet: boolean }>> {
  if (typeof of !== "string" || of.length === 0 || of.includes("/")) throw new Failed("invalid-argument", "Person");
  if (!rules.isRole(to)) throw new Failed("invalid-argument", "Role");
  const { db } = house;
  const said = await db.runTransaction(async (tx) => {
    const [asker, person] = await tx.getAll(db.doc(`accounts/${by}`), db.doc(`accounts/${of}`));
    if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
    const byRole = (asker.data() as AccountRecord).role;
    // Someone who has no account is a visitor, and the rule says what a visitor may be given.
    const ofRole = person.exists ? (person.data() as AccountRecord).role : "Visitor";
    const answer = rules.changeRole({ id: by, role: byRole }, { id: of, role: ofRole }, to, at);
    if ("refused" in answer) return answer;
    tx.update(person.ref, { role: answer.given.to, roleAt: at, claimOwed: true });
    tx.create(db.collection("record").doc(), { ...answer.given, quiet: answer.quiet });
    return answer;
  });
  if ("refused" in said) return refused(said.refused);

  if (!failClaim) await claim(house, of, said.given.to);
  await roleChanged(house, of, said.given.to, at);
  if (said.given.from === "Owner") {
    // An owner who was unmade is taken off the owners' list too, so that the next sign-in does not give it back.
    const email = (await house.auth.getUser(of)).email;
    if (email) await db.doc("private/owners").update({ others: FieldValue.arrayRemove(email, email.toLowerCase()) });
  }
  // "Losing a role is one quiet line and no notification": the phone is still told, so that it asks who its person
  // is now, and shows nothing.
  await tellPhones(house, of, said.quiet ? { kind: "role-taken" } : { kind: "role-given", role: said.given.to });
  return done({ line: said.given, quiet: said.quiet });
}

/** The list of everyone: the owners'. */
export async function browse(house: House, by: string): Promise<Answer<{ people: PersonRow[] }>> {
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "Browse");
  if (refusal !== null) return refused(refusal);
  const everyone = await house.db.collection("accounts").orderBy("since", "desc").limit(500).get();
  const people = new Map(everyone.docs.map((kept) => [kept.id, kept.data() as AccountRecord]));
  return done({ people: await rows(house, { id: by, role: asker.role }, people) });
}

/** One person: by the name people see, the full name, the account number, or the whole email. */
export async function find(
  house: House,
  by: string,
  how: unknown,
  text: unknown,
): Promise<Answer<{ people: PersonRow[] }>> {
  if (typeof text !== "string" || text.length === 0 || text.length > 320) throw new Failed("invalid-argument", "Text");
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "Find");
  if (refusal !== null) return refused(refusal);
  const { db, auth } = house;
  const people = new Map<string, AccountRecord>();
  const add = async (id: string | undefined): Promise<void> => {
    const kept = id === undefined ? undefined : await db.doc(`accounts/${id}`).get();
    if (kept?.exists) people.set(kept.id, kept.data() as AccountRecord);
  };
  if (how === "number") {
    if (rules.numberWellFormed(text)) await add((await db.doc(`numbers/${text}`).get()).get("id") as string | undefined);
  } else if (how === "email") {
    await add(await auth.getUserByEmail(text).then((user) => user.uid, () => undefined));
  } else if (how === "name") {
    const named = await db.collection("accounts").where("name", "==", rules.nameAsKept(text)).limit(20).get();
    for (const kept of named.docs) people.set(kept.id, kept.data() as AccountRecord);
  } else if (how === "fullName") {
    // The whole full name, whatever its letters' case; never a part of it.
    const key = nameKey(rules.nameAsKept(text));
    const named = key === "" ? null : await db.collection("accounts").where("fullNameKey", "==", key).limit(20).get();
    for (const kept of named?.docs ?? []) people.set(kept.id, kept.data() as AccountRecord);
  } else {
    throw new Failed("invalid-argument", "How");
  }
  return done({ people: await rows(house, { id: by, role: asker.role }, people) });
}

/**
 * A line of the record with the two people as anyone may see them beside it: the name each chose and the number of
 * their picture. Both are null for a person whose account was deleted, and for the service itself.
 */
export interface RecordRow extends rules.RoleLine {
  quiet: boolean;
  byName: string | null;
  ofName: string | null;
  byPicture: number | null;
  ofPicture: number | null;
}

/** A line of the record about a part of the app, with the two people as anyone may see them beside it. */
export interface PartRow extends rules.PartLine {
  byName: string | null;
  ofName: string | null;
  byPicture: number | null;
  ofPicture: number | null;
}

/**
 * The record of changes, newest first: the owners'. A role given or taken is in `lines`, as it has been; a part
 * opened or closed (O6) is in `parts`, beside it, so that an app from before the parts' lines reads the record it
 * knows. The newest 200 lines of both together are read.
 */
export async function record(house: House, by: string): Promise<Answer<{ lines: RecordRow[]; parts: PartRow[] }>> {
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "ReadRecord");
  if (refusal !== null) return refused(refusal);
  const { db } = house;
  const kept = await db.collection("record").orderBy("at", "desc").limit(200).get();
  const all = kept.docs.map((line) => line.data() as Record<string, unknown>);
  const lines = all.filter((line) => !("part" in line)) as unknown as (rules.RoleLine & { quiet: boolean })[];
  const parts = all.filter((line) => "part" in line) as unknown as rules.PartLine[];
  const named = [...lines.flatMap((line) => [line.by, line.of]), ...parts.flatMap((line) => [line.by, line.of])];
  const ids = [...new Set(named)].filter((id): id is string => id !== null && id !== GONE && id !== SERVER);
  const names = new Map<string, string | null>();
  const pictures = new Map<string, number | null>();
  if (ids.length > 0) {
    const accounts = await db.getAll(...ids.map((id) => db.doc(`accounts/${id}`)));
    for (const account of accounts) {
      names.set(account.id, (account.get("name") as string | undefined) ?? null);
      pictures.set(account.id, (account.get("picture") as number | undefined) ?? null);
    }
  }
  const faces = (line: { by: string; of: string | null }) => ({
    byName: names.get(line.by) ?? null,
    ofName: line.of === null ? null : (names.get(line.of) ?? null),
    byPicture: pictures.get(line.by) ?? null,
    ofPicture: line.of === null ? null : (pictures.get(line.of) ?? null),
  });
  return done({
    lines: lines.map((line) => ({ ...line, ...faces(line) })),
    parts: parts.map((line) => ({ ...line, ...faces(line) })),
  });
}

export type Access = rules.Access;
/** Until an owner says otherwise (ADR 0040): «دراسة» is open for everyone; ضِياء and فُرقان are closed. */
export const PARTS_AT_FIRST: Record<string, Access> = { study: "Everyone", diyaa: "Closed", furqan: "Closed" };

/** What is open for whom: the owners'. The people a part is open for are kept apart from what everyone reads. */
export async function parts(
  house: House,
  by: string,
): Promise<Answer<{ parts: Record<string, { access: Access; people: string[] }> }>> {
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "ReadParts");
  if (refusal !== null) return refused(refusal);
  const [states, lists] = await house.db.getAll(house.db.doc("house/parts"), house.db.doc("private/parts"));
  const access = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
  const chosen = (lists.get("chosen") as Record<string, string[]> | undefined) ?? {};
  return done({
    parts: Object.fromEntries(
      Object.entries(access).map(([part, state]) => [part, { access: state, people: chosen[part] ?? [] }]),
    ),
  });
}

/**
 * The announcement line as an owner is given it: none written, and not shown, until an owner writes one (O8). [told]:
 * these very words were sent to the phones. [last] is when a line of the house was last sent, of these words or of
 * others: another is sent a day after it.
 */
export interface KeptAnnouncement {
  text: string;
  shown: boolean;
  told: boolean;
  last: number | null;
}

/** The line as the house keeps it, with what was last sent to the phones of it (`last`), which outlives a change. */
interface Line {
  text: string;
  shown: boolean;
  last: rules.ToldLine | null;
}

const lineOf = (kept: DocumentSnapshot): Line => ({
  text: (kept.get("text") as string | undefined) ?? "",
  shown: kept.get("shown") === true,
  last: (kept.get("last") as rules.ToldLine | undefined) ?? null,
});

const asGiven = ({ text, shown, last }: Line): KeptAnnouncement => ({
  text,
  shown,
  told: last !== null && last.text === text,
  last: last?.at ?? null,
});

const lineKept = async (house: House): Promise<Line> => lineOf(await house.db.doc("house/announcement").get());

/**
 * The parts of the app that are open for whoever asks: those open for everyone, and those opened for them by name;
 * and the announcement line while it is shown ("when on, everyone sees it"), or null. Any signed-in person asks it
 * of themselves; it names nobody else, and says nothing of a part that is not theirs. [told] is when the line that is
 * shown was sent to the phones, or null: a phone that heard of it shows the line once by it.
 */
export async function open(
  house: House,
  by: string,
): Promise<Answer<{ open: string[]; line: string | null; told: number | null }>> {
  const asker = await accountOf(house, by);
  const states = await house.db.doc("house/parts").get();
  const access = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
  const mine = new Set(asker.open ?? []);
  const theirs = (part: string): boolean => access[part] === "Everyone" || (access[part] === "Chosen" && mine.has(part));
  const said = await lineKept(house);
  const line = said.shown && said.text.length > 0 ? said.text : null;
  return done({
    open: Object.keys(access).filter(theirs).sort(),
    line,
    told: line !== null && said.last?.text === line ? said.last.at : null,
  });
}

const personId = (id: unknown): id is string => typeof id === "string" && id.length > 0 && !id.includes("/");

/**
 * A part is changed as the rules decide (`changePart`): its own state, or one person's switch. What is so already
 * is done and writes nothing; a change is kept, said on each person's account it opens or closes the part for, and
 * written in the record.
 */
async function changePart(house: House, by: string, part: string, ask: rules.PartAsk, at: number): Promise<Answer> {
  const { db } = house;
  const named = "to" in ask ? ask.to.people : ask.open ? [ask.person] : [];
  return db.runTransaction(async (tx) => {
    const asker = await tx.get(db.doc(`accounts/${by}`));
    if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
    const [states, lists] = await tx.getAll(db.doc("house/parts"), db.doc("private/parts"));
    const was = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
    const chosen = (lists.get("chosen") as Record<string, string[]> | undefined) ?? {};
    const before = was[part] === "Chosen" ? (chosen[part] ?? []) : [];
    const found = named.length === 0 ? [] : await tx.getAll(...named.map((id) => db.doc(`accounts/${id}`)));
    const said = rules.changePart(
      { id: by, role: (asker.data() as AccountRecord).role },
      part,
      Object.hasOwn(was, part) ? { access: was[part], people: before } : null,
      ask,
      at,
      found.filter((account) => account.exists).map((account) => account.id),
    );
    if ("refused" in said) return refused(said.refused);
    if ("same" in said) return done({});
    const people = said.access.people;
    tx.set(states.ref, { parts: { ...was, [part]: said.access.access } });
    tx.set(lists.ref, { chosen: { ...chosen, [part]: people } });
    for (const id of people.filter((person) => !before.includes(person))) {
      tx.update(db.doc(`accounts/${id}`), { open: FieldValue.arrayUnion(part) });
    }
    for (const id of before.filter((person) => !people.includes(person))) {
      tx.update(db.doc(`accounts/${id}`), { open: FieldValue.arrayRemove(part) });
    }
    tx.create(db.collection("record").doc(), said.line);
    return done({});
  });
}

/** Opens or closes a part: for nobody, for the people named, or for everyone (O6). */
export async function setPart(
  house: House,
  by: string,
  part: unknown,
  access: unknown,
  named: unknown,
  at: number,
): Promise<Answer> {
  if (typeof part !== "string") throw new Failed("invalid-argument", "Part");
  if (access !== "Closed" && access !== "Chosen" && access !== "Everyone") throw new Failed("invalid-argument", "Access");
  const people = access === "Chosen" ? named : [];
  if (!Array.isArray(people) || !people.every(personId) || people.length > AT_ONCE) {
    throw new Failed("invalid-argument", "People");
  }
  return changePart(house, by, part, { to: { access, people: [...new Set(people)] } }, at);
}

/** One person's switch (O4, «مفتوح له»): the part opened for them by name, or closed for them. */
export async function partFor(
  house: House,
  by: string,
  part: unknown,
  person: unknown,
  open: unknown,
  at: number,
): Promise<Answer> {
  if (typeof part !== "string") throw new Failed("invalid-argument", "Part");
  if (!personId(person)) throw new Failed("invalid-argument", "Person");
  if (typeof open !== "boolean") throw new Failed("invalid-argument", "Open");
  return changePart(house, by, part, { person, open }, at);
}

/** The people a part is open for by name (the list «غيّرهم» opens, O6): the owners', as an owner sees a person. */
export async function chosen(house: House, by: string, part: unknown): Promise<Answer<{ people: PersonRow[] }>> {
  if (typeof part !== "string") throw new Failed("invalid-argument", "Part");
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "ReadParts");
  if (refusal !== null) return refused(refusal);
  const { db } = house;
  const [states, lists] = await db.getAll(db.doc("house/parts"), db.doc("private/parts"));
  const access = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
  if (!Object.hasOwn(access, part)) return refused("NoSuchPart");
  const named = access[part] === "Chosen" ? ((lists.get("chosen") as Record<string, string[]> | undefined)?.[part] ?? []) : [];
  const people = new Map<string, AccountRecord>();
  const found = named.length === 0 ? [] : await db.getAll(...named.map((id) => db.doc(`accounts/${id}`)));
  for (const account of found) if (account.exists) people.set(account.id, account.data() as AccountRecord);
  return done({ people: await rows(house, { id: by, role: asker.role }, people) });
}

/** What an owner sets of the house besides roles and parts: the question subjects, and the announcement line. */
export async function settings(
  house: House,
  by: string,
): Promise<Answer<{ subjects: rules.Subject[]; announcement: KeptAnnouncement }>> {
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "ReadSubjects") ?? rules.houseRefusal(asker.role, "ReadAnnouncement");
  if (refusal !== null) return refused(refusal);
  const subjects = subjectsKept(await house.db.doc("house/subjects").get());
  return done({ subjects, announcement: asGiven(await lineKept(house)) });
}

/** The longest text a subject's field is read at all: far past what the rules allow, so that they say why. */
const FIELD = 500;

const text = (value: unknown): value is string => typeof value === "string" && value.length <= FIELD;

function subjectList(given: unknown, draft: boolean): rules.SubjectDraft[] {
  const well = (one: unknown): one is rules.SubjectDraft => {
    if (typeof one !== "object" || one === null) return false;
    const { id, name, about } = one as Record<string, unknown>;
    const idIsWell = typeof id === "string" ? id.length > 0 && id.length <= 64 : draft && (id === null || id === undefined);
    return idIsWell && text(name) && text(about);
  };
  if (!Array.isArray(given) || given.length > 4 * AT_ONCE || !given.every(well)) {
    throw new Failed("invalid-argument", "Subjects");
  }
  return given.map((one) => ({ id: one.id ?? null, name: one.name, about: one.about }));
}

/**
 * Makes the question subjects [to] (O7). [read] is the list the page that asks was showing: when the kept list is
 * another, nothing is written and the rules say so. A new subject is given an id of the service's own.
 */
export async function setSubjects(
  house: House,
  by: string,
  read: unknown,
  to: unknown,
): Promise<Answer<{ subjects: rules.Subject[] }>> {
  const was = subjectList(read, false) as rules.Subject[];
  const asked = subjectList(to, true);
  const { db } = house;
  return db.runTransaction(async (tx) => {
    const asker = await tx.get(db.doc(`accounts/${by}`));
    if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
    const kept = await tx.get(db.doc("house/subjects"));
    const refusal = rules.subjectsRefusal((asker.data() as AccountRecord).role, subjectsKept(kept), was, asked);
    if (refusal !== null) return refused(refusal);
    const subjects = rules.subjectsAsKept(asked).map((one) => ({ ...one, id: one.id ?? db.collection("house").doc().id }));
    tx.set(kept.ref, { list: subjects });
    return done({ subjects });
  });
}

/** Writes the announcement line and shows or hides it (O8). */
export async function setAnnouncement(
  house: House,
  by: string,
  line: unknown,
  shown: unknown,
): Promise<Answer<{ announcement: KeptAnnouncement }>> {
  if (!text(line)) throw new Failed("invalid-argument", "Text");
  if (typeof shown !== "boolean") throw new Failed("invalid-argument", "Shown");
  const asker = await accountOf(house, by);
  const refusal = rules.announcementRefusal(asker.role, line, shown);
  if (refusal !== null) return refused(refusal);
  const written = { text: rules.announcementAsKept(line), shown };
  const { last } = await lineKept(house);
  // What was last sent stays beside the new words: it is what a day is counted from.
  await house.db.doc("house/announcement").set(written, { merge: true });
  return done({ announcement: asGiven({ ...written, last }) });
}

/** How long the word of a line waits for a phone that is off: as long as no other line may be sent. */
export const TOLD_LINE_MS = 24 * 60 * 60_000;

/**
 * Sends the line that is shown to the phones of everyone signed in, as a notification (O8; ADR 0054, amended a fourth
 * time). [read] is the line the owner's page was showing. It is kept as sent first and the word leaves after, so that
 * two owners who press together send one. A word Cloud Messaging did not take was not sent: what was kept before is
 * put back, and the press fails and can be tried again.
 */
export async function tellLine(
  house: House,
  by: string,
  read: unknown,
  at: number,
): Promise<Answer<{ announcement: KeptAnnouncement }>> {
  if (!text(read)) throw new Failed("invalid-argument", "Read");
  const asker = await accountOf(house, by);
  const { db } = house;
  const doc = db.doc("house/announcement");
  const judged = await db.runTransaction(async (tx) => {
    const kept = lineOf(await tx.get(doc));
    const refusal = rules.tellingRefusal(asker.role, kept, read, kept.last, at);
    if (refusal === null) tx.update(doc, { last: { text: kept.text, at } });
    return { kept, refusal };
  });
  if (judged.refusal !== null) return refused(judged.refusal);
  const { text: words, shown, last: before } = judged.kept;
  const word: LineTold = { to: { topic: LIVES }, data: { kind: "line-told" }, ttlMs: TOLD_LINE_MS, quiet: true };
  if ((await house.tell(word)) !== "sent") {
    await db.runTransaction(async (tx) => {
      const { last } = lineOf(await tx.get(doc));
      if (last?.at === at && last.text === words) tx.update(doc, { last: before ?? FieldValue.delete() });
    });
    throw new Failed("unavailable", "Telling");
  }
  return done({ announcement: { text: words, shown, told: true, last: at } });
}
