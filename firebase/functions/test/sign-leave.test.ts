import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdtempSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";

// @ts-expect-error a plain script, with no types of its own
import { ROLE, signLeave } from "../scripts/sign-leave.mjs";

type Binding = { role: string; members: string[] };
const ACCOUNT = "42-compute@developer.gserviceaccount.com";
const MEMBER = `serviceAccount:${ACCOUNT}`;

/** Google, standing in: the project's number, who may act as its account, and what is switched on. */
function google(bindings: Binding[], on: boolean) {
  const asked: string[] = [];
  const kept = { policy: { etag: "e1", bindings }, on };
  return {
    asked,
    kept,
    projects: { get: async () => ({ body: { projectNumber: "42" } }) },
    iam: {
      post: async (path: string, body: { policy?: typeof kept.policy }) => {
        asked.push(path);
        if (path.endsWith(":setIamPolicy")) kept.policy = body.policy as typeof kept.policy;
        return { body: kept.policy };
      },
    },
    apis: {
      get: async () => ({ body: { state: kept.on ? "ENABLED" : "DISABLED" } }),
      post: async (path: string) => (asked.push(path), (kept.on = true), { body: {} }),
    },
  };
}
const quiet = () => undefined;
const changes = (asked: string[]) => asked.filter((path) => !path.endsWith(":getIamPolicy"));

test("showing changes nothing; giving gives the functions' own account the one role on itself; taking takes it", async () => {
  const other = { role: "roles/iam.serviceAccountUser", members: ["user:someone"] };
  const theirs = { role: ROLE, members: ["serviceAccount:another"] };
  const all = google([other, theirs], false);
  assert.deepEqual(await signLeave(all, "p", "show", quiet), { held: false, on: false });
  assert.deepEqual(changes(all.asked), []);

  await signLeave(all, "p", "give", quiet);
  assert.deepEqual(changes(all.asked), [
    "/projects/p/services/iamcredentials.googleapis.com:enable",
    `/projects/p/serviceAccounts/${ACCOUNT}:setIamPolicy`,
  ]);
  // What others hold stays as it was, and the policy's own mark goes back with it.
  assert.deepEqual(all.kept.policy, { etag: "e1", bindings: [other, { role: ROLE, members: ["serviceAccount:another", MEMBER] }] });
  assert.deepEqual(await signLeave(all, "p", "show", quiet), { held: true, on: true });
  const before = changes(all.asked).length;
  await signLeave(all, "p", "give", quiet);
  assert.equal(changes(all.asked).length, before, "asked twice, given once");

  await signLeave(all, "p", "take", quiet);
  assert.deepEqual(all.kept.policy.bindings, [other, theirs]);
  await assert.rejects(() => signLeave(all, "p", "else", quiet), /show, give or take/);
});

test("with no sign-in of the tool's on the machine, or for a made-up project, nothing is asked", () => {
  const env = { ...process.env, XDG_CONFIG_HOME: mkdtempSync(join(tmpdir(), "no-sign-in-")) };
  const ran = spawnSync("node", ["scripts/sign-leave.mjs", "some-project", "show"], { env, encoding: "utf8" });
  assert.equal(ran.status, 2);
  assert.match(ran.stderr, /not signed in/);
  assert.equal(spawnSync("node", ["scripts/sign-leave.mjs", "demo-albayt", "show"], { env }).status, 2);
});
