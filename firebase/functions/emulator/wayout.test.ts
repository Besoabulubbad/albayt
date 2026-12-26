/**
 * The way out, rehearsed as far as an emulator allows ("Leaving Firebase later"): what the emulators hold is
 * exported, read by a script that names no Firebase code, and the test person is found by the provider's id alone.
 */
import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { readFileSync, rmSync } from "node:fs";
import { resolve } from "node:path";
import { after, before, test } from "node:test";
import { HUB, TRIAL_DIR, address, did, empty, everything, look, member, put } from "./world.ts";

before(empty);
after(empty);

test("everything is exported, read with no Firebase code, and the person is found by the provider's id alone", async (t) => {
  await put("private/owners", { top: "wayout-top@example.com", others: [] });
  const top = await member({ email: "wayout-top@example.com" });
  const person = await member({ sub: "google-subject-000111222333" });
  await did("account", person.token, { ask: "name", name: "المسافر" });
  await did("account", person.token, { ask: "picture", picture: 12 });
  const fid = address();
  await did("account", person.token, { ask: "phone", address: fid });
  await did("house", top.token, { ask: "give", of: person.id, to: "Moderator" });
  await did("house", top.token, { ask: "setPart", part: "furqan", access: "Chosen", people: [person.id] });
  for (let more = 0; more < 30; more += 1) await member();

  const folder = resolve(TRIAL_DIR, "export");
  rmSync(folder, { recursive: true, force: true });
  const exported = await fetch(`${HUB}/_admin/export`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ path: folder, initiatedBy: "the trial" }),
  });
  assert.equal(exported.status, 200, await exported.text());

  // The script that reads it names no library at all: only Node's own.
  const script = readFileSync("scripts/way-out.ts", "utf8");
  const imports = [...script.matchAll(/from "([^"]+)"/g)].map((match) => match[1]);
  assert.ok(imports.length > 0 && imports.every((name) => name.startsWith("node:")), imports.join(", "));

  const out = execFileSync("node", ["--experimental-strip-types", "scripts/way-out.ts", folder, person.sub], { encoding: "utf8" });
  const read = JSON.parse(out.trim().split("\n").at(-1) as string) as {
    documents: number;
    collections: string[];
    signIns: number;
    account: { path: string; data: Record<string, unknown> } | null;
    under: string[];
    signInAgrees: boolean;
  };
  // The export holds every document the database holds, no more and no fewer.
  const held = await everything();
  assert.equal(read.documents, held.size);
  assert.deepEqual(read.collections, [...new Set([...held.keys()].map((path) => path.split("/")[0]))].sort());
  assert.equal(read.signIns, 32);
  // The person, found by the provider's id alone, with everything of their record read whole.
  assert.equal(read.account?.path, `accounts/${person.id}`);
  assert.deepEqual(read.account?.data, await look(`accounts/${person.id}`));
  assert.equal(read.account?.data.name, "المسافر");
  assert.deepEqual(read.account?.data.subject, { "google.com": "google-subject-000111222333" });
  assert.deepEqual(read.account?.data.open, ["furqan"]);
  assert.deepEqual(read.under, [`accounts/${person.id}/phones/${fid}`]);
  assert.equal(read.signInAgrees, true);
  t.diagnostic(`exported and read with no Firebase code: ${read.documents} documents in ${read.collections.length} collections, ${read.signIns} sign-ins`);
});
