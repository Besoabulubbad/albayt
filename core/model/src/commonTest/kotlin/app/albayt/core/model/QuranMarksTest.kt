package app.albayt.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The signs a screen reader passes over in a word of the page (the design's answers, round 4, point 7). The words
 * here are made of letters and marks by their numbers and are no words of the Quran; what holds over the Quran's own
 * words is proven on the real data (`QuranReaderTest`, the reader's `ScreenReaderTest`).
 */
class QuranMarksTest {

    @Test
    fun a_word_with_none_of_the_signs_is_given_as_it_is() {
        assertSame(WORD, QuranMarks.spoken(WORD))
        assertFalse(QuranMarks.startsQuarter(WORD))
        assertFalse(QuranMarks.marksSajda(WORD))
    }

    @Test
    fun each_pause_mark_at_a_word_s_end_is_passed_over_and_nothing_else_of_the_word() {
        ('\u06D6'..'\u06DB').forEach { mark ->
            assertEquals(WORD, QuranMarks.spoken(WORD + mark), "U+" + mark.code.toString(HEX))
        }
        // Two of them on one word, as the print has it where a short pause meets a longer one.
        assertEquals(WORD, QuranMarks.spoken(WORD + SEEN + '\u06D7'))
    }

    @Test
    fun the_small_seen_is_a_pause_after_the_last_letter_and_of_the_word_over_a_letter_inside_it() {
        assertEquals(WORD, QuranMarks.spoken(WORD + SEEN))
        // After the joiner the data writes before it at three of its five places: only the seen is taken out.
        assertEquals(WORD + JOINER, QuranMarks.spoken(WORD + JOINER + SEEN))
        val inside = "$SAD$SEEN$DAMMA$TAA$DAMMA"
        assertEquals(inside, QuranMarks.spoken(inside), "it says how the letter under it is read")
        assertEquals(inside, QuranMarks.spoken(inside + '\u06D6'), "also beside a pause mark at the word's end")
    }

    @Test
    fun the_signs_of_a_quarter_and_of_a_prostration_are_known_and_not_read() {
        val opens = QuranMarks.QUARTER + WORD
        assertTrue(QuranMarks.startsQuarter(opens))
        assertEquals(WORD, QuranMarks.spoken(opens))
        val closes = WORD + QuranMarks.SAJDA
        assertTrue(QuranMarks.marksSajda(closes))
        assertEquals(WORD, QuranMarks.spoken(closes))
    }

    @Test
    fun the_marks_of_a_letter_s_reading_stay() {
        // The vowel marks, the dagger alif, the small waw and yeh, the round zero, the low meem: none is a pause.
        val kept = listOf('\u064E', '\u0651', '\u0670', '\u06E5', '\u06E6', '\u06DF', '\u06E2', '\u06ED')
        kept.forEach { mark ->
            val word = "$SAD$mark$TAA"
            assertEquals(word, QuranMarks.spoken(word + '\u06DA'), "U+" + mark.code.toString(HEX))
        }
    }

    private companion object {
        const val SAD = '\u0635'
        const val TAA = '\u0637'
        const val DAMMA = '\u064F'
        const val SEEN = '\u06DC'
        const val JOINER = '\u034F'
        const val HEX = 16

        /** A letter with a vowel mark and a letter with a sukun. */
        const val WORD = "$SAD\u064E$TAA\u0652"
    }
}
