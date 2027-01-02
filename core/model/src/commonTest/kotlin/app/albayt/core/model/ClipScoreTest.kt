package app.albayt.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ClipScoreTest {
    // Ayah 2 is said, then its second word again, then ayah 3.
    private val words = listOf(SaidWord(2, 1, 100), SaidWord(2, 2, 900), SaidWord(2, 2, 2_000), SaidWord(3, 1, 3_000))
    private val score = ClipScore(ClipRun(112, 2, 3), lengthMs = 4_000, words)

    @Test
    fun the_word_said_is_the_last_one_begun() {
        assertNull(score.at(0), "before the first is begun there is none")
        assertNull(score.at(99))
        assertEquals(words[0], score.at(100))
        assertEquals(words[0], score.at(899))
        assertEquals(words[1], score.at(900))
        assertEquals(words[2], score.at(2_500), "a word said again is said again")
        assertEquals(words[3], score.at(9_999), "the last one stays to the end")
    }

    @Test
    fun a_run_is_of_one_ayah_or_goes_forward() {
        assertEquals(AyahKey(2, 152), ClipRun(2, 152, 152).last)
        assertFailsWith<IllegalArgumentException> { ClipRun(2, 153, 152) }
        assertFailsWith<IllegalArgumentException> { ClipRun(2, 0, 3) }
    }
}
