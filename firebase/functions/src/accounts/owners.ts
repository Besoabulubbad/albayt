/**
 * `house`: what is asked of the owner's page («إدارة البيت», ADR 0040, ADR 0041, ADR 0054). Who may ask what is
 * `houseRefusal`'s, and who may give which role is `changeRole`'s: both are the rules' own (`rules.ts`). Who asks is
 * read from the checked sign-in and their role from their account's record at that moment, never from the request.
 */
import { FieldValue } from "firebase-admin/firestore";
import { type AccountRecord, type Answer, type House, Failed, GONE, SERVER } from "./house.js";
import { accountOf, claim, done, nameKey, refused, tellPhones } from "./house.js";
import { roleChanged } from "./onair.js";
import * as rules from "./rules.js";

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

/** The record of changes, newest first: the owners'. */
export async function record(house: House, by: string): Promise<Answer<{ lines: RecordRow[] }>> {
  const asker = await accountOf(house, by);
  const refusal = rules.houseRefusal(asker.role, "ReadRecord");
  if (refusal !== null) return refused(refusal);
  const { db } = house;
  const kept = await db.collection("record").orderBy("at", "desc").limit(200).get();
  const lines = kept.docs.map((line) => line.data() as rules.RoleLine & { quiet: boolean });
  const ids = [...new Set(lines.flatMap((line) => [line.by, line.of]))].filter((id) => id !== GONE && id !== SERVER);
  const names = new Map<string, string | null>();
  const pictures = new Map<string, number | null>();
  if (ids.length > 0) {
    const accounts = await db.getAll(...ids.map((id) => db.doc(`accounts/${id}`)));
    for (const account of accounts) {
      names.set(account.id, (account.get("name") as string | undefined) ?? null);
      pictures.set(account.id, (account.get("picture") as number | undefined) ?? null);
    }
  }
  return done({
    lines: lines.map((line) => ({
      ...line,
      byName: names.get(line.by) ?? null,
      ofName: names.get(line.of) ?? null,
      byPicture: pictures.get(line.by) ?? null,
      ofPicture: pictures.get(line.of) ?? null,
    })),
  });
}

export type Access = "Closed" | "Chosen" | "Everyone";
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
 * The parts of the app that are open for whoever asks: those open for everyone, and those opened for them by name.
 * Any signed-in person asks it of themselves; it names nobody else, and says nothing of a part that is not theirs.
 */
export async function open(house: House, by: string): Promise<Answer<{ open: string[] }>> {
  const asker = await accountOf(house, by);
  const states = await house.db.doc("house/parts").get();
  const access = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
  const mine = new Set(asker.open ?? []);
  const theirs = (part: string): boolean => access[part] === "Everyone" || (access[part] === "Chosen" && mine.has(part));
  return done({ open: Object.keys(access).filter(theirs).sort() });
}

/** Opens or closes a part: for nobody, for the people named, or for everyone. */
export async function setPart(
  house: House,
  by: string,
  part: unknown,
  access: unknown,
  named: unknown,
): Promise<Answer> {
  if (typeof part !== "string") throw new Failed("invalid-argument", "Part");
  if (access !== "Closed" && access !== "Chosen" && access !== "Everyone") throw new Failed("invalid-argument", "Access");
  const people = access === "Chosen" ? named : [];
  const listed = Array.isArray(people) && people.every((id) => typeof id === "string" && id.length > 0 && !id.includes("/"));
  if (!listed || people.length > AT_ONCE) throw new Failed("invalid-argument", "People");
  const { db } = house;
  return db.runTransaction(async (tx) => {
    const asker = await tx.get(db.doc(`accounts/${by}`));
    if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
    const refusal = rules.houseRefusal((asker.data() as AccountRecord).role, "SetPart");
    if (refusal !== null) return refused(refusal);
    const [states, lists] = await tx.getAll(db.doc("house/parts"), db.doc("private/parts"));
    const was = (states.get("parts") as Record<string, Access> | undefined) ?? PARTS_AT_FIRST;
    if (!(part in was)) return refused("NoSuchPart");
    const accounts = people.length === 0 ? [] : await tx.getAll(...people.map((id) => db.doc(`accounts/${id}`)));
    if (accounts.some((account) => !account.exists)) return refused("NoSuchPerson");
    const chosen = (lists.get("chosen") as Record<string, string[]> | undefined) ?? {};
    const before = chosen[part] ?? [];
    tx.set(states.ref, { parts: { ...was, [part]: access } });
    tx.set(lists.ref, { chosen: { ...chosen, [part]: people } });
    for (const id of people.filter((person) => !before.includes(person))) {
      tx.update(db.doc(`accounts/${id}`), { open: FieldValue.arrayUnion(part) });
    }
    for (const id of before.filter((person) => !people.includes(person))) {
      tx.update(db.doc(`accounts/${id}`), { open: FieldValue.arrayRemove(part) });
    }
    return done({});
  });
}
