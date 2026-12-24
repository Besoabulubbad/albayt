import assert from "node:assert/strict";
import { test } from "node:test";

import { EARLY, EVERYONE, announce, published, type AnnounceDeps, type Word } from "../src/announce.ts";

/** Published files that change with each look: one entry per look, the last one repeated. */
function deps(looks: { everyone: unknown; early: unknown }[], sent: Word[] = [], waits: number[] = []): AnnounceDeps {
  let look = 0;
  let asked = false;
  return {
    fetcher: (async (url: string | URL | Request) => {
      // Each look asks for the first file and then the second: a second asking for the first is the next look.
      if (String(url) === EVERYONE.file) {
        if (asked) look = Math.min(look + 1, looks.length - 1);
        asked = true;
      }
      const body = String(url) === EVERYONE.file ? looks[look].everyone : looks[look].early;
      if (body === undefined) return new Response("not found", { status: 404 });
      return new Response(typeof body === "string" ? body : JSON.stringify(body));
    }) as typeof fetch,
    send: async (word) => {
      sent.push(word);
    },
    wait: async (ms) => {
      waits.push(ms);
    },
  };
}

test("each subject is told the number its own file publishes", async () => {
  const sent: Word[] = [];
  await announce(deps([{ everyone: { versionCode: 4001 }, early: { versionCode: 7000 } }], sent), 7000);
  assert.deepEqual(sent, [
    { topic: "updates", code: 4001 },
    { topic: "updates-early", code: 7000 },
  ]);
});

test("whoever takes early versions is never told of less than everyone", async () => {
  const sent: Word[] = [];
  await announce(deps([{ everyone: { versionCode: 8000 }, early: { versionCode: 7000 } }], sent), 8000);
  assert.deepEqual(sent, [
    { topic: "updates", code: 8000 },
    { topic: "updates-early", code: 8000 },
  ]);
});

test("it looks again until the published file shows the version it was told of", async () => {
  const sent: Word[] = [];
  const waits: number[] = [];
  const looks = [
    { everyone: { versionCode: 4001 }, early: { versionCode: 6000 } },
    { everyone: { versionCode: 4001 }, early: { versionCode: 6000 } },
    { everyone: { versionCode: 4001 }, early: { versionCode: 7000 } },
  ];
  await announce(deps(looks, sent, waits), 7000, 8, 15_000);
  assert.deepEqual(waits, [15_000, 15_000]);
  assert.equal(sent[1].code, 7000);
});

test("the number sent is what is published, never what the caller said", async () => {
  const sent: Word[] = [];
  const waits: number[] = [];
  await announce(deps([{ everyone: { versionCode: 4001 }, early: { versionCode: 7000 } }], sent, waits), 999_999, 3, 1);
  assert.equal(waits.length, 2, "it looked as often as it may, then gave up");
  assert.deepEqual(sent.map((word) => word.code), [4001, 7000]);
});

test("a file that cannot be read sends nothing for it", async () => {
  const sent: Word[] = [];
  await announce(deps([{ everyone: undefined, early: "not json" }], sent), 0, 1);
  assert.deepEqual(sent, []);
  assert.equal(await published(deps([{ everyone: { versionCode: "7000" }, early: {} }]).fetcher, EVERYONE.file), null);
  assert.equal(await published(deps([{ everyone: { versionCode: -1 }, early: {} }]).fetcher, EVERYONE.file), null);
  assert.equal(await published(deps([{ everyone: {}, early: { versionCode: 7000 } }]).fetcher, EARLY.file), 7000);
});
