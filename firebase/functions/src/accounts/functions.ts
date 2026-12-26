/**
 * The functions of accounts and roles (ADR 0054): `account`, `house`, and `tick` each minute, in Belgium beside the
 * database. `voicePass` is made in the emulator only until the voice server's two secrets exist (line 10 of the
 * owner's list, struck for now): a function that names a secret cannot be deployed without it.
 *
 * Deployed by `firebase/deploy-accounts.sh`, step by step, by name; never by a bare deploy of every function
 * (docs/research/accounts-on-firebase-emulator.md, "The real project, step by step").
 */
import { type CallableRequest, HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { logger } from "firebase-functions/v2";
import { defineSecret } from "firebase-functions/params";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { RateLimiter } from "../recitation.js";
import * as account from "./account.js";
import { type Answer, type House, type Tell, Failed } from "./house.js";
import * as lives from "./lives.js";
import * as owners from "./owners.js";
import { request as askOfARequest, requests as readRequests } from "./requests.js";
import { asSent, refusedAs } from "./sender.js";
import { sweep, tick as runTick } from "./tick.js";
import { pass, passToARequest } from "./voice.js";

/** Beside the database, which the owner placed in Belgium (26 December 2026). */
export const REGION = "europe-west1";

/** What only the emulator's tests may hand in with a request. Outside the emulator the field is not read at all. */
interface Trial {
  /** The service's moment, so that a week or a month can pass in a test. */
  now?: number;
  /** The numbers the next account draws, in order, so that a draw can meet a taken number. */
  draws?: number[];
  /** The claim is not set after a change of role, as if that call had failed. */
  failClaim?: boolean;
  /** A deletion stops after this many of its seven steps. */
  stopAfter?: number;
}

/** Three in the morning on the service's clock. */
const SWEEP_AT_MINUTE = 3 * 60;
const minuteOfDay = (at: number): number => Math.floor((at % 86_400_000) / 60_000);

type Asked = Record<string, unknown>;
type Ask = (by: string, asked: Asked, at: number, trial: Trial) => Promise<Answer<unknown>>;

/** The sender outside the emulator: Cloud Messaging, as the project itself. Nothing of a message is logged. */
const toCloudMessaging: Tell = async (message) => {
  try {
    await getMessaging().send(asSent(message));
    return "sent";
  } catch (error) {
    return refusedAs((error as { code?: unknown }).code);
  }
};

/**
 * The sender in the emulator, where Cloud Messaging has none: what would have been sent is handed to the test that
 * listens at `TRIAL_SINK`, and nothing is sent anywhere. The test answers as Cloud Messaging would.
 */
const toTheTest = (sink: string): Tell => async (message) => {
  try {
    const answer = await fetch(sink, { method: "POST", body: JSON.stringify(message) });
    const word = await answer.text();
    return word === "gone" ? "gone" : answer.ok ? "sent" : "failed";
  } catch {
    return "failed";
  }
};

export function accountsFunctions(inEmulator: boolean) {
  const sink = inEmulator ? process.env.TRIAL_SINK : undefined;
  let house: House | undefined;
  const theHouse = (): House =>
    (house ??= { db: getFirestore(), auth: getAuth(), tell: sink ? toTheTest(sink) : toCloudMessaging });
  // A limit on each caller. The emulator "holds no limits on rate", and its tests ask as fast as they can.
  const limiter = new RateLimiter(inEmulator ? Number.MAX_SAFE_INTEGER : 60, 60_000);

  /** One callable: who asks is the checked sign-in, what is asked is one of [asks], and the log holds fixed words. */
  const callable = (name: string, asks: Record<string, Ask>) => async (request: CallableRequest<unknown>) => {
    const by = request.auth?.uid;
    // Refused before anything is read: someone with no sign-in needs an account.
    if (by === undefined) throw new HttpsError("unauthenticated", "NeedsAccount");
    if (!limiter.allow(by)) throw new HttpsError("resource-exhausted", "TooMany");
    const asked = (typeof request.data === "object" && request.data !== null ? request.data : {}) as Asked;
    const ask = typeof asked.ask === "string" && Object.hasOwn(asks, asked.ask) ? asked.ask : null;
    if (ask === null) throw new HttpsError("invalid-argument", "Ask");
    const trial = (inEmulator && typeof asked.trial === "object" && asked.trial !== null ? asked.trial : {}) as Trial;
    const at = typeof trial.now === "number" ? trial.now : Date.now();
    try {
      const answer = await asks[ask](by, asked, at, trial);
      // A fixed word for what happened. Never an id, an email, a name, a number or a message.
      logger.info(name, { ask, answer: "refused" in answer ? answer.refused : "done" });
      return answer;
    } catch (error) {
      if (error instanceof Failed) {
        logger.info(name, { ask, failed: error.message });
        throw new HttpsError(error.code, error.message);
      }
      logger.error(name, { ask, failed: "Unexpected" });
      throw new HttpsError("internal", "Unexpected");
    }
  };

  const draws = (trial: Trial): (() => number) | undefined => {
    const given = Array.isArray(trial.draws) ? [...trial.draws] : null;
    return given === null ? undefined : () => given.shift() ?? account.drawNumber();
  };

  const options = { region: REGION, maxInstances: 5, timeoutSeconds: 60 };
  return {
    account: onCall(
      options,
      callable("account", {
        enter: (by, _, at, trial) => account.enter(theHouse(), by, at, draws(trial)),
        name: (by, asked) => account.rename(theHouse(), by, asked.name),
        picture: (by, asked) => account.repicture(theHouse(), by, asked.picture),
        phone: (by, asked, at) => account.phone(theHouse(), by, asked.address, at),
        leave: (by, asked) => account.leave(theHouse(), by, asked.address),
        delete: (by, _, __, trial) => account.deleteAccount(theHouse(), by, trial.stopAfter),
      }),
    ),
    house: onCall(
      options,
      callable("house", {
        give: (by, asked, at, trial) => owners.give(theHouse(), by, asked.of, asked.to, at, trial.failClaim === true),
        browse: (by) => owners.browse(theHouse(), by),
        find: (by, asked) => owners.find(theHouse(), by, asked.how, asked.text),
        record: (by) => owners.record(theHouse(), by),
        parts: (by) => owners.parts(theHouse(), by),
        open: (by) => owners.open(theHouse(), by),
        setPart: (by, asked) => owners.setPart(theHouse(), by, asked.part, asked.access, asked.people),
        request: (by, asked, at, trial) => askOfARequest(theHouse(), by, asked, at, trial.failClaim === true),
        requests: (by, _, at) => readRequests(theHouse(), by, at),
        // The lives' schedule (`lives.ts`).
        schedule: (by, _, at) => lives.schedule(theHouse(), by, at),
        setLive: (by, asked, at) => lives.setLive(theHouse(), by, asked, at),
        changeLive: (by, asked, at) => lives.changeLive(theHouse(), by, asked, at),
        cancelLive: (by, asked, at) => lives.cancelLive(theHouse(), by, asked, at),
        beginLive: (by, asked, at) => lives.askOfALive(theHouse(), by, asked, "Begin", at),
        endLive: (by, asked, at) => lives.askOfALive(theHouse(), by, asked, "End", at),
        remind: (by, asked, at) => lives.remind(theHouse(), by, asked, at),
        everyLive: (by, asked) => lives.everyLive(theHouse(), by, asked),
      }),
    ),
    tick: onSchedule({ schedule: "every 1 minutes", region: REGION, maxInstances: 1, timeoutSeconds: 50 }, async () => {
      const now = Date.now();
      const ticked = await runTick(theHouse(), now);
      logger.info("tick", { ...ticked });
      // The day's sweep rides on the tick of one minute, so that the project keeps one scheduled job.
      if (minuteOfDay(now) === SWEEP_AT_MINUTE) logger.info("sweep", { ...(await sweep(theHouse(), now)) });
    }),
    ...(inEmulator ? { voicePass: voicePass(callable, options, theHouse), trialClock: trialClock(theHouse) } : {}),
  };
}

type Callable = (name: string, asks: Record<string, Ask>) => (request: CallableRequest<unknown>) => Promise<unknown>;

/** `voicePass`, with the voice server's key. The secrets are named only here, so only where this is made. */
function voicePass(
  callable: Callable,
  options: { region: string; maxInstances: number; timeoutSeconds: number },
  house: () => House,
) {
  const voiceKeyName = defineSecret("LIVEKIT_API_KEY");
  const voiceKeySecret = defineSecret("LIVEKIT_API_SECRET");
  const voiceKey = () => ({ name: voiceKeyName.value(), secret: voiceKeySecret.value() });
  return onCall(
    { ...options, secrets: [voiceKeyName, voiceKeySecret] },
    callable("voicePass", {
      live: (by, asked, at) => pass(house(), by, asked.live, asked.phone, at, voiceKey),
      request: (by, asked, at) => passToARequest(house(), by, asked.person ?? by, at, voiceKey),
    }),
  );
}

/**
 * The emulator's own way to run a tick or a sweep at a moment it names: a scheduled function cannot be called, and
 * the emulator runs none by itself. It is made in the emulator only.
 */
function trialClock(theHouse: () => House) {
  return onCall({ region: REGION, maxInstances: 1, timeoutSeconds: 60 }, async (request) => {
    const asked = request.data as { ask?: unknown; now?: unknown };
    if (typeof asked.now !== "number") throw new HttpsError("invalid-argument", "Now");
    if (asked.ask === "tick") return runTick(theHouse(), asked.now);
    if (asked.ask === "sweep") return sweep(theHouse(), asked.now);
    throw new HttpsError("invalid-argument", "Ask");
  });
}
