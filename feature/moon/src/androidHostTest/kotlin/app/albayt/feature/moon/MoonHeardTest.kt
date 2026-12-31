package app.albayt.feature.moon

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * What the Moon's pages say where the sky gives them nothing to show (the answers, round 4, point 10): a time that
 * does not come today is a dash for the eye and words for a screen reader, and a page that needs a night says in one
 * sentence why it has none.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class MoonHeardTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun a_moonrise_that_does_not_come_today_is_a_dash_for_the_eye_and_words_for_a_screen_reader() {
        val moon = BoardEvening.moon.copy(sky = BoardEvening.overAmman.copy(rise = null))
        compose.setContent { MoonScreen(MoonUiState(moon), {}) }

        // The fact is heard as one: its name, and what the dash stands for.
        val heard = compose.onAllNodes(hasContentDescription(NO_RISE, substring = true)).fetchSemanticsNodes()
        assertEquals(1, heard.size)
        val named = hasContentDescription("يشرق", substring = true) and hasContentDescription(NO_RISE, substring = true)
        compose.onNode(named).assertExists()
        // The dash is drawn, and no screen reader meets it.
        assertEquals(1, compose.onAllNodesWithText(DASH, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText(DASH).fetchSemanticsNodes().size)
    }

    @Test
    fun a_moon_with_all_its_times_is_heard_as_it_is_written() {
        compose.setContent { MoonScreen(MoonUiState(BoardEvening.tonight), {}) }

        assertEquals(0, compose.onAllNodes(hasContentDescription(NO_RISE, substring = true)).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText(DASH, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun the_pages_that_need_a_night_say_in_one_sentence_why_there_is_none() {
        var page by mutableStateOf(0)
        compose.setContent {
            when (page) {
                0 -> MoonMonthScreen(MoonMonthUiState(unavailable = true, noNights = true), {})
                1 -> MoonSunScreen(MoonSunUiState(unavailable = true, noNights = true), {})
                2 -> MoonCrescentScreen(MoonCrescentUiState(unavailable = true, noNights = true), {})
                // Without a city nobody is told of a sun that does not set.
                else -> MoonMonthScreen(MoonMonthUiState(unavailable = true), {})
            }
        }
        repeat(PAGES) { at ->
            page = at
            compose.waitForIdle()
            compose.onNodeWithText(NO_NIGHTS).assertExists()
        }
        page = PAGES
        compose.waitForIdle()
        compose.onNodeWithText(NO_NIGHTS).assertDoesNotExist()
    }

    private companion object {
        const val NO_RISE = "لا شروق اليوم"
        const val NO_NIGHTS = "لا تغرب الشمس في مدينتك هذه الأيام ، فلا ليلة تُعدّ."
        const val DASH = "—"
        const val PAGES = 3
    }
}
