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

// A live in the schedule (`firebase/rules`, `Lives.kt`).

export const WEEKDAYS: readonly string[] = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];

export type Portion =
  | { kind: "Hizb" | "Juz" | "Surah"; number: number }
  | { kind: "Range"; from: { surah: number; ayah: number }; to: { surah: number; ayah: number } };

/** What a reciter sets of a live (S1): its day and minute are his own, where he is. */
export interface Plan {
  title: string;
  portion: Portion;
  day: number;
  minute: number;
  repeat: "Once" | "Daily" | "OnDays";
  days: string[];
}

/** A live as the rules need it kept. */
export interface RuledLive extends Plan {
  id: string;
  at: number | null;
  reciter: string;
  reciterRole: Role | null;
  phase: string;
  asOf: number;
  openedAt: number;
  beganAt: number | null;
  beganOn: string | null;
  revision: number;
  endReason: string | null;
  listeners: number;
}

/** What must be told, by the audience's and the notice's names in the rules. */
export interface LiveTell {
  to: string;
  what: string;
  /** Of "NextTimeIs". */
  day?: number;
  minute?: number;
  portion?: Portion | null;
  /** Of "Ended". */
  reason?: string;
}

export type LiveAnswer =
  | { refused: string; live?: RuledLive; tell?: LiveTell[] }
  | { live: RuledLive; tell: LiveTell[] }
  | { cancelled: true; tell: LiveTell[] };

export const planFault = (plan: Plan): string | null => kotlin.planFault(JSON.stringify(plan)) ?? null;

export const setLive = (
  id: string,
  by: Holder,
  plan: Plan,
  at: number | null,
  now: number,
): { refused: string } | { live: RuledLive; tell: LiveTell[] } =>
  JSON.parse(kotlin.setLive(id, by.id, by.role, JSON.stringify(plan), at ?? undefined, now));

export const liveAt = (live: RuledLive, now: number): { live: RuledLive; tell: LiveTell[] } =>
  JSON.parse(kotlin.liveAt(JSON.stringify(live), now));

export const liveAsk = (live: RuledLive, by: Holder, phone: string, ask: "Begin" | "End", now: number): LiveAnswer =>
  JSON.parse(kotlin.liveAsk(JSON.stringify(live), by.id, by.role, phone, ask, now));

export const replanLive = (live: RuledLive, by: Holder, plan: Plan | null, at: number | null, now: number): LiveAnswer =>
  JSON.parse(
    kotlin.replanLive(JSON.stringify(live), by.id, by.role, plan === null ? undefined : JSON.stringify(plan), at ?? undefined, now),
  );

export const reminderRefusal = (by: Role, phase: string | null, on: boolean): string | null =>
  kotlin.reminderRefusal(by, phase ?? undefined, on) ?? null;
export const voiceRefusal = (live: object, by: Holder, phone: string): string | null =>
  kotlin.voiceRefusal(JSON.stringify(live), by.id, by.role, phone) ?? null;
export const isReciter = (live: object, id: string): boolean => kotlin.isReciter(JSON.stringify(live), id);
