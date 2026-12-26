/**
 * The live's shared rules, asked from a function. They are `:core:live` itself, compiled to JavaScript by
 * `./gradlew :firebase:rules:toFunctions` into `functions/rules/`; nothing of them is written again here. This file
 * only gives their text answers a type.
 */
import * as kotlin from "../../rules/albayt-rules.mjs";

export type Role = "Visitor" | "Member" | "Reciter" | "Moderator" | "SeniorModerator" | "Owner" | "TopOwner";
export type HouseAsk = "Browse" | "Find" | "ReadRecord" | "ReadParts" | "SetPart";

export const ROLES = kotlin.roles() as Role[];
export const REQUEST_ASKS: readonly string[] = kotlin.requestAsks();

export function isRole(value: unknown): value is Role {
  return typeof value === "string" && (ROLES as string[]).includes(value);
}

export interface Holder {
  id: string;
  role: Role;
}

/** One line of the record of changes. */
export interface RoleLine {
  by: string;
  of: string;
  from: Role;
  to: Role;
  at: number;
}

export type RoleAnswer = { refused: string } | { given: RoleLine; quiet: boolean };

export function changeRole(by: Holder, of: Holder, to: Role, at: number): RoleAnswer {
  return JSON.parse(kotlin.changeRole(by.id, by.role, of.id, of.role, to, at)) as RoleAnswer;
}

export function canBe(by: Holder, of: Holder): Role[] {
  return kotlin.canBe(by.id, by.role, of.id, of.role) as Role[];
}

/** The request to become a reciter, as the rules need it. */
export interface KeptRequest {
  state: string;
  since: number;
  roomOpen: boolean;
}

export type RequestAnswer =
  | { refused: string; role: string | null }
  | { done: KeptRequest; tell: { to: "ThePerson" | "ThoseWhoAnswer"; what: string }[]; role: RoleLine | null };

export function decideRequest(
  request: KeptRequest | null,
  person: Holder,
  by: Holder,
  ask: string,
  at: number,
): RequestAnswer {
  const kept = request === null ? null : JSON.stringify(request);
  return JSON.parse(kotlin.decideRequest(kept, person.id, person.role, by.id, by.role, ask, at)) as RequestAnswer;
}

export const houseRefusal = (by: Role, ask: HouseAsk): string | null => kotlin.houseRefusal(by, ask) ?? null;
export const nameRefusal = (name: string): string | null => kotlin.nameRefusal(name) ?? null;
export const nameAsKept = (name: string): string => kotlin.nameAsKept(name);
export const pictureRefusal = (picture: number | null): string | null => kotlin.pictureRefusal(picture) ?? null;
export const deleteRefusal = (role: Role): string | null => kotlin.deleteRefusal(role) ?? null;
export const numberWellFormed = (digits: string): boolean => kotlin.numberWellFormed(digits);
export const seesFullNames = (role: Role): boolean => kotlin.seesFullNames(role);
export const seesEmails = (role: Role): boolean => kotlin.seesEmails(role);
export const answersRequests = (role: Role): boolean => kotlin.answersRequests(role);
export const remindAt = (at: number): number => kotlin.remindAtMs(at);
export const voiceRefusal = (live: object, by: Holder, phone: string): string | null =>
  kotlin.voiceRefusal(JSON.stringify(live), by.id, by.role, phone) ?? null;
export const isReciter = (live: object, id: string): boolean => kotlin.isReciter(JSON.stringify(live), id);
