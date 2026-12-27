import type { DocumentSnapshot } from "firebase-admin/firestore";
import type * as rules from "./rules.js";

/**
 * The question subjects a house begins with, until an owner sets them (O7). The board draws four; the fourth,
 * «تأويل» («المراد بالآية»), is left for the owner to add or not: whether a subject of that name sits with "the
 * Quran is the only source" is his to say (the map of stage 5, point 26).
 */
export const SUBJECTS_AT_FIRST: rules.Subject[] = [
  { id: "words", name: "شرح كلمات", about: "معنى كلمة في الآية" },
  { id: "related", name: "آيات متصلة", about: "آيات أخرى في معناها" },
  { id: "recitation", name: "التلاوة", about: "نطق أو وقف" },
];

/** The question subjects in `house/subjects`, or those a house begins with. */
export const subjectsKept = (kept: DocumentSnapshot): rules.Subject[] =>
  (kept.get("list") as rules.Subject[] | undefined) ?? SUBJECTS_AT_FIRST;
