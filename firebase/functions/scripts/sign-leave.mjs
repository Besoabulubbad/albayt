// The functions' leave to sign as themselves, which `voiceProgram` needs to hand the program beside the voice server
// its short-lived sign-in (ADR 0059): "The service account must have the iam.serviceAccounts.signBlob permission"
// (https://firebase.google.com/docs/auth/admin/create-custom-tokens). It is Google's role "Service Account Token
// Creator", given to the functions' own account on that one account and on nothing else of the project; and the API
// that signs, switched on.
//
//   node scripts/sign-leave.mjs <project> show|give|take
//
// It asks as the Firebase tool's own signed-in account, through the tool's own library, as `log-exclusion.mjs` does.
// It never reads, prints or keeps a token. It is called by `firebase/deploy-accounts.sh voice`, after the word `yes`.
import { createRequire } from "node:module";

export const ROLE = "roles/iam.serviceAccountTokenCreator";
export const SIGNS = "iamcredentials.googleapis.com";

/** The account the functions run as: the project's default one of Compute Engine, by the project's number. */
export const functionsAccount = (number) => `${number}-compute@developer.gserviceaccount.com`;

/**
 * [google] has a client for each of the three services asked: `projects` (what the project's number is), `iam`
 * (who may act as the account) and `apis` (what is switched on), each with `get` and `post` answering `{ body }`.
 */
export async function signLeave(google, project, ask, say = console.log) {
  const number = (await google.projects.get(`/projects/${project}`)).body.projectNumber;
  const account = functionsAccount(number);
  const member = `serviceAccount:${account}`;
  const at = `/projects/${project}/serviceAccounts/${account}`;
  const api = `/projects/${project}/services/${SIGNS}`;
  const policy = (await google.iam.post(`${at}:getIamPolicy`, {})).body ?? {};
  const bindings = policy.bindings ?? [];
  const held = bindings.some((each) => each.role === ROLE && each.members.includes(member));
  const on = (await google.apis.get(api)).body?.state === "ENABLED";
  if (ask === "show") {
    say(`The functions run as ${account}.`);
    say(`Its leave to sign as itself: ${held ? "given" : "not given"}. The API that signs: ${on ? "on" : "off"}.`);
    return { held, on };
  }
  if (ask === "give") {
    if (!on) await google.apis.post(`${api}:enable`, {});
    if (!held) {
      const others = bindings.filter((each) => each.role !== ROLE);
      const same = bindings.find((each) => each.role === ROLE)?.members ?? [];
      const wanted = { ...policy, bindings: [...others, { role: ROLE, members: [...same, member] }] };
      await google.iam.post(`${at}:setIamPolicy`, { policy: wanted });
    }
    say(on && held ? "Both were so already. Nothing was changed." : "The functions may sign as themselves. It can take some minutes to hold.");
    return { held: true, on: true };
  }
  if (ask === "take") {
    if (held) {
      const without = bindings
        .map((each) => (each.role === ROLE ? { ...each, members: each.members.filter((one) => one !== member) } : each))
        .filter((each) => each.members.length > 0);
      await google.iam.post(`${at}:setIamPolicy`, { policy: { ...policy, bindings: without } });
    }
    say(held ? "Taken: the functions may no longer sign as themselves. The API was left as it is." : "It was not given. Nothing was changed.");
    return { held: false, on };
  }
  throw new Error("ask for show, give or take");
}

if (process.argv[1]?.endsWith("sign-leave.mjs")) {
  const [project, ask] = process.argv.slice(2);
  if (!project || !ask || project.startsWith("demo-")) {
    console.error("sign-leave: <project> show|give|take");
    process.exit(2);
  }
  const require = createRequire(import.meta.url);
  const auth = require("firebase-tools/lib/auth");
  const { Client } = require("firebase-tools/lib/apiv2");
  const { iamOrigin, resourceManagerOrigin, serviceUsageOrigin } = require("firebase-tools/lib/api");
  const account = auth.getGlobalDefaultAccount();
  if (account === undefined) {
    console.error("sign-leave: the Firebase tool is not signed in on this machine. Nothing was asked.");
    process.exit(2);
  }
  auth.setActiveAccount({}, account);
  const google = {
    projects: new Client({ urlPrefix: resourceManagerOrigin(), apiVersion: "v1" }),
    iam: new Client({ urlPrefix: iamOrigin(), apiVersion: "v1" }),
    apis: new Client({ urlPrefix: serviceUsageOrigin(), apiVersion: "v1" }),
  };
  try {
    await signLeave(google, project, ask);
  } catch (error) {
    console.error(`sign-leave: ${error instanceof Error ? error.message : "failed"}`);
    process.exit(1);
  }
}
