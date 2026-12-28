/**
 * The portion the reciter announced, as the person at the Mac types it into the window. The room does not say it, and
 * held to it the rules follow nothing he quotes from elsewhere, which without it moves the place
 * (docs/research/verse-tracking.md, "The first request, as built").
 */

/** What a portion is read by, from the verse data: each surah's name and length, and where each quarter of a hizb begins. */
export interface Mushaf {
  surahs: { name: string; ayahs: number }[];
  quarters: { surah: number; ayah: number }[];
}

/** Its first and its last ayah: surah, ayah, surah, ayah. Empty for the whole Quran. */
export type Span = [] | [number, number, number, number];

const QUARTERS_IN_A_HIZB = 4;
const HIZBS_IN_A_JUZ = 2;

/** One spelling for what is typed in several: the digits, the letters a keyboard gives in more than one shape, the case. */
const plain = (typed: string): string =>
  typed
    .replace(/[٠-٩]/g, (digit) => String(digit.charCodeAt(0) - 0x0660))
    .replace(/[أإآٱ]/g, "ا")
    .replace(/ة/g, "ه")
    .replace(/ى/g, "ي")
    .replace(/[ً-ْٰ]/g, "")
    .replace(/[–—]/g, "-")
    .replace(/\s+/g, " ")
    .trim()
    .toLowerCase();

/** [typed] as a portion of [mushaf], or null when it is none. */
export function portionOf(typed: string, mushaf: Mushaf): Span | null {
  const said = plain(typed);
  if (/^(all|القران|القران كله)$/.test(said)) return [];
  const { surahs, quarters } = mushaf;
  const whole = (number: number): Span | null => (surahs[number - 1] === undefined ? null : [number, 1, number, surahs[number - 1].ayahs]);

  const part = /^(juz|hizb|الجزء|جزء|الحزب|حزب) ?(\d{1,2})$/.exec(said);
  if (part !== null) {
    const inOne = /^(juz|الجزء|جزء)$/.test(part[1]) ? QUARTERS_IN_A_HIZB * HIZBS_IN_A_JUZ : QUARTERS_IN_A_HIZB;
    const first = quarters[(Number(part[2]) - 1) * inOne];
    if (first === undefined) return null;
    return [first.surah, first.ayah, ...before(quarters[Number(part[2]) * inOne], surahs)];
  }

  const named = said.replace(/^(surah|سوره) /, "");
  const byName = surahs.findIndex(({ name }) => plain(name) === named);
  if (byName >= 0) return whole(byName + 1);
  if (/^\d{1,3}$/.test(named)) return whole(Number(named));

  // From ayah to ayah: 67:1-67:15, or 67:1-15.
  const range = /^(\d{1,3}):(\d{1,3}) ?- ?(?:(\d{1,3}):)?(\d{1,3})$/.exec(named);
  if (range === null) return null;
  const [from, first, to, last] = [range[1], range[2], range[3] ?? range[1], range[4]].map(Number);
  const there = (surah: number, ayah: number): boolean => ayah >= 1 && ayah <= (surahs[surah - 1]?.ayahs ?? 0);
  const inOrder = from < to || (from === to && first <= last);
  return there(from, first) && there(to, last) && inOrder ? [from, first, to, last] : null;
}

/** The ayah before [next], or the Quran's last when there is no next. */
function before(next: { surah: number; ayah: number } | undefined, surahs: Mushaf["surahs"]): [number, number] {
  if (next === undefined) return [surahs.length, surahs[surahs.length - 1].ayahs];
  if (next.ayah > 1) return [next.surah, next.ayah - 1];
  return [next.surah - 1, surahs[next.surah - 2].ayahs];
}
