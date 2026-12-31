package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
 * The rows of «التنزيلات» (design v10 Q10), laid out for real and read from the semantics tree: a row's button is a
 * whole 48 target in a row no taller than the board draws it, and two rows' targets share nothing; a row that is
 * coming keeps its way to stop; and a row's choice stands beside its title where the two fit and under it where
 * they do not.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ListRowsTest {

    @get:Rule
    val compose = createComposeRule()

    private val pressed = mutableListOf<String>()

    private fun show(textScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
                AppTheme { content() }
            }
        }
    }

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    private fun target(label: String) = compose.onNodeWithContentDescription(label).getBoundsInRoot().rect()

    private fun tagged(tag: String) = compose.onNodeWithTag(tag).getBoundsInRoot().rect()

    private fun words(text: String) = compose.onNodeWithText(text).getBoundsInRoot().rect()

    /** Where a row's [text] is drawn, by itself: a row that is only read is heard as one. */
    private fun drawn(text: String) =
        compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().rect()

    @Composable
    private fun SurahRow(name: String, tag: String, size: String = SIZE) {
        Box(Modifier.testTag(tag)) {
            ListRow(
                name,
                subtitle = size,
                trailing = RowTrailing.Action(AppIcon.Download, "$GET $name") { pressed += name },
            )
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_rows_button_is_a_whole_target_inside_a_row_as_tall_as_the_boards() {
        show {
            RowList {
                SurahRow(FIRST, "first")
                Divider()
                SurahRow(SECOND, "second", size = OTHER_SIZE)
            }
        }
        val first = target("$GET $FIRST")
        val second = target("$GET $SECOND")
        listOf(first, second).forEach {
            assertTrue(it.width >= WHOLE && it.height >= WHOLE, "a whole target: $it")
        }
        assertTrue(!first.overlaps(second), "two rows' targets share nothing: $first $second")
        val row = tagged("first")
        assertTrue(first.top >= row.top && first.bottom <= row.bottom, "the target stays in its row: $first in $row")
        assertTrue(first.left >= row.left, "and inside the row's end: $first in $row")
        // Two lines of words and the row's own padding: the button adds nothing to it.
        val wordsTall = drawn(SIZE).bottom - drawn(FIRST).top
        assertEquals(wordsTall + PADDING, row.height, HAIR + 1f, "the row is as tall as its words ask")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_press_at_the_edge_of_the_target_reaches_the_button() {
        show { RowList { SurahRow(FIRST, "first") } }
        // The corner of the 48, which lies over the row's padding, outside the 36 the button takes in the layout.
        compose.onNodeWithContentDescription("$GET $FIRST").performTouchInput { click(Offset(2f, 2f)) }
        assertEquals(listOf(FIRST), pressed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_row_that_is_coming_keeps_its_bar_and_its_way_to_stop_at_the_largest_text() {
        show(textScale = 2f) {
            RowList {
                ListRow(
                    FIRST,
                    subtitle = COMING,
                    trailing = RowTrailing.Level(
                        fraction = 0.6f,
                        wide = true,
                        stop = RowTrailing.Action(AppIcon.Close, STOP) { pressed += STOP },
                    ),
                )
            }
        }
        val stop = target(STOP)
        assertTrue(stop.width >= WHOLE && stop.height >= WHOLE, "a whole target: $stop")
        assertTrue(drawn(COMING).left >= stop.right, "the words keep clear of it: ${drawn(COMING)} $stop")
        compose.onNodeWithContentDescription(STOP).performClick()
        assertEquals(listOf(STOP), pressed)
    }

    @Composable
    private fun Choice() {
        Box(Modifier.testTag("row")) {
            ChoiceRow(TITLE, listOf(WIFI, ANY), selected = 0, onSelect = { pressed += "$it" })
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun a_rows_choice_stands_beside_its_title_where_they_fit() {
        show { Choice() }
        val title = words(TITLE)
        val wifi = words(WIFI)
        val any = words(ANY)
        assertTrue(wifi.top < title.bottom && title.top < wifi.bottom, "one line: $title beside $wifi")
        // Arabic: the title at the start, on the right, and the choice at the end.
        assertTrue(wifi.right <= title.left, "the choice is at the row's end: $wifi $title")
        assertTrue(wifi.width + any.width >= LEAST_CHOICE - INSET, "at least the board's 170: $wifi $any")
        assertEquals(wifi.width, any.width, HAIR + 1f, "two equal parts")
        compose.onNodeWithText(ANY).performClick()
        assertEquals(listOf("1"), pressed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun a_rows_choice_goes_under_its_title_where_they_do_not_fit() {
        show(textScale = 2f) { Choice() }
        val row = tagged("row")
        val title = words(TITLE)
        val wifi = words(WIFI)
        val any = words(ANY)
        assertTrue(wifi.top >= title.bottom, "the choice is under the title: $title $wifi")
        assertTrue(any.left >= row.left && wifi.right <= row.right, "nothing leaves the row: $any $wifi in $row")
        assertTrue(wifi.width + any.width >= row.width - PADDING - PADDING, "it fills the row: $wifi $any in $row")
        assertTrue(wifi.height >= WHOLE - INSET, "each part is still a target: $wifi")
    }

    private companion object {
        const val TARGET = 48f

        /** Bounds are read back from whole pixels, so a 48 target may read a hair under 48. */
        const val HAIR = 0.01f
        const val WHOLE = TARGET - HAIR

        /** A row's padding above and below together (`space.rowPaddingV` twice). */
        const val PADDING = 20f
        const val LEAST_CHOICE = 170f

        /** The track's inset on its two sides (`measure.segmentInset` twice). */
        const val INSET = 6f
        const val FIRST = "البقرة"
        const val SECOND = "آل عمران"
        const val SIZE = "١٢٠ م.ب"
        const val OTHER_SIZE = "٦٩ م.ب"
        const val COMING = "يُنزَّل ، ٦٠٪"
        const val GET = "نزّل تلاوة"
        const val STOP = "ألغِ التنزيل"
        const val TITLE = "التنزيل عبر"
        const val WIFI = "Wi-Fi فقط"
        const val ANY = "أي شبكة"
    }
}
