package app.albayt.feature.moon

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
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

    @Test
    fun a_night_of_the_month_is_chosen_by_whoever_hears_it() {
        val asked = mutableListOf<MoonMonthIntent>()
        compose.setContent { MoonMonthScreen(MoonMonthUiState(BoardMonth.rajab, selected = 14), { asked += it }) }

        compose.onNode(hasContentDescription("الليلة ١٥ ، البدر")).assertIsSelected()
        compose.onNode(hasContentDescription("الليلة ٢٠")).assertIsNotSelected()
            .performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<MoonMonthIntent>(MoonMonthIntent.Select(19)), asked)
    }

    @Test
    fun the_pages_with_large_drawings_are_found_by_their_headings_and_their_colour_key_is_silent() {
        var why by mutableStateOf(false)
        compose.setContent {
            if (why) {
                MoonWhyScreen(MoonWhyUiState(BoardSky.road), {})
            } else {
                MoonSunScreen(MoonSunUiState(BoardSky.withSun), {})
            }
        }
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        listOf("متى يظهر كلٌّ منهما", "من أين يأتيان وإلى أين", "كل ليلة يتأخر شروقه").forEach {
            compose.onNode(hasText(it) and heading).assertExists()
        }
        compose.onNodeWithText("شمس الصيف").assertDoesNotExist()

        why = true
        compose.waitForIdle()
        listOf("كما يُرى من فوق", "طريقه بين النجوم").forEach {
            compose.onNode(hasText(it) and heading).assertExists()
        }
    }

    @Test
    fun a_moment_without_a_bell_is_heard_as_one() {
        val moments = moonSnapshots.single { it.name == "moonMoments_noBells" }
        compose.setContent { moments.content() }

        compose.onNode(hasText("القمر قرب عطارد") and hasText("بينهما ٢٫٢°")).assertExists()
    }

    private companion object {
        const val NO_RISE = "لا شروق اليوم"
        const val NO_NIGHTS = "لا تغرب الشمس في مدينتك هذه الأيام ، فلا ليلة تُعدّ."
        const val DASH = "—"
        const val PAGES = 3
    }
}
