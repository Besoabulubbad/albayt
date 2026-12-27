import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdtempSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";

// @ts-expect-error a plain script, with no types of its own
import { exclusion, filterFor } from "../scripts/log-exclusion.mjs";

/** Google's logging, standing in: it keeps what it is asked and answers as the real one does. */
function logging(kept: { name: string; filter: string }[] = []) {
  const asked: string[] = [];
  return {
    asked,
    kept,
    get: async (path: string) => (asked.push(`GET ${path}`), { body: { exclusions: kept } }),
    post: async (path: string, body: { name: string; filter: string }) => {
      asked.push(`POST ${path}`);
      const made = { ...body, name: `${path.slice(1)}/${body.name}` };
      kept.push(made);
      return { body: made };
    },
    delete: async (path: string) => (asked.push(`DELETE ${path}`), { body: {} }),
  };
}

const quiet = () => undefined;

test("the exclusion is for the requests to account and house in Belgium, and for nothing else", () => {
  assert.equal(
    filterFor("the-project"),
    'resource.type="cloud_run_revision" AND resource.labels.location="europe-west1" AND ' +
      'resource.labels.service_name=("account" OR "house") AND ' +
      'logName="projects/the-project/logs/run.googleapis.com%2Frequests"',
  );
  // The functions' own lines, the scheduled tick and today's functions are not in it.
  for (const never of ["stdout", "stderr", "tick", "recitation", "forgetinstall", "announceupdate", "us-central1"]) {
    assert.ok(!filterFor("the-project").includes(never), never);
  }
});

test("the voice's exclusion is its two functions' alone, under a name of its own", () => {
  assert.equal(filterFor("the-project", "voice-requests"), filterFor("the-project").replace('("account" OR "house")', '("voicepass" OR "voiceprogram")'));
  assert.throws(() => filterFor("the-project", "another"), /no exclusion/);
});

test("showing reads and changes nothing; creating adds it once; deleting takes it away", async () => {
  const before = { name: "projects/p/exclusions/forget-install-requests", filter: "something" };
  const google = logging([before]);
  await exclusion(google, "p", "show", "accounts-requests", quiet);
  assert.deepEqual(google.asked, ["GET /projects/p/exclusions"]);

  const made = await exclusion(google, "p", "create", "accounts-requests", quiet);
  assert.equal(made.filter, filterFor("p"));
  assert.deepEqual(google.asked.slice(1), ["GET /projects/p/exclusions", "POST /projects/p/exclusions"]);
  // Asked again, it finds its own work done and writes nothing.
  await exclusion(google, "p", "create", "accounts-requests", quiet);
  assert.equal(google.asked.filter((each) => each.startsWith("POST")).length, 1);
  assert.deepEqual(google.kept[0], before, "the exclusion that was there is not touched");

  await exclusion(google, "p", "delete", "accounts-requests", quiet);
  assert.equal(google.asked.at(-1), "DELETE /projects/p/exclusions/accounts-requests");
  await exclusion(logging(), "p", "delete", "accounts-requests", quiet);
});

test("an exclusion of that name with another filter is left alone, and said", async () => {
  const google = logging([{ name: "projects/p/exclusions/accounts-requests", filter: "another" }]);
  await assert.rejects(() => exclusion(google, "p", "create", "accounts-requests", quiet), /another filter/);
  assert.ok(!google.asked.some((each) => each.startsWith("POST")));
});

test("with no sign-in of the tool's on the machine, nothing is asked of anyone", () => {
  // An empty folder for the tool's settings: it holds no sign-in, whatever this machine's own tool holds.
  const env = { ...process.env, XDG_CONFIG_HOME: mkdtempSync(join(tmpdir(), "no-sign-in-")) };
  const ran = spawnSync("node", ["scripts/log-exclusion.mjs", "some-project", "show", "accounts-requests"], { env, encoding: "utf8" });
  assert.equal(ran.status, 2);
  assert.match(ran.stderr, /not signed in/);
  assert.equal(spawnSync("node", ["scripts/log-exclusion.mjs", "demo-albayt", "show", "x"], { env }).status, 2);
  assert.ok(execFileSync("node", ["-e", "console.log(1)"], { encoding: "utf8" }).includes("1"));
});
