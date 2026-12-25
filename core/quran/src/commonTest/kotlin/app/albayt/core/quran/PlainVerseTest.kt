package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.WordRange
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [PlainVerse] over the real data, all 6,236 verses (ADR 0050): hiding the marks takes marks away and nothing else,
 * and a verse shown as ordinary text is the whole verse, with the search's ranges on the very words they name.
 */
class PlainVerseTest : PlatformTest() {

    private val reader by lazy { SqlQuranReader(QuranDatabaseProvider(newTestStorage()), TestDispatcherProvider()) }

    @Test
    fun hiding_the_marks_removes_marks_only_in_every_verse() = runAppTest {
        val problems = mutableListOf<String>()
        val removed = mutableSetOf<Char>()
        val basmala = basmala()
        val bareBasmala = basmala.map(PlainVerse::withoutMarks)
        val ayahs = everyAyah { ayah ->
            val source = ayah.tanzilText
            val bare = PlainVerse.withoutMarks(source)
            if (bare.any { it.category == CharCategory.NON_SPACING_MARK }) problems += "${ayah.key}: a mark is left"
            // A pure filter: what is left is the source's own characters in the source's order, and every character
            // taken out is one of the marks named.
            var next = 0
            for (c in source) {
                if (next < bare.length && bare[next] == c) {
                    next++
                } else if (c in HIDDEN) {
                    removed += c
                } else {
                    problems += "${ayah.key}: «$c» (${c.code.toString(HEX)}) was taken out or moved"
                }
            }
            if (next != bare.length) problems += "${ayah.key}: something was added"
            if (source.count { it == ' ' } != bare.count { it == ' ' }) problems += "${ayah.key}: a space changed"
            // The search counts the same words in both, so its ranges name the same words.
            val words = QuranText.words(ayah.key, source, basmala)
            val bareWords = QuranText.words(ayah.key, bare, bareBasmala)
            if (words.size != bareWords.size) {
                problems += "${ayah.key}: ${words.size} words with marks, ${bareWords.size} without"
            } else if (words.map(PlainVerse::withoutMarks) != bareWords) {
                problems += "${ayah.key}: a word is another word without its marks"
            }
        }
        assertTrue(problems.isEmpty(), problems.take(LISTED).joinToString("\n"))
        assertEquals(TOTAL_AYAHS, ayahs)
        // Every kind of mark the text has was met, and no other character was ever taken out.
        assertEquals(MARKS_IN_THE_TEXT, removed.map { it.code }.sorted())
    }

    @Test
    fun a_verse_shown_as_text_is_whole_and_its_words_are_the_ones_the_search_counts() = runAppTest {
        val problems = mutableListOf<String>()
        val basmala = basmala()
        var pauses = 0
        var withoutBasmala = 0
        val ayahs = everyAyah { ayah ->
            val counted = QuranText.words(ayah.key, ayah.tanzilText, basmala)
            val whole = WordRange(ayah.key, 1, counted.size)
            val text = PlainVerse.of(ayah.key, ayah.tanzilText, basmala, listOf(whole))
            val tokens = ayah.tanzilText.split(' ')
            // Nothing is cut: the verse is the data's own tokens, less only the basmala before a surah's first ayah.
            val dropped = tokens.size - text.words.size
            if (dropped != 0) {
                withoutBasmala++
                // Its letters are the basmala's: the file marks it otherwise before two surahs (95 and 97).
                val left = tokens.take(dropped).map(PlainVerse::withoutMarks)
                val isBasmala = ayah.key.ayah == 1 && left == basmala.map(PlainVerse::withoutMarks)
                if (!isBasmala || tokens.drop(dropped) != text.words) {
                    problems += "${ayah.key}: more than the basmala is left out"
                }
            } else if (tokens != text.words) {
                problems += "${ayah.key}: the words are not the data's"
            }
            // The words lit by a range over the whole ayah are exactly the search's words, in order.
            if (text.lit.sorted().map { text.words[it] } != counted) problems += "${ayah.key}: the lit words differ"
            pauses += text.words.size - text.lit.size
            // With the marks hidden: the same words, each less its marks, and the same ones lit.
            val bare = text.withoutMarks()
            if (bare.words != counted.map(PlainVerse::withoutMarks) || bare.lit != bare.words.indices.toSet()) {
                problems += "${ayah.key}: hiding the marks changed the words or what is lit"
            }
            // One range of one word lights that word, and no other, in both.
            val middle = (counted.size + 1) / 2
            val one = PlainVerse.of(ayah.key, ayah.tanzilText, basmala, listOf(WordRange(ayah.key, middle, middle)))
            val lit = one.lit.single()
            if (one.words[lit] != counted[middle - 1]) problems += "${ayah.key}: word $middle is lit elsewhere"
            if (one.withoutMarks().lit != setOf(middle - 1)) problems += "${ayah.key}: word $middle, marks hidden"
        }
        assertTrue(problems.isEmpty(), problems.take(LISTED).joinToString("\n"))
        assertEquals(TOTAL_AYAHS, ayahs)
        // 112 surahs open with the basmala's line: all but al-Fatiha, whose first ayah it is, and at-Tawba.
        assertEquals(SURAHS_WITH_A_BASMALA_LINE, withoutBasmala)
        assertEquals(PAUSE_MARKS, pauses)
    }

    @Test
    fun the_marks_hidden_are_the_ones_named_and_no_letter() {
        assertEquals("الرحمـن الرحيم", PlainVerse.withoutMarks("الرَّحْمَـٰنِ الرَّحِيمِ"))
        // Hamza seats, the forms of alif, taa marbuta and alif maqsura stay as written.
        assertEquals("أإآؤئء ة ى", PlainVerse.withoutMarks("أإآؤئء ة ى"))
        assertEquals("هدى  للمتقين", PlainVerse.withoutMarks("هُدًى ۛ لِلْمُتَّقِينَ"))
    }

    private suspend fun basmala(): List<String> =
        (reader.ayah(AyahKey(1, 1)) as AppResult.Success).value.tanzilText.split(' ')

    /** Every ayah of the Quran, in order; how many there were. */
    private suspend fun everyAyah(each: (Ayah) -> Unit): Int {
        var ayahs = 0
        for (surah in 1..AyahKey.SURAH_COUNT) {
            var number = 1
            while (true) {
                each((reader.ayah(AyahKey(surah, number)) as? AppResult.Success)?.value ?: break)
                ayahs++
                number++
            }
        }
        return ayahs
    }

    private companion object {
        const val TOTAL_AYAHS = 6236
        const val SURAHS_WITH_A_BASMALA_LINE = 112
        const val LISTED = 20
        const val HEX = 16

        /** What may be hidden: U+064B to U+0652, U+0670, U+06D6 to U+06ED. */
        val HIDDEN: Set<Char> = (('ً'..'ْ') + 'ٰ' + ('ۖ'..'ۭ')).toSet()

        /**
         * The marks the Tanzil simple text holds, each met at least once: the eight vowel marks, the dagger alif,
         * seven pause marks, and the signs of a hizb's quarter (U+06DE) and of a sajda (U+06E9).
         */
        val MARKS_IN_THE_TEXT: List<Int> =
            (0x064B..0x0652) + 0x0670 + (0x06D6..0x06DC) + 0x06DE + 0x06E9

        /** The tokens of the text that are a mark alone, counted from the source file. */
        const val PAUSE_MARKS = 4578
    }
}
