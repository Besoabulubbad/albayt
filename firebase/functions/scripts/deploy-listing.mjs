// What a deploy would hold, read from the built functions and from nothing else: no network, no project. It loads
// `lib/index.js` as Google's servers would (outside the emulator) and prints each function as it declares itself.
//   node scripts/deploy-listing.mjs          after `npm run build`
import { pathToFileURL } from "node:url";

delete process.env.FUNCTIONS_EMULATOR;
process.env.GCLOUD_PROJECT ??= "demo-albayt";
const json = process.argv.includes("--json");
const built = process.argv.slice(2).find((each) => !each.startsWith("--")) ?? "lib/index.js";
const made = await import(pathToFileURL(built).href);

/** The three that were there before the accounts' (ADR 0007, 0048, 0049). The others are deployed by name, by step. */
const BEFORE = ["announceUpdate", "forgetInstall", "recitation"];

export const listing = Object.entries(made)
  .filter(([, value]) => value !== undefined && value.__endpoint !== undefined)
  .map(([name, value]) => {
    const endpoint = value.__endpoint;
    const reset = (field) => (field === undefined || typeof field === "object" ? undefined : field);
    return {
      name,
      // No region named in the code is the default one, where today's three are.
      region: endpoint.region?.[0] ?? "us-central1",
      kind: endpoint.scheduleTrigger ? "scheduled" : endpoint.callableTrigger ? "callable" : "other",
      schedule: endpoint.scheduleTrigger?.schedule,
      secrets: (endpoint.secretEnvironmentVariables ?? []).map((secret) => secret.key),
      maxInstances: reset(endpoint.maxInstances),
      timeoutSeconds: reset(endpoint.timeoutSeconds),
      was: BEFORE.includes(name) ? "deployed today; this change leaves it as it is" : "new",
    };
  })
  .sort((a, b) => a.name.localeCompare(b.name));

if (json) console.log(JSON.stringify(listing));
else {
  for (const each of listing) {
    const more = [each.schedule && `"${each.schedule}"`, each.secrets.length > 0 && `secrets: ${each.secrets.join(", ")}`]
      .filter(Boolean)
      .join("; ");
    console.log(
      `${each.name.padEnd(15)} ${each.region.padEnd(13)} ${each.kind.padEnd(10)} ` +
        `at most ${each.maxInstances} at once, ${each.timeoutSeconds} s  ${more}  [${each.was}]`,
    );
  }
}
