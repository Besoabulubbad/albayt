package app.albayt.core.model

/** An ayah's address: surah 1–114 and its ayah number, written `2:255`. */
data class AyahKey(val surah: Int, val ayah: Int) {
    init {
        require(surah in 1..SURAH_COUNT) { "Surah $surah is not 1..$SURAH_COUNT" }
        require(ayah >= 1) { "Ayah $ayah is not positive" }
    }

    override fun toString(): String = "$surah:$ayah"

    /** The Mushaf's order: `a < b` when [a] comes before [b]. */
    operator fun compareTo(other: AyahKey): Int = compareValuesBy(this, other, AyahKey::surah, AyahKey::ayah)

    companion object {
        const val SURAH_COUNT = 114
    }
}

/**
 * One word of the printed Mushaf as the layout places it. [glyph] is its code in the exact page font (ADR 0013);
 * [text] is the same word as Unicode Uthmani text, for the Digital Khatt fallback, copying and screen readers. The
 * ayah-end marker is a word too, with [isAyahEnd].
 */
data class QuranWord(
    val id: Int,
    val ayah: AyahKey,
    val position: Int,
    val glyph: String,
    val text: String,
    val isAyahEnd: Boolean,
)

/** A line of a Mushaf page, numbered from 1 at the top. */
sealed interface MushafLine {
    val number: Int

    data class SurahTitle(override val number: Int, val surah: Int) : MushafLine
    data class Basmala(override val number: Int) : MushafLine
    data class Words(override val number: Int, val centered: Boolean, val words: List<QuranWord>) : MushafLine
}

/** A page of مصحف المدينة, the 1405H print (ADR 0033): 15 lines, 8 on pages 1 and 2. */
data class MushafPage(val number: Int, val lines: List<MushafLine>) {
    companion object {
        const val COUNT = 604

        /** Pages 1 and 2, الفاتحة and the start of البقرة, are printed inside an illuminated frame. */
        const val FRAMED = 2
    }
}

/**
 * An ayah: its page, its words in order (the last is the ayah-end marker) and the Tanzil simple text, exactly as
 * shipped. [tanzilText] is for matching and search; it is not normalised (the first ayah of most surahs starts with
 * the basmala) and is never shown as is.
 */
data class Ayah(val key: AyahKey, val page: Int, val words: List<QuranWord>, val tanzilText: String)

/**
 * Words [first]..[last] (1-based, inclusive) of an ayah, counted in the Tanzil text without pause marks or the
 * leading basmala. A quote is a placed range: the app shows the shipped words in it, with its full verse
 * (docs/guides/copy-and-accessibility.md §1).
 */
data class WordRange(val key: AyahKey, val first: Int, val last: Int) {
    init {
        require(first in 1..last) { "Bad range $first..$last in $key" }
    }
}

/**
 * The font a Mushaf page is drawn with (ADR 0013, 0016): the exact printed page when its font is on the device,
 * otherwise Digital Khatt, which draws the same words from their Unicode text.
 */
sealed interface PageFont {
    /** The page's own font: a TTF file on Android ([file]), the font's bytes on iOS ([bytes]). */
    class Exact(val page: Int, val file: String? = null, val bytes: ByteArray? = null) : PageFont {
        init {
            require(file != null || bytes != null) { "An exact page font needs a file or bytes" }
        }
    }

    /** Digital Khatt, bundled; shown with the quiet note that the exact page is on its way. */
    data object Fallback : PageFont
}

/**
 * The form Quran text has outside the Mushaf's page, as the person chose in الإعدادات under «عرض الآيات وأسماء
 * السور» (owner, 24 December 2026; ADR 0050). One choice rules a verse in a list of verses to look through (the
 * search's results first; a collection's verses, a root's places and similar verses when they are built) and a
 * surah's name wherever the app names one outside the page.
 * - [Printed], «رسم المصحف», what the app starts with: a verse's words as their page prints them, a surah's name
 *   in the Mushaf's own hand.
 * - [Marked], «نص مشكول»: a verse's ordinary text as the data holds it, marks and all; a surah's name in ordinary
 *   letters.
 * - [Bare], «نص بلا تشكيل»: the same text with its vowel marks hidden; a surah's name as in [Marked].
 *
 * The Mushaf's page, the band at a surah's head on it, and a verse shown by itself are always as printed (ADR 0036).
 */
enum class TextForm { Printed, Marked, Bare }

/**
 * The surah names in calligraphy (Quran Foundation, downloaded with the page fonts, ADR 0013): a TTF file on Android
 * ([file]), the WOFF bytes on iOS ([bytes]). Draw a name with [glyph] and the word «سورة» with [SURAH_WORD].
 */
class SurahNameFont(val file: String? = null, val bytes: ByteArray? = null) {
    init {
        require(file != null || bytes != null) { "A surah-name font needs a file or bytes" }
    }

    companion object {
        /** «سورة» in the font. */
        const val SURAH_WORD: String = "\uE000"

        /** Surah [number]'s name, keyed by its number read as hex digits (5 → U+E005, 10 → U+E010). */
        fun glyph(number: Int): String {
            require(number in 1..SURAH_COUNT) { "Surah $number is not 1..$SURAH_COUNT" }
            return (SURAH_WORD.first().code + number.toString().toInt(HEX)).toChar().toString()
        }

        private const val SURAH_COUNT = 114
        private const val HEX = 16
    }
}

/**
 * What to draw for this word in [font]: its glyph code in the page's own font, or its Unicode text. Only for drawing:
 * a code is never what is read, copied or given to a screen reader, which is always [QuranWord.text]. The design
 * system keeps the two together (`printed`).
 */
fun QuranWord.drawnWith(font: PageFont): String = if (font is PageFont.Exact) glyph else text

/** Where a surah was revealed (Tanzil metadata). */
enum class RevelationPlace { Meccan, Medinan }

/** A surah: its Arabic name, length, place and order of revelation (Tanzil, CC BY 3.0), and its first page. */
data class Surah(
    val number: Int,
    val name: String,
    val ayahCount: Int,
    val place: RevelationPlace,
    val revelationOrder: Int,
    val firstPage: Int,
)

/**
 * Where an ayah sits in the Mushaf's divisions. [quarter] is 1–4 within the [hizb]. [sajda] says the printed Mushaf
 * marks a prostration here; whether it is obligatory is a ruling, not the text, and is not given
 * (docs/guides/copy-and-accessibility.md §1).
 */
data class AyahPosition(
    val key: AyahKey,
    val page: Int,
    val juz: Int,
    val hizb: Int,
    val quarter: Int,
    val sajda: Boolean,
)

/**
 * A phrase this ayah shares with other ayahs (ADR 0012, S4): at least four consecutive words, found from the text
 * alone. [here] is where it is in this ayah; [elsewhere] every other place it appears, in Mushaf order.
 */
data class SharedPhrase(val here: WordRange, val elsewhere: List<WordRange>) {
    val words: Int get() = here.last - here.first + 1
}

/** Where the reader is in the Mushaf (docs/specs/screens.md §4). */
data class MushafPosition(val page: Int, val ayah: AyahKey)

/**
 * A word's morphology (QUL, ADR 0012), by its place in the Mushaf's word list ([position], 1-based). Any part may be
 * missing: particles have no root, some words no lemma.
 */
data class WordMorphology(val position: Int, val root: String?, val lemma: String?, val stem: String?)

/** «الجذر ورد n مرة في m آية»: how often a root occurs, and in how many ayahs. */
data class RootUsage(val root: String, val occurrences: Int, val ayahs: Int)

/** What a word study gathers occurrences by: its root, else its lemma, else its stem, else the word alone. */
enum class StudyBasis { Root, Lemma, Stem, Word }

/** One place the studied word's root (or lemma) occurs: placed for highlighting, with its form (lemma). */
data class WordOccurrence(val range: WordRange, val position: Int, val lemma: String?)

/** «حسب الصيغة»: the occurrences of one form (lemma). */
data class WordForm(val lemma: String?, val occurrences: List<WordOccurrence>)

/**
 * Word study (ADR 0012, S3; DESIGN «Word study»): the tapped word, its root, lemma and stem, and every occurrence of
 * its [basis] in Mushaf order («حسب المصحف») and grouped by form, largest first («حسب الصيغة»).
 */
data class WordStudy(
    val key: AyahKey,
    val position: Int,
    val text: String,
    val root: String?,
    val lemma: String?,
    val stem: String?,
    val basis: StudyBasis,
    val occurrences: List<WordOccurrence>,
    val forms: List<WordForm>,
) {
    /** «في m آية» */
    val ayahCount: Int get() = occurrences.map { it.range.key }.distinct().size
}

/** A root and how often it occurs (in a surah, for the overview). */
data class RootCount(val root: String, val occurrences: Int)

/** A door that quotes a surah: its ayahs from that surah, in order. Hidden doors are included with [visible] false. */
data class DoorInSurah(val doorId: String, val title: String, val visible: Boolean, val ayahs: List<AyahKey>)

/**
 * Surah overview (ADR 0012, S6): its facts, the pages and juz it spans, its most frequent roots, where the Mushaf
 * marks a sajda in it, and the doors that quote it.
 */
data class SurahOverview(
    val surah: Surah,
    val pages: IntRange,
    val juz: IntRange,
    val wordCount: Int,
    val topRoots: List<RootCount>,
    val sajdas: List<AyahKey>,
    val doors: List<DoorInSurah>,
)

/** A door that includes an ayah. Hidden doors are flagged; only visible ones are shown for now. */
data class DoorMention(val doorId: String, val title: String, val visible: Boolean)

/** A collection holding an ayah, with the reader's private note on it there (null when none). */
data class CollectionPlace(val collectionId: String, val name: String?, val isDefault: Boolean, val note: String?)

/**
 * The ayah study panel (ADR 0012, S5; «تدبّر» in the AyahSheet): the full ayah, where it sits, its words with their
 * roots, the phrases it shares, the doors that include it, and the reader's collections and notes on it.
 */
data class AyahStudy(
    val ayah: Ayah,
    val surah: Surah,
    val position: AyahPosition,
    val words: List<WordMorphology>,
    val phrases: List<SharedPhrase>,
    val doors: List<DoorMention>,
    val collections: List<CollectionPlace>,
)
