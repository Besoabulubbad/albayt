package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The rules for a sheet's size (design answers, "Sizes"; the board's Z5), on a real sheet read from the semantics
 * tree: never taller than nine tenths of its room, its content scrolling inside it and its main button staying at
 * its bottom; at most 560 wide, in the middle; and its scrim over the whole width, the sides of the column too, and
 * up to the top of the screen, behind the phone's status bar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SheetSizesTest {

    @get:Rule
    val compose = createComposeRule()

    private var dismissed = 0
    private var sent = 0

    /** A sheet with more lines than a short screen holds, and one main button. */
    @Composable
    private fun TallSheet() = Box(Modifier.fillMaxSize()) {
        ModalSheet(
            visible = true,
            onDismiss = { dismissed++ },
            actions = { Button(SEND, { sent++ }, Modifier.fillMaxWidth()) },
        ) {
            LINES.forEach { BasicText(it) }
        }
    }

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)
    private fun bounds(text: String): Rect = compose.onNodeWithText(text).getBoundsInRoot().rect()
    private fun screen(): Rect = compose.onRoot().getBoundsInRoot().rect()

    /** The button's body ends where its 48 target does, or a hair inside it; the target ends 16 over the end. */
    private fun assertAtTheBottom(button: Rect, screen: Rect) {
        val under = screen.bottom - INSIDE - button.bottom
        assertTrue(under >= -HAIR && under <= TARGET_SLACK, "the button is at the sheet's bottom: $button in $screen")
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun a_tall_sheet_stops_at_nine_tenths_scrolls_inside_and_keeps_its_button_at_its_bottom() {
        compose.setContent { AppTheme { PageColumn(Modifier.fillMaxSize()) { TallSheet() } } }
        val screen = screen()
        val button = bounds(SEND)
        compose.onNodeWithText(SEND).assertIsDisplayed()
        assertAtTheBottom(button, screen)
        // The first line is under the sheet's top, which is no higher than a tenth of the screen from its top.
        assertTrue(bounds(LINES.first()).top >= screen.height * (1 - SHARE), "the sheet is nine tenths at most")
        compose.onNodeWithText(LINES.last()).assertIsNotDisplayed()

        compose.onNodeWithText(LINES.last()).performScrollTo()
        compose.onNodeWithText(LINES.last()).assertIsDisplayed()
        assertTrue(bounds(LINES.last()).bottom <= button.top, "the lines scroll above the button")
        assertEquals(button, bounds(SEND), "the button did not move")
        compose.onNodeWithText(SEND).performClick()
        assertEquals(1, sent)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun a_sheet_with_a_long_list_of_its_own_keeps_its_button_at_its_bottom() {
        compose.setContent {
            AppTheme {
                ModalSheet(
                    visible = true,
                    onDismiss = {},
                    scrolls = false,
                    actions = { Button(SEND, { sent++ }, Modifier.fillMaxWidth()) },
                ) {
                    Column {
                        BasicText("عنوان")
                        LazyColumn { items(200) { BasicText("صف $it") } }
                    }
                }
            }
        }
        compose.onNodeWithText(SEND).assertIsDisplayed()
        assertAtTheBottom(bounds(SEND), screen())
        compose.onNodeWithText(SEND).performClick()
        assertEquals(1, sent)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun a_sheet_is_as_wide_as_the_column_and_its_scrim_covers_the_sides() {
        compose.setContent { AppTheme { PageColumn(Modifier.fillMaxSize()) { TallSheet() } } }
        val button = bounds(SEND)
        assertEquals(SIDE + INSIDE, button.left, HAIR)
        assertEquals(SIDE + COLUMN - INSIDE, button.right, HAIR)

        // A tap on the sheet closes nothing; a tap beside the column, on either side, closes it.
        compose.onNodeWithText(LINES.first()).performClick()
        assertEquals(0, dismissed)
        compose.onRoot().performTouchInput { click(Offset(NEAR_EDGE, height / 2f)) }
        assertEquals(1, dismissed)
        compose.onRoot().performTouchInput { click(Offset(width - NEAR_EDGE, height / 2f)) }
        assertEquals(2, dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun over_a_page_that_fills_the_width_a_sheet_is_still_560_in_the_middle() {
        // The reader has no column around it; its sheets keep the sheet's own width.
        compose.setContent { AppTheme { TallSheet() } }
        val button = bounds(SEND)
        assertEquals(SIDE + INSIDE, button.left, HAIR)
        assertEquals(SIDE + COLUMN - INSIDE, button.right, HAIR)
        compose.onRoot().performTouchInput { click(Offset(NEAR_EDGE, height / 2f)) }
        assertEquals(1, dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun under_the_status_bar_a_sheet_s_scrim_reaches_the_top_of_the_screen() {
        // As the app's shell keeps a page: under the strip behind the phone's status bar, and told how tall it is.
        compose.setContent {
            AppTheme {
                Box(Modifier.fillMaxSize().padding(top = STRIP.dp)) {
                    CompositionLocalProvider(LocalStripAbovePage provides STRIP.dp) { TallSheet() }
                }
            }
        }
        val screen = screen()
        // The scrim is the one thing to press that says nothing: it covers the screen from its top to its bottom.
        val scrim = compose.onNode(hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        assertEquals(screen, scrim.getBoundsInRoot().rect(), "the scrim covers the strip above the page too")

        // The sheet itself stands where it stood, and a tap on the strip closes it as a tap on the page does.
        assertAtTheBottom(bounds(SEND), screen)
        compose.onRoot().performTouchInput { click(Offset(width / 2f, NEAR_EDGE)) }
        assertEquals(1, dismissed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun with_no_strip_above_the_page_the_scrim_is_the_page_s_own_size() {
        compose.setContent { AppTheme { Box(Modifier.fillMaxSize().padding(top = STRIP.dp)) { TallSheet() } } }
        val scrim = compose.onNode(hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        assertEquals(STRIP, scrim.getBoundsInRoot().rect().top, HAIR)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
    fun on_a_phone_upright_a_sheet_is_as_tall_as_what_it_holds() {
        compose.setContent { AppTheme { TallSheet() } }
        val screen = screen()
        val button = bounds(SEND)
        assertAtTheBottom(button, screen)
        assertEquals(INSIDE, button.left, HAIR)
        assertEquals(screen.right - INSIDE, button.right, HAIR)
        // Everything fits, so nothing is hidden and the sheet leaves the page showing above it.
        LINES.forEach { compose.onNodeWithText(it).assertIsDisplayed() }
        assertTrue(bounds(LINES.first()).top > screen.height * (1 - SHARE))
    }

    private companion object {
        const val SEND = "أرسل السؤال"
        val LINES = List(14) { "السطر ${it + 1}" }
        const val SHARE = 0.9f
        const val INSIDE = 16f
        const val COLUMN = 560f
        const val SIDE = 120f
        const val NEAR_EDGE = 12f

        /** The strip behind a phone's status bar, in dp. */
        const val STRIP = 24f

        /** How far a button's body may end inside its 48 target. */
        const val TARGET_SLACK = 4f
        const val HAIR = 0.34f
    }
}
