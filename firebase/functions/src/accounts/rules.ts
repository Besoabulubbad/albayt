/**
 * The live's shared rules, asked from a function. They are `:core:live` itself, compiled to JavaScript by
 * `./gradlew :firebase:rules:toFunctions` into `functions/rules/`; nothing of them is written again here. This file
 * only gives their text answers a type.
 */
import * as kotlin from "../../rules/albayt-rules.mjs";
import type { RuledMessage } from "./chat.js";

export type Role = "Visitor" | "Member" | "Reciter" | "Moderator" | "SeniorModerator" | "Owner" | "TopOwner";
export type HouseAsk =
  | "Browse"
  | "Find"
  | "ReadRecord"
  | "ReadParts"
  | "SetPart"
  | "ReadSubjects"
  | "SetSubjects"
  | "ReadAnnouncement"
  | "SetAnnouncement";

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

// What an owner sets of the house (`firebase/rules`, `House.kt`).

export type Access = "Closed" | "Chosen" | "Everyone";

/** A part as it is kept: its state, and the people it is open for by name while it is for people. */
export interface KeptPart {
  access: Access;
  people: string[];
}

/** What is asked of a part: its own state, or one person's switch. */
export type PartAsk = { to: KeptPart } | { person: string; open: boolean };

/** One line of the record about a part: who, which part, what was done, for whom when it was for one person. */
export interface PartLine {
  by: string;
  part: string;
  step: string;
  of: string | null;
  at: number;
}

export type PartAnswer = { refused: string } | { same: true } | { access: KeptPart; line: PartLine };

/** [accounts]: those of the people the ask names who have an account. */
export const changePart = (
  by: Holder,
  part: string,
  was: KeptPart | null,
  ask: PartAsk,
  at: number,
  accounts: string[],
): PartAnswer =>
  JSON.parse(
    kotlin.changePart(by.id, by.role, part, was === null ? undefined : JSON.stringify(was), JSON.stringify(ask), at, accounts),
  );

/** A question subject as it is kept. */
export interface Subject {
  id: string;
  name: string;
  about: string;
}

/** A subject as an owner writes it: with no id when it is new. */
export interface SubjectDraft {
  id: string | null;
  name: string;
  about: string;
}

export const subjectsRefusal = (by: Role, kept: Subject[], read: Subject[], to: SubjectDraft[]): string | null =>
  kotlin.subjectsRefusal(by, JSON.stringify(kept), JSON.stringify(read), JSON.stringify(to)) ?? null;
export const subjectsAsKept = (to: SubjectDraft[]): SubjectDraft[] => JSON.parse(kotlin.subjectsAsKept(JSON.stringify(to)));
export const announcementRefusal = (by: Role, text: string, shown: boolean): string | null =>
  kotlin.announcementRefusal(by, text, shown) ?? null;
export const announcementAsKept = (text: string): string => kotlin.announcementAsKept(text);

/** The announcement line as it was last sent to the phones: its words then, and when. */
export interface ToldLine {
  text: string;
  at: number;
}

export const tellingRefusal = (
  by: Role,
  kept: { text: string; shown: boolean },
  read: string,
  last: ToldLine | null,
  now: number,
): string | null => kotlin.tellingRefusal(by, kept.text, kept.shown, read, last?.text ?? null, last?.at ?? 0, now) ?? null;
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

/** A live as the schedule keeps it: what its card is drawn from. */
export interface RuledLive extends Plan {
  id: string;
  at: number | null;
  reciter: string;
  phase: string;
  asOf: number;
  openedAt: number;
  beganAt: number | null;
  revision: number;
  endReason: string | null;
  listeners: number;
}

/** What must be told, by the audience's and the notice's names in the rules, with what the notice says. */
export interface LiveTell {
  to: string;
  what: string;
  /** Of "OnlyTo": whom. */
  who?: string;
  /** The person the notice names, if it names one. */
  person?: string;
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

export const replanLive = (live: RuledLive, by: Holder, plan: Plan | null, at: number | null, now: number): LiveAnswer =>
  JSON.parse(
    kotlin.replanLive(JSON.stringify(live), by.id, by.role, plan === null ? undefined : JSON.stringify(plan), at ?? undefined, now),
  );

export const reminderRefusal = (by: Role, phase: string | null, on: boolean): string | null =>
  kotlin.reminderRefusal(by, phase ?? undefined, on) ?? null;
export const voiceRefusal = (live: object, by: Holder, phone: string): string | null =>
  kotlin.voiceRefusal(JSON.stringify(live), by.id, by.role, phone) ?? null;
export const isReciter = (live: object, by: Holder): boolean => kotlin.isReciter(JSON.stringify(live), by.id, by.role);

// A live that runs (`firebase/rules`, `OnAir.kt`).

/** The phases a live runs in: it is on air, and has a room of the voice server's. */
export const RUNNING: readonly string[] = ["Reciting", "Break", "ReciterAway"];

/** A live whole, as `:core:live` itself writes it (`crossing`). Only what the functions look at is named here. */
export interface WholeLive {
  id: string;
  reciter: string;
  reciterHolds: boolean;
  phase: string;
  /** Grows with every change: the rules' revision. */
  number: number;
  asOf: number;
  endedAt: number | null;
  endReason: string | null;
  /** The question subjects it began with, by their ids. */
  subjects: string[];
  people: Record<string, { role: Role; phones: Record<string, { way: string; since: number; lostAt: number | null; lost: boolean }> }>;
  /** Where the recitation is, as the rules keep it; null until a person put it or it was heard. */
  place: { ayah: { surah: number; ayah: number }; by: string | null; at: number } | null;
  /** How many times a person has put it. A live that began before it was counted has none. */
  placeCount?: number;
  stage: { person: string; phone: string; micOpen: boolean }[];
  hands: { person: string }[];
  removed: string[];
  /** Its messages, and when each person wrote lately, are kept apart (`chat.ts`) and put in where a rule needs them. */
  chat: { messages: RuledMessage[]; stopped: string[]; reportedPeople: Record<string, unknown>; lately?: Record<string, number[]> };
}

/** A phone the service has not heard from, and the last moment it did. */
export interface Silent {
  person: string;
  phone: string;
  at: number;
}

/** Something the voice server must do about one person, in the words of an order (`orders.ts`). */
export interface VoiceNeed {
  kind: "GiveLeave" | "TakeLeave" | "Mute" | "Remove";
  person: string;
}

/** A live after something was asked of it, or happened to it. */
export interface MovedLive {
  /** The rules said no, and why. The live is then as the time of the request had left it. */
  refused?: string;
  live: WholeLive;
  tell: LiveTell[];
  /** What the voice server is owed for what time alone did, and who holds its leave to speak after it. */
  owed: VoiceNeed[];
  held: string[];
  /** Of a request: what must be done before it is granted, and who holds the leave then. */
  needs?: VoiceNeed[];
  holders?: string[];
  room: "MakeRoom" | "CloseRoom" | null;
}

/** The rules' own numbers the service waits by, in milliseconds. */
export const ON_AIR = JSON.parse(kotlin.onAirNumbers()) as { reciterAwayAfter: number; connectionGivesUpAfter: number };

export const isAsk = (what: object): boolean => kotlin.isAsk(JSON.stringify(what));

/** A live that has not begun, as the schedule keeps it, whole. */
/** [subjects]: the question subjects as an owner has them now, by their ids. The live keeps them once it begins. */
export const wholeLive = (plan: RuledLive, subjects: string[]): WholeLive =>
  JSON.parse(kotlin.wholeLive(JSON.stringify(plan), subjects));

/** The schedule's record of a live, which its card is drawn from. */
export const planOfLive = (live: WholeLive): RuledLive => JSON.parse(kotlin.planOfLive(JSON.stringify(live)));

export const onAirAt = (live: WholeLive, holders: string[], silent: Silent[], now: number): MovedLive =>
  JSON.parse(kotlin.onAirAt(JSON.stringify(live), holders, JSON.stringify(silent), now));

export const onAirAsk = (
  live: WholeLive,
  holders: string[],
  silent: Silent[],
  by: Holder,
  phone: string,
  what: object,
  now: number,
): MovedLive =>
  JSON.parse(
    kotlin.onAirAsk(JSON.stringify(live), holders, JSON.stringify(silent), by.id, by.role, phone, JSON.stringify(what), now),
  );

/**
 * The Mac that hears the reciter took [ayah] (`67:6`) for his place, standing on [count] places put by a person; or,
 * with null, asks only how the live stands.
 */
export const onAirHeard = (live: WholeLive, holders: string[], silent: Silent[], count: number, ayah: string | null, now: number): MovedLive =>
  JSON.parse(kotlin.onAirHeard(JSON.stringify(live), holders, JSON.stringify(silent), count, ayah, now));

/** What the reciter of a live carries in its room for the place, in the words of `:core:live` (`PlaceWords.kt`). */
export const placeWords = (live: WholeLive): Record<"portion" | "set", string> => JSON.parse(kotlin.placeWords(JSON.stringify(live)));

/** The ayah a listener is shown and its count, which alone move without the live's number. */
export const placeShown = (live: WholeLive): { place: { surah: number; ayah: number } | null; placeCount: number } =>
  JSON.parse(kotlin.placeShown(JSON.stringify(live)));

export const onAirRole = (live: WholeLive, holders: string[], silent: Silent[], person: string, role: Role, now: number): MovedLive =>
  JSON.parse(kotlin.onAirRole(JSON.stringify(live), holders, JSON.stringify(silent), person, role, now));

export const onAirForget = (live: WholeLive, holders: string[], silent: Silent[], person: string, now: number): MovedLive =>
  JSON.parse(kotlin.onAirForget(JSON.stringify(live), holders, JSON.stringify(silent), person, now));

/** What one person is sent of a live on one phone, everyone it names, and what of [told] they hear. */
export const onAirSeen = (
  live: WholeLive,
  by: Holder,
  phone: string,
  blocked: string[],
  told: LiveTell[],
  now: number,
): { view: Record<string, unknown>; named: string[]; told: LiveTell[] } =>
  JSON.parse(kotlin.onAirSeen(JSON.stringify(live), by.id, by.role, phone, blocked, JSON.stringify(told), now));
