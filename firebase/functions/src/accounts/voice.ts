/**
 * `voicePass`: the pass into the voice server, its shape only (ADR 0054; part 4, step 6). Who is given one is the
 * rules' `voiceRefusal`. The pass is a LiveKit token: a JWT signed with the voice server's secret, for one room, one
 * person and ten minutes. It is made with Node's own `crypto`; no library of the voice server is here.
 */
import { type Answer, type House, Failed, accountOf, done, refused } from "./house.js";
import * as rules from "./rules.js";
import { type VoiceKey, PASS_LIVES_S, claims, signed } from "./token.js";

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
