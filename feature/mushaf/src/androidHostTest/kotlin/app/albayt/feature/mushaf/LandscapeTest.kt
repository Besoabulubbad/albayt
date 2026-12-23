package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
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
        assertShown("احفظ", true)
        swipe { swipeUp() }
        assertShown("احفظ", false)
        repeat(2) { swipe { swipeDown() } }
        assertShown("احفظ", true)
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
}
