/** What the following needs of the Quran, from the verse data the app is built with: counts, names, and what reads the same. */
import { DatabaseSync } from "node:sqlite";
import { Follow, readAlike } from "../../tracking/albayt-tracking.mjs";
import type { Mushaf } from "./portion.ts";

export interface Quran extends Mushaf {
  /** How many words each ayah has, in the Mushaf's order. */
  words: number[];
  /** The app's own rules over what an engine reports of one live, from the moment [at]; [runs]: with a run of words too. */
  follow: (runs: boolean, at: number) => Follow;
}

export function quranIn(file: string): Quran {
  const data = new DatabaseSync(file, { readOnly: true });
  const surahs = data.prepare("SELECT name, ayahs FROM surah ORDER BY number").all() as Mushaf["surahs"];
  const counts = data.prepare("SELECT SUM(is_end = 0) AS words FROM word GROUP BY surah, ayah ORDER BY surah, ayah").all() as { words: number }[];
  const texts = data.prepare("SELECT text FROM word WHERE is_end = 0 ORDER BY surah, ayah, position").all() as { text: string }[];
  const quarters = data.prepare("SELECT surah, ayah FROM quarter ORDER BY number").all() as Mushaf["quarters"];
  data.close();
  const words = counts.map((ayah) => ayah.words);
  const alike = readAlike(texts.map(({ text }) => text));
  const ayahs = surahs.map((surah) => surah.ayahs);
  return { surahs, quarters, words, follow: (runs, at) => new Follow(ayahs, words, alike, runs, at) };
}
