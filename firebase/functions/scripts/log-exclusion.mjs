// Line 11 of the owner's list: the callers' addresses of `account` and `house` are kept out of Google's log, as
// `forget-install-requests` keeps `forgetInstall`'s (ADR 0048). Google's log of each request to a function holds
// the address it came from; an exclusion in the project's logging drops those lines before they are kept. The
// functions' own lines, which hold fixed words only, are not touched, and neither are the counts of requests.
//
//   node scripts/log-exclusion.mjs <project> show|create|delete <name>
//
// It asks as the Firebase tool's own signed-in account, through the tool's own library, which is how the first
// exclusion was made on 24 December 2026. It never reads, prints or keeps a token. It is called by
// `firebase/deploy-accounts.sh logs`, after the word `yes`; nothing else calls it.
import { createRequire } from "node:module";

export const PLACE = "europe-west1";
/**
 * The functions called from a person's own address, by the exclusion that keeps those addresses out: a phone's, and,
 * for `voiceProgram`, that of the house the voice server stands in (ADR 0059). `tick` is called by Google's own
 * scheduler, and its lines name nobody.
 */
export const KEPT_OUT = { "accounts-requests": ["account", "house"], "voice-requests": ["voicePass", "voiceProgram"] };

/** The requests' lines of those functions, and nothing else of theirs. */
export function filterFor(project, name = "accounts-requests", place = PLACE) {
  const functions = KEPT_OUT[name];
  if (functions === undefined) throw new Error(`no exclusion is called '${name}'`);
  const services = functions.map((each) => `"${each.toLowerCase()}"`).join(" OR ");
  return [
    'resource.type="cloud_run_revision"',
    `resource.labels.location="${place}"`,
    `resource.labels.service_name=(${services})`,
    `logName="projects/${project}/logs/run.googleapis.com%2Frequests"`,
  ].join(" AND ");
}

/**
 * [client] asks Google's logging for [project]: `get`, `post` and `delete`, each answering `{ body }`.
 * [say] prints a line.
 */
export async function exclusion(client, project, ask, name, say = console.log) {
  const all = `/projects/${project}/exclusions`;
  const what = name === "voice-requests" ? "voice's functions: the caller's address is not kept (ADR 0059)." : "accounts' functions: the caller's address is not kept (ADR 0054).";
  const wanted = { name, description: `Requests to the ${what}`, filter: filterFor(project, name) };
  const kept = (await client.get(all)).body?.exclusions ?? [];
  if (ask === "show") {
    say(kept.length === 0 ? "The project has no exclusion yet." : "The project's exclusions today:");
    for (const each of kept) say(`  ${each.name.split("/").at(-1)}${each.disabled ? " (off)" : ""}: ${each.filter}`);
    say(`To be added, as '${name}':`);
    say(`  ${wanted.filter}`);
    return kept;
  }
  const there = kept.find((each) => each.name.split("/").at(-1) === name);
  if (ask === "create") {
    if (there !== undefined) {
      if (there.filter !== wanted.filter) throw new Error(`'${name}' is already there with another filter; nothing was changed`);
      say(`'${name}' is already there, as wanted. Nothing was changed.`);
      return there;
    }
    const made = (await client.post(all, wanted)).body;
    say(`Added '${name}': ${made.filter}`);
    return made;
  }
  if (ask === "delete") {
    if (there === undefined) {
      say(`There is no '${name}'. Nothing was changed.`);
      return null;
    }
    await client.delete(`${all}/${name}`);
    say(`Deleted '${name}'. Requests to those functions are logged with their addresses again.`);
    return null;
  }
  throw new Error("ask for show, create or delete");
}

if (process.argv[1]?.endsWith("log-exclusion.mjs")) {
  const [project, ask, name] = process.argv.slice(2);
  if (!project || !ask || !name || project.startsWith("demo-")) {
    console.error("log-exclusion: <project> show|create|delete <name>");
    process.exit(2);
  }
  const require = createRequire(import.meta.url);
  const auth = require("firebase-tools/lib/auth");
  const { Client } = require("firebase-tools/lib/apiv2");
  const { cloudloggingOrigin } = require("firebase-tools/lib/api");
  const account = auth.getGlobalDefaultAccount();
  if (account === undefined) {
    console.error("log-exclusion: the Firebase tool is not signed in on this machine. Nothing was asked.");
    process.exit(2);
  }
  auth.setActiveAccount({}, account);
  try {
    await exclusion(new Client({ urlPrefix: cloudloggingOrigin(), apiVersion: "v2" }), project, ask, name);
  } catch (error) {
    console.error(`log-exclusion: ${error instanceof Error ? error.message : "failed"}`);
    process.exit(1);
  }
}
