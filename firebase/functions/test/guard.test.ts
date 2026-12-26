import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { existsSync, rmSync } from "node:fs";
import { test } from "node:test";

/**
 * The functions of accounts and roles are tried in the emulator only (ADR 0054). Until the owner says yes to
 * deploying them, a deploy of today's functions must carry nothing of them: this builds the functions as a deploy
 * does, and loads them as Google's servers would.
 */
test("a build as a deploy makes it holds today's three functions and nothing of accounts", { timeout: 120_000 }, () => {
  const out = "lib-guard";
  rmSync(out, { recursive: true, force: true });
  try {
    execFileSync("npx", ["tsc", "--outDir", out], { stdio: "pipe" });
    assert.ok(existsSync(`${out}/index.js`));
    assert.ok(!existsSync(`${out}/accounts`), "the accounts' code is not built");
    const list = "const made = await import('./lib-guard/index.js');" +
      "console.log(JSON.stringify(Object.entries(made).filter(([, value]) => value !== undefined).map(([name]) => name).sort()));";
    const env: NodeJS.ProcessEnv = { ...process.env, GCLOUD_PROJECT: "demo-albayt" };
    delete env.FUNCTIONS_EMULATOR;
    const made = execFileSync("node", ["--input-type=module", "-e", list], { encoding: "utf8", env });
    assert.deepEqual(JSON.parse(made.trim().split("\n").at(-1) as string), ["announceUpdate", "forgetInstall", "recitation"]);
  } finally {
    rmSync(out, { recursive: true, force: true });
  }
});
