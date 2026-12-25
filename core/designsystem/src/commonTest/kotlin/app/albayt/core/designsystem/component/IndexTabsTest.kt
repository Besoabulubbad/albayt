package app.albayt.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How the index's tabs share the screen's width (the board's `.qtabs`): equal parts, unless a tab's word is wider
 * than its part, which then takes what the word needs so that it is never broken in two.
 */
class IndexTabsTest {

    @Test
    fun tabs_whose_words_fit_are_equal_parts() {
        assertEquals(listOf(390, 390, 390), tabParts(listOf(120, 150, 380), width = 1170))
        assertEquals(listOf(585, 585), tabParts(listOf(120, 150), width = 1170))
        assertEquals(listOf(100), tabParts(listOf(40), width = 100))
    }

    @Test
    fun what_does_not_divide_evenly_goes_to_the_first_tabs() {
        assertEquals(listOf(34, 33, 33), tabParts(listOf(10, 10, 10), width = 100))
    }

    @Test
    fun a_word_wider_than_its_equal_part_takes_what_it_needs_and_the_others_share_the_rest() {
        // Three tabs on a narrow phone at large text: the third word needs more than a third.
        assertEquals(listOf(280, 280, 400), tabParts(listOf(200, 240, 400), width = 960))
        // With the widest given its room, the next may be wider than an equal share of the rest: it takes its own.
        assertEquals(listOf(190, 370, 400), tabParts(listOf(150, 370, 400), width = 960))
    }

    @Test
    fun the_parts_always_fill_the_width() {
        val cases = listOf(
            listOf(200, 240, 400) to 960,
            listOf(150, 370, 400) to 960,
            listOf(300, 330, 330) to 960,
            listOf(500, 500, 500) to 960,
            listOf(7, 11, 13) to 100,
        )
        cases.forEach { (needs, width) ->
            val parts = tabParts(needs, width)
            assertEquals(width, parts.sum(), "$needs in $width: $parts")
            assertTrue(parts.all { it > 0 }, "$needs in $width: $parts")
        }
    }

    @Test
    fun words_wider_than_the_screen_together_share_it_by_what_each_needs() {
        // Nothing fits: the words will wrap inside their parts, the longest in the widest part.
        assertEquals(listOf(320, 320, 320), tabParts(listOf(500, 500, 500), width = 960))
        assertEquals(listOf(192, 288, 480), tabParts(listOf(400, 600, 1000), width = 960))
    }

    @Test
    fun no_tabs_take_no_room() {
        assertEquals(emptyList(), tabParts(emptyList(), width = 960))
    }
}
