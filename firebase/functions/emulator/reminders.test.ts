/**
 * The reminders' messages (part 4, step 7): what would be sent, and to whom. Nothing is sent: Cloud Messaging has no
 * emulator, so the functions hand each message to the test, which reads it.
 */
import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import * as rules from "../rules/albayt-rules.mjs";
import { Wire, address, clock, did, empty, look, member, put, remove } from "./world.ts";

const wire = new Wire();
const MINUTE = 60_000;
const HOUR = Date.UTC(2027, 0, 1, 18, 0);

before(async () => {
  await empty();
  await wire.open();
});

after(async () => {
  await wire.close();
  await empty();
});

const card = (phase: string, at: number | null) => ({
  title: "عنوان",
  portion: { hizb: 1 },
  reciter: { id: "someone", name: "قارئ", picture: 3 },
  at,
  phase,
  listeners: 0,
});

test("a live is told of ten minutes before its hour, once, to the phones that asked for that live", async () => {
  await put("lives/soon1", card("Scheduled", HOUR));
  assert.equal(rules.remindAtMs(HOUR), HOUR - 10 * MINUTE, "the ten minutes are the rules' own number");
  assert.deepEqual(await clock("tick", HOUR - 11 * MINUTE), { soon: 0, began: 0, claims: 0 });
  assert.deepEqual(wire.take(), []);
  assert.deepEqual(await clock("tick", HOUR - 10 * MINUTE), { soon: 1, began: 0, claims: 0 });
  assert.deepEqual(wire.take(), [{ to: { topic: "live-soon1" }, data: { kind: "live-soon", live: "soon1" }, ttlMs: 10 * MINUTE }]);
  // Every later tick finds its mark and sends nothing.
  for (const later of [9, 5, 0, -30]) assert.equal((await clock("tick", HOUR - later * MINUTE)).soon, 0);
  assert.deepEqual(wire.take(), []);
});

test("when a live really begins, early or late, it is told once to those who asked for it or for every live", async () => {
  await put("lives/early", card("Scheduled", HOUR));
  // Begun forty minutes early, before any reminder: "it has begun" is told, and the reminder never is.
  await put("lives/early", card("Reciting", HOUR));
  assert.equal((await clock("tick", HOUR - 40 * MINUTE)).began, 1);
  const sent = wire.take().filter((message) => message.data.live === "early");
  assert.deepEqual(sent, [
    {
      to: { condition: "'live-early' in topics || 'lives' in topics" },
      data: { kind: "live-began", live: "early" },
      ttlMs: 60 * MINUTE,
    },
  ]);
  for (const later of [39, 10, 0]) await clock("tick", HOUR - later * MINUTE);
  assert.deepEqual(wire.take().filter((message) => message.data.live === "early"), []);

  // Begun late, after its reminder.
  await put("lives/late", card("Scheduled", HOUR));
  await clock("tick", HOUR - 10 * MINUTE);
  await put("lives/late", card("Reciting", HOUR));
  await clock("tick", HOUR + 25 * MINUTE);
  await clock("tick", HOUR + 26 * MINUTE);
  assert.deepEqual(
    wire.take().filter((message) => message.data.live === "late").map((message) => message.data.kind),
    ["live-soon", "live-began"],
  );
});

test("nothing is sent for a live that was taken off the schedule, or that is over", async () => {
  await put("lives/off", card("Scheduled", HOUR));
  await remove("lives/off");
  await put("lives/over", card("Ended", HOUR));
  await put("lives/kept", card("AfterChat", HOUR));
  await put("lives/away", card("ReciterAway", HOUR));
  await clock("tick", HOUR - 10 * MINUTE);
  await clock("tick", HOUR + MINUTE);
  const about = wire.take().map((message) => message.data.live);
  for (const live of ["off", "over", "kept", "away"]) assert.ok(!about.includes(live), `${live} was told of`);
});

test("no message can carry a verse, a name or a text: each holds its kind and, for a live, the live", async () => {
  const person = await member();
  await did("account", person.token, { ask: "name", name: "اسم لا يُرسل" });
  const fid = address();
  await did("account", person.token, { ask: "phone", address: fid });
  await put("private/owners", { top: "reminders-top@example.com", others: [] });
  const top = await member({ email: "reminders-top@example.com" });
  await did("house", top.token, { ask: "give", of: person.id, to: "Reciter" });
  await put("lives/words", { ...card("Scheduled", HOUR), title: "سورة البقرة", portion: { surah: 2 }, place: { surah: 2, ayah: 255 } });
  await clock("tick", HOUR - 10 * MINUTE);
  await put("lives/words", { ...card("Reciting", HOUR), place: { surah: 2, ayah: 255 } });
  await clock("tick", HOUR);
  const sent = wire.take();
  assert.equal(sent.length, 3);
  for (const message of sent) {
    assert.deepEqual(Object.keys(message).sort(), ["data", "to", "ttlMs"]);
    const allowed = message.to.fid === undefined ? ["kind", "live"] : ["kind", "role"];
    assert.deepEqual(Object.keys(message.data).sort(), allowed);
    const text = JSON.stringify(message.data);
    for (const never of ["255", "البقرة", "اسم", "عنوان", "قارئ", person.id, "notification", "title", "body"]) {
      assert.ok(!text.includes(never), `a message holds ${never}`);
    }
  }
  assert.deepEqual(sent.find((message) => message.to.fid !== undefined), {
    to: { fid },
    data: { kind: "role-given", role: "Reciter" },
    ttlMs: 24 * 60 * MINUTE,
  });
});

test("the day's sweep takes off the phones not seen for two months and the marks of lives that are gone", async () => {
  const person = await member();
  const [old, fresh] = [address(), address()];
  const now = Date.now();
  for (const fid of [old, fresh]) await did("account", person.token, { ask: "phone", address: fid });
  await put(`accounts/${person.id}/phones/${old}`, { seen: now - 61 * 86_400_000 });
  await put(`accounts/${person.id}/phones/${fresh}`, { seen: now - 59 * 86_400_000 });
  await remove("lives/soon1");
  const swept = await clock("sweep", now);
  assert.equal(swept.phones, 1);
  assert.equal(await look(`accounts/${person.id}/phones/${old}`), null);
  assert.equal(await look(`addresses/${old}`), null);
  assert.ok(await look(`accounts/${person.id}/phones/${fresh}`));
  assert.deepEqual(await look(`addresses/${fresh}`), { account: person.id });
  assert.equal(await look("told/soon1-soon"), null);
  assert.ok(await look("told/late-began"), "the mark of a live that is still there stays");
});
