/**
 * The pass into the voice server as a token (part 4, step 6): a LiveKit token is a JWT signed with the server's
 * secret, whose issuer is the key's name and whose subject is the participant. Made with Node's own `crypto`.
 */
import { createHash, createHmac } from "node:crypto";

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

/** What a pass is given for: to listen; to speak, as both sides of a request's room do; or to recite, as a live's own reciter. */
export type PassFor = "listens" | "speaks" | "recites";

/**
 * The one word a live's room is told of its reciter: that he is the one. His pass says it and nothing else does, the
 * voice server hands it to everyone in the room, and nobody can say it of themselves (`canUpdateOwnMetadata`). The
 * program on the Mac that hears a live's reciter knows him by it (`server/src/ear/who.ts`).
 */
export const RECITER = "reciter";

/**
 * The grant. A listener's pass says outright that it may not publish, since "omitted permissions are granted by
 * default"; only the live's reciter is given leave to speak by the pass itself. Leave given or taken in the middle
 * of a live is not the pass's: it is the voice server's own, asked by the service (trial 2).
 *
 * No pass lets a phone change what the room is told of its person, neither when it joins nor afterwards.
 *
 * [carries]: the words the person carries in the room (LiveKit's participant attributes), which everybody in it is told.
 * Only the live's reciter has any: where its place stands (`PlaceWord`, `:core:live`).
 */
export function claims(
  key: VoiceKey,
  room: string,
  person: string,
  what: PassFor,
  nowS: number,
  carries?: Record<string, string>,
): object {
  const speaks = what !== "listens";
  return {
    iss: key.name,
    sub: identity(person, room),
    nbf: nowS,
    exp: nowS + PASS_LIVES_S,
    ...(what === "recites" ? { metadata: RECITER } : {}),
    ...(carries === undefined ? {} : { attributes: carries }),
    video: {
      room,
      roomJoin: true,
      canSubscribe: true,
      canPublish: speaks,
      canPublishData: false,
      canUpdateOwnMetadata: false,
      ...(speaks ? { canPublishSources: ["microphone"] } : {}),
    },
  };
}
