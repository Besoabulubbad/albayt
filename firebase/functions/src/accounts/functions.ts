/**
 * The functions of accounts and roles (ADR 0054): `account`, `house`, and `tick` each minute, in Belgium beside the
 * database; and the voice's two (ADR 0059): `voicePass`, the pass into a room's sound, and `voiceProgram`, asked by
 * the program beside the voice server.
 *
 * **The voice's two need secrets, and the other three can be deployed while those do not exist.** They name their
 * secrets as plain words in their own options and never with `defineSecret`: the tool asks for every secret so
 * *defined*, whichever functions it was told to deploy, but for a secret a function merely names only when that
 * function is among them (read in firebase-tools 15.38.1: `build.resolveBackend` and `validate.secretsAreValid`).
 * Every deploy names its functions, and `test/guard.test.ts` holds that nothing of the voice is defined that way.
 *
 * Deployed by `firebase/deploy-accounts.sh`, step by step, by name; never by a bare deploy of every function
 * (docs/research/accounts-on-firebase-emulator.md, "The real project, step by step").
 */
import { type CallableRequest, HttpsError, onCall } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { logger } from "firebase-functions/v2";
import { getAuth } from "firebase-admin/auth";
import { getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { RateLimiter } from "../recitation.js";
import * as account from "./account.js";
import { type Answer, type House, type Tell, Failed } from "./house.js";
import * as lives from "./lives.js";
import { type Order, carryOut, voiceIsThere } from "./orders.js";
import { PROGRAM, isTheWord, program } from "./program.js";
import * as onair from "./onair.js";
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
  // A phone in a live asks oftener than a page does: the reciter's says each three seconds that it is there, and a
  // listener's asks at each change, twice a second at most (docs/specs/realtime.md, "What it costs, and how late").
  const inALive = new RateLimiter(inEmulator ? Number.MAX_SAFE_INTEGER : 180, 60_000);

  /** One callable: who asks is the checked sign-in, what is asked is one of [asks], and the log holds fixed words. */
  const callable = (name: string, asks: Record<string, Ask>) => async (request: CallableRequest<unknown>) => {
    const by = request.auth?.uid;
    // Refused before anything is read: someone with no sign-in needs an account.
    if (by === undefined || !isAPerson(request.auth)) throw new HttpsError("unauthenticated", "NeedsAccount");
    const asked = (typeof request.data === "object" && request.data !== null ? request.data : {}) as Asked;
    const limit = asked.ask === "live" || asked.ask === "seeLive" || asked.ask === "seeChat" ? inALive : limiter;
    if (!limit.allow(by)) throw new HttpsError("resource-exhausted", "TooMany");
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
      // The kind of the error alone, as `voiceProgram` says it: its code or its class, and never its words.
      const { code, name: kind } = error as { code?: unknown; name?: unknown };
      logger.error(name, { ask, failed: "Unexpected", kind: code ?? kind ?? "unknown" });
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
        delete: (by, _, at, trial) => account.deleteAccount(theHouse(), by, at, trial.stopAfter),
        unblock: (by, asked) => account.unblock(theHouse(), by, asked.person),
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
        setPart: (by, asked, at) => owners.setPart(theHouse(), by, asked.part, asked.access, asked.people, at),
        // What is left of the owner's page (O4's «مفتوح له», O6 to O8).
        partFor: (by, asked, at) => owners.partFor(theHouse(), by, asked.part, asked.person, asked.open, at),
        chosen: (by, asked) => owners.chosen(theHouse(), by, asked.part),
        settings: (by) => owners.settings(theHouse(), by),
        setSubjects: (by, asked) => owners.setSubjects(theHouse(), by, asked.read, asked.to),
        setAnnouncement: (by, asked) => owners.setAnnouncement(theHouse(), by, asked.text, asked.shown),
        tellLine: (by, asked, at) => owners.tellLine(theHouse(), by, asked.read, at),
        request: (by, asked, at, trial) => askOfARequest(theHouse(), by, asked, at, trial.failClaim === true),
        requests: (by, _, at) => readRequests(theHouse(), by, at),
        // The lives' schedule (`lives.ts`).
        schedule: (by, _, at) => lives.schedule(theHouse(), by, at),
        setLive: (by, asked, at) => lives.setLive(theHouse(), by, asked, at),
        changeLive: (by, asked, at) => lives.changeLive(theHouse(), by, asked, at),
        cancelLive: (by, asked, at) => lives.cancelLive(theHouse(), by, asked, at),
        remind: (by, asked, at) => lives.remind(theHouse(), by, asked, at),
        everyLive: (by, asked) => lives.everyLive(theHouse(), by, asked),
        // A live that runs (`onair.ts`): every request of it, and what it is for whoever asks.
        live: (by, asked, at) => onair.askLive(theHouse(), by, asked, at),
        seeLive: (by, asked, at) => onair.seeLive(theHouse(), by, asked, at),
        seeChat: (by, asked, at) => onair.seeChat(theHouse(), by, asked, at),
      }),
    ),
    tick: onSchedule({ schedule: "every 1 minutes", region: REGION, maxInstances: 1, timeoutSeconds: 50 }, async () => {
      const now = Date.now();
      const ticked = await runTick(theHouse(), now);
      logger.info("tick", { ...ticked });
      // The day's sweep rides on the tick of one minute, so that the project keeps one scheduled job.
      if (minuteOfDay(now) === SWEEP_AT_MINUTE) logger.info("sweep", { ...(await sweep(theHouse(), now)) });
    }),
    voicePass: voicePass(callable, options, theHouse),
    voiceProgram: voiceProgram(theHouse, inEmulator),
    ...(inEmulator ? { trialClock: trialClock(theHouse), trialVoice: trialVoice(theHouse) } : {}),
  };
}

/**
 * Whether a checked sign-in is a person's. The program beside the voice server has a sign-in of the project's too
 * (`program.ts`), and is given nothing a person is: no account, no page, no pass.
 */
const isAPerson = (auth: CallableRequest["auth"]): boolean =>
  auth !== undefined && auth.uid !== PROGRAM && auth.token.firebase?.sign_in_provider !== "custom";

type Callable = (name: string, asks: Record<string, Ask>) => (request: CallableRequest<unknown>) => Promise<unknown>;

/** The voice's secrets, by the names they have in the secret store. Each is read where its function is asked. */
const VOICE_KEY = ["LIVEKIT_API_KEY", "LIVEKIT_API_SECRET"];
const VOICE_WORD = "VOICE_PROGRAM_WORD";

const secret = (name: string): string | undefined => process.env[name]?.trim() || undefined;

/** `voicePass`, with the voice server's key. */
function voicePass(
  callable: Callable,
  options: { region: string; maxInstances: number; timeoutSeconds: number },
  house: () => House,
) {
  const voiceKey = () => {
    const [name, word] = VOICE_KEY.map(secret);
    if (name === undefined || word === undefined) throw new Failed("unavailable", "VoiceKey");
    return { name, secret: word };
  };
  return onCall(
    { ...options, secrets: VOICE_KEY },
    callable("voicePass", {
      live: (by, asked, at) => pass(house(), by, asked.live, asked.phone, at, voiceKey),
      request: (by, asked, at) => passToARequest(house(), by, asked.person ?? by, at, voiceKey),
    }),
  );
}

/**
 * `voiceProgram`, asked by the program beside the voice server with its word (`program.ts`). It is no person's, so it
 * takes no sign-in; whoever has not the word is refused, and each address is held to a few asks a minute. With the word
 * it is let ask as often as the ayahs of a few lives at once go by.
 */
function voiceProgram(house: () => House, inEmulator: boolean) {
  const limiter = (asks: number) => new RateLimiter(inEmulator ? Number.MAX_SAFE_INTEGER : asks, 60_000);
  const [anybody, theProgram] = [limiter(20), limiter(300)];
  return onCall({ region: REGION, maxInstances: 2, timeoutSeconds: 30, secrets: [VOICE_WORD] }, async (request) => {
    const asked = (typeof request.data === "object" && request.data !== null ? request.data : {}) as Asked;
    const word = secret(VOICE_WORD);
    const held = isTheWord(asked.word, word) ? theProgram : anybody;
    if (!held.allow(request.rawRequest.ip ?? "unknown")) throw new HttpsError("resource-exhausted", "TooMany");
    const trial = (inEmulator ? (asked.trial ?? {}) : {}) as Trial;
    try {
      return await program(house(), asked, word, trial.now ?? Date.now());
    } catch (error) {
      if (error instanceof Failed) {
        logger.info("voiceProgram", { failed: error.message });
        throw new HttpsError(error.code, error.message);
      }
      // The kind of the error alone: a sign-in that could not be made is most often a leave the project has not given.
      logger.error("voiceProgram", { failed: "Unexpected", kind: (error as { code?: unknown }).code ?? "unknown" });
      throw new HttpsError("internal", "Unexpected");
    }
  });
}

/**
 * The emulator's own way to have an order carried out as a live's asks do (`orders.ts`), so that the orders are
 * proven with a voice server before any screen or live asks one. It is made in the emulator only.
 */
function trialVoice(theHouse: () => House) {
  return onCall({ region: REGION, maxInstances: 5, timeoutSeconds: 60 }, async (request) => {
    const asked = request.data as { ask?: unknown; room?: unknown; orders?: unknown };
    if (asked.ask === "there") return { there: await voiceIsThere(theHouse()) };
    if (asked.ask === "carryOut") return carryOut(theHouse(), String(asked.room), asked.orders as Order[]);
    throw new HttpsError("invalid-argument", "Ask");
  });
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
