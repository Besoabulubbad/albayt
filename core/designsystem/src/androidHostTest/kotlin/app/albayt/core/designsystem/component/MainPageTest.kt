package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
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
 * semantics tree: on a phone on its side قُرآن stands beside the three rows and the first screen is whole; on a tall
 * screen it stands over them; and on a wide screen the page keeps to 560 in the middle.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainPageTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(textScale: Float = 1f) {
        compose.setContent {
            Scaled(textScale) {
                AppTheme {
                    PageColumn(Modifier.fillMaxSize()) {
                        MainPage(
                            head = { MainHead("البيت", null, HeadAccount.SignIn("حسابي") {}, line = "بدر") },
                            first = MainPlace(QURAN, AppIcon.Quran, {}),
                            others = ROWS.map { MainPlace(it, AppIcon.Diyaa, {}, PlaceMark.Locked("مقفل")) },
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
    fun on_a_phone_on_its_side_the_square_stands_beside_the_rows_and_the_first_screen_is_whole() {
        show()
        val square = place(QURAN)
        val rows = ROWS.map(::place)
        assertEquals(SQUARE_BESIDE, square.width, HAIR, "the square is 190 wide")
        // The page reads from the right: the square is at the start, the rows 12 to its left.
        rows.forEach { assertEquals(GAP, square.left - it.right, HAIR, "12 between the square and a row") }
        assertEquals(rows.first().top, square.top, HAIR, "the square starts with the first row")
        assertEquals(rows.last().bottom, square.bottom, HAIR, "the square ends with the last row")
        rows.forEach { assertTrue(it.height >= ROW, "a row keeps its 72: $it") }
        assertEquals(rows[0].height, rows[1].height, HAIR, "the rows share the height")
        assertEquals(ROW_GAP, rows[1].top - rows[0].bottom, HAIR, "10 between two rows")
        assertTrue(rows.last().bottom <= screen().bottom, "the first screen is whole: ${rows.last()} in ${screen()}")
        // All of it inside the column of 560, in the middle of 800.
        (rows + square).forEach { assertTrue(it.left >= SIDE && it.right <= SIDE + COLUMN, "in the column: $it") }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun at_the_largest_text_the_square_stays_beside_the_rows_and_grows_with_them() {
        show(textScale = 2f)
        val square = place(QURAN)
        val rows = ROWS.map(::place)
        assertEquals(SQUARE_BESIDE, square.width, HAIR)
        assertEquals(rows.first().top, square.top, HAIR)
        assertEquals(rows.last().bottom, square.bottom, HAIR)
        rows.forEach { assertEquals(GAP, square.left - it.right, HAIR) }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun on_a_phone_upright_the_square_stands_over_the_rows() {
        show()
        val square = place(QURAN)
        val rows = ROWS.map(::place)
        assertEquals(SQUARE, square.width, HAIR)
        assertEquals(SQUARE, square.height, HAIR)
        assertTrue(square.bottom <= rows.first().top, "the square is over the rows")
        rows.forEach { assertEquals(screen().width - 2 * GUTTER, it.width, HAIR, "a row from side to side") }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1140dp-xxhdpi")
    fun on_a_tablet_the_page_keeps_its_full_form_in_the_column() {
        show()
        val square = place(QURAN)
        val rows = ROWS.map(::place)
        assertEquals(SQUARE, square.width, HAIR)
        assertTrue(square.bottom <= rows.first().top, "the square is over the rows")
        assertEquals(screen().center.x, square.center.x, HAIR, "the square is in the middle of the screen")
        rows.forEach {
            assertEquals(SIDE + GUTTER, it.left, HAIR, "a row starts inside the column")
            assertEquals(SIDE + COLUMN - GUTTER, it.right, HAIR, "a row ends inside the column")
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w360dp-h400dp-xxhdpi")
    fun a_short_and_narrow_room_keeps_the_upright_layout() {
        show()
        val square = place(QURAN)
        assertEquals(SQUARE, square.width, HAIR)
        assertTrue(square.bottom <= place(ROWS.first()).top, "the square is over the rows")
    }

    private companion object {
        const val QURAN = "قُرآن"
        val ROWS = listOf("ذِكر", "ضِياء", "فُرقان")
        const val SQUARE = 164f
        const val SQUARE_BESIDE = 190f
        const val ROW = 72f
        const val ROW_GAP = 10f
        const val GAP = 12f
        const val GUTTER = 16f
        const val COLUMN = 560f
        const val SIDE = 120f

        /** A third of a pixel at 3 pixels a dp: what rounding to whole pixels may move an edge by. */
        const val HAIR = 0.34f
    }
}
