package app.albayt.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CollectionNamesTest {

    @Test
    fun a_name_is_kept_without_the_spaces_around_it_and_with_one_space_between_its_words() {
        assertEquals("آيات الدعاء", CollectionNames.kept("  آيات \t  الدعاء\n"))
        assertEquals("الصبر", CollectionNames.kept("الصبر"))
    }

    @Test
    fun a_name_in_which_nothing_shows_is_no_name() {
        assertNull(CollectionNames.kept(""))
        assertNull(CollectionNames.kept("   "))
        // The marks that only turn the direction of writing, or join letters, draw nothing by themselves.
        assertNull(CollectionNames.kept("‏ ‌‍"))
        assertEquals("ـ", CollectionNames.kept("ـ"), "one character that shows is enough")
    }

    @Test
    fun the_field_keeps_at_most_forty_characters_and_never_half_of_one() {
        assertEquals(40, CollectionNames.MAX_LENGTH)
        assertEquals("م".repeat(40), CollectionNames.typed("م".repeat(41)))
        assertEquals("قصير", CollectionNames.typed("قصير"))
        // A character written as two (outside the first plane) is not cut in its middle.
        val two = "🌙"
        assertEquals("م".repeat(39), CollectionNames.typed("م".repeat(39) + two))
        assertEquals("م".repeat(38) + two, CollectionNames.typed("م".repeat(38) + two + "م"))
    }

    @Test
    fun two_names_are_one_when_they_are_kept_the_same() {
        assertTrue(CollectionNames.same("الصبر", "  الصبر "))
        assertTrue(CollectionNames.same("آيات  الدعاء", "آيات الدعاء"))
        assertTrue(CollectionNames.same("Sabr", "sabr"))
        assertFalse(CollectionNames.same("الصبر", "الشكر"))
        assertFalse(CollectionNames.same("", ""), "no name is not a name that is taken")
    }
}
