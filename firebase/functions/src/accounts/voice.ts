/**
 * `voicePass`: the pass into the voice server, its shape only (ADR 0054; part 4, step 6). Who is given one is the
 * rules' `voiceRefusal`. The pass is a LiveKit token: a JWT signed with the voice server's secret, for one room, one
 * person and ten minutes. It is made with Node's own `crypto`; no library of the voice server is here.
 */
import { createHash, createHmac } from "node:crypto";
import { type Answer, type House, Failed, accountOf, done, refused } from "./house.js";
import * as rules from "./rules.js";

export const PASS_LIVES_S = 10 * 60;

export interface VoiceKey {
  name: string;
  secret: string;
}

const part = (value: object): string => Buffer.from(JSON.stringify(value)).toString("base64url");

/** A JWT signed with HMAC-SHA256, which is what the voice server checks. */
export function signed(claims: object, secret: string): string {
  const body = `${part({ alg: "HS256", typ: "JWT" })}.${part(claims)}`;
  return `${body}.${createHmac("sha256", secret).update(body).digest("base64url")}`;
}

/** Who a person is to the voice server in one room: not their account's id, and not the same in two rooms. */
export const identity = (person: string, room: string): string =>
  createHash("sha256").update(`${room}:${person}`).digest("base64url").slice(0, 22);

/**
 * The grant. A listener's pass says outright that it may not publish, since "omitted permissions are granted by
 * default"; only the live's reciter is given leave to speak by the pass itself. Leave given or taken in the middle
 * of a live is not the pass's: it is the voice server's own, asked by the service (trial 2).
 */
export function claims(key: VoiceKey, room: string, person: string, speaks: boolean, nowS: number): object {
  return {
    iss: key.name,
    sub: identity(person, room),
    nbf: nowS,
    exp: nowS + PASS_LIVES_S,
    video: {
      room,
      roomJoin: true,
      canSubscribe: true,
      canPublish: speaks,
      canPublishData: false,
      ...(speaks ? { canPublishSources: ["microphone"] } : {}),
    },
  };
}

const NAME = /^[A-Za-z0-9_-]{1,100}$/;

export async function pass(
  house: House,
  by: string,
  live: unknown,
  phone: unknown,
  at: number,
  key: () => VoiceKey,
): Promise<Answer<{ pass: string; room: string; until: number }>> {
  if (typeof live !== "string" || !NAME.test(live)) throw new Failed("invalid-argument", "Live");
  if (typeof phone !== "string" || !NAME.test(phone)) throw new Failed("invalid-argument", "Phone");
  const asker = await accountOf(house, by);
  // The live as the service keeps it. The live itself is not built yet: in the trial a test writes this record.
  const kept = await house.db.doc(`liveStates/${live}`).get();
  if (!kept.exists) return refused("NoSuchLive");
  const state = { id: live, ...kept.data() };
  const refusal = rules.voiceRefusal(state, { id: by, role: asker.role }, phone);
  if (refusal !== null) return refused(refusal);
  const nowS = Math.floor(at / 1000);
  const token = signed(claims(key(), live, by, rules.isReciter(state, by), nowS), key().secret);
  return done({ pass: token, room: live, until: (nowS + PASS_LIVES_S) * 1000 });
}
