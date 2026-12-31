/**
 * `voicePass`: the pass into the voice server (ADR 0054, ADR 0059). Who is given one is the
 * rules' `voiceRefusal`. The pass is a LiveKit token: a JWT signed with the voice server's secret, for one room, one
 * person and ten minutes. It is made with Node's own `crypto`; no library of the voice server is here. The live's own
 * reciter has its room made with his pass, where the voice server has forgotten it (`onair.ts`, `roomForItsReciter`);
 * and his pass alone says that he is the reciter (`token.ts`, `RECITER`).
 */
import { logger } from "firebase-functions/v2";
import { type AccountRecord, type Answer, type House, Failed, accountOf, done, refused } from "./house.js";
import { roomForItsReciter } from "./onair.js";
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
  // The live as the service keeps it while it runs (`onair.ts`).
  const kept = await house.db.doc(`liveStates/${live}`).get();
  if (!kept.exists) {
    // One that has not begun is in the schedule alone; one that is in neither is over, as everywhere.
    const phase = (await house.db.doc(`plans/${live}`).get()).get("phase") as string | undefined;
    return refused(phase === "Scheduled" || phase === "AboutToBegin" ? "NotBegun" : "LiveEnded");
  }
  const state = { id: live, ...kept.data() };
  const holder = { id: by, role: asker.role };
  const refusal = rules.voiceRefusal(state, holder, phone);
  if (refusal !== null) return refused(refusal);
  const recites = rules.isReciter(state, holder);
  const nowS = Math.floor(at / 1000);
  const carries = recites ? placeOf(kept.data() as rules.WholeLive) : undefined;
  const token = signed(claims(key(), live, by, recites ? "recites" : "listens", nowS, carries), key().secret);
  if (recites) await roomForItsReciter(house, live, holder);
  return done({ pass: token, room: live, until: (nowS + PASS_LIVES_S) * 1000 });
}

/**
 * What the reciter of [live] carries in its room: his portion, and the ayah a person put (docs/specs/realtime.md, "The
 * wheel that follows him"). The voice never depends on it (ADR 0060): where it cannot be said he is given his pass
 * without it, and the wheel is by hand.
 */
function placeOf(live: rules.WholeLive): Record<string, string> | undefined {
  try {
    return rules.placeWords(live);
  } catch {
    // Fixed words: no room, no person, nothing of what the live holds.
    logger.error("voicePass", { ask: "live", failed: "no place" });
    return undefined;
  }
}

/** The room a request to recite is heard in (ADR 0054): one for each request, named by whose it is. */
export const roomOfARequest = (whose: string): string => `request-${whose}`;

/**
 * The pass into the room of a request to recite: to its person and those who answer, while the room is open. Who
 * may enter is the request's own rule, "enter the room". Both sides speak there: it is how the person is heard.
 */
export async function passToARequest(
  house: House,
  by: string,
  whose: unknown,
  at: number,
  key: () => VoiceKey,
): Promise<Answer<{ pass: string; room: string; until: number }>> {
  if (typeof whose !== "string" || !NAME.test(whose)) throw new Failed("invalid-argument", "Person");
  const { db } = house;
  const [asker, person, kept] = await db.getAll(db.doc(`accounts/${by}`), db.doc(`accounts/${whose}`), db.doc(`requests/${whose}`));
  if (!asker.exists) throw new Failed("unauthenticated", "NoAccount");
  const was = kept.exists ? (kept.data() as rules.KeptRequest) : null;
  const answer = rules.decideRequest(
    was === null ? null : { state: was.state, since: was.since, roomOpen: was.roomOpen },
    { id: whose, role: person.exists ? (person.data() as AccountRecord).role : "Member" },
    { id: by, role: (asker.data() as AccountRecord).role },
    "EnterRoom",
    at,
  );
  if ("refused" in answer) return refused(answer.refused);
  const room = roomOfARequest(whose);
  const nowS = Math.floor(at / 1000);
  return done({ pass: signed(claims(key(), room, by, "speaks", nowS), key().secret), room, until: (nowS + PASS_LIVES_S) * 1000 });
}
