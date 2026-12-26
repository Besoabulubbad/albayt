/**
 * `house`, from outside (part 4, steps 4 and 5): every change of role is answered as `changeRole` answers it, for
 * each of the seven kinds of person; the owner's page is given to the roles the rules name. The oracle of every row
 * is `:core:live` itself: the same built package the functions import, asked here directly.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { type Kind, type Person, KINDS, Wire, address, call, cast, change, clock, did, empty, everything } from "./world.ts";
import { look, member, phoneGets, put, refusal, remove, renew, said } from "./world.ts";

let people: Record<Kind, Person | null>;
let owners: Record<string, unknown>;
const wire = new Wire();
const SIGNED_IN = KINDS.filter((kind) => kind !== "Visitor");
const person = (kind: Kind): Person => people[kind] as Person;
const roleOf = async (id: string): Promise<string> => ((await look(`accounts/${id}`)) as { role: string }).role;

/** Puts everyone back to the kind they are named for, and the owners' list as it was. */
async function asAtFirst(): Promise<void> {
  for (const kind of SIGNED_IN) await change(`accounts/${person(kind).id}`, { role: kind });
  await put("private/owners", owners);
}

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  owners = (await look("private/owners")) as Record<string, unknown>;
  wire.take();
});

after(async () => {
  await wire.close();
  await empty();
});

test("every change of role, by each kind of person, of each kind, to each role, is answered as the rules answer it", async (t) => {
  const answers = new Map<string, number>();
  let asked = 0;
  for (const by of SIGNED_IN) {
    // Each kind of person, the asker among them, and someone who has no account at all.
    for (const of of KINDS) {
      const ofId = of === "Visitor" ? "nobody-at-all" : person(of).id;
      for (const to of KINDS) {
        const oracle = JSON.parse(rules.changeRole(person(by).id, by, ofId, of, to, 1)) as { refused?: string };
        const called = await call("house", person(by).token, { ask: "give", of: ofId, to });
        const what = `${by} asks that ${of}${by === of ? " (themselves)" : ""} be ${to}`;
        asked += 1;
        if (oracle.refused !== undefined) {
          assert.equal(called.result?.refused, oracle.refused, what);
          if (of !== "Visitor") assert.equal(await roleOf(ofId), of, `${what}: a refusal changes nothing`);
          answers.set(oracle.refused, (answers.get(oracle.refused) ?? 0) + 1);
        } else {
          assert.ok(called.result?.done, `${what}: ${JSON.stringify(called)}`);
          assert.equal(await roleOf(ofId), to, what);
          answers.set("given", (answers.get("given") ?? 0) + 1);
          await asAtFirst();
        }
      }
    }
  }
  assert.equal(asked, 6 * 7 * 7);
  // Every reason the rules have was met from outside at least once.
  const reasons = ["NotYourOwn", "GivesNothing", "NeedsAccount", "NotARole", "TopOwnerStays", "OnlyTheServer"];
  for (const reason of [...reasons, "OnlyTheTopOwner", "AnOwnerBecomesAMember", "OnlyAnOwner", "AlreadySo", "given"]) {
    assert.ok((answers.get(reason) ?? 0) > 0, `no request was answered ${reason}`);
  }
  t.diagnostic(`changes of role asked from outside: ${asked}; ${JSON.stringify(Object.fromEntries(answers))}`);
  wire.take();
});

test("the rows of the plan's table, each by its own name", async () => {
  const give = (by: Kind, of: string, to: string) => refusal("house", person(by).token, { ask: "give", of, to });
  for (const kind of SIGNED_IN) {
    assert.equal(await give(kind, person(kind).id, "Reciter"), "NotYourOwn", `${kind} gives a role to themselves`);
  }
  for (const kind of ["Member", "Reciter", "Moderator"] as Kind[]) {
    assert.equal(await give(kind, person("SeniorModerator").id, "Member"), "GivesNothing");
  }
  assert.equal(await give("SeniorModerator", person("Member").id, "SeniorModerator"), "OnlyAnOwner");
  assert.equal(await give("SeniorModerator", person("Owner").id, "Member"), "OnlyTheTopOwner");
  for (const kind of ["SeniorModerator", "Owner", "TopOwner"] as Kind[]) {
    assert.equal(await give(kind, person("Member").id, "Owner"), "OnlyTheServer", `${kind} makes an owner`);
    assert.equal(await give(kind, person("Member").id, "TopOwner"), "OnlyTheServer", `${kind} makes a top owner`);
  }
  assert.equal(await give("Owner", person("TopOwner").id, "Member"), "TopOwnerStays");
  assert.equal(await give("SeniorModerator", person("TopOwner").id, "Reciter"), "TopOwnerStays");
  const second = await member();
  await change(`accounts/${second.id}`, { role: "Owner" });
  assert.equal(await give("Owner", second.id, "Member"), "OnlyTheTopOwner", "an owner takes ownership from an owner");
  assert.equal(await give("TopOwner", second.id, "Reciter"), "AnOwnerBecomesAMember");
  assert.equal(await give("Owner", "nobody-at-all", "Reciter"), "NeedsAccount", "a role for someone with no account");
  assert.equal(await give("Owner", person("Member").id, "Visitor"), "NotARole");
  assert.equal(await give("Owner", person("Reciter").id, "Reciter"), "AlreadySo");
  // With no sign-in there is nobody to ask the rules about.
  const visitor = await call("house", null, { ask: "give", of: person("Member").id, to: "Reciter" });
  assert.deepEqual(visitor.error, { message: "NeedsAccount", status: "UNAUTHENTICATED" });
  // A role that is not one, and a person that is not an id, are no request at all.
  for (const bad of [{ of: person("Member").id, to: "Admin" }, { of: person("Member").id }, { of: "a/b", to: "Reciter" }, { to: "Reciter" }]) {
    assert.equal((await call("house", person("Owner").token, { ask: "give", ...bad })).error?.status, "INVALID_ARGUMENT");
  }
  await asAtFirst();
});

test("a role given is the person's at once: in the record, on their phones, and on the token they renew", async () => {
  const given = await member();
  await did("account", given.token, { ask: "name", name: "المعطى" });
  await did("account", given.token, { ask: "picture", picture: 7 });
  const [one, two] = [address(), address()];
  await did("account", given.token, { ask: "phone", address: one });
  await did("account", given.token, { ask: "phone", address: two });
  const other = await member();
  await did("account", other.token, { ask: "phone", address: address() });
  wire.take();

  const before = Date.now();
  const done = await did("house", person("Owner").token, { ask: "give", of: given.id, to: "Moderator" });
  assert.equal(await roleOf(given.id), "Moderator");
  assert.equal(done.quiet, false);
  // The person's own listener sees the record change; the rules let them read it, and nobody else.
  const own = (await phoneGets(`accounts/${given.id}`, given.token)) as { role: string; roleAt: number; claimOwed: boolean };
  assert.equal(own.role, "Moderator");
  assert.ok(own.roleAt >= before);
  assert.equal(own.claimOwed, false, "the claim is set by the time the request is answered");
  // The old token does not say it; the renewed one does.
  assert.equal(said(given.token).role, undefined);
  assert.equal(said((await renew(given)) as string).role, "Moderator");
  // Told on each of that person's phones, one by one, with the kind and nothing else; nobody else is told.
  const sent = wire.take();
  assert.deepEqual(sent.map((message) => message.to.fid).sort(), [one, two].sort());
  for (const message of sent) {
    // That a role was given and which, to that phone alone, for a day; nothing of who gave it.
    assert.deepEqual(message, { to: { fid: message.to.fid }, data: { kind: "role-given", role: "Moderator" }, ttlMs: 86_400_000 });
  }
  // It is the first line of the record, as an owner reads it.
  const lines = (await did("house", person("Owner").token, { ask: "record" })).lines as Record<string, unknown>[];
  assert.deepEqual(
    { by: lines[0].by, of: lines[0].of, from: lines[0].from, to: lines[0].to, quiet: lines[0].quiet },
    { by: person("Owner").id, of: given.id, from: "Member", to: "Moderator", quiet: false },
  );
  // Each of the two is there as anyone may see them: the name they chose and the number of their picture.
  const owner = (await look(`accounts/${person("Owner").id}`)) as { name: string | null; picture: number | null };
  assert.deepEqual(
    { byName: lines[0].byName, byPicture: lines[0].byPicture, ofName: lines[0].ofName, ofPicture: lines[0].ofPicture },
    { byName: owner.name, byPicture: owner.picture, ofName: "المعطى", ofPicture: 7 },
  );
  // The line of an owner the service itself named has nobody's name or picture where the giver stands.
  const named = lines.filter((line) => line.by === "(server)");
  assert.ok(named.length > 0, "the owners of this house were named by the service");
  for (const line of named) assert.deepEqual({ name: line.byName, picture: line.byPicture }, { name: null, picture: null });

  // Taken: a quiet line, and the person's very next request is refused though the old token still says the role.
  await did("house", person("Owner").token, { ask: "give", of: given.id, to: "SeniorModerator" });
  await renew(given);
  assert.ok((await call("house", given.token, { ask: "find", how: "number", text: "12345678" })).result?.done);
  const taken = await did("house", person("Owner").token, { ask: "give", of: given.id, to: "Member" });
  assert.equal(taken.quiet, true);
  assert.equal(said(given.token).role, "SeniorModerator", "the old token still says the role");
  assert.equal(await refusal("house", given.token, { ask: "find", how: "number", text: "12345678" }), "NotForYourRole");
  assert.equal(await refusal("house", given.token, { ask: "give", of: other.id, to: "Reciter" }), "GivesNothing");
  assert.equal(said((await renew(given)) as string).role, "Member");
  // A role raised is told as one given. A role taken is told too, quietly: "one quiet line and no notification",
  // so the phone learns of it at once and shows nothing.
  const after = wire.take();
  assert.deepEqual(after.map((message) => message.to.fid).sort(), [one, one, two, two].sort());
  assert.deepEqual(
    after.filter((message) => message.to.fid === one).map((message) => [message.data, message.quiet]),
    [
      [{ kind: "role-given", role: "SeniorModerator" }, undefined],
      [{ kind: "role-taken" }, true],
    ],
  );
});

test("a phone whose address died is taken off the account when it is told", async () => {
  const given = await member();
  const [alive, dead] = [address(), address("dead")];
  await did("account", given.token, { ask: "phone", address: alive });
  await did("account", given.token, { ask: "phone", address: dead });
  wire.take();
  await did("house", person("Owner").token, { ask: "give", of: given.id, to: "Reciter" });
  assert.equal(wire.take().length, 2);
  assert.equal(await look(`accounts/${given.id}/phones/${dead}`), null);
  assert.equal(await look(`addresses/${dead}`), null, "and the note of whose it was goes with it");
  assert.ok(await look(`accounts/${given.id}/phones/${alive}`));
  assert.deepEqual(await look(`addresses/${alive}`), { account: given.id });
  // It is told no more.
  await did("house", person("Owner").token, { ask: "give", of: given.id, to: "Moderator" });
  assert.deepEqual(wire.take().map((message) => message.to.fid), [alive]);
});

test("a claim that failed to set is put right by the next tick", async () => {
  const given = await member();
  await did("house", person("Owner").token, { ask: "give", of: given.id, to: "Moderator", trial: { failClaim: true } });
  assert.equal(await roleOf(given.id), "Moderator", "the role is the record's, whatever the claim");
  assert.equal(((await look(`accounts/${given.id}`)) as { claimOwed: boolean }).claimOwed, true);
  assert.equal(said((await renew(given)) as string).role, undefined, "the claim was not set");
  const ticked = await clock("tick", Date.now());
  assert.equal(ticked.claims, 1);
  assert.equal(((await look(`accounts/${given.id}`)) as { claimOwed: boolean }).claimOwed, false);
  assert.equal(said((await renew(given)) as string).role, "Moderator");
  assert.equal((await clock("tick", Date.now())).claims, 0);
});

test("the list, the finding, the record and the parts are given to the roles the rules name, and to no other", async () => {
  const found = await member({ email: "sought@example.com", fullName: "Sought By Name" });
  await did("account", found.token, { ask: "name", name: "المطلوب" });
  const number = ((await look(`accounts/${found.id}`)) as { number: string }).number;
  const asks: [string, Record<string, unknown>, string][] = [
    ["Browse", { ask: "browse" }, "people"],
    ["Find", { ask: "find", how: "number", text: number }, "people"],
    ["Find", { ask: "find", how: "email", text: "sought@example.com" }, "people"],
    ["Find", { ask: "find", how: "name", text: "  المطلوب " }, "people"],
    ["Find", { ask: "find", how: "fullName", text: " sought   BY name " }, "people"],
    ["ReadRecord", { ask: "record" }, "lines"],
    ["ReadParts", { ask: "parts" }, "parts"],
    ["SetPart", { ask: "setPart", part: "study", access: "Everyone" }, ""],
  ];
  for (const kind of SIGNED_IN) {
    for (const [ask, data, holds] of asks) {
      const oracle = rules.houseRefusal(kind, ask) ?? null;
      const called = await call("house", person(kind).token, data);
      const what = `${kind} asks ${JSON.stringify(data)}`;
      if (oracle !== null) {
        assert.equal(called.result?.refused, oracle, what);
        continue;
      }
      assert.ok(called.result?.done, `${what}: ${JSON.stringify(called)}`);
      if (holds !== "people") continue;
      const rows = called.result.done.people as Record<string, unknown>[];
      const row = rows.find((each) => each.id === found.id);
      assert.ok(row, `${what} finds the person`);
      // The full name to an owner and a «مشرف أول»; the email in an owner's answer only.
      assert.equal(row.fullName, rules.seesFullNames(kind) ? "Sought By Name" : undefined, what);
      assert.equal(row.email, rules.seesEmails(kind) ? "sought@example.com" : undefined, what);
      assert.equal("email" in row, rules.seesEmails(kind), `${what}: the answer has no place for an email`);
      assert.ok(!JSON.stringify(called).includes("@example.com") || rules.seesEmails(kind), `${what}: no email anywhere`);
      assert.deepEqual(row.canBe, rules.canBe(person(kind).id, kind, found.id, "Member"), `${what}: the roles they can be given`);
      assert.equal(row.number, number);
    }
    const visitor = await call("house", null, { ask: "browse" });
    assert.equal(visitor.error?.message, "NeedsAccount");
  }
  // Nothing is found for what is nobody's, and a search is no way to learn that an email has an account.
  // A part of a full name finds nobody: the whole of it, or nothing.
  const none = [{ how: "fullName", text: "Sought" }, { how: "fullName", text: "Sought By" }, { how: "fullName", text: "   " }];
  for (const data of [{ how: "number", text: "99999999" }, { how: "email", text: "nobody@example.com" }, { how: "name", text: "لا أحد" }, ...none]) {
    assert.deepEqual((await did("house", person("SeniorModerator").token, { ask: "find", ...data })).people, []);
  }
  assert.equal((await call("house", person("Owner").token, { ask: "find", how: "role", text: "Owner" })).error?.status, "INVALID_ARGUMENT");
});

test("ownership taken by the top owner is taken off the owners' list too, so the next sign-in does not give it back", async () => {
  const owner = person("Owner");
  assert.equal(await refusal("account", owner.token, { ask: "delete" }), "AnOwnerStays");
  await did("house", person("TopOwner").token, { ask: "give", of: owner.id, to: "Member" });
  assert.deepEqual(((await look("private/owners")) as { others: string[] }).others, []);
  const again = await did("account", owner.token, { ask: "enter" });
  assert.equal((again.account as { role: string }).role, "Member");
  await asAtFirst();
});

test("a part is open for nobody, for the people named, or for everyone, as an owner sets it", async () => {
  const [named, other] = [await member(), await member()];
  const owner = person("Owner").token;
  // What is open for whoever asks, which any signed-in person asks of themselves. Until an owner says otherwise,
  // «دراسة» alone, for everyone.
  const openFor = async (as: string): Promise<unknown> => (await did("house", as, { ask: "open" })).open;
  await remove("house/parts");
  for (const kind of SIGNED_IN) assert.deepEqual(await openFor(person(kind).token), ["study"], kind);
  assert.equal((await call("house", null, { ask: "open" })).error?.message, "NeedsAccount");
  assert.equal(await refusal("house", owner, { ask: "setPart", part: "no-such", access: "Everyone" }), "NoSuchPart");
  assert.equal(
    await refusal("house", owner, { ask: "setPart", part: "furqan", access: "Chosen", people: [named.id, "nobody-at-all"] }),
    "NoSuchPerson",
  );
  await did("house", owner, { ask: "setPart", part: "furqan", access: "Chosen", people: [named.id] });
  // What everyone reads says the state and names nobody; the people are kept where no phone reads.
  const open = (await phoneGets("house/parts", null)) as { parts: Record<string, string> };
  assert.deepEqual(open.parts, { study: "Everyone", diyaa: "Closed", furqan: "Chosen" });
  assert.ok(!JSON.stringify(open).includes(named.id));
  assert.deepEqual(((await look("private/parts")) as { chosen: Record<string, string[]> }).chosen.furqan, [named.id]);
  // The person learns it from their own account, and nobody else's account says it.
  assert.deepEqual(((await phoneGets(`accounts/${named.id}`, named.token)) as { open: string[] }).open, ["furqan"]);
  assert.deepEqual(((await look(`accounts/${other.id}`)) as { open: string[] }).open, []);
  const read = (await did("house", owner, { ask: "parts" })).parts as Record<string, { access: string; people: string[] }>;
  assert.deepEqual(read.furqan, { access: "Chosen", people: [named.id] });
  // Asked by each of themselves: open for the person named, and for nobody else, an owner either.
  assert.deepEqual(await openFor(named.token), ["furqan", "study"]);
  assert.deepEqual(await openFor(other.token), ["study"]);
  assert.deepEqual(await openFor(owner), ["study"]);
  assert.ok(!JSON.stringify(await call("house", named.token, { ask: "open" })).includes(named.id), "it names nobody");
  // For everyone, then closed: the name leaves the list and the person's account.
  await did("house", owner, { ask: "setPart", part: "furqan", access: "Everyone" });
  assert.deepEqual(((await look(`accounts/${named.id}`)) as { open: string[] }).open, []);
  for (const as of [named.token, other.token, owner]) assert.deepEqual(await openFor(as), ["furqan", "study"]);
  await did("house", owner, { ask: "setPart", part: "furqan", access: "Closed" });
  for (const as of [named.token, other.token, owner]) assert.deepEqual(await openFor(as), ["study"]);
  assert.equal(((await phoneGets("house/parts", null)) as { parts: Record<string, string> }).parts.furqan, "Closed");
  for (const kind of ["Member", "Reciter", "Moderator", "SeniorModerator"] as Kind[]) {
    assert.equal(await refusal("house", person(kind).token, { ask: "setPart", part: "study", access: "Closed" }), "NotForYourRole");
  }
});

test("two thousand random sequences of requests among five people: nobody ever holds a role the rules would not have given", async (t) => {
  const HOUSES = 20;
  const SEQUENCES = 100;
  const STEPS = 5;
  const STARTS = ["Member", "Reciter", "Moderator", "SeniorModerator", "Owner", "TopOwner"];
  // Each house draws from its own seed, so a run is the same run whatever order the houses are served in.
  const dice = (seed: number) => (below: number): number => {
    seed = (seed * 1664525 + 1013904223) % 4294967296;
    return Math.floor((seed / 4294967296) * below);
  };
  let asked = 0;
  let given = 0;
  const house = async (_: unknown, index: number): Promise<void> => {
    const random = dice(20261226 + index);
    const five = await Promise.all(Array.from({ length: 5 }, () => member()));
    for (let sequence = 0; sequence < SEQUENCES; sequence += 1) {
      // The five start as any five kinds; what they become is the model's, by the rules alone.
      const model = five.map(() => STARTS[random(STARTS.length)]);
      await Promise.all(five.map((each, index) => change(`accounts/${each.id}`, { role: model[index] })));
      for (let step = 0; step < STEPS; step += 1) {
        const [by, of, to] = [random(5), random(5), rules.roles()[random(7)]];
        const oracle = JSON.parse(rules.changeRole(five[by].id, model[by], five[of].id, model[of], to, 1)) as { refused?: string };
        const called = await call("house", five[by].token, { ask: "give", of: five[of].id, to });
        asked += 1;
        if (oracle.refused !== undefined) {
          assert.equal(called.result?.refused, oracle.refused, `${model[by]} asks that ${model[of]} be ${to}`);
        } else {
          assert.ok(called.result?.done, JSON.stringify(called));
          model[of] = to;
          given += 1;
        }
      }
      const held = await Promise.all(five.map((each) => roleOf(each.id)));
      assert.deepEqual(held, model, "the roles in the database are the ones the rules gave");
    }
  };
  await Promise.all(Array.from({ length: HOUSES }, house));
  assert.equal(asked, HOUSES * SEQUENCES * STEPS);
  t.diagnostic(`${HOUSES * SEQUENCES} sequences, ${asked} requests, ${given} given, the rest refused with the rules' reason`);
  assert.ok((await everything()).size > 0);
});
