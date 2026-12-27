/**
 * `account`: what a signed-in person asks of their own account (ADR 0054; docs/research/accounts-on-firebase.md,
 * part 3 and part 4, steps 3 and 8). Every refusal that is the rules' to give is asked of them (`rules.ts`).
 */
import { randomInt } from "node:crypto";
import type { UserRecord } from "firebase-admin/auth";
import { FieldValue } from "firebase-admin/firestore";
import { type AccountRecord, type Answer, type House, Failed, GONE, SERVER } from "./house.js";
import { accountOf, claim, dayOf, done, forgetPhone, nameKey, noteOf, refused } from "./house.js";
import { forgetPerson } from "./lives.js";
import { forgetInLives } from "./onair.js";
import * as rules from "./rules.js";

/** What a person is answered of their own account. */
export interface OwnAccount {
  name: string | null;
  picture: number | null;
  number: string;
  role: rules.Role;
  since: number;
}

const own = (kept: AccountRecord): OwnAccount => ({
  name: kept.name,
  picture: kept.picture,
  number: kept.number,
  role: kept.role,
  since: kept.since,
});

const DRAWS = 5;
/** A number from 10,000,000 to 99,999,999, from the system's secure random source. */
export const drawNumber = (): number => randomInt(10_000_000, 100_000_000);

/** The role the owners' list gives this sign-in, if any: a Google sign-in whose email is verified and on the list. */
async function ownership(house: House, user: UserRecord): Promise<rules.Role | null> {
  const google = user.providerData.some((provider) => provider.providerId === "google.com");
  if (!google || !user.emailVerified || !user.email) return null;
  const list = (await house.db.doc("private/owners").get()).data() as { top?: unknown; others?: unknown } | undefined;
  const email = user.email.toLowerCase();
  const same = (other: unknown): boolean => typeof other === "string" && other.toLowerCase() === email;
  if (same(list?.top)) return "TopOwner";
  if (Array.isArray(list?.others) && list.others.some(same)) return "Owner";
  return null;
}

/**
 * The first request after a sign-in. It makes the account if there is none, with its eight digits; names an owner
 * from the owners' list; empties the address of the provider's photo; and sets the claim. Asked again, it changes
 * nothing.
 */
export async function enter(
  house: House,
  id: string,
  at: number,
  draw: () => number = drawNumber,
): Promise<Answer<{ account: OwnAccount; first: boolean; renew: boolean; blocked: Blocked[] }>> {
  let user: UserRecord;
  try {
    user = await house.auth.getUser(id);
  } catch {
    // The sign-in was deleted, though its last token still verifies for up to an hour.
    throw new Failed("unauthenticated", "NoAccount");
  }
  const owned = await ownership(house, user);
  const subject = Object.fromEntries(user.providerData.map((provider) => [provider.providerId, provider.uid]));
  // The full name as the provider gave it, kept as the rules keep any name. A provider may give none. It is read
  // from the provider's own part of the sign-in, which follows the provider at each sign-in; the profile's name is
  // set once, at the first, and does not.
  const fromProvider = user.providerData.map((provider) => provider.displayName).find((name) => name);
  const given = rules.nameAsKept(fromProvider ?? user.displayName ?? "");
  const fullName = given === "" ? null : given;
  const record = house.db.doc(`accounts/${id}`);

  const entered = await house.db.runTransaction(async (tx) => {
    const kept = await tx.get(record);
    if (kept.exists) {
      const was = kept.data() as AccountRecord;
      const raised = owned !== null && rules.ROLES.indexOf(owned) > rules.ROLES.indexOf(was.role);
      // The provider's name follows the provider: a name it changed is the one kept, and one it no longer gives
      // (Apple gives it once) stays as it was.
      const renamed = fullName !== null && fullName !== (was.fullName ?? null);
      const change: Partial<AccountRecord> = {
        ...(renamed ? { fullName, fullNameKey: nameKey(fullName) } : {}),
        ...(raised ? { role: owned, roleAt: at, claimOwed: true } : {}),
      };
      if (Object.keys(change).length > 0) tx.update(record, change);
      if (raised) {
        tx.create(house.db.collection("record").doc(), { by: SERVER, of: id, from: was.role, to: owned, at, quiet: false });
      }
      return { account: { ...was, ...change }, first: false };
    }
    // Every reading comes before the first writing, so two sign-ins that draw one number cannot both keep it.
    let number: string | null = null;
    for (let tries = 0; tries < DRAWS && number === null; tries += 1) {
      const drawn = String(draw());
      if (!rules.numberWellFormed(drawn)) continue;
      if (!(await tx.get(house.db.doc(`numbers/${drawn}`))).exists) number = drawn;
    }
    if (number === null) throw new Failed("unavailable", "NoNumber");
    const role: rules.Role = owned ?? "Member";
    const made: AccountRecord = {
      name: null,
      picture: null,
      fullName,
      fullNameKey: fullName === null ? null : nameKey(fullName),
      number,
      role,
      since: dayOf(at),
      roleAt: at,
      claimOwed: role !== "Member",
      subject,
      open: [],
    };
    tx.create(house.db.doc(`numbers/${number}`), { id });
    tx.create(record, made);
    if (owned !== null) {
      tx.create(house.db.collection("record").doc(), { by: SERVER, of: id, from: "Member", to: owned, at, quiet: false });
    }
    return { account: made, first: true };
  });

  if (user.photoURL) await house.auth.updateUser(id, { photoURL: null });
  const claimed = (user.customClaims?.role as string | undefined) ?? "Member";
  const renew = entered.account.claimOwed || claimed !== entered.account.role;
  if (renew) await claim(house, id, entered.account.role);
  return done({ account: own(entered.account), first: entered.first, renew, blocked: await blockedBy(house, id) });
}

/** A person this account blocked, by the name and the picture they hold now. */
export interface Blocked {
  id: string;
  name: string | null;
  picture: number | null;
}

/**
 * The people this account blocked in a live («احجب»), whose messages it is not sent (`onair.ts`). One whose own
 * account is gone since is nobody any more, and is taken off the list as it is read.
 */
async function blockedBy(house: House, id: string): Promise<Blocked[]> {
  const { db } = house;
  const listed = (await db.collection(`accounts/${id}/blocked`).get()).docs;
  if (listed.length === 0) return [];
  const people = await db.getAll(...listed.map((each) => db.doc(`accounts/${each.id}`)));
  await Promise.all(people.map((person, index) => (person.exists ? null : listed[index].ref.delete())));
  return people
    .filter((person) => person.exists)
    .map((person) => ({ id: person.id, name: person.get("name") as string | null, picture: person.get("picture") as number | null }));
}

/** Takes a person off the list of those this account blocked. */
export async function unblock(house: House, id: string, person: unknown): Promise<Answer> {
  if (typeof person !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(person)) throw new Failed("invalid-argument", "Person");
  await accountOf(house, id);
  const listed = house.db.doc(`accounts/${id}/blocked/${person}`);
  if (!(await listed.get()).exists) return refused("AlreadySo");
  await listed.delete();
  return done({});
}

/** The name people see: kept as the rules keep it, refused as they refuse it. */
export async function rename(house: House, id: string, name: unknown): Promise<Answer<{ account: OwnAccount }>> {
  if (typeof name !== "string") throw new Failed("invalid-argument", "Name");
  const was = await accountOf(house, id);
  const refusal = rules.nameRefusal(name);
  if (refusal !== null) return refused(refusal);
  const kept = rules.nameAsKept(name);
  await house.db.doc(`accounts/${id}`).update({ name: kept });
  return done({ account: own({ ...was, name: kept }) });
}

/** The picture: none, or one of the thirty-six by its number. */
export async function repicture(house: House, id: string, picture: unknown): Promise<Answer<{ account: OwnAccount }>> {
  if (picture !== null && !Number.isInteger(picture)) throw new Failed("invalid-argument", "Picture");
  const was = await accountOf(house, id);
  const refusal = rules.pictureRefusal(picture as number | null);
  if (refusal !== null) return refused(refusal);
  await house.db.doc(`accounts/${id}`).update({ picture });
  return done({ account: own({ ...was, picture: picture as number | null }) });
}

/** A phone's messaging address is an install's id: letters, digits, `-` and `_`. */
const ADDRESS = /^[A-Za-z0-9_-]{8,200}$/;

function address(value: unknown): string {
  if (typeof value !== "string" || !ADDRESS.test(value)) throw new Failed("invalid-argument", "Address");
  return value;
}

/**
 * A phone gives its messaging address: at a sign-in, at each start, and whenever it is given a new one. It is kept
 * under the account with the moment it was last given, and nothing else of the phone is. An address is one
 * account's at a time: given by another person (who signed in on the same phone), it is taken off the account it
 * was under, so that nobody is shown what was meant for the person before.
 */
export async function phone(house: House, id: string, given: unknown, at: number): Promise<Answer> {
  const fid = address(given);
  await accountOf(house, id);
  const { db } = house;
  const note = noteOf(house, fid);
  await db.runTransaction(async (tx) => {
    const before = (await tx.get(note)).get("account") as string | undefined;
    if (before !== undefined && before !== id) tx.delete(db.doc(`accounts/${before}/phones/${fid}`));
    tx.set(db.doc(`accounts/${id}/phones/${fid}`), { seen: at });
    tx.set(note, { account: id });
  });
  return done({});
}

/** Signing out, or turning the account's notices off, takes that phone's address off the account. */
export async function leave(house: House, id: string, given: unknown): Promise<Answer> {
  const fid = address(given);
  await accountOf(house, id);
  await forgetPhone(house, id, fid);
  return done({});
}

export const DELETING_STEPS = 7;

/**
 * «احذف حسابي». Seven steps in an order that lets a deletion cut short be asked again and finish: each step leaves
 * what the later ones need, and each can be done twice. [stopAfter] stops it after that step; only the emulator's
 * tests are able to hand it in.
 */
export async function deleteAccount(
  house: House,
  id: string,
  at: number,
  stopAfter = DELETING_STEPS,
): Promise<Answer> {
  const { db, auth } = house;
  const record = db.doc(`accounts/${id}`);
  const was = (await record.get()).data() as AccountRecord | undefined;
  if (was !== undefined) {
    const refusal = rules.deleteRefusal(was.role);
    if (refusal !== null) return refused(refusal);
  } else {
    // No record: a deletion that was cut short after its sixth step, if the sign-in is still there.
    try {
      await auth.getUser(id);
    } catch {
      throw new Failed("unauthenticated", "NoAccount");
    }
  }
  const steps: (() => Promise<unknown>)[] = [
    // 1. The phones' addresses, each with the note of whose it was; the blocked list and the questions.
    async () => {
      const phones = await record.collection("phones").get();
      for (const each of phones.docs) await forgetPhone(house, id, each.id);
      for (const under of ["phones", "blocked", "questions"]) await db.recursiveDelete(record.collection(under));
    },
    // 2. The request to recite and its conversation.
    () => db.recursiveDelete(db.doc(`requests/${id}`)),
    // 3. Its name on any list of people a part is open for; everything of it in a live that runs; a live it set and
    // never began; its reminders.
    async () => {
      await db.runTransaction(async (tx) => {
        const lists = db.doc("private/parts");
        const chosen = ((await tx.get(lists)).data()?.chosen ?? {}) as Record<string, string[]>;
        const without = Object.fromEntries(
          Object.entries(chosen).map(([part, people]) => [part, people.filter((person) => person !== id)]),
        );
        if (JSON.stringify(without) !== JSON.stringify(chosen)) tx.set(lists, { chosen: without });
      });
      await forgetInLives(house, id, at);
      await forgetPerson(house, id);
    },
    // 4. Its lines of the record: the line stays, and the person's id in it is replaced.
    async () => {
      for (const side of ["by", "of"]) {
        const lines = await db.collection("record").where(side, "==", id).get();
        for (const line of lines.docs) await line.ref.update({ [side]: GONE });
      }
    },
    // 5. The number stays taken, with nobody: "never given twice".
    async () => {
      if (was !== undefined) await db.doc(`numbers/${was.number}`).update({ id: FieldValue.delete() });
    },
    // 6. The account's record.
    () => record.delete(),
    // 7. The sign-in itself.
    () => auth.deleteUser(id),
  ];
  for (const [index, step] of steps.entries()) {
    if (index >= stopAfter) return done({ stopped: index });
    await step();
  }
  return done({});
}
