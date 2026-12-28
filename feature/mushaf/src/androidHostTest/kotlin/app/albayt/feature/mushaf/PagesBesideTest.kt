package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The reader arrives with its open page alone (docs/specs/screens.md, "One page gives way to the next"): the pages
 * beside it, which a swipe needs ready, are laid out once it has arrived, the next one first, and at once when the
 * page is moved before that. Read with the test's clock from which pages have their line over them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PagesBesideTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(
        MushafUiState(
            opening = OPEN,
            look = ReadingLook(),
            current = OPEN,
            fonts = inDigitalKhatt,
            pages = (OPEN - 2..OPEN + 2).associateWith { ScreenState.Content(named(it)) },
        ),
    )

    @Test
    fun the_open_page_is_laid_out_alone_then_the_next_one_then_the_one_before() {
        show()
        assertEquals(listOf(OPEN), laidOut())

        // While the page arrives, nothing beside it is laid out.
        compose.mainClock.advanceTimeBy(Durations.slow - 2L * FRAME)
        assertEquals(listOf(OPEN), laidOut())

        val seen = mutableListOf(laidOut())
        repeat(SOON) {
            compose.mainClock.advanceTimeByFrame()
            laidOut().let { if (it != seen.last()) seen += it }
        }
        assertEquals(listOf(listOf(OPEN), listOf(OPEN, OPEN + 1), listOf(OPEN - 1, OPEN, OPEN + 1)), seen)
    }

    @Test
    fun a_page_moved_before_that_has_the_pages_beside_it_at_once() {
        show()
        assertEquals(listOf(OPEN), laidOut())
        // A finger begins to draw the page aside, long before the pages beside it would have come by themselves.
        compose.onAllNodes(isRoot())[0].performTouchInput {
            down(center)
            moveBy(Offset(width / 4f, 0f))
        }
        compose.mainClock.advanceTimeByFrame()
        // Both sides, and the page coming in behind the one the finger draws in.
        assertTrue(laidOut().containsAll(listOf(OPEN - 1, OPEN, OPEN + 1)), "laid out: ${laidOut()}")
    }

    private fun show() {
        compose.mainClock.autoAdvance = false
        compose.setContent { AppTheme { MushafScreen(state, { intent -> state = state.after(intent) }) } }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
    }

    /** The pages that are laid out: each has its own surah's name in the line over it. */
    private fun laidOut(): List<Int> {
        compose.waitForIdle()
        return (OPEN - 2..OPEN + 2).filter { page ->
            compose.onAllNodes(hasText("سورة ${name(page)}")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun named(page: Int) = samplePage(page).let { it.copy(surah = it.surah.copy(name = name(page))) }

    private fun name(page: Int) = "ص$page"

    private companion object {
        const val OPEN = 50
        const val FRAME = 16

        /** Frames enough for both pages to have come once the page has arrived. */
        const val SOON = 12
    }
}
