package app.albayt.core.designsystem.component

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The rules for the shapes of screen (design answers, "Sizes"), as numbers: where the column leaves sides, and when
 * the main page takes its short form (the board's Z1).
 */
class ScreenShapesTest {

    @Test
    fun the_column_is_560_at_most_and_what_is_left_is_split_between_the_sides() {
        assertEquals(120.dp, columnSides(800.dp)) // a phone on its side, and the board's tablet
        assertEquals(0.dp, columnSides(560.dp))
        assertEquals(0.dp, columnSides(390.dp))
        assertEquals(0.dp, columnSides(320.dp))
    }

    @Test
    fun a_phone_on_its_side_puts_the_square_beside_the_rows() {
        assertTrue(besideTheRows(width = 800.dp, height = 360.dp)) // as Z1 is drawn
        assertTrue(besideTheRows(width = 560.dp, height = 336.dp)) // in its column, under the status bar
        assertTrue(besideTheRows(width = 560.dp, height = 479.dp))
    }

    @Test
    fun a_tall_screen_keeps_the_square_over_the_rows() {
        assertFalse(besideTheRows(width = 390.dp, height = 844.dp)) // a phone upright
        assertFalse(besideTheRows(width = 560.dp, height = 1140.dp)) // a tablet upright, in its column (Z6)
        assertFalse(besideTheRows(width = 560.dp, height = 480.dp)) // short is under 480
    }

    @Test
    fun a_short_room_too_narrow_for_the_rows_keeps_the_upright_layout_and_scrolls() {
        // Beside the 164 square and its 12, the rows keep at least what a 320 phone gives them.
        assertTrue(besideTheRows(width = 496.dp, height = 360.dp))
        assertFalse(besideTheRows(width = 495.dp, height = 360.dp))
        assertFalse(besideTheRows(width = 360.dp, height = 400.dp)) // a small split window
    }
}
