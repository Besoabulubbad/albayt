/**
 * Cloud Functions (ADR 0005, 0007). `recitation`: a surah's recitation by علي جابر with its timings, through Quran
 * Foundation's Content API. The client credentials are Secret Manager secrets, read only here; the app never sees
 * them. Deployed in Phase 7/8 once the owner has created the project and set the secrets:
 *   firebase functions:secrets:set QF_CLIENT_ID
 *   firebase functions:secrets:set QF_CLIENT_SECRET
 * The region is chosen with the project in Phase 7 (default until then).
 */
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { logger } from "firebase-functions/v2";
import { defineSecret, defineString } from "firebase-functions/params";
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

/** The app's Analytics property, a number: set when the function is deployed (`firebase/README.md`). */
const analyticsProperty = defineString("ANALYTICS_PROPERTY", { default: "" });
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
    throw new HttpsError("unavailable", "the deletion could not be asked for");
  }
});
