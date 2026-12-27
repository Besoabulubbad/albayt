import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { rmSync } from "node:fs";
import { test } from "node:test";
import { pathToFileURL } from "node:url";

/**
 * What a deploy holds, and where. The functions are built as a deploy builds them and loaded as Google's servers
 * would load them, outside the emulator; nothing is asked of any project.
 *
 * - Today's three are where and as they were: no place named (so the default one), the same limits, the same
 *   secrets. A deploy of the new functions by name leaves them untouched, and this holds that a deploy of them
 *   would change nothing of theirs either.
 * - `account`, `house` and `tick` are in Belgium, beside the database, and name no secret.
 * - `voicePass` and `voiceProgram` are beside them, and each names its own secrets alone. **They do not make the
 *   three wait:** the tool asks for each secret a build *defines*, whichever functions it was told to deploy, and
 *   for one a function only names when that function is being deployed. So the build must define none of the
 *   voice's (read in firebase-tools 15.38.1: `build.resolveBackend` over the build's `params`, `secretsAreValid` over
 *   the functions chosen).
 * - What is the emulator's own is not there.
 */
test("a build as a deploy makes it holds today's three as they were, and the five of ours in Belgium", { timeout: 120_000 }, () => {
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
      {
        name: "voicePass",
        region: "europe-west1",
        kind: "callable",
        secrets: ["LIVEKIT_API_KEY", "LIVEKIT_API_SECRET"],
        maxInstances: 5,
        timeoutSeconds: 60,
        was: "new",
      },
      { name: "voiceProgram", region: "europe-west1", kind: "callable", secrets: ["VOICE_PROGRAM_WORD"], maxInstances: 2, timeoutSeconds: 30, was: "new" },
    ]);

    // What the build tells the tool it defines: today's own, and nothing of the voice's.
    const defines = `await import(process.argv[1]); const { declaredParams } = await import("firebase-functions/params");
      console.log(JSON.stringify(declaredParams.map((each) => each.name)));`;
    const built = pathToFileURL(`${process.cwd()}/${out}/index.js`).href;
    const outside = { ...process.env, FUNCTIONS_EMULATOR: "", GCLOUD_PROJECT: "demo-albayt" };
    const said = execFileSync("node", ["--input-type=module", "-e", defines, built], { encoding: "utf8", env: outside });
    const defined = JSON.parse(said.trim().split("\n").at(-1) as string) as string[];
    assert.deepEqual(defined.sort(), ["ANALYTICS_PROPERTY", "QF_CLIENT_ID", "QF_CLIENT_SECRET"]);
  } finally {
    rmSync(out, { recursive: true, force: true });
  }
});
