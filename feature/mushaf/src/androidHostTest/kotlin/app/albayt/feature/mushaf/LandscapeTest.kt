package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The reader on a phone on its side (owner, 2026-12-22): the page fills the width and is scrolled. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w844dp-h390dp-land-xxhdpi")
class LandscapeTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            current = 50,
            pages = (49..52).associateWith { ScreenState.Content(samplePage(it)) },
        ),
    )

    @Test
    fun the_top_bar_leaves_while_reading_down_and_comes_back_on_scrolling_up_or_turning_the_page() {
        show()
        assertShown("رجوع", true)
        swipe { swipeUp() }
        assertShown("رجوع", false)
        swipe { swipeDown(startY = centerY, endY = centerY + 200f) }
        assertShown("رجوع", true)
        swipe { swipeUp() }
        assertShown("رجوع", false)
        swipe { swipeRight() }
        assertShown("رجوع", true)
    }

    @Test
    fun the_ayah_bar_leaves_when_its_ayah_is_scrolled_out_of_sight() {
        // Only the page's first line is selected.
        val page = samplePage(50) { line -> line }
        state = state.copy(
            pages = state.pages + (50 to ScreenState.Content(page)),
            selection = AyahSpan(sampleAyah(1), sampleAyah(1)),
        )
        show()
        assertShown("علامة", true)
        swipe { swipeUp() }
        assertShown("علامة", false)
        repeat(2) { swipe { swipeDown() } }
        assertShown("علامة", true)
    }

    @Test
    fun the_line_over_the_page_starts_under_the_bar_and_goes_up_with_the_page() {
        show()
        // The pages beside the open one are laid out too: only the open page's line is in sight.
        assertEquals(1, inSight("سورة آل عمران"))
        assertEquals(1, inSight("الجزء ٣ ، الحزب ٥"))
        val bar = compose.onNodeWithContentDescription("رجوع").getBoundsInRoot()
        val lines = compose.onAllNodesWithText("سورة آل عمران")
        val open = lines.fetchSemanticsNodes().indices.single { lines[it].isDisplayed() }
        assertTrue(lines[open].getBoundsInRoot().top >= bar.bottom, "the line is under the bar")
        swipe { swipeUp() }
        assertEquals(0, inSight("سورة آل عمران"))
        repeat(2) { swipe { swipeDown() } }
        assertEquals(1, inSight("سورة آل عمران"))
    }

    @Test
    fun the_page_bar_follows_the_page_s_last_line() {
        show()
        assertEquals(0, inSight("من ٦٠٤"))
        repeat(PAGE_DOWN) { swipe { swipeUp() } }
        assertEquals(1, inSight("الصفحة ٥٠"))
        assertEquals(1, inSight("من ٦٠٤"))
    }

    /** How many of the nodes that say [text] are on the screen. */
    private fun inSight(text: String): Int {
        compose.waitForIdle()
        val nodes = compose.onAllNodesWithText(text)
        return nodes.fetchSemanticsNodes().indices.count { nodes[it].isDisplayed() }
    }

    private fun show() = compose.setContent { AppTheme { MushafScreen(state, {}) } }

    private fun assertShown(label: String, shown: Boolean) {
        compose.waitForIdle()
        // A bar's button shows its name; an icon button speaks it.
        compose.onAllNodes(hasText(label) or hasContentDescription(label)).assertCountEquals(if (shown) 1 else 0)
    }

    private fun swipe(gesture: TouchInjectionScope.() -> Unit) {
        compose.onAllNodes(isRoot())[0].performTouchInput(gesture)
        compose.waitForIdle()
    }

    private companion object {
        /** More swipes than a page is tall on this screen. */
        const val PAGE_DOWN = 8
    }
}
