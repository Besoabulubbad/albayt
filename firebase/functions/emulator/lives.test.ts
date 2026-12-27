/**
 * The lives' schedule, from outside (ADR 0054, amended): a live set, changed and cancelled, and what its beginning
 * and its end do to the schedule (a live that runs is `onair.test.ts`'s), read by whoever is signed in; «ذكّرني» kept for a person and a live; what the clock moves; and every word
 * that would be sent. Nothing is sent: Cloud Messaging has no emulator, so the functions hand each message to the
 * test, which reads it.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { Mac } from "./mac.ts";
import { type Kind, type Person, KINDS, Wire, address, call, cast, clock, did, empty, everything, look, member, phoneReads, put, refusal } from "./world.ts";

const wire = new Wire();
/** The program beside the voice server: a live begins only when it is there, and its room is made and closed. */
const mac = new Mac();
const MINUTE = 60_000;
const HOUR_MS = 60 * MINUTE;
const DAY = 86_400_000;
/** Friday, 1 January 2027, at 15:00 on the world's clock: 18:00 in Amman. */
const NOW = Date.UTC(2027, 0, 1, 15, 0);
const AMMAN = "Asia/Amman";

let people: Record<Kind, Person | null>;
const as = (kind: Kind): Person => people[kind] as Person;

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  await mac.start();
  wire.take();
});

after(async () => {
  await mac.stop();
  await wire.close();
  await empty();
});

/** A plan for [minute] of [day], which are its reciter's own. */
const plan = (day: number, minute: number, more: Record<string, unknown> = {}) => ({
  title: "تلاوة المساء",
  portion: { kind: "Hizb", number: 3 },
  day,
  minute,
  repeat: "Once",
  days: [],
  ...more,
});

/** What a tick did for the lives. That one over ten minutes ago was forgotten with it is `onair.test.ts`'s to count. */
async function ticked(now: number): Promise<Record<string, number>> {
  const { forgotten, ...did } = await clock("tick", now);
  assert.equal(typeof forgotten, "number");
  return did;
}

/** The day and the minute of [at] in Amman, which is three hours ahead of the world's clock all year. */
const inAmman = (at: number): [number, number] => {
  const there = at + 3 * HOUR_MS;
  return [Math.floor(there / DAY), Math.floor((there % DAY) / MINUTE)];
};

/** [who] sets a live for [at], asked at [now]. */
async function set(who: Person, at: number, now = NOW, more: Record<string, unknown> = {}): Promise<string> {
  const given = await did("house", who.token, { ask: "setLive", plan: plan(...inAmman(at), more), zone: AMMAN, trial: { now } });
  return given.live as string;
}

type Card = Record<string, unknown> & { id: string; phase: string; at: number | null; reminded: boolean };

async function schedule(who: Person, now = NOW): Promise<{ lives: Card[]; everyLive: boolean; asOf: number }> {
  return (await did("house", who.token, { ask: "schedule", trial: { now } })) as never;
}

const cardOf = async (who: Person, live: string, now = NOW): Promise<Card | undefined> =>
  (await schedule(who, now)).lives.find((each) => each.id === live);

const about = (live: string) => wire.take().filter((message) => message.data.live === live);

test("a live is set by a reciter and an owner, and by nobody else; it is then on the schedule of everyone signed in", async () => {
  const hour = NOW + 3 * HOUR_MS;
  for (const kind of KINDS) {
    if (kind === "Visitor") continue;
    const asked = { ask: "setLive", plan: plan(...inAmman(hour)), zone: AMMAN, trial: { now: NOW } };
    if (kind === "Reciter" || kind === "Owner" || kind === "TopOwner") {
      const live = (await did("house", as(kind).token, asked)).live as string;
      // The card names its reciter by the name and the picture they chose, and holds nothing else of them.
      const card = await cardOf(as("Member"), live);
      assert.deepEqual(card, {
        id: live,
        title: "تلاوة المساء",
        portion: { kind: "Hizb", number: 3 },
        reciter: { id: as(kind).id, name: null, picture: null },
        at: hour,
        repeat: "Once",
        days: [],
        phase: "Scheduled",
        listeners: 0,
        reminded: false,
      });
      await did("house", as(kind).token, { ask: "cancelLive", live, trial: { now: NOW } });
    } else {
      assert.equal(await refusal("house", as(kind).token, asked), "NotAReciter", kind);
    }
  }
  // With no sign-in nothing is answered, the schedule neither.
  for (const ask of ["schedule", "setLive", "remind", "everyLive", "cancelLive", "changeLive", "beginLive", "endLive"]) {
    assert.deepEqual((await call("house", null, { ask })).error, { message: "NeedsAccount", status: "UNAUTHENTICATED" }, ask);
  }
  assert.deepEqual((await schedule(as("Member"))).lives, []);
  assert.equal((await schedule(as("Member"), NOW + 5)).asOf, NOW + 5);
});

test("a live is kept once, where no phone reads it: nothing of it is in the collection that was once open", async () => {
  // The database's rules let anyone read `lives/`, signed out too, until they closed with ADR 0059's. The schedule is
  // for a person who is signed in, so no card is written there: not when a live is set, changed, near its hour,
  // begun, or set again by a repeat.
  const reciter = as("Reciter");
  const hour = NOW + 3 * HOUR_MS;
  const open = async (when: string): Promise<void> => {
    const paths = [...(await everything()).keys()];
    assert.deepEqual(paths.filter((path) => path.startsWith("lives/")), [], `after a live ${when}`);
  };
  const live = await set(reciter, hour, NOW, { repeat: "Daily" });
  assert.ok(await look(`plans/${live}`), "it is kept where no rule lets a phone read");
  await open("is set");
  await did("house", reciter.token, { ask: "changeLive", live, plan: plan(...inAmman(hour + HOUR_MS), { repeat: "Daily" }), zone: AMMAN, trial: { now: NOW } });
  await open("is changed");
  await clock("tick", hour + HOUR_MS - 10 * MINUTE);
  await open("is near its hour");
  await did("house", reciter.token, { ask: "live", live, phone: "p", what: { ask: "Begin" }, trial: { now: hour + HOUR_MS } });
  await open("has begun");
  await did("house", reciter.token, { ask: "live", live, phone: "p", what: { ask: "End", keepChat: false }, trial: { now: hour + HOUR_MS + 5000 } });
  await open("has ended and is set again");
  // With no sign-in a phone is refused both: what holds the lives, and the collection that was open.
  assert.equal(await phoneReads(`plans/${live}`, null), 403);
  const again = (await schedule(reciter, hour + 2 * HOUR_MS)).lives;
  assert.equal(again.length, 1, "the repeat's next time");
  assert.equal(await phoneReads(`plans/${again[0].id}`, null), 403);
  assert.equal(await phoneReads(`lives/${again[0].id}`, null), 403);
  await did("house", reciter.token, { ask: "cancelLive", live: again[0].id, trial: { now: hour + 2 * HOUR_MS } });
  wire.take();
});

test("a reciter's name and picture on a card are the ones they hold now", async () => {
  const reciter = as("Reciter");
  const live = await set(reciter, NOW + 3 * HOUR_MS);
  await did("account", reciter.token, { ask: "name", name: "أنس" });
  await did("account", reciter.token, { ask: "picture", picture: 9 });
  assert.deepEqual((await cardOf(as("Owner"), live))?.reciter, { id: reciter.id, name: "أنس", picture: 9 });
  await did("house", reciter.token, { ask: "cancelLive", live, trial: { now: NOW } });
});

test("the hour is the minute of the day where its reciter is, also across a change of clocks", async () => {
  const reciter = as("Reciter");
  const asked = (day: number, minute: number, zone: string) =>
    did("house", reciter.token, { ask: "setLive", plan: plan(day, minute), zone, trial: { now: NOW } });
  const dayOf = (year: number, month: number, date: number) => Date.UTC(year, month - 1, date) / DAY;
  const cases: [number, number, string, number][] = [
    // Six in the evening in Amman is three in the afternoon on the world's clock.
    [dayOf(2027, 1, 2), 18 * 60, AMMAN, Date.UTC(2027, 0, 2, 15, 0)],
    // Six in the morning in New York, the day before its clocks go forward and the day they do.
    [dayOf(2027, 3, 13), 6 * 60, "America/New_York", Date.UTC(2027, 2, 13, 11, 0)],
    [dayOf(2027, 3, 14), 6 * 60, "America/New_York", Date.UTC(2027, 2, 14, 10, 0)],
    // And the day they go back.
    [dayOf(2027, 11, 7), 6 * 60, "America/New_York", Date.UTC(2027, 10, 7, 11, 0)],
    [dayOf(2027, 6, 1), 0, "UTC", Date.UTC(2027, 5, 1)],
    [dayOf(2027, 6, 1), 23 * 60 + 59, "Pacific/Auckland", Date.UTC(2027, 5, 1, 11, 59)],
  ];
  for (const [day, minute, zone, at] of cases) {
    const live = (await asked(day, minute, zone)).live as string;
    assert.equal((await cardOf(reciter, live))?.at, at, `${zone} ${day} ${minute}`);
    // The reciter's zone is kept where no phone reads it, and is in no answer.
    assert.equal(((await look(`plans/${live}`)) as { zone: string }).zone, zone);
    assert.ok(!JSON.stringify(await cardOf(as("Member"), live)).includes(zone) || zone === "UTC");
    await did("house", reciter.token, { ask: "cancelLive", live, trial: { now: NOW } });
  }
});

test("a plan the app should never have sent is answered as its fault, and an hour that has passed is refused", async () => {
  const reciter = as("Reciter");
  const [day, minute] = inAmman(NOW + 3 * HOUR_MS);
  const bad: Record<string, unknown>[] = [
    { plan: plan(day, minute, { title: "   " }), zone: AMMAN },
    { plan: plan(day, minute, { title: "ت".repeat(61) }), zone: AMMAN },
    { plan: plan(day, minute, { portion: { kind: "Hizb", number: 61 } }), zone: AMMAN },
    { plan: plan(day, minute, { portion: { kind: "Page", number: 1 } }), zone: AMMAN },
    { plan: plan(day, 1440), zone: AMMAN },
    { plan: plan(day, minute, { repeat: "OnDays", days: [] }), zone: AMMAN },
    // Its day is a Friday in Amman: "on Friday, repeating: Monday" is no plan (the rules' `DayNotAmongDays`).
    { plan: plan(day, minute, { repeat: "OnDays", days: ["Monday"] }), zone: AMMAN },
    { plan: plan(day, minute, { repeat: "OnDays", days: ["Monday", "Saturday"] }), zone: AMMAN },
    { plan: plan(day, minute, { repeat: "OnDays", days: ["Someday"] }), zone: AMMAN },
    { plan: plan(day, minute, { repeat: "Weekly" }), zone: AMMAN },
    { plan: { ...plan(day, minute), day: "tomorrow" }, zone: AMMAN },
    { zone: AMMAN },
  ];
  for (const asked of bad) {
    const called = await call("house", reciter.token, { ask: "setLive", ...asked, trial: { now: NOW } });
    assert.deepEqual(called.error, { message: "Plan", status: "INVALID_ARGUMENT" }, JSON.stringify(asked));
  }
  for (const zone of ["Mars/Olympus", "", 3, undefined]) {
    const called = await call("house", reciter.token, { ask: "setLive", plan: plan(day, minute), zone, trial: { now: NOW } });
    assert.deepEqual(called.error, { message: "Zone", status: "INVALID_ARGUMENT" }, String(zone));
  }
  const past = { ask: "setLive", plan: plan(...inAmman(NOW - MINUTE)), zone: AMMAN, trial: { now: NOW } };
  assert.equal(await refusal("house", reciter.token, past), "HourPassed");
  assert.deepEqual((await schedule(reciter)).lives, []);
  // A title is kept without the spaces around it.
  const live = (await did("house", reciter.token, { ask: "setLive", plan: plan(day, minute, { title: "  تلاوة   الفجر " }), zone: AMMAN, trial: { now: NOW } })).live as string;
  assert.equal((await cardOf(reciter, live))?.title, "تلاوة الفجر");
  await did("house", reciter.token, { ask: "cancelLive", live, trial: { now: NOW } });
});

test("a live is changed and cancelled by whoever set it and by an owner, and by nobody else", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const live = await set(as("Reciter"), hour);
  const changed = { ask: "changeLive", live, plan: plan(...inAmman(hour + HOUR_MS), { title: "تلاوة الليل", repeat: "Daily" }), zone: AMMAN, trial: { now: NOW } };
  for (const kind of ["Member", "Moderator", "SeniorModerator"] as const) {
    assert.equal(await refusal("house", as(kind).token, changed), "NotTheReciter", kind);
    assert.equal(await refusal("house", as(kind).token, { ask: "cancelLive", live, trial: { now: NOW } }), "NotTheReciter", kind);
  }
  await did("house", as("Reciter").token, changed);
  let card = await cardOf(as("Member"), live);
  assert.deepEqual([card?.title, card?.at, card?.repeat, card?.phase], ["تلاوة الليل", hour + HOUR_MS, "Daily", "Scheduled"]);
  // An owner changes another person's live, which stays its setter's.
  await did("house", as("Owner").token, { ...changed, plan: plan(...inAmman(hour + 2 * HOUR_MS)) });
  card = await cardOf(as("Member"), live);
  assert.deepEqual([card?.at, (card?.reciter as { id: string }).id], [hour + 2 * HOUR_MS, as("Reciter").id]);
  // To an hour that has passed, it is not moved.
  assert.equal(await refusal("house", as("Reciter").token, { ...changed, plan: plan(...inAmman(NOW - MINUTE)) }), "HourPassed");
  await did("house", as("TopOwner").token, { ask: "cancelLive", live, trial: { now: NOW } });
  assert.equal(await cardOf(as("Member"), live), undefined);
  assert.equal(await look(`plans/${live}`), null);
  // It is gone: asked again, by anyone, there is no such live.
  assert.equal(await refusal("house", as("Reciter").token, { ask: "cancelLive", live, trial: { now: NOW } }), "LiveEnded");
  assert.equal(await refusal("house", as("Reciter").token, changed), "LiveEnded");
  assert.deepEqual(wire.take(), [], "nobody had asked to be reminded, and nobody is told");
});

test("«ذكّرني» is kept for one person and one live, and is that person's alone to see", async () => {
  const live = await set(as("Reciter"), NOW + 3 * HOUR_MS);
  const other = await set(as("Owner"), NOW + 4 * HOUR_MS);
  const member = as("Member");
  await did("house", member.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  await did("house", member.token, { ask: "remind", live, on: true, trial: { now: NOW + 1 } });
  assert.equal((await cardOf(member, live))?.reminded, true);
  assert.equal((await cardOf(member, other))?.reminded, false);
  assert.equal((await cardOf(as("Moderator"), live))?.reminded, false);
  // What is kept: the moment it was asked, under the live, by whose it is. Nothing of it is in what another reads.
  assert.deepEqual(await look(`plans/${live}/reminded/${member.id}`), { at: NOW + 1 });
  assert.ok(!JSON.stringify(await cardOf(as("Moderator"), live)).includes(member.id));
  await did("house", member.token, { ask: "remind", live, on: false, trial: { now: NOW } });
  await did("house", member.token, { ask: "remind", live, on: false, trial: { now: NOW } });
  assert.equal((await cardOf(member, live))?.reminded, false);
  assert.equal(await look(`plans/${live}/reminded/${member.id}`), null);
  assert.equal(await refusal("house", member.token, { ask: "remind", live: "no-such-live", on: true }), "NoSuchLive");
  for (const asked of [{ live, on: "yes" }, { live: "a b", on: true }, { on: true }]) {
    assert.equal((await call("house", member.token, { ask: "remind", ...asked })).error?.status, "INVALID_ARGUMENT");
  }
  // "Tell me of every live" is the account's, off until asked.
  assert.equal((await schedule(member)).everyLive, false);
  await did("house", member.token, { ask: "everyLive", on: true });
  assert.equal((await schedule(member)).everyLive, true);
  assert.equal((await schedule(as("Moderator"))).everyLive, false);
  await did("house", member.token, { ask: "everyLive", on: false });
  assert.equal((await schedule(member)).everyLive, false);
  assert.ok(!("everyLive" in ((await look(`accounts/${member.id}`)) as object)));
  for (const each of [live, other]) await did("house", as("TopOwner").token, { ask: "cancelLive", live: each, trial: { now: NOW } });
});

test("ten minutes before its hour each phone of whoever asked is told once, and nobody else; then again when it begins", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const reciter = as("Reciter");
  const live = await set(reciter, hour);
  const [asker, every, bystander] = [await member(), await member(), await member()];
  const phones = { asker: [address(), address()], every: [address()], bystander: [address()], reciter: [address()] };
  for (const fid of phones.asker) await did("account", asker.token, { ask: "phone", address: fid });
  await did("account", every.token, { ask: "phone", address: phones.every[0] });
  await did("account", bystander.token, { ask: "phone", address: phones.bystander[0] });
  await did("account", reciter.token, { ask: "phone", address: phones.reciter[0] });
  await did("house", asker.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  // The reciter asked to be reminded of his own live, and for every live: he is told it is near, not that he began.
  await did("house", reciter.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  await did("house", reciter.token, { ask: "everyLive", on: true });
  await did("house", every.token, { ask: "everyLive", on: true });
  wire.take();

  assert.deepEqual(await ticked( hour - 11 * MINUTE), { soon: 0, began: 0, off: 0, again: 0, onAir: 0, claims: 0 });
  assert.equal((await cardOf(asker, live, hour - 11 * MINUTE))?.phase, "Scheduled");
  assert.deepEqual(wire.take(), []);
  assert.equal((await clock("tick", hour - 10 * MINUTE)).soon, 3);
  assert.equal((await cardOf(asker, live, hour - 10 * MINUTE))?.phase, "AboutToBegin");
  const soon = about(live);
  assert.deepEqual(
    soon.map((message) => message.to.fid).sort(),
    [...phones.asker, ...phones.reciter].sort(),
    "each phone of each person who asked, and no other",
  );
  for (const message of soon) {
    assert.deepEqual(message, { to: message.to, data: { kind: "live-soon", live }, ttlMs: 10 * MINUTE });
  }
  // Every later tick finds it told, and sends nothing.
  for (const later of [9, 5, 0, -30]) await clock("tick", hour - later * MINUTE);
  assert.deepEqual(wire.take(), []);

  // He begins it, late: those who asked for it and those who asked for every live are told, each phone once.
  const begun = { ask: "live", live, phone: "phone-1", what: { ask: "Begin" }, trial: { now: hour + 35 * MINUTE } };
  for (const kind of ["Member", "Owner"] as const) assert.equal(await refusal("house", as(kind).token, begun), "NotTheReciter", kind);
  await did("house", reciter.token, begun);
  const began = about(live);
  assert.deepEqual(began.map((message) => message.to.fid).sort(), [...phones.asker, ...phones.every].sort());
  for (const message of began) {
    assert.deepEqual(message, { to: message.to, data: { kind: "live-began", live }, ttlMs: 60 * MINUTE });
  }
  assert.equal((await cardOf(asker, live, hour + 36 * MINUTE))?.phase, "Reciting");
  // On air, it is first in the schedule; nothing more is told of it, a reminder of it is refused, and it stays.
  const later = await set(as("Owner"), hour + 30 * HOUR_MS, hour + 36 * MINUTE);
  const lives = (await schedule(asker, hour + 36 * MINUTE)).lives;
  assert.deepEqual([lives[0].id, lives[0].phase], [live, "Reciting"]);
  assert.ok(lives.findIndex((each) => each.id === later) > 0);
  assert.equal(await refusal("house", bystander.token, { ask: "remind", live, on: true }), "AlreadyBegun");
  assert.equal(await refusal("house", reciter.token, begun), "AlreadySo");
  for (const ask of ["cancelLive"]) {
    assert.equal(await refusal("house", reciter.token, { ask, live, trial: { now: hour + 36 * MINUTE } }), "AlreadyBegun");
  }
  // Only from the phone he began it on is it his to end; ended, nothing of it is kept.
  const ended = { ask: "live", live, phone: "phone-1", what: { ask: "End", keepChat: false }, trial: { now: hour + 35 * MINUTE + 5000 } };
  assert.equal(await refusal("house", reciter.token, { ...ended, phone: "phone-2" }), "NotInTheLive");
  assert.equal(await refusal("house", as("Owner").token, ended), "NotInTheLive");
  await did("house", reciter.token, ended);
  assert.equal(await cardOf(asker, live, hour + 3 * HOUR_MS), undefined);
  for (const path of [`plans/${live}`, `plans/${live}/reminded/${asker.id}`]) assert.equal(await look(path), null, path);
  assert.deepEqual(wire.take(), []);
  await did("house", as("Owner").token, { ask: "cancelLive", live: later, trial: { now: hour + 3 * HOUR_MS } });
  for (const who of [reciter, every]) await did("house", who.token, { ask: "everyLive", on: false });
});

test("a live begun before anyone was reminded is told of as begun, and never as near", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const reciter = as("Reciter");
  const live = await set(reciter, hour);
  const asker = await member();
  const fid = address();
  await did("account", asker.token, { ask: "phone", address: fid });
  await did("house", asker.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  await did("house", reciter.token, { ask: "live", live, phone: "p", what: { ask: "Begin" }, trial: { now: hour - 40 * MINUTE } });
  for (const later of [39, 10, 0]) await clock("tick", hour - later * MINUTE);
  assert.deepEqual(about(live).map((message) => [message.to.fid, message.data.kind]), [[fid, "live-began"]]);
  // Nobody said that they are there since: it ended by itself, and is on no schedule.
  assert.equal(await cardOf(asker, live, hour), undefined);
});

test("a live nobody began is over an hour after its hour: who was told it is near is told quietly, and one that repeats is set again", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const reciter = as("Reciter");
  const once = await set(reciter, hour);
  const daily = await set(as("Owner"), hour, NOW, { repeat: "Daily", title: "تلاوة كل يوم" });
  const fridays = await set(as("TopOwner"), hour, NOW, { repeat: "OnDays", days: ["Friday"], portion: { kind: "Surah", number: 18 } });
  const asker = await member();
  const fid = address();
  await did("account", asker.token, { ask: "phone", address: fid });
  for (const live of [once, daily]) await did("house", asker.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  await clock("tick", hour - 10 * MINUTE);
  assert.deepEqual(wire.take().map((message) => message.data.kind), ["live-soon", "live-soon"]);
  assert.deepEqual(await ticked( hour + 59 * MINUTE), { soon: 0, began: 0, off: 0, again: 0, onAir: 0, claims: 0 });
  assert.deepEqual(await ticked( hour + 60 * MINUTE), { soon: 0, began: 0, off: 2, again: 2, onAir: 0, claims: 0 });
  const off = wire.take();
  assert.deepEqual(off.map((message) => message.data.live).sort(), [once, daily].sort());
  for (const message of off) {
    assert.deepEqual(message, { to: { fid }, data: { kind: "live-off", live: message.data.live }, ttlMs: 60 * MINUTE, quiet: true });
  }
  // Nothing of the three is kept, with who asked to be reminded of them.
  for (const live of [once, daily, fridays]) {
    for (const path of [`plans/${live}`, `plans/${live}/reminded/${asker.id}`]) assert.equal(await look(path), null, path);
  }
  // The two that repeat are set again, as their reciters': the next day and the next Friday, at the same hour where
  // their reciter is, with the same portion since nothing was recited, and with nobody's reminder.
  const lives = (await schedule(asker, hour + 61 * MINUTE)).lives;
  assert.deepEqual(
    lives.map((each) => [each.title, each.at, (each.reciter as { id: string }).id, each.phase, each.reminded, each.portion]),
    [
      ["تلاوة كل يوم", hour + DAY, as("Owner").id, "Scheduled", false, { kind: "Hizb", number: 3 }],
      ["تلاوة المساء", hour + 7 * DAY, as("TopOwner").id, "Scheduled", false, { kind: "Surah", number: 18 }],
    ],
  );
  assert.ok(lives.every((each) => ![once, daily, fridays].includes(each.id)));
  for (const each of lives) await did("house", as("TopOwner").token, { ask: "cancelLive", live: each.id, trial: { now: hour + 61 * MINUTE } });
});

test("a live that repeats and was recited is set again with the hizb after it; a reciter who lost the role has no next time", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const top = as("TopOwner");
  const live = await set(as("Owner"), hour, NOW, { repeat: "Daily" });
  await did("house", as("Owner").token, { ask: "live", live, phone: "p", what: { ask: "Begin" }, trial: { now: hour } });
  await did("house", as("Owner").token, { ask: "live", live, phone: "p", what: { ask: "End", keepChat: false }, trial: { now: hour + 5000 } });
  const next = (await schedule(top, hour + HOUR_MS)).lives;
  assert.deepEqual(next.map((each) => [each.at, each.portion]), [[hour + DAY, { kind: "Hizb", number: 4 }]]);
  await did("house", top.token, { ask: "cancelLive", live: next[0].id, trial: { now: hour + HOUR_MS } });

  const reciter = await member();
  await did("house", top.token, { ask: "give", of: reciter.id, to: "Reciter" });
  const theirs = await set(reciter, hour, NOW, { repeat: "Daily" });
  await did("house", top.token, { ask: "give", of: reciter.id, to: "Member" });
  wire.take();
  // He can no longer begin it or change it, and can still take it off; left alone, it ends and is not set again.
  const now = { trial: { now: NOW } };
  assert.equal(await refusal("house", reciter.token, { ask: "live", live: theirs, phone: "p", what: { ask: "Begin" }, ...now }), "NotAReciter");
  assert.equal(await refusal("house", reciter.token, { ask: "changeLive", live: theirs, plan: plan(...inAmman(hour)), zone: AMMAN, ...now }), "NotAReciter");
  assert.equal((await clock("tick", hour + 60 * MINUTE)).again, 0);
  assert.deepEqual((await schedule(top, hour + 61 * MINUTE)).lives, []);
  const again = await member();
  await did("house", top.token, { ask: "give", of: again.id, to: "Reciter" });
  const taken = await set(again, hour + 5 * HOUR_MS, hour + 2 * HOUR_MS);
  await did("house", top.token, { ask: "give", of: again.id, to: "Member" });
  await did("house", again.token, { ask: "cancelLive", live: taken, trial: { now: hour + 2 * HOUR_MS } });
  assert.deepEqual((await schedule(top, hour + 2 * HOUR_MS)).lives, []);
  wire.take();
});

test("a cancelled live tells nobody, unless they were told it is near; moved away, they are told and reminded again", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const reciter = as("Reciter");
  const asker = await member();
  const fid = address();
  await did("account", asker.token, { ask: "phone", address: fid });
  const early = await set(reciter, hour);
  await did("house", asker.token, { ask: "remind", live: early, on: true, trial: { now: NOW } });
  await did("house", reciter.token, { ask: "cancelLive", live: early, trial: { now: hour - HOUR_MS } });
  // Its hour comes and goes: no word, and no row.
  for (const at of [hour - 10 * MINUTE, hour, hour + HOUR_MS]) await clock("tick", at);
  assert.deepEqual(wire.take(), []);
  assert.equal(await cardOf(asker, early, hour), undefined);
  assert.equal(await look(`plans/${early}/reminded/${asker.id}`), null);

  const late = await set(reciter, hour + DAY, hour + 2 * HOUR_MS);
  await did("house", asker.token, { ask: "remind", live: late, on: true, trial: { now: hour + 2 * HOUR_MS } });
  await clock("tick", hour + DAY - 10 * MINUTE);
  assert.deepEqual(about(late).map((message) => message.data.kind), ["live-soon"]);
  // Moved by five minutes, it is still near: nobody is told twice.
  const moved = (to: number, now: number) =>
    did("house", reciter.token, { ask: "changeLive", live: late, plan: plan(...inAmman(to)), zone: AMMAN, trial: { now } });
  await moved(hour + DAY + 5 * MINUTE, hour + DAY - 3 * MINUTE);
  assert.deepEqual(wire.take(), []);
  // Moved a day on: what the phones showed is taken down, and they are reminded ten minutes before the new hour.
  await moved(hour + 2 * DAY, hour + DAY - 2 * MINUTE);
  assert.deepEqual(about(late), [{ to: { fid }, data: { kind: "live-off", live: late }, ttlMs: 60 * MINUTE, quiet: true }]);
  assert.equal((await cardOf(asker, late, hour + DAY))?.phase, "Scheduled");
  await clock("tick", hour + 2 * DAY - 10 * MINUTE);
  assert.deepEqual(about(late).map((message) => message.data.kind), ["live-soon"]);
  await did("house", reciter.token, { ask: "cancelLive", live: late, trial: { now: hour + 2 * DAY - 5 * MINUTE } });
  assert.deepEqual(about(late).map((message) => [message.data.kind, message.quiet]), [["live-off", true]]);
});

test("no word can carry a verse, a name or a text: each holds its kind and the live, and no document names who was told", async () => {
  const hour = NOW + 3 * HOUR_MS;
  const reciter = as("Reciter");
  await did("account", reciter.token, { ask: "name", name: "اسم لا يُرسل" });
  const live = await set(reciter, hour, NOW, { title: "عنوان لا يُرسل", portion: { kind: "Range", from: { surah: 2, ayah: 255 }, to: { surah: 2, ayah: 257 } } });
  const asker = await member();
  await did("account", asker.token, { ask: "name", name: "مستمع" });
  await did("account", asker.token, { ask: "phone", address: address() });
  await did("house", asker.token, { ask: "remind", live, on: true, trial: { now: NOW } });
  await clock("tick", hour - 10 * MINUTE);
  await did("house", reciter.token, { ask: "live", live, phone: "p", what: { ask: "Begin" }, trial: { now: hour } });
  const sent = wire.take();
  assert.deepEqual(sent.map((message) => message.data.kind), ["live-soon", "live-began"]);
  for (const message of sent) {
    assert.deepEqual(Object.keys(message).sort(), ["data", "to", "ttlMs"]);
    assert.deepEqual(Object.keys(message.data).sort(), ["kind", "live"]);
    const text = JSON.stringify(message.data);
    for (const never of ["255", "257", "اسم", "عنوان", "مستمع", reciter.id, asker.id, "notification", "title", "body"]) {
      assert.ok(!text.includes(never), `a message holds ${never}`);
    }
  }
  await did("house", reciter.token, { ask: "live", live, phone: "p", what: { ask: "End", keepChat: false }, trial: { now: hour + 5000 } });
  // Nothing was written down of who was told what: once the live is over, no document holds it or its listener but
  // that it ended, for ten minutes (`onair.ts`), and the orders of its room, for one.
  const kept = [...(await everything()).entries()].filter(([path]) => !path.startsWith("accounts/") && !path.startsWith("voiceOrders/"));
  const ofTheLive = kept.filter((each) => JSON.stringify(each).includes(live));
  assert.deepEqual(ofTheLive.map(([path]) => path), [`liveStates/${live}`]);
  assert.ok(!JSON.stringify(ofTheLive).includes(asker.id) && !JSON.stringify(kept).includes("عنوان لا يُرسل"));
});

test("the day's sweep takes off the phones not seen for two months", async () => {
  const person = await member();
  const [old, fresh] = [address(), address()];
  const now = Date.now();
  for (const fid of [old, fresh]) await did("account", person.token, { ask: "phone", address: fid });
  await put(`accounts/${person.id}/phones/${old}`, { seen: now - 61 * 86_400_000 });
  await put(`accounts/${person.id}/phones/${fresh}`, { seen: now - 59 * 86_400_000 });
  const swept = await clock("sweep", now);
  assert.equal(swept.phones, 1);
  assert.equal(await look(`accounts/${person.id}/phones/${old}`), null);
  assert.equal(await look(`addresses/${old}`), null);
  assert.ok(await look(`accounts/${person.id}/phones/${fresh}`));
  assert.deepEqual(await look(`addresses/${fresh}`), { account: person.id });
});
