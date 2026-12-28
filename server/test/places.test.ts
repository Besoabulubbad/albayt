/** The place between a live's room and the service, with neither: a room of the test's own, and a clock. */
import assert from "node:assert/strict";
import { test } from "node:test";
import { Places } from "../src/places.ts";
import type { InRoom } from "../src/voice-server.ts";

const LIVE = "a-live";

function trial(words: Record<string, string> = { set: "1 67:1 reciting 10" }) {
  const him: InRoom = { name: "him", coming: "one", maySpeak: true, recites: true, words: { portion: "Surah 67", ...words } };
  const room: InRoom[] = [{ name: "a listener", coming: "l", maySpeak: false, recites: false, words: {} }, him];
  const service = { says: "1 67:1 reciting 10" as string | null, there: true };
  const told: ({ count: number; ayah: string } | null)[] = [];
  const clock = { now: 1_700_000_000_000 };
  const voice = {
    open: true,
    rooms: async () => (voice.open ? [{ name: LIVE }] : []),
    people: async () => room.map((one) => ({ ...one, words: { ...one.words } })),
    write: async (_: string, who: string, name: string, word: string) => {
      const one = room.find((each) => each.name === who);
      if (one !== undefined) one.words[name] = word;
      return one !== undefined;
    },
  };
  const places = new Places(
    voice,
    async (live, heard) => {
      assert.equal(live, LIVE);
      told.push(heard);
      if (!service.there) throw new Error("the service cannot be reached");
      return service.says;
    },
    () => clock.now,
  );
  const order = (place: string, who = "him") => ({ kind: "SetPlace" as const, room: LIVE, who, word: null, place, at: clock.now });
  return { him, room, service, told, clock, voice, places, order };
}

test("a new ayah is told once, with the count it stands on, and one that is the service's own is not", async () => {
  const { him, told, places } = trial();
  await places.look();
  assert.deepEqual(told, [null], "at first it asks how the live stands");
  him.words.heard = "1 67:1 Following 1";
  await places.look();
  him.words.heard = "1 67:2 Following 2";
  await places.look();
  him.words.heard = "1 67:2 Unsure 3";
  await places.look();
  assert.deepEqual(told.slice(1), [{ count: 1, ayah: "67:2" }]);
});

test("a room that no order reached comes right with the next answer, and an older word never replaces a later one", async () => {
  const { him, service, places, order } = trial({ set: "1 67:1 reciting 10", heard: "1 67:2 Following 1" });
  service.says = "2 67:9 reciting 14";
  await places.look();
  assert.equal(him.words.set, "2 67:9 reciting 14");
  assert.equal(await places.carryOut(order("1 67:1 break 12")), true, "it was overtaken, and is done");
  assert.equal(him.words.set, "2 67:9 reciting 14");
  const both = [places.carryOut(order("2 67:9 break 20")), places.carryOut(order("3 67:4 reciting 22"))];
  assert.deepEqual(await Promise.all(both), [true, true]);
  assert.equal(him.words.set, "3 67:4 reciting 22");
  assert.equal(await places.carryOut(order("4 67:5 reciting 30", "nobody")), false);
});

test("it asks anew when he comes in again, and when an order was missed", async () => {
  const { him, told, places } = trial();
  await places.look();
  await places.look();
  assert.equal(told.length, 1);
  him.coming = "two";
  await places.look();
  places.missed(LIVE);
  await places.look();
  await places.look();
  assert.deepEqual(told, [null, null, null]);
});

test("the ayah he ended with is told in the first seconds of the break, and none after them", async () => {
  const { him, told, clock, places } = trial({ set: "1 67:1 break 10", heard: "1 67:2 Following 1" });
  await places.look();
  assert.deepEqual(told, [{ count: 1, ayah: "67:2" }]);
  clock.now += 6000;
  him.words.heard = "1 67:3 Following 2";
  await places.look();
  assert.equal(told.length, 1);
});

test("a service that is away is asked again less and less often, and the last ayah is not lost", async () => {
  const { him, service, told, clock, places } = trial();
  await places.look();
  service.there = false;
  him.words.heard = "1 67:2 Following 1";
  for (let second = 0; second < 20; second += 1) {
    await places.look();
    clock.now += 1000;
  }
  assert.ok(told.length > 3 && told.length < 8, `${told.length} asks in twenty seconds`);
  service.there = true;
  clock.now += 30_000;
  await places.look();
  assert.deepEqual(told.at(-1), { count: 1, ayah: "67:2" });
});

test("a room in which nobody carries the service's word is left alone", async () => {
  const { room, told, places } = trial();
  room.pop();
  await places.look();
  assert.deepEqual(told, []);
});
