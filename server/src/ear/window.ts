/**
 * What the window says of the recitation, in the words the app's own wheel says it (L3h). It names an ayah by its
 * surah and its number and never writes one: a verse has its printed shape, and a window of the Mac has none for it.
 *
 * Every line is Arabic from end to end, so that a window that sets a line's direction by its letters sets it whole.
 */

/** What `Follow.said` answers (`:server:rules`). */
export interface Shown {
  head: "Finding" | "Following" | "Unsure" | "Stopped" | "ByHand";
  ayah: [number, number] | null;
  confidence: number | null;
  maybe: [number, number][];
  /** The ayah heard from outside the portion he recites, which moves nothing. */
  outside: [number, number] | null;
}

/** The surahs' names from the verse data, in their order. */
export type Names = readonly string[];

const DIGITS = "٠١٢٣٤٥٦٧٨٩";
export const arabic = (written: string | number): string => String(written).replace(/[0-9]/g, (digit) => DIGITS[Number(digit)]);

const named = ([surah, ayah]: [number, number], names: Names): string => `${names[surah - 1]} ${arabic(ayah)}`;
const sure = (confidence: number): string => `ثقة ${arabic(Math.round(confidence * 100))}٪`;

/** The line for what is shown: the ayah, how sure the engine is, and what is held when it is not. */
export function lineOf(shown: Shown, names: Names): string {
  const { ayah, confidence, maybe, outside } = shown;
  const at = ayah === null ? null : named(ayah, names);
  switch (shown.head) {
    case "Following":
      return ["يتبع القارئ", at, confidence === null ? null : sure(confidence)].filter((part) => part !== null).join(" ، ");
    case "Unsure": {
      const heard = maybe.length > 0 ? `ربما ${maybe.map((one) => named(one, names)).join(" أو ")}` : null;
      const quoted = outside === null ? null : `سمعنا من خارج النطاق ${named(outside, names)}`;
      return ["نتأكد من الموضع", at === null ? "لا آية بعد" : `نبقى على ${at}`, heard, quoted].filter((part) => part !== null).join(" ، ");
    }
    case "Finding":
      return at === null ? "يستمع ليجد الموضع" : `يستمع ليجد الموضع ، آخر آية ${at}`;
    default:
      return at === null ? "التتبّع متوقف ، لا آية بعد" : `التتبّع متوقف ، آخر آية ${at}`;
  }
}

/** The line of a break: nobody is heard, and the ayah is held. */
export const breakLine = (shown: Shown, names: Names): string =>
  shown.ayah === null ? "استراحة ، لا نسمع أحدًا" : `استراحة ، لا نسمع أحدًا ، نبقى على ${named(shown.ayah, names)}`;

/** The line while the reciter is away. */
export const awayLine = (shown: Shown, names: Names): string =>
  shown.ayah === null ? "القارئ ليس في البث" : `القارئ ليس في البث ، نبقى على ${named(shown.ayah, names)}`;

/** Whether [now] says something else than [before], other than by how sure it is. */
export const differs = (before: Shown | null, now: Shown): boolean =>
  before === null ||
  before.head !== now.head ||
  (["ayah", "maybe", "outside"] as const).some((part) => String(before[part]) !== String(now[part]));

/** A moment of the clock on the wall, to the second. */
export const clock = (at: Date): string => arabic(at.toTimeString().slice(0, 8));
