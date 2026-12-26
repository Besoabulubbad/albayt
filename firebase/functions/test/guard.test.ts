import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { test } from "node:test";

/**
 * What a deploy holds, and where. The functions are built as a deploy builds them and loaded as Google's servers
 * would load them, outside the emulator; nothing is asked of any project.
 *
 * - Today's three are where and as they were: no place named (so the default one), the same limits, the same
 *   secrets. A deploy of the new functions by name leaves them untouched, and this holds that a deploy of them
 *   would change nothing of theirs either.
 * - `account`, `house` and `tick` are in Belgium, beside the database, and name no secret.
 * - `voicePass` is not there until the voice server's secrets exist, nor is the emulator's own clock.
 */
test("a build as a deploy makes it holds today's three as they were, and the three of accounts in Belgium", { timeout: 120_000 }, () => {
  const out = "lib-guard";
  rmSync(out, { recursive: true, force: true });
  try {
    execFileSync("node", ["scripts/need-rules.mjs"], { stdio: "inherit" });
    execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
    const env: NodeJS.ProcessEnv = { ...process.env, FUNCTIONS_EMULATOR: "true" };
    const listed = execFileSync("node", ["scripts/deploy-listing.mjs", `${out}/index.js`, "--json"], { encoding: "utf8", env });
    const functions = JSON.parse(listed.trim().split("\n").at(-1) as string) as Record<string, unknown>[];
    const before = "deployed today; this change leaves it as it is";
    assert.deepEqual(functions, [
      { name: "account", region: "europe-west1", kind: "callable", secrets: [], maxInstances: 5, timeoutSeconds: 60, was: "new" },
      { name: "announceUpdate", region: "us-central1", kind: "callable", secrets: [], maxInstances: 1, timeoutSeconds: 180, was: before },
      { name: "forgetInstall", region: "us-central1", kind: "callable", secrets: [], maxInstances: 2, timeoutSeconds: 30, was: before },
      { name: "house", region: "europe-west1", kind: "callable", secrets: [], maxInstances: 5, timeoutSeconds: 60, was: "new" },
      {
        name: "recitation",
        region: "us-central1",
        kind: "callable",
        secrets: ["QF_CLIENT_ID", "QF_CLIENT_SECRET"],
        maxInstances: 5,
        timeoutSeconds: 30,
        was: before,
      },
      { name: "tick", region: "europe-west1", kind: "scheduled", schedule: "every 1 minutes", secrets: [], maxInstances: 1, timeoutSeconds: 50, was: "new" },
    ]);
    // No function of a deploy names the voice server's secrets.
    assert.ok(!listed.includes("LIVEKIT"));
  } finally {
    rmSync(out, { recursive: true, force: true });
  }
});
