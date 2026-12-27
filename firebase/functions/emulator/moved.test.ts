/**
 * The word that the lives' schedule moved, from outside (ADR 0054, amended a third time; docs/specs/realtime.md, "A
 * page that shows the lives follows them"): when it is sent and when it is not, that it says nothing else, that what
 * moved is there for whoever asks at it, and what it adds to a press. Nothing is sent: Cloud Messaging has no
 * emulator, so the functions hand each word to the test.
 */
import assert from "node:assert/strict";
import { after, before, beforeEach, test } from "node:test";
import { Mac } from "./mac.ts";
import { type Kind, type Person, Wire, address, call, cast, clock, did, empty, member, refusal } from "./world.ts";

const wire = new Wire();
const mac = new Mac();
const SECOND = 1000;
const MINUTE = 60 * SECOND;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;
/** Friday, 1 January 2027, at 15:00 on the world's clock, which every plan here is set by. */
const NOW = Date.UTC(2027, 0, 1, 15, 0);
/** `house.ts`: how long a press waits for the word at most. */
const WAITS_MS = 500;

let people: Record<Kind, Person | null>;
const as = (kind: Kind): Person => people[kind] as Person;

before(async () => {
  await empty();
  await wire.open();
  people = await cast();
  await mac.start();
});

beforeEach(async () => {
  await mac.alive();
  wire.atOnce = async () => {};
  wire.subjects = "sent";
  wire.take();
  wire.takeOfSubjects();
});

after(async () => {
  await mac.stop();
  await wire.close();
  await empty();
});

const plan = (at: number, more: Record<string, unknown> = {}) => ({
  title: "تلاوة المساء",
  // From an ayah to another: a portion of three parts, which the database gives back in an order of its own.
  portion: { kind: "Range", from: { surah: 2, ayah: 255 }, to: { surah: 2, ayah: 257 } },
  day: Math.floor(at / DAY),
  minute: Math.floor((at % DAY) / MINUTE),
  repeat: "Once",
  days: [],
  ...more,
});

const house = (who: Person, ask: string, at: number, more: Record<string, unknown> = {}) =>
  did("house", who.token, { ask, zone: "UTC", trial: { now: at }, ...more });
const refused = (who: Person, ask: string, at: number, more: Record<string, unknown> = {}) =>
  refusal("house", who.token, { ask, zone: "UTC", trial: { now: at }, ...more });
const set = async (who: Person, at: number, now = NOW, more: Record<string, unknown> = {}): Promise<string> =>
  (await house(who, "setLive", now, { plan: plan(at, more) })).live as string;

/** One phone's requests of one live that runs. */
function phoneOf(who: Person, live: string) {
  const sent = (what: string | object, at: number) => ({
    live,
    phone: `phone-of-${who.id}`,
    what: typeof what === "string" ? { ask: what } : what,
    trial: { now: at },
  });
  return {
    ask: (what: string | object, at: number) => did("house", who.token, { ask: "live", ...sent(what, at) }),
    no: (what: string | object, at: number) => refusal("house", who.token, { ask: "live", ...sent(what, at) }),
    see: (at: number) => did("house", who.token, { ask: "seeLive", ...sent("", at) }),
  };
}

const ENTER = { ask: "Enter", way: "Inside" };
const END = { ask: "End", keepChat: false };

/**
 * How many times [what] had every phone that listens told that the schedule moved. Each word is held whole to what
 * it may be: one more field in it, or one word more to any subject, fails whatever test it happened in.
 */
async function words(what: () => Promise<unknown>): Promise<number> {
  wire.takeOfSubjects();
  await what();
  const sent = wire.takeOfSubjects();
  for (const word of sent) {
    assert.deepEqual(word, { to: { topic: "lives" }, data: { kind: "lives-moved" }, ttlMs: MINUTE, quiet: true });
  }
  return sent.length;
}

const once = async (what: string, run: () => Promise<unknown>): Promise<void> => assert.equal(await words(run), 1, `told once: ${what}`);
const never = async (what: string, run: () => Promise<unknown>): Promise<void> => assert.equal(await words(run), 0, `not told: ${what}`);

test("a live on the schedule: told when it is set, changed, near, never begun and cancelled, and for nothing refused", async () => {
  const reciter = as("Reciter");
  const hour = NOW + 3 * HOUR;
  let live = "";
  await once("a live is set", async () => (live = await set(reciter, hour)));
  await never("a member sets one, and is refused", () => refused(as("Member"), "setLive", NOW, { plan: plan(hour) }));
  await never("an hour that has passed is refused", () => refused(reciter, "setLive", NOW, { plan: plan(NOW - MINUTE) }));
  await never("a plan with a fault", () => call("house", reciter.token, { ask: "setLive", plan: plan(hour, { title: " " }), zone: "UTC" }));

  await once("its title is changed", () => house(reciter, "changeLive", NOW, { live, plan: plan(hour, { title: "تلاوة الليل" }) }));
  await never("it is changed to what it is", () => house(reciter, "changeLive", NOW, { live, plan: plan(hour, { title: "تلاوة الليل" }) }));
  await once("its hour is changed, by an owner", () => house(as("Owner"), "changeLive", NOW, { live, plan: plan(hour + HOUR) }));
  for (const ask of ["changeLive", "cancelLive"]) {
    await never(`${ask}, by a member`, () => refused(as("Member"), ask, NOW, { live, plan: plan(hour) }));
  }

  await never("it is read", () => house(as("Member"), "schedule", NOW));
  for (const on of [true, false]) {
    await never("a reminder", () => house(as("Member"), "remind", NOW, { live, on }));
    await never("every live", () => house(as("Member"), "everyLive", NOW, { on }));
  }
  await never("a name is chosen: it is on the card at the next asking", () => did("account", reciter.token, { ask: "name", name: "أنس" }));

  await never("eleven minutes before its hour", () => clock("tick", hour + HOUR - 11 * MINUTE));
  await once("it is about to begin", () => clock("tick", hour + HOUR - 10 * MINUTE));
  await never("the minutes after", () => clock("tick", hour + HOUR - 9 * MINUTE));
  await never("fifty-nine minutes past its hour", () => clock("tick", hour + HOUR + 59 * MINUTE));
  await once("it is over, for nobody began it", () => clock("tick", hour + 2 * HOUR));
  await never("it is gone, and cancelled", () => refused(reciter, "cancelLive", hour + 2 * HOUR, { live }));

  live = await set(reciter, hour);
  await once("a live is cancelled", () => house(reciter, "cancelLive", NOW, { live }));
  await never("the clock, over an empty schedule", () => clock("tick", hour));
});

test("a live that runs: told when it begins and when it ends, and of nothing that happens in it", async () => {
  const live = (await house(as("Reciter"), "setLive", NOW, { plan: plan(NOW), now: true })).live as string;
  const guest = await member();
  const [reciter, listener, moderator] = [as("Reciter"), guest, as("Moderator")].map((who) => phoneOf(who, live));
  const at = (seconds: number): number => NOW + seconds * SECOND;
  await never("another begins it, and is refused", () => listener.no("Begin", at(0)));
  await once("he begins it", () => reciter.ask("Begin", at(0)));
  await never("he begins it twice", () => reciter.no("Begin", at(0)));

  await never("people come", () => Promise.all([listener.ask(ENTER, at(1)), moderator.ask(ENTER, at(1))]));
  await never("the place", () => reciter.ask({ ask: "MovePlace", ayah: { surah: 2, ayah: 256 } }, at(1)));
  await never("a break", () => reciter.ask("StartBreak", at(2)));
  await never("a raised hand", () => listener.ask("RaiseHand", at(2)));
  await never("a seat on the stage", () => moderator.ask({ ask: "Accept", person: guest.id }, at(2)));
  await never("the chat is opened", () => reciter.ask("OpenChat", at(2)));
  await never("a message", () => listener.ask({ ask: "Write", message: "m1", text: "السلام عليكم" }, at(2)));
  await never("a question", () => listener.ask({ ask: "AskAbout", ayah: { surah: 2, ayah: 255 }, subject: "words" }, at(2)));
  await never("play", () => reciter.ask("Resume", at(3)));
  await never("a listener leaves", () => listener.ask("Leave", at(4)));

  // His connection drops, which the clock tells the live; he returns to a break, and plays.
  await never("the reciter is away", () => clock("tick", at(20)));
  assert.equal(((await house(as("Member"), "schedule", at(20))).lives as { phase: string }[])[0].phase, "ReciterAway");
  await never("he is back", () => reciter.ask(ENTER, at(21)));
  await never("and plays", () => reciter.ask("Resume", at(22)));

  // Ended with its chat kept, it is on no page of the schedule from then on, and is told of once.
  await once("he ends it, and its chat is kept", () => reciter.ask({ ask: "End", keepChat: true }, at(23)));
  await never("its kept chat is over", () => moderator.ask("CloseChat", at(24)));
  await never("he ends what is over", () => reciter.no(END, at(25)));
});

test("a live that ends with nobody's press is told of too: its reciter gone too long, or his account deleted", async () => {
  const running = async (who: Person): Promise<string> => {
    const live = (await house(who, "setLive", NOW, { plan: plan(NOW), now: true })).live as string;
    await phoneOf(who, live).ask("Begin", NOW);
    return live;
  };
  await running(as("Reciter"));
  // Away within seconds, which is on no card, and over when the rules' ten minutes for him are.
  await once("he is gone too long, with nobody there", async () => {
    await clock("tick", NOW + 20 * SECOND);
    await clock("tick", NOW + 10 * MINUTE + 20 * SECOND);
  });

  const [taken, deleted] = [await member(), await member()];
  for (const who of [taken, deleted]) await did("house", as("TopOwner").token, { ask: "give", of: who.id, to: "Reciter" });
  await running(taken);
  // Whose role is taken while he recites is away, by the rules, and his live waits ten minutes as for any other.
  await never("his role is taken while he recites", () => did("house", as("TopOwner").token, { ask: "give", of: taken.id, to: "Member", trial: { now: NOW + SECOND } }));
  await once("nobody took the live up again", () => clock("tick", NOW + 10 * MINUTE + 20 * SECOND));
  await running(deleted);
  await set(deleted, NOW + 3 * HOUR);
  await set(deleted, NOW + 5 * HOUR);
  // Its live on air ends, and the two it had set go together: a word for each of the two things.
  assert.equal(await words(() => did("account", deleted.token, { ask: "delete", trial: { now: NOW + SECOND } })), 2);
  const bystander = await member();
  await never("an account that set none is deleted", () => did("account", bystander.token, { ask: "delete" }));
  assert.deepEqual((await house(as("Member"), "schedule", NOW)).lives, []);
});

test("whoever asks at the word is given what moved: it is kept before the word leaves, and so is a live's next time", async () => {
  const [reciter, watcher] = [as("Reciter"), as("Member")];
  const seen: string[][] = [];
  wire.atOnce = async () => {
    const lives = (await house(watcher, "schedule", NOW)).lives as { title: string; phase: string; at: number }[];
    seen.push(lives.map((live) => `${live.title} ${live.phase} ${live.at === null ? "now" : (live.at - NOW) / HOUR}`));
  };
  const last = (): string[] => seen.splice(0).at(-1) ?? ["nothing was asked"];
  const live = await set(reciter, NOW + 3 * HOUR, NOW, { repeat: "Daily", title: "يومية" });
  assert.deepEqual(last(), ["يومية Scheduled 3"]);
  await house(reciter, "changeLive", NOW, { live, plan: plan(NOW + 4 * HOUR, { repeat: "Daily", title: "يومية" }) });
  assert.deepEqual(last(), ["يومية Scheduled 4"]);
  await clock("tick", NOW + 4 * HOUR - 10 * MINUTE);
  assert.deepEqual(last(), ["يومية AboutToBegin 4"]);
  await phoneOf(reciter, live).ask("Begin", NOW + 4 * HOUR);
  assert.deepEqual(last(), ["يومية Reciting 4"]);
  // It repeats: the card on air goes, and tomorrow's is there at the same word.
  await phoneOf(reciter, live).ask(END, NOW + 4 * HOUR + 5 * SECOND);
  assert.deepEqual(last(), ["يومية Scheduled 28"]);
  await clock("tick", NOW + 28 * HOUR - 10 * MINUTE);
  await clock("tick", NOW + 29 * HOUR);
  assert.deepEqual(last(), ["يومية Scheduled 52"], "nobody began it, and it is set for the day after");
  const next = ((await house(watcher, "schedule", NOW)).lives as { id: string }[])[0].id;
  await house(reciter, "cancelLive", NOW + 29 * HOUR, { live: next });
  assert.deepEqual(last(), []);
});

test("a word that is not taken fails nothing, and the words to those who asked to be reminded go all the same", async () => {
  const [reciter, asker, fid] = [as("Reciter"), await member(), address()];
  await did("account", asker.token, { ask: "phone", address: fid });
  await did("house", asker.token, { ask: "everyLive", on: true });
  for (const how of ["failed", "never"] as const) {
    wire.subjects = how;
    const live = (await house(reciter, "setLive", NOW, { plan: plan(NOW), now: true })).live as string;
    await phoneOf(reciter, live).ask("Begin", NOW);
    assert.deepEqual(wire.take().map((word) => [word.to.fid, word.data]), [[fid, { kind: "live-began", live }]], how);
    await phoneOf(reciter, live).ask(END, NOW + SECOND);
    assert.deepEqual((await house(asker, "schedule", NOW + SECOND)).lives, [], how);
  }
  assert.equal(wire.takeOfSubjects().length, 6, "it is not sent a second time");
});

test("what the word adds to a press, in the emulator on this Mac", async (t) => {
  const reciter = as("Reciter");
  const took: Record<string, Record<string, number>> = {};
  const WAYS = [["at once", "sent"], ["after 150 ms", { afterMs: 150 }], ["never", "never"]] as const;
  for (const [how, subjects] of WAYS) {
    wire.subjects = subjects;
    const times: Record<string, number[]> = { set: [], begin: [], end: [], cancel: [] };
    const timed = async <T>(press: string, run: () => Promise<T>): Promise<T> => {
      const from = performance.now();
      const given = await run();
      times[press].push(performance.now() - from);
      return given;
    };
    for (let round = 0; round < 9; round += 1) {
      const live = (await timed("set", () => house(reciter, "setLive", NOW, { plan: plan(NOW), now: true }))).live as string;
      await timed("begin", () => phoneOf(reciter, live).ask("Begin", NOW));
      await timed("end", () => phoneOf(reciter, live).ask(END, NOW + SECOND));
      const other = await set(reciter, NOW + 3 * HOUR);
      await timed("cancel", () => house(reciter, "cancelLive", NOW, { live: other }));
    }
    took[how] = Object.fromEntries(Object.entries(times).map(([press, all]) => [press, all.sort((a, b) => a - b)[4]]));
    t.diagnostic(`Cloud Messaging answers ${how}: ${Object.entries(took[how]).map(([press, ms]) => `${press} ${Math.round(ms)} ms`).join(", ")}`);
  }
  for (const press of ["set", "begin", "end", "cancel"]) {
    const added = took.never[press] - took["at once"][press];
    assert.ok(added < WAITS_MS + 150, `${press} waited ${Math.round(added)} ms for a word nobody answered`);
  }
});
