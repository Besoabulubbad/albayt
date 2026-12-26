/**
 * `account`, from outside (part 4, steps 2, 3 and 5): a sign-in's first request makes the account with its eight
 * digits; the name and the picture are the rules'; the owners' list names an owner; who asks is the sign-in.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { address, allText, call, did, empty, look, member, personal, put, refusal } from "./world.ts";
import { phoneGets, phoneReads, renew, said, signIn, signInKept, token } from "./world.ts";

before(empty);
after(empty);

const EIGHT = /^[1-9][0-9]{7}$/;

test("a sign-in's first request makes the account, and the second changes nothing", async () => {
  const person = await signIn();
  assert.equal(await look(`accounts/${person.id}`), null, "a sign-in alone makes no account");
  const first = await did("account", person.token, { ask: "enter" });
  const account = first.account as Record<string, unknown>;
  personal(account.number as string);
  assert.equal(first.first, true);
  assert.match(account.number as string, EIGHT);
  assert.ok(rules.numberWellFormed(account.number as string), "the rules call the number well formed");
  assert.deepEqual({ ...account, number: 0, since: 0 }, { name: null, picture: null, role: "Member", number: 0, since: 0 });
  assert.equal(account.since, Math.floor(Date.now() / 86_400_000), "the day it was made");
  assert.deepEqual(await look(`numbers/${account.number as string}`), { id: person.id });
  const kept = await look(`accounts/${person.id}`);

  const second = await did("account", person.token, { ask: "enter" });
  assert.equal(second.first, false);
  assert.deepEqual(second.account, account);
  assert.deepEqual(await look(`accounts/${person.id}`), kept, "nothing of the record changed");
});

test("two hundred sign-ins at once are given two hundred different numbers of eight digits", async (t) => {
  // The sign-ins are made a few at a time: the Authentication emulator on this Mac dropped a connection when two
  // hundred were opened in one moment. What is proven at once is the making of the accounts, which is ours.
  const people: Awaited<ReturnType<typeof signIn>>[] = [];
  for (let made = 0; made < 200; made += 20) {
    people.push(...(await Promise.all(Array.from({ length: 20 }, () => signIn()))));
  }
  const started = Date.now();
  const entered = await Promise.all(people.map((person) => did("account", person.token, { ask: "enter" })));
  const took = Date.now() - started;
  const numbers = entered.map((each) => (each.account as { number: string }).number);
  personal(...numbers);
  assert.equal(new Set(numbers).size, 200);
  for (const number of numbers) assert.match(number, EIGHT);
  for (const [index, person] of people.entries()) {
    assert.deepEqual(await look(`numbers/${numbers[index]}`), { id: person.id });
  }
  t.diagnostic(`200 accounts made at once in ${took} ms in the emulator`);
});

test("a draw that meets a taken number draws again, and five taken draws make no account", async () => {
  const taken = (await member()) as { id: string };
  const number = ((await look(`accounts/${taken.id}`)) as { number: string }).number;

  const next = await signIn();
  // A number that begins with a zero is not one; a taken one is passed over; the third is free.
  const made = await did("account", next.token, { ask: "enter", trial: { draws: [1234567, Number(number), 31415926] } });
  assert.equal((made.account as { number: string }).number, "31415926");
  personal("31415926");

  const unlucky = await signIn();
  const five = Array.from({ length: 5 }, () => Number(number));
  const failed = await call("account", unlucky.token, { ask: "enter", trial: { draws: five } });
  assert.deepEqual(failed.error, { message: "NoNumber", status: "UNAVAILABLE" });
  assert.equal(await look(`accounts/${unlucky.id}`), null, "no account was made");
  assert.deepEqual(await look(`numbers/${number}`), { id: taken.id }, "the taken number is still its person's");
});

test("the name people see is kept and refused as the rules do it, and the number never changes", async () => {
  const person = await member();
  const before = (await look(`accounts/${person.id}`)) as Record<string, unknown>;
  const names = ["  نور   الهدى  ", "ab", "a", " a ", "", "x".repeat(30), "x".repeat(31), `${" ".repeat(40)}يوسف`];
  for (const name of names) {
    const oracle = rules.nameRefusal(name) ?? null;
    const called = await call("account", person.token, { ask: "name", name });
    if (oracle === null) {
      assert.equal((called.result?.done?.account as { name: string }).name, rules.nameAsKept(name));
      assert.equal(((await look(`accounts/${person.id}`)) as { name: string }).name, rules.nameAsKept(name));
    } else {
      const was = await look(`accounts/${person.id}`);
      assert.equal(called.result?.refused, oracle, `"${name}"`);
      assert.deepEqual(await look(`accounts/${person.id}`), was, "a refused name changes nothing");
    }
  }
  assert.equal(await refusal("account", person.token, { ask: "name", name: "a" }), "NameTooShort");
  assert.equal(await refusal("account", person.token, { ask: "name", name: "x".repeat(31) }), "NameTooLong");
  assert.equal((await call("account", person.token, { ask: "name", name: 7 })).error?.status, "INVALID_ARGUMENT");
  personal("نور الهدى");
  const now = (await look(`accounts/${person.id}`)) as Record<string, unknown>;
  assert.equal(now.number, before.number);
  assert.equal(now.since, before.since);
  assert.equal(now.role, "Member");
});

test("the picture is none or one of the thirty-six", async () => {
  const person = await member();
  for (const picture of [1, 36, null, 0, 37, -1, 1000]) {
    const oracle = rules.pictureRefusal(picture) ?? null;
    const called = await call("account", person.token, { ask: "picture", picture });
    if (oracle === null) assert.equal(((await look(`accounts/${person.id}`)) as { picture: unknown }).picture, picture);
    else assert.equal(called.result?.refused, oracle, String(picture));
  }
  assert.equal(await refusal("account", person.token, { ask: "picture", picture: 37 }), "NoSuchPicture");
  for (const picture of [1.5, "3", undefined]) {
    assert.equal((await call("account", person.token, { ask: "picture", picture })).error?.status, "INVALID_ARGUMENT");
  }
});

test("a phone gives its address at a sign-in and takes it off at signing out", async () => {
  const person = await member();
  const [one, two] = [address(), address()];
  await did("account", person.token, { ask: "phone", address: one });
  await did("account", person.token, { ask: "phone", address: two });
  assert.ok(((await look(`accounts/${person.id}/phones/${one}`)) as { seen: number }).seen > 0);
  assert.deepEqual(await look(`addresses/${one}`), { account: person.id });
  await did("account", person.token, { ask: "leave", address: one });
  assert.equal(await look(`accounts/${person.id}/phones/${one}`), null);
  assert.equal(await look(`addresses/${one}`), null, "nothing of the address is left");
  assert.ok(await look(`accounts/${person.id}/phones/${two}`));
  // Taking off an address that is not there, or again, changes nothing and is no failure.
  await did("account", person.token, { ask: "leave", address: one });
  assert.ok(await look(`accounts/${person.id}/phones/${two}`));
  for (const bad of ["", "a/b", "short", 5, "x".repeat(201)]) {
    assert.equal((await call("account", person.token, { ask: "phone", address: bad })).error?.status, "INVALID_ARGUMENT");
  }
});

test("an address is one account's at a time: another person who signs in on the phone takes it with them", async () => {
  const [first, second] = [await member(), await member()];
  const [shared, own] = [address(), address()];
  await did("account", first.token, { ask: "phone", address: shared });
  await did("account", first.token, { ask: "phone", address: own });
  // The first person signed out with no connection, so the address was not taken off; the second signs in.
  await did("account", second.token, { ask: "phone", address: shared });
  assert.equal(await look(`accounts/${first.id}/phones/${shared}`), null, "it is no longer the first person's");
  assert.ok(await look(`accounts/${second.id}/phones/${shared}`));
  assert.deepEqual(await look(`addresses/${shared}`), { account: second.id });
  assert.ok(await look(`accounts/${first.id}/phones/${own}`), "their other phone is theirs still");
  // The first person cannot take it off the second: taking off is of one's own account.
  await did("account", first.token, { ask: "leave", address: shared });
  assert.ok(await look(`accounts/${second.id}/phones/${shared}`));
  assert.deepEqual(await look(`addresses/${shared}`), { account: second.id });
  // Given again by the same person, it is kept once, with the later moment.
  const before = ((await look(`accounts/${second.id}/phones/${shared}`)) as { seen: number }).seen;
  await did("account", second.token, { ask: "phone", address: shared, trial: { now: before + 5 } });
  assert.equal(((await look(`accounts/${second.id}/phones/${shared}`)) as { seen: number }).seen, before + 5);
  // No phone reads either document, its own person's included.
  assert.equal(await phoneReads(`accounts/${second.id}/phones/${shared}`, second.token), 403);
  assert.equal(await phoneReads(`addresses/${shared}`, second.token), 403);
});

test("the provider's lasting id is kept with the account from its first day", async () => {
  const person = await member();
  const kept = (await look(`accounts/${person.id}`)) as { subject: Record<string, string> };
  assert.deepEqual(kept.subject, { "google.com": person.sub });
});

test("the address of the provider's photo is emptied at the first request and stays empty after the next sign-in", async (t) => {
  const person = await signIn();
  assert.match((await signInKept(person.id))?.photoUrl as string, /^https:\/\/example\.com\/photos\//);
  await did("account", person.token, { ask: "enter" });
  assert.equal((await signInKept(person.id))?.photoUrl, undefined, "emptied");
  // The same person signs in again, with the same answer from the provider.
  const again = await signIn({ sub: person.sub, email: person.email, fullName: person.fullName });
  assert.equal(again.id, person.id, "the same sign-in");
  const after = await signInKept(person.id);
  const inProviderPart = (after?.providerUserInfo as { photoUrl?: string }[])[0].photoUrl;
  t.diagnostic(`after the next sign-in the profile's photo address is ${after?.photoUrl === undefined ? "empty" : "BACK"}`);
  t.diagnostic(`the provider's own part of the record ${inProviderPart ? "still holds" : "does not hold"} a photo address`);
  assert.equal(after?.photoUrl, undefined, "it stays empty");
});

test("the owners' list names the top owner and an owner at their sign-in, and nobody else", async () => {
  await put("private/owners", { top: "the-top@example.com", others: ["an-owner@example.com", "later@example.com"] });
  const top = await member({ email: "the-top@example.com" });
  const owner = await member({ email: "An-Owner@example.com" });
  const unverified = await member({ email: "later@example.com", verified: false });
  const stranger = await member();
  const roleOf = async (id: string) => ((await look(`accounts/${id}`)) as { role: string }).role;
  assert.equal(await roleOf(top.id), "TopOwner");
  assert.equal(await roleOf(owner.id), "Owner", "whatever the letters' case");
  assert.equal(await roleOf(unverified.id), "Member", "an email that is not verified names nobody");
  assert.equal(await roleOf(stranger.id), "Member");
  // The claim is the record's copy: it is on the token once the phone renews it, as the answer told it to.
  assert.equal(said(top.token).role, undefined);
  assert.equal(said((await renew(top)) as string).role, "TopOwner");
  assert.equal(said((await renew(owner)) as string).role, "Owner");
  assert.equal(said((await renew(stranger)) as string).role, undefined, "a member carries no claim");
  // The record says who made them: the service itself.
  const lines = [...(await (await import("./world.ts")).everything()).entries()].filter(([path]) => path.startsWith("record/"));
  assert.deepEqual(
    lines.map(([, line]) => [line.by, line.of, line.from, line.to]).sort(),
    [["(server)", owner.id, "Member", "Owner"], ["(server)", top.id, "Member", "TopOwner"]].sort(),
  );
  // Someone already a member whose email joins the list is an owner at their next request, told to renew.
  const late = await member({ email: "joins-later@example.com" });
  await put("private/owners", { top: "the-top@example.com", others: ["joins-later@example.com"] });
  const entered = await did("account", late.token, { ask: "enter" });
  assert.equal((entered.account as { role: string }).role, "Owner");
  assert.equal(entered.renew, true);
  // An owner whose email leaves the list by hand stays what the record says: the list only gives.
  assert.equal(((await did("account", owner.token, { ask: "enter" })).account as { role: string }).role, "Owner");
});

test("the provider's full name is kept with the account, follows the provider, and is read by its person alone", async (t) => {
  const person = await signIn({ fullName: "  Maryam   Bint Ahmad " });
  await did("account", person.token, { ask: "enter" });
  const kept = (await look(`accounts/${person.id}`)) as Record<string, unknown>;
  assert.equal(kept.fullName, "Maryam Bint Ahmad", "kept as the rules keep any name");
  assert.equal(kept.fullNameKey, "maryam bint ahmad");
  // Its person reads it in their own record, under the database's rules; nobody else reads that record.
  assert.equal(((await phoneGets(`accounts/${person.id}`, person.token)) as Record<string, unknown>).fullName, "Maryam Bint Ahmad");
  const other = await member();
  assert.equal(await phoneReads(`accounts/${person.id}`, other.token), 403);
  assert.equal(await phoneReads(`accounts/${person.id}`, null), 403);
  // What the person is answered of their own account is what the seam's account holds: the name people see.
  const entered = await did("account", person.token, { ask: "enter" });
  assert.deepEqual(Object.keys(entered.account as object).sort(), ["name", "number", "picture", "role", "since"]);
  assert.deepEqual(await look(`accounts/${person.id}`), kept, "a second request changes nothing");
  // The provider changed the name: the next request after a sign-in keeps the new one.
  const again = await signIn({ sub: person.sub, email: person.email, fullName: "Maryam Al-Ahmad" });
  assert.equal(again.id, person.id);
  // Firebase's own profile keeps the first name it was given; the provider's part of the sign-in has the new one.
  const signedIn = (await signInKept(person.id)) as { displayName?: string; providerUserInfo: { displayName?: string }[] };
  assert.equal(signedIn.providerUserInfo[0].displayName, "Maryam Al-Ahmad");
  const followed = signedIn.displayName?.trim().replace(/\s+/g, " ") === "Maryam Al-Ahmad";
  t.diagnostic(`after the provider changed the name, the profile's own name ${followed ? "followed it" : "did not follow it"}`);
  await did("account", again.token, { ask: "enter" });
  const now = (await look(`accounts/${person.id}`)) as Record<string, unknown>;
  assert.deepEqual([now.fullName, now.fullNameKey], ["Maryam Al-Ahmad", "maryam al-ahmad"]);
  assert.deepEqual({ ...now, fullName: 0, fullNameKey: 0 }, { ...kept, fullName: 0, fullNameKey: 0 }, "and nothing else");
  personal("Maryam Bint Ahmad", "Maryam Al-Ahmad");
});

test("no email is in any document but the owners' list, and a full name is in its own person's record alone", async () => {
  const person = await member({ email: "found-nowhere@example.com", fullName: "Found Nowhere Atall" });
  await did("account", person.token, { ask: "name", name: "اسم ظاهر" });
  const everything = await (await import("./world.ts")).everything();
  for (const [path, fields] of everything) {
    const text = JSON.stringify(fields);
    if (path !== "private/owners") assert.ok(!text.includes("@example.com"), `${path} holds an email`);
    if (path !== `accounts/${person.id}`) assert.ok(!text.toLowerCase().includes("found nowhere"), `${path} holds a full name`);
    assert.ok(!text.includes("/photos/"), `${path} holds a photo's address`);
  }
  assert.equal((everything.get(`accounts/${person.id}`) as Record<string, unknown>).fullName, "Found Nowhere Atall");
});

test("with no sign-in every ask needs an account, and nothing is read", async () => {
  for (const ask of ["enter", "name", "picture", "phone", "leave", "delete"]) {
    const called = await call("account", null, { ask, name: "someone", picture: 1, address: "fid-aaaaaaaa" });
    assert.deepEqual(called.error, { message: "NeedsAccount", status: "UNAUTHENTICATED" }, ask);
    assert.equal(called.status, 401);
  }
});

test("a sign-in with no account, or one that is gone, is refused before the rules are asked", async () => {
  const never = await signIn();
  for (const ask of ["name", "picture", "phone", "leave"]) {
    const called = await call("account", never.token, { ask, name: "someone", picture: 1, address: "fid-aaaaaaaa" });
    assert.deepEqual(called.error, { message: "NoAccount", status: "UNAUTHENTICATED" }, ask);
  }
  // A token that names a sign-in the service does not hold.
  const nobody = await call("account", token("nobody-at-all"), { ask: "enter" });
  assert.deepEqual(nobody.error, { message: "NoAccount", status: "UNAUTHENTICATED" });
  assert.equal(await look("accounts/nobody-at-all"), null);
});

test("what a request says of the asker is ignored: who asks is the sign-in", async () => {
  const person = await member();
  const claims = { role: "TopOwner", by: "someone-else", uid: "someone-else", id: "someone-else", auth: { uid: "x" } };
  await did("account", person.token, { ask: "enter", ...claims });
  assert.equal(((await look(`accounts/${person.id}`)) as { role: string }).role, "Member");
  assert.equal(await refusal("house", person.token, { ask: "browse", ...claims }), "NotForYourRole");
  assert.equal(await refusal("house", person.token, { ask: "give", of: person.id, to: "Owner", ...claims }), "NotYourOwn");
  // The clock, the draws and the rest of `trial` are the emulator's alone; an unknown ask is no ask.
  assert.equal((await call("account", person.token, { ask: "become-owner" })).error?.status, "INVALID_ARGUMENT");
  assert.equal((await call("account", person.token, {})).error?.status, "INVALID_ARGUMENT");
});
