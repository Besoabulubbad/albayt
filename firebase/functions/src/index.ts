/**
 * Cloud Functions (ADR 0005, 0007). `recitation`: a surah's recitation by علي جابر with its timings, through Quran
 * Foundation's Content API. The client credentials are Secret Manager secrets, read only here; the app never sees
 * them. Deployed in Phase 7/8 once the owner has created the project and set the secrets:
 *   firebase functions:secrets:set QF_CLIENT_ID
 *   firebase functions:secrets:set QF_CLIENT_SECRET
 * The region is chosen with the project in Phase 7 (default until then).
 */
import { createRequire } from "node:module";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { logger } from "firebase-functions/v2";
import { defineSecret, defineString } from "firebase-functions/params";
import { initializeApp } from "firebase-admin/app";
import { getMessaging } from "firebase-admin/messaging";
import { GoogleAuth } from "google-auth-library";
import aliJaber from "./timings/ali-jaber.json" with { type: "json" };
import {
  type CorrectedTimings,
  ALI_JABER,
  PRODUCTION,
  ProxyError,
  RateLimiter,
  TokenCache,
  chapterRecitation,
} from "./recitation.js";
import { announce } from "./announce.js";
import { ForgetError, SCOPE as FORGET_SCOPE, forgetInstall as forget } from "./forget.js";

const clientId = defineSecret("QF_CLIENT_ID");
const clientSecret = defineSecret("QF_CLIENT_SECRET");
/** Spike B (2026-12-04): the owner's app holds the granular audio scope; `content` is refused (400). */
const SCOPE = "content.audio.read";
/**
 * Production: all 114 surahs, with word segments for every ayah (Spike B on production, 2026-12-04). Prelive holds
 * only surahs 1 and 2, without words.
 */
const ENVIRONMENT = PRODUCTION;

let tokens: TokenCache | undefined;
const limiter = new RateLimiter(60, 60_000);

export const recitation = onCall(
  { secrets: [clientId, clientSecret], maxInstances: 5, timeoutSeconds: 30 },
  async (request) => {
    const caller = request.auth?.uid ?? request.rawRequest.ip ?? "anonymous";
    if (!limiter.allow(caller)) throw new HttpsError("resource-exhausted", "too many requests");
    const surah = Number((request.data as { surah?: unknown } | undefined)?.surah);
    tokens ??= new TokenCache(clientId.value(), clientSecret.value(), ENVIRONMENT, fetch, SCOPE);
    try {
      const corrected: CorrectedTimings = aliJaber;
      return await chapterRecitation({ tokens, env: ENVIRONMENT, fetcher: fetch, corrected }, ALI_JABER, surah);
    } catch (error) {
      if (error instanceof ProxyError) {
        const code = error.status === 400 ? "invalid-argument" : error.status === 404 ? "not-found" : "unavailable";
        throw new HttpsError(code, error.message);
      }
      throw new HttpsError("internal", "recitation failed");
    }
  },
);

/** The app's Analytics property (Analytics, Admin, Property details). A number, not a secret. */
const analyticsProperty = defineString("ANALYTICS_PROPERTY", { default: "567423433" });
const forgetLimiter = new RateLimiter(10, 60_000);
const auth = new GoogleAuth({ scopes: [FORGET_SCOPE] });

/**
 * `forgetInstall`: a phone whose owner turned usage counts off asks for what its install sent to be deleted
 * (ADR 0039, ADR 0048). It is given the install's random number and nothing else, keeps nothing and logs nothing.
 */
export const forgetInstall = onCall({ maxInstances: 2, timeoutSeconds: 30 }, async (request) => {
  const caller = request.rawRequest.ip ?? "anonymous";
  if (!forgetLimiter.allow(caller)) throw new HttpsError("resource-exhausted", "too many requests");
  const install = (request.data as { install?: unknown } | undefined)?.install;
  try {
    await forget(
      {
        property: analyticsProperty.value(),
        token: async () => (await auth.getAccessToken()) ?? "",
        fetcher: fetch,
      },
      install,
    );
    return {};
  } catch (error) {
    if (error instanceof ForgetError && error.status === 400) throw new HttpsError("invalid-argument", error.message);
    // Said without the number, so a deletion that fails for everyone (leave not given, the property not set) is seen.
    logger.warn("forgetInstall could not ask", { reason: error instanceof ForgetError ? error.message : "unknown" });
    const reason = error instanceof ForgetError ? error.message : "unknown";
    throw new HttpsError("unavailable", `the deletion could not be asked for (${reason})`);
  }
});

initializeApp();
const announceLimiter = new RateLimiter(2, 60_000);
/** A phone that missed the word finds the version at its own check, so the word is not kept for long. */
const WORD_LIVES_MS = 12 * 60 * 60 * 1000;

/**
 * `announceUpdate`: tells phones that a version was published (ADR 0049). Called when a version is made the newest.
 * It trusts nothing it is given: it reads the published small files itself and sends their numbers, so calling it
 * out of turn only repeats what phones already know, and they do nothing with that.
 */
export const announceUpdate = onCall({ maxInstances: 1, timeoutSeconds: 180 }, async (request) => {
  if (!announceLimiter.allow("everyone")) throw new HttpsError("resource-exhausted", "too many requests");
  const expect = (request.data as { expect?: unknown } | undefined)?.expect;
  const sent = await announce(
    {
      fetcher: fetch,
      wait: (ms) => new Promise((resolve) => setTimeout(resolve, ms)),
      send: async (word) => {
        await getMessaging().send({
          topic: word.topic,
          data: { kind: "update", code: String(word.code) },
          android: { priority: "high", ttl: WORD_LIVES_MS, collapseKey: "update" },
        });
      },
    },
    expect,
  );
  return { sent };
});


/**
 * Accounts and roles (ADR 0054): TRIED IN THE EMULATOR ONLY. Outside the emulator suite nothing below is made, and
 * their code is not even loaded: `npm run build` leaves `src/accounts` out, so no deploy can carry these functions,
 * ask for the voice server's secrets or make the scheduled job, and a deploy of the functions above needs nothing
 * of them (`test/guard.test.ts`). Lifting this is the owner's yes to deploying them
 * (docs/research/accounts-on-firebase-emulator.md, "What the yes is asked for").
 */
interface AccountsFunctions {
  accountsFunctions: (inEmulator: boolean) => Record<"account" | "house" | "voicePass" | "tick" | "trialClock", unknown>;
}
// Loaded by `require`, which the build of today's functions does not follow into `src/accounts`, and which, unlike
// an awaited import, the emulator can load. Node 22 requires an ES module as it would import it.
const accounts =
  process.env.FUNCTIONS_EMULATOR === "true"
    ? (createRequire(import.meta.url)("./accounts/functions.js") as AccountsFunctions).accountsFunctions(true)
    : undefined;
export const account = accounts?.account;
export const house = accounts?.house;
export const voicePass = accounts?.voicePass;
export const tick = accounts?.tick;
export const trialClock = accounts?.trialClock;
