package app.albayt.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NoteWordsTest {

    @Test
    fun the_field_keeps_at_most_two_thousand_characters_and_never_half_of_one() {
        assertEquals(2_000, NoteWords.MAX_LENGTH)
        assertEquals("م".repeat(2_000), NoteWords.typed("م".repeat(2_500)))
        assertEquals("قصيرة", NoteWords.typed("قصيرة"))
        // Counted as a collection's name is: a character written as two is not cut in its middle.
        val two = "🌙"
        assertEquals("م".repeat(1_999), NoteWords.typed("م".repeat(1_999) + two))
        assertEquals("م".repeat(1_998) + two, NoteWords.typed("م".repeat(1_998) + two + "م"))
    }

    @Test
    fun a_note_is_kept_without_the_empty_lines_at_its_ends_and_as_typed_between_them() {
        assertEquals("أول\n\n  ثانٍ", NoteWords.kept("\n \n\t\nأول\n\n  ثانٍ  \n\n   \n"))
        assertEquals("  يبدأ بمسافة", NoteWords.kept("  يبدأ بمسافة"), "the first line's own spaces are the person's")
        assertEquals("سطر\nوسطر", NoteWords.kept("سطر\r\nوسطر\r\n"), "a line's end is kept as one kind")
        assertEquals("كلمة", NoteWords.kept("كلمة"))
    }

    @Test
    fun a_note_in_which_nothing_shows_is_no_note() {
        assertNull(NoteWords.kept(""))
        assertNull(NoteWords.kept("  \n\n \t "))
        // The marks that only turn the direction of writing, or join letters, draw nothing by themselves.
        assertNull(NoteWords.kept("‏\n‌‍"))
        assertEquals("ـ", NoteWords.kept("\nـ\n"), "one character that shows is enough")
    }

    @Test
    fun what_is_kept_is_never_longer_than_a_note_may_be() {
        val long = "\n" + "كلمة ".repeat(600)
        val kept = NoteWords.kept(long)
        assertTrue(kept != null && kept.length <= NoteWords.MAX_LENGTH)
    }

    @Test
    fun a_note_s_first_line_is_the_first_in_which_something_shows() {
        assertEquals("السطر الأول", NoteWords.firstLine("السطر الأول\nوالثاني"))
        assertEquals("بعد فراغ", NoteWords.firstLine("\n   \n  بعد فراغ  \nثم"))
        assertEquals("", NoteWords.firstLine(""))
    }

    @Test
    fun a_long_first_line_is_cut_at_the_end_of_a_word_with_an_ellipsis() {
        val line = "كلمة ".repeat(60).trim()
        val first = NoteWords.firstLine(line)
        assertTrue(first.endsWith("كلمة…"), first)
        assertTrue(first.length <= NoteWords.LINE_LENGTH + 1)
        // One word longer than the line is cut where the line ends: there is no word's end to cut at.
        val word = "م".repeat(300)
        assertEquals("م".repeat(NoteWords.LINE_LENGTH) + "…", NoteWords.firstLine(word))
        // A line that fits is as it is.
        assertEquals("م".repeat(NoteWords.LINE_LENGTH), NoteWords.firstLine("م".repeat(NoteWords.LINE_LENGTH)))
    }
}
