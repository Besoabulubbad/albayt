import assert from "node:assert/strict";
import { spawn, spawnSync } from "node:child_process";
import { chmodSync, existsSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";

/**
 * `firebase/deploy-accounts.sh`, without ever reaching a project: the Firebase tool is replaced by a stand-in that
 * only writes down what it was asked, and the tool's settings by an empty folder, so that even a fault in the
 * script could reach nothing.
 */
const ours = (JSON.parse(readFileSync("../.firebaserc", "utf8")) as { projects: { default: string } }).projects.default;
const scratch = mkdtempSync(join(tmpdir(), "deploy-accounts-"));
const asked = join(scratch, "asked.txt");
const standIn = join(scratch, "tool.sh");
// It answers the one thing a step reads: where the database is.
writeFileSync(
  standIn,
  `#!/bin/bash\necho "$@" >> "${asked}"\n` +
    `case "$*" in *databases:get*)\n` +
    `  [[ "$STAND_IN_PLACE" != missing ]] || { echo '{"error":"not found"}'; exit 1; }\n` +
    `  [[ "$STAND_IN_PLACE" != silent ]] || { echo '{"result":{}}'; exit 0; }\n` +
    `  echo '{"result":{"locationId":"'"$STAND_IN_PLACE"'"}}' ;;\n` +
    `  *secrets:get*VOICE_PROGRAM_WORD*) [[ "$STAND_IN_PLACE" != missing ]] || exit 1 ;;\nesac\n`,
);
chmodSync(standIn, 0o755);

const env = { ...process.env, DEPLOY_ACCOUNTS_TOOL: standIn, DEPLOY_ACCOUNTS_NODE: standIn, GRADLE: standIn, XDG_CONFIG_HOME: scratch };

function step(args: string[]) {
  const ran = spawnSync("bash", ["../deploy-accounts.sh", ...args], { env, encoding: "utf8", stdio: "pipe" });
  return { status: ran.status, out: `${ran.stdout}${ran.stderr}` };
}

/** The same, in a session of its own: the script then has no terminal at all, and nowhere to type `yes`. */
function stepWithNoTerminal(args: string[]): Promise<{ status: number | null; out: string }> {
  return new Promise((resolve) => {
    const child = spawn("bash", ["../deploy-accounts.sh", ...args], { env, detached: true, stdio: ["ignore", "pipe", "pipe"] });
    let out = "";
    child.stdout.on("data", (data) => (out += data));
    child.stderr.on("data", (data) => (out += data));
    child.on("close", (status) => resolve({ status, out }));
  });
}

const STEPS = [["database"], ["rules"], ["functions"], ["voice"], ["logs"], ["settings", join(scratch, "settings.json")]];

test("every step names the project on every command, and refuses any project but this repository's", () => {
  for (const args of STEPS) {
    const plan = step([...args, "--project", ours, "--plan"]);
    assert.equal(plan.status, 0, plan.out);
    const commands = plan.out.split("\n").filter((line) => line.startsWith("    $ "));
    assert.ok(commands.length >= 2, plan.out);
    const scripts = /toFunctions|sign-leave|log-exclusion/; // the first is a build; the others name the project first
    for (const command of commands.filter((line) => line.includes(standIn) && !scripts.test(line))) {
      assert.ok(command.includes(`--project ${ours}`), command);
    }
    assert.match(plan.out, /Undone by: /);
    for (const wrong of [`${ours}-2`, "demo-albayt", "another-project"]) {
      const refused = step([...args, "--project", wrong, "--plan"]);
      assert.equal(refused.status, 2, wrong);
      assert.match(refused.out, /refused/);
    }
    assert.equal(step([...args, "--plan"]).status, 2, "no project named");
  }
});

test("the functions are deployed by name, three of them, and never all of them", () => {
  const plan = step(["functions", "--project", ours, "--plan"]).out;
  const deploys = plan.split("\n").filter((line) => line.startsWith("    $ ") && line.includes(" deploy "));
  assert.equal(deploys.length, 2, "a dry run and a deploy");
  for (const deploy of deploys) {
    assert.ok(deploy.replaceAll("\\", "").includes("--only functions:account,functions:house,functions:tick "), deploy);
    assert.ok(!/--only functions( |$)/.test(deploy) && !deploy.includes("--force"), deploy);
    for (const never of ["voicePass", "recitation", "announceUpdate", "forgetInstall", "trialClock"]) {
      assert.ok(!deploy.includes(never), never);
    }
  }
  assert.ok(deploys[0].includes("--dry-run") && !deploys[1].includes("--dry-run"));
  // The voice's two are a step of their own, by name, so that the three never wait for the voice's secrets.
  const voice = step(["voice", "--project", ours, "--plan"]).out.split("\n").filter((line) => line.startsWith("    $ ") && line.includes(" deploy "));
  assert.equal(voice.length, 2);
  for (const deploy of voice) {
    assert.ok(deploy.replaceAll("\\", "").includes("--only functions:voicePass,functions:voiceProgram "), deploy);
    assert.ok(!/account|house|tick|recitation|announceUpdate|forgetInstall|--force/.test(deploy.replace("deploy-accounts-", "")), deploy);
  }
  // The rules' step deploys the rules and the index and no function.
  const planned = step(["rules", "--project", ours, "--plan"]).out.split("\n");
  const rules = planned.filter((line) => line.startsWith("    $ ") && line.includes(" deploy "));
  assert.equal(rules.length, 2);
  for (const deploy of rules) assert.ok(deploy.includes("--only firestore ") && !deploy.includes("functions"), deploy);
});

test("with no terminal to type yes at, no step does anything", async () => {
  for (const args of STEPS) {
    const ran = await stepWithNoTerminal([...args, "--project", ours]);
    assert.equal(ran.status, 2, ran.out);
    assert.match(ran.out, /no terminal/);
  }
  assert.ok(!existsSync(asked), "the tool was never called");
});

/** Types [answers] at a terminal made for the step, one at each asking. Needs `expect`, which a Mac has. */
function typed(args: string[], answers: string[], place = "europe-west1"): string[] {
  rmSync(asked, { force: true });
  const sends = answers.map((answer) => `expect "Type yes to go on: "; send "${answer}\\r";`).join(" ");
  const drive = `set timeout 120; spawn bash ../deploy-accounts.sh ${args.join(" ")} --project ${ours}; ${sends} expect eof`;
  spawnSync("expect", ["-c", drive], { env: { ...env, STAND_IN_PLACE: place }, encoding: "utf8" });
  return existsSync(asked) ? readFileSync(asked, "utf8").trim().split("\n") : [];
}
const hasExpect = spawnSync("which", ["expect"]).status === 0;

test("typed at a terminal: yes does the step in its order, and anything else does nothing more", { skip: !hasExpect, timeout: 300_000 }, () => {
  const get = `firestore:databases:get (default) --project ${ours} --json`;
  const dry = `deploy --only firestore --dry-run --project ${ours}`;
  assert.deepEqual(typed(["rules"], ["yes", "yes"]), [get, dry, `deploy --only firestore --project ${ours}`]);
  assert.deepEqual(typed(["rules"], ["yes", "no"]), [get, dry], "no at the second asking: the dry run, and no deploy");
  assert.deepEqual(typed(["rules"], ["y"]), [], "'y' is not the word");
  assert.deepEqual(typed(["rules"], ["YES"]), []);
  // A database that is somewhere else, or not there: the rules are not deployed, and no database is made.
  assert.deepEqual(typed(["rules"], ["yes", "yes"], "nam5"), [get]);
  assert.deepEqual(typed(["rules"], ["yes", "yes"], "missing"), [get]);
  assert.deepEqual(typed(["rules"], ["yes", "yes"], "silent"), [get], "an answer that names no place is not Belgium");
  assert.deepEqual(typed(["database"], ["yes"]), [
    `firestore:databases:create (default) --location europe-west1 --project ${ours}`,
    `firestore:databases:get (default) --project ${ours}`,
  ]);
  const only = "--only functions:account,functions:house,functions:tick";
  assert.deepEqual(typed(["functions"], ["yes", "yes"]), [
    ":firebase:rules:toFunctions",
    `deploy ${only} --dry-run --project ${ours}`,
    `deploy ${only} --project ${ours}`,
  ]);
  assert.deepEqual(typed(["functions"], ["no"]), []);
  const secrets = ["LIVEKIT_API_KEY", "LIVEKIT_API_SECRET", "VOICE_PROGRAM_WORD"].map((name) => `functions:secrets:get ${name} --project ${ours}`);
  const [leave, keep] = [`functions/scripts/sign-leave.mjs ${ours}`, `functions/scripts/log-exclusion.mjs ${ours}`];
  const looked = [...secrets, `${leave} show`, `${keep} show voice-requests`];
  const voice = "--only functions:voicePass,functions:voiceProgram";
  const made = [`${leave} give`, `${keep} create voice-requests`, ":firebase:rules:toFunctions", `deploy ${voice} --dry-run --project ${ours}`];
  assert.deepEqual(typed(["voice"], ["yes", "no"]), looked, "looking changes nothing");
  assert.deepEqual(typed(["voice"], ["yes", "yes", "no"]), [...looked, ...made]);
  assert.deepEqual(typed(["voice"], ["yes", "yes", "yes"]), [...looked, ...made, `deploy ${voice} --project ${ours}`]);
  // A secret that is not there stops it before anything of the project is changed.
  assert.deepEqual(typed(["voice"], ["yes", "yes", "yes"], "missing"), secrets);
});

test("the settings file is never written inside the repository, nor over a file that is there", () => {
  const inside = step(["settings", join(process.cwd(), "settings.json"), "--project", ours, "--plan"]);
  assert.match(inside.out, /inside the repository/);
  writeFileSync(join(scratch, "there.json"), "{}");
  assert.match(step(["settings", join(scratch, "there.json"), "--project", ours, "--plan"]).out, /already there/);
  assert.match(step(["settings", "relative.json", "--project", ours, "--plan"]).out, /whole path/);
  assert.match(step(["settings", "--project", ours, "--plan"]).out, /where to/);
});

test("the script holds no secret and no address of anyone's", () => {
  const script = readFileSync("../deploy-accounts.sh", "utf8") + readFileSync("scripts/log-exclusion.mjs", "utf8") + readFileSync("scripts/sign-leave.mjs", "utf8");
  // The functions' own account at Google, by the project's number, is a machine's name and nobody's address.
  assert.ok(!/[A-Za-z0-9._+-]+@[A-Za-z0-9-]+\.[a-z]{2,}/.test(script.replaceAll("-compute@developer.gserviceaccount.com", "")), "an address");
  assert.ok(!/secrets:set|API_KEY=|SECRET=|token\s*=/i.test(script), "a secret");
  assert.ok(!script.includes(ours), "the project's id is given by whoever runs it, never written in the script");
});
