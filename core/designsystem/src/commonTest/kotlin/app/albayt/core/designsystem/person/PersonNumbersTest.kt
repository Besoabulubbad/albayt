package app.albayt.core.designsystem.person

import app.albayt.core.designsystem.component.firstLetter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A picture's number, which is all an account keeps of it (ADR 0054), and the letter that stands in a circle while a
 * person has chosen no picture.
 */
class PersonNumbersTest {

    @Test
    fun every_number_from_1_to_36_is_a_picture_with_shapes_to_draw() {
        assertEquals(PICTURES, PersonPictures.COUNT)
        assertEquals(1..PICTURES, PersonPictures.numbers)
        PersonPictures.numbers.forEach { number ->
            assertTrue(PersonPictures.has(number), "number $number")
            val picture = assertNotNull(Picture.of(number), "number $number")
            assertEquals(number, picture.number)
            val drawing = assertNotNull(pictureDrawing(picture.id), "number $number, ${picture.id}, has no drawing")
            assertTrue(drawing.shapes.isNotEmpty(), "number $number, ${picture.id}, draws nothing")
        }
    }

    @Test
    fun a_number_outside_them_and_no_number_are_no_picture() {
        listOf(null, 0, -1, PICTURES + 1, Int.MAX_VALUE, Int.MIN_VALUE).forEach { number ->
            assertFalse(PersonPictures.has(number), "number $number")
            assertNull(Picture.of(number), "number $number")
        }
    }

    /**
     * The numbers as they were first given. An account keeps a number for good, so a line of this list is never
     * changed or moved: a new picture is added under the last.
     */
    @Test
    fun a_pictures_number_never_changes() {
        val given = listOf(
            "young-man", "young-man-curly", "young-man-glasses", "man", "father", "uncle", "sheikh", "grandfather",
            "young-woman", "young-woman-hijab", "young-woman-glasses", "woman-curly", "woman", "woman-hijab", "mother",
            "mother-hijab", "aunt", "niqab", "grandmother", "grandmother-hijab",
            "boy", "boy-curly", "girl", "girl-hijab",
            "rose", "jasmine", "olive", "palm", "wheat", "pomegranate", "apple", "grapes", "lemon", "tree", "mountain",
            "star",
        )
        assertEquals(given, Picture.entries.take(given.size).map { it.id })
        assertEquals(given.size, given.toSet().size)
        assertEquals(Picture.entries.size, Picture.entries.map { it.id }.toSet().size, "one number for a picture")
    }

    @Test
    fun every_picture_the_design_draws_has_a_number_and_every_group_a_name() {
        val drawn = pictureGroups.flatMap { it.pictures }
        assertEquals(
            drawn.toSet(),
            Picture.entries.map { it.id }.toSet(),
            "the design's pictures, and the numbered ones",
        )
        assertEquals(pictureGroups.map { it.id }, PictureSet.inOrder.map { it.id }, "the design's groups, in its order")
        assertEquals(drawn, PictureSet.inOrder.flatMap { set -> set.pictures.map { it.id } })
        assertEquals(listOf(8, 12, 4, 12), PictureSet.inOrder.map { it.pictures.size })
    }

    @Test
    fun the_letter_is_the_first_letter_of_the_name() {
        assertEquals("س", firstLetter("سلمى"))
        assertEquals("أ", firstLetter("أبو يوسف"))
        assertEquals("ع", firstLetter("عبد الله"))
        assertEquals("ي", firstLetter("  يوسف"))
        assertEquals("S", firstLetter("salma"), "a capital, where the script has one")
        assertEquals("É", firstLetter("émile"))
        assertEquals("٧", firstLetter("٧ نجوم"), "a digit stands as a letter does")
    }

    @Test
    fun what_is_not_a_letter_is_passed_over_and_a_mark_stays_on_its_letter() {
        assertEquals("ن", firstLetter("🌙 نور"), "a drawing before the name")
        assertEquals("ن", firstLetter("«نور»"))
        // An alef with a hamza written as a mark of its own stays one letter.
        assertEquals("أ", firstLetter("أحمد"))
        assertEquals("", firstLetter(""))
        assertEquals("", firstLetter("   "))
        assertEquals("", firstLetter("…"))
    }

    private companion object {
        const val PICTURES = 36
    }
}
