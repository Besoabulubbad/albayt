/**
 * The ear's pass into a live's room, made on this Mac with the voice server's own key. It is not one the service
 * gives: it is hidden, so that nobody in the room sees or counts the ear, and it may listen and do nothing else.
 */
import { PASS_LIVES_S, type VoiceKey, signed } from "../../../firebase/functions/src/accounts/token.ts";

export const earPass = (room: string, key: VoiceKey, nowS = Math.floor(Date.now() / 1000)): string =>
  signed(
    {
      iss: key.name,
      sub: "ear",
      nbf: nowS - 5,
      exp: nowS + PASS_LIVES_S,
      video: { room, roomJoin: true, hidden: true, canSubscribe: true, canPublish: false, canPublishData: false, canUpdateOwnMetadata: false },
    },
    key.secret,
  );
