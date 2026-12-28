package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.requestFocus
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * The reader under a keyboard: a tablet's, a foldable's, a computer's. Found on 27 December 2026: a search opened with
 * a keyboard's Enter left its focus on the top bar; four seconds later the bar left, the focus went to the first word
 * laid out, which is on the page beside, and the reader turned to that page by itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class KeyboardInReaderTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var keys: InputModeManager
    private lateinit var focus: FocusManager
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (48..52).associateWith { ScreenState.Content(wordPage(it)) },
        ),
    )

    @Test
    fun the_bar_does_not_leave_from_under_the_keyboard() {
        standOnTheBar()
        pass(REST * 3)
        compose.onNodeWithContentDescription(MENU).assertIsFocused()
        // It leaves as before once the keyboard has gone on to the page.
        compose.runOnIdle { focus.moveFocus(FocusDirection.Next) }
        pass(REST + 1_000)
        assertEquals(0, compose.onAllNodes(hasContentDescription(MENU)).fetchSemanticsNodes().size, "the bar left")
        assertOnPage(50)
    }

    /** The bar may still go with the focus in it: a recitation turns the page, or the person hides it. */
    @Test
    fun a_bar_that_goes_with_the_focus_in_it_does_not_turn_the_page() {
        standOnTheBar()
        state = state.copy(barHidden = true)
        pass(1_000)
        assertOnPage(50)
        compose.runOnIdle { focus.moveFocus(FocusDirection.Next) }
        pass(1_000)
        assertOnPage(50)
    }

    private fun standOnTheBar() {
        compose.setContent {
            keys = LocalInputModeManager.current
            focus = LocalFocusManager.current
            AppTheme { MushafScreen(state, { state = state.after(it) }) }
        }
        pass(1_000)
        compose.runOnIdle { keys.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithContentDescription(MENU).requestFocus()
        compose.onNodeWithContentDescription(MENU).assertIsFocused()
    }

    private fun pass(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun assertOnPage(number: Int) {
        assertEquals(number, state.current)
        val bar = compose.onAllNodesWithText("الصفحة ٥٠")
        assertEquals(1, bar.fetchSemanticsNodes().indices.count { bar[it].isDisplayed() })
    }

    private companion object {
        const val MENU = "إعدادات القراءة"

        /** The design's wait before the bar leaves. */
        const val REST = 4_000L
    }
}
