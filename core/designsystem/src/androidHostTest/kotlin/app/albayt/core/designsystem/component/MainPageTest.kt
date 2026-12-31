package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The main page on every shape of screen (design v10 H1, Z1, Z6), laid out for real in its column and read from the
 * semantics tree. It has two places (the owner, 25 December 2026): on a phone on its side قُرآن stands beside ذِكر,
 * each in its own size, and the first screen is whole; on a tall screen it stands over it; and on a wide screen the
 * page keeps to 560 in the middle.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainPageTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(textScale: Float = 1f, rows: List<String> = listOf(DHIKR), head: Dp? = null) {
        compose.setContent {
            Scaled(textScale) {
                AppTheme {
                    PageColumn(Modifier.fillMaxSize()) {
                        MainPage(
                            head = {
                                if (head == null) {
                                    MainHead("البيت", null, HeadAccount.SignIn("حسابي") {}, line = "بدر")
                                } else {
                                    Box(Modifier.fillMaxWidth().height(head))
                                }
                            },
                            first = MainPlace(QURAN, AppIcon.Quran, {}),
                            others = rows.map { MainPlace(it, AppIcon.OnAir, {}) },
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)
    private fun place(name: String): Rect = compose.onNodeWithText(name).getBoundsInRoot().rect()
    private fun screen(): Rect = compose.onRoot().getBoundsInRoot().rect()

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun on_a_phone_on_its_side_the_square_stands_beside_the_row_each_in_its_own_size() {
        show()
        val square = place(QURAN)
        val row = place(DHIKR)
        assertEquals(SQUARE, square.width, HAIR, "the square keeps its 164")
        assertEquals(SQUARE, square.height, HAIR, "and is a square: it is not pressed down to its row")
        assertEquals(ROW, row.height, HAIR, "the row keeps its 72: it is not drawn out to the square's height")
        // The page reads from the right: the square is at the start, the row 12 to its left.
        assertEquals(GAP, square.left - row.right, HAIR, "12 between the square and the row")
        assertEquals(square.center.y, row.center.y, HAIR, "the row is in the middle of the square's height")
        assertTrue(square.bottom <= screen().bottom, "the first screen is whole: $square in ${screen()}")
        // All of it inside the column of 560, in the middle of 800, from side to side.
        assertEquals(SIDE + COLUMN - GUTTER, square.right, HAIR, "the square starts inside the column")
        assertEquals(SIDE + GUTTER, row.left, HAIR, "the row ends inside the column")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun at_the_largest_text_the_square_stays_beside_the_row_and_its_name_is_whole() {
        show(textScale = 2f)
        val square = place(QURAN)
        val row = place(DHIKR)
        assertEquals(SQUARE, square.width, HAIR)
        assertTrue(square.height >= SQUARE, "the square is never lower than its 164: $square")
        assertTrue(row.height >= ROW, "the row keeps its 72 at least: $row")
        assertTrue(row.height <= square.height, "and is never taller than the square: $row, $square")
        assertEquals(GAP, square.left - row.right, HAIR)
        assertEquals(square.center.y, row.center.y, HAIR)
        compose.onNodeWithText(QURAN).assertIsDisplayed()
    }

    /** The layout's own rule, were rows to join the page: the square grows to what stands beside it. */
    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun beside_more_rows_than_its_height_holds_the_square_is_as_tall_as_they_are() {
        show(rows = listOf(DHIKR, "ثانٍ", "ثالث"))
        val square = place(QURAN)
        val rows = listOf(DHIKR, "ثانٍ", "ثالث").map(::place)
        assertEquals(SQUARE, square.width, HAIR)
        assertEquals(rows.first().top, square.top, HAIR, "the square starts with the first row")
        assertEquals(rows.last().bottom, square.bottom, HAIR, "the square ends with the last row")
        rows.forEach { assertEquals(ROW, it.height, HAIR, "a row keeps its 72: $it") }
        assertEquals(ROW_GAP, rows[1].top - rows[0].bottom, HAIR, "10 between two rows")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun on_a_phone_upright_the_square_stands_over_the_row() {
        show()
        val square = place(QURAN)
        val row = place(DHIKR)
        assertEquals(SQUARE, square.width, HAIR)
        assertEquals(SQUARE, square.height, HAIR)
        assertEquals(screen().center.x, square.center.x, HAIR, "the square is in the middle of the screen")
        assertTrue(square.bottom <= row.top, "the square is over the row")
        assertEquals(ROW, row.height, HAIR, "the row keeps its 72")
        assertEquals(screen().width - 2 * GUTTER, row.width, HAIR, "the row from side to side")
    }

    /** H1 since round 5: the two doors a little above the middle, in the thumb's reach. */
    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun upright_the_room_is_shared_two_parts_over_the_places_and_three_under() {
        show(head = HEAD.dp)
        val over = place(QURAN).top - SQUARE_OVER - HEAD
        val under = screen().bottom - place(DHIKR).bottom
        assertTrue(over > GAP, "there is room to share: $over")
        assertEquals(over * 3, under * 2, 3f, "two parts over ($over) and three under ($under)")
        assertTrue(place(QURAN).center.y < screen().center.y, "the square is above the middle")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h400dp-xxhdpi")
    fun in_a_small_room_the_parts_shrink_to_the_boards_margins() {
        // A head that leaves the places less than they need: the page scrolls, and nothing is shared.
        show(head = (2 * HEAD).dp)
        assertEquals(GAP, place(QURAN).top - SQUARE_OVER - 2 * HEAD, HAIR, "12 under the head, as H1 has it")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun at_the_largest_text_upright_the_square_lies_down_as_a_row_over_the_row() {
        show(textScale = 2f)
        val quran = place(QURAN)
        val row = place(DHIKR)
        assertEquals(row.width, quran.width, HAIR, "قُرآن is a row as wide as the other")
        assertEquals(row.left, quran.left, HAIR)
        assertEquals(ROW_APART, row.top - quran.bottom, HAIR, "12 between the two rows")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1140dp-xxhdpi")
    fun on_a_tablet_the_page_keeps_its_full_form_in_the_column() {
        show()
        val square = place(QURAN)
        val row = place(DHIKR)
        assertEquals(SQUARE, square.width, HAIR)
        assertTrue(square.bottom <= row.top, "the square is over the row")
        assertEquals(screen().center.x, square.center.x, HAIR, "the square is in the middle of the screen")
        assertEquals(SIDE + GUTTER, row.left, HAIR, "the row starts inside the column")
        assertEquals(SIDE + COLUMN - GUTTER, row.right, HAIR, "the row ends inside the column")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h400dp-xxhdpi")
    fun a_short_and_narrow_room_keeps_the_upright_layout() {
        show()
        val square = place(QURAN)
        assertEquals(SQUARE, square.width, HAIR)
        assertTrue(square.bottom <= place(DHIKR).top, "the square is over the row")
    }

    private companion object {
        const val QURAN = "قُرآن"
        const val DHIKR = "ذِكر"
        const val SQUARE = 164f

        /** A head of a known height, for the tests that measure the room under it. */
        const val HEAD = 100f

        /** The square's own room over it (`.hsq`'s margin). */
        const val SQUARE_OVER = 8f
        const val ROW = 72f

        /** Between two rows that stand beside the square. */
        const val ROW_GAP = 10f

        /** Between two rows of the upright page. */
        const val ROW_APART = 12f
        const val GAP = 12f
        const val GUTTER = 16f
        const val COLUMN = 560f
        const val SIDE = 120f

        /** A third of a pixel at 3 pixels a dp: what rounding to whole pixels may move an edge by. */
        const val HAIR = 0.34f
    }
}
