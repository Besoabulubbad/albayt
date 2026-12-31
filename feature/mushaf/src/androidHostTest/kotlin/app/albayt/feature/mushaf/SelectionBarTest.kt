package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The ayah bar and page turns (owner, 2026-12-22): it is on screen only while the open page holds part of the
 * selection, comes back with that page, and follows a selection extended to another page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SelectionBarTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..52).associateWith { ScreenState.Content(samplePage(it)) },
            selection = AyahSpan(sampleAyah(50), sampleAyah(50)),
        ),
    )

    @Test
    fun the_bar_leaves_with_its_page_and_comes_back_with_it() {
        show()
        assertBar(shown = true)
        turnForward()
        assertBar(shown = false)
        turnForward()
        assertBar(shown = false)
        repeat(2) { turnBack() }
        assertBar(shown = true)
    }

    @Test
    fun extending_the_selection_to_the_next_page_shows_the_bar_on_both() {
        show()
        turnForward()
        assertBar(shown = false)
        state = state.copy(selection = AyahSpan(sampleAyah(50), sampleAyah(51)))
        assertBar(shown = true)
        turnBack()
        assertBar(shown = true)
        repeat(2) { turnForward() }
        assertBar(shown = false)
    }

    @Test
    fun a_selection_moved_to_another_page_leaves_no_bar_on_the_first() {
        show()
        repeat(2) { turnForward() }
        state = state.copy(selection = AyahSpan(sampleAyah(52), sampleAyah(52)))
        assertBar(shown = true)
        repeat(2) { turnBack() }
        assertBar(shown = false)
    }

    @Test
    fun an_open_sheet_hides_the_bar() {
        show()
        assertBar(shown = true)
        state = state.copy(askMobileData = true)
        assertBar(shown = false)
        state = state.copy(askMobileData = false)
        assertBar(shown = true)
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, {}) } }

    private fun assertBar(shown: Boolean) {
        compose.waitForIdle()
        compose.onAllNodesWithText("علامة").assertCountEquals(if (shown) 1 else 0)
    }

    /** The Mushaf opens right to left: the next page comes from the left. */
    private fun turnForward() = swipe { swipeRight() }

    private fun turnBack() = swipe { swipeLeft() }

    private fun swipe(gesture: TouchInjectionScope.() -> Unit) {
        // The bar is a window of its own while it shows: the page is the first root.
        compose.onAllNodes(isRoot())[0].performTouchInput(gesture)
        compose.waitForIdle()
    }
}
