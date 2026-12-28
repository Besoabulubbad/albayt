package app.albayt.feature.mushaf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.domain.PageMargins
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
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
 * The reader's bars as Q2 draws them (docs/specs/screens.md, "The reader's bars"): the top bar's three controls and
 * what each asks for, the line over each page, and the two ends of the page bar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderBarsTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    /** Page 50 in آل عمران, and the next page under another surah, juz and hizb. */
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = mapOf(
                50 to ScreenState.Content(samplePage(50)),
                51 to ScreenState.Content(samplePage(51).copy(surah = NISA, juz = 4, hizb = 8)),
            ),
        ),
    )

    @Test
    fun the_bar_has_back_search_and_the_reading_settings_and_no_way_to_the_index_of_its_own() {
        show()
        listOf("رجوع", "ابحث", "إعدادات القراءة").forEach { compose.onNodeWithContentDescription(it).performClick() }
        assertEquals(
            listOf(MushafIntent.Back, MushafIntent.OpenSearch, MushafIntent.Settings(open = true)),
            intents.filterNot { it is MushafIntent.Shown },
        )
        listOf("الفهرس", "السور").forEach { compose.onAllNodes(hasContentDescription(it)).assertCountEquals(0) }
        // The switch «قراءة ، دراسة» joins with «دراسة»: nothing of it is drawn yet.
        listOf("قراءة", "دراسة").forEach { compose.onAllNodes(hasText(it)).assertCountEquals(0) }
    }

    @Test
    fun the_bar_s_controls_stand_at_its_two_ends() {
        show()
        val back = bounds(hasContentDescription("رجوع"))
        val search = bounds(hasContentDescription("ابحث"))
        val menu = bounds(hasContentDescription("إعدادات القراءة"))
        // Right to left: back at the start, then search and the ⋮ at the end.
        assertTrue(back.left > search.right, "back is at the start: $back, search $search")
        assertTrue(search.left >= menu.right, "the ⋮ is the last at the end: $search, $menu")
        assertTrue(back.right > SCREEN - EDGE && menu.left < EDGE, "the bar runs from edge to edge: $back, $menu")
    }

    @Test
    fun the_line_over_the_page_names_the_surah_and_the_place_in_line_with_the_verse() {
        show()
        val surah = bounds(hasText("سورة آل عمران"))
        val place = bounds(hasText("الجزء ٣ ، الحزب ٥"))
        val word = bounds(hasContentDescription("آل عمران ، الآية ٥٠", substring = true))
        assertTrue(surah.left > place.left, "the surah is at the start and the place at the end: $surah, $place")
        assertTrue(surah.bottom <= word.top, "the line is over the page's first line: $surah, $word")
        // The page's margin is the narrow one unless the person chose otherwise.
        assertEquals(SCREEN - NARROW, surah.right)
        assertEquals(NARROW, place.left)
        // «الربع» is no longer said: the board's line has the juz and the hizb.
        compose.onAllNodes(hasText("الربع", substring = true)).assertCountEquals(0)

        state = state.copy(look = ReadingLook(margins = PageMargins.Normal))
        compose.waitForIdle()
        assertEquals(SCREEN - NORMAL, bounds(hasText("سورة آل عمران")).right)
        assertEquals(NORMAL, bounds(hasText("الجزء ٣ ، الحزب ٥")).left)
        assertEquals(NORMAL, bounds(hasText("من ٦٠٤")).left)
    }

    @Test
    fun the_surah_over_the_page_is_a_heading() {
        show()
        compose.onNodeWithText("سورة آل عمران").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    @Test
    fun the_page_bar_has_the_page_at_its_start_and_the_count_at_its_end_under_the_page() {
        show()
        val page = bounds(hasText("الصفحة ٥٠"))
        val of = bounds(hasText("من ٦٠٤"))
        assertTrue(page.left > of.left, "the page is at the start and the count at the end: $page, $of")
        assertEquals(SCREEN - NARROW, page.right)
        assertEquals(NARROW, of.left)
        assertTrue(page.top > bounds(hasText("سورة آل عمران")).bottom, "the page bar is under the page")
    }

    @Test
    fun each_page_carries_its_own_line_and_the_page_bar_follows_the_page() {
        show()
        // The Mushaf opens right to left: the next page comes from the left.
        compose.onAllNodes(isRoot())[0].performTouchInput { swipeRight() }
        compose.waitForIdle()
        val surah = bounds(hasText("سورة النساء"))
        assertTrue(surah.right <= SCREEN && surah.left >= 0.dp, "the next page's line came with it: $surah")
        assertEquals(NARROW, bounds(hasText("الجزء ٤ ، الحزب ٨")).left)
        compose.onNodeWithText("الصفحة ٥١").assertExists()
    }

    /**
     * A person who searches from the page, or jumps to a verse, comes back to the page they left. The reader said the
     * page it was first opened at: the number under the page was wrong, and a recitation's page was not followed.
     */
    @Test
    fun come_back_to_from_another_screen_the_reader_is_at_the_page_that_was_left() {
        val away = StateRestorationTester(compose)
        away.setContent { Reader() }
        compose.onAllNodes(isRoot())[0].performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onNodeWithText("الصفحة ٥١").assertExists()
        intents.clear()
        away.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(
            listOf<MushafIntent>(MushafIntent.Shown(51, turned = false)),
            intents.filter { it is MushafIntent.Shown },
        )
        compose.onNodeWithText("الصفحة ٥١").assertExists()
    }

    @Test
    fun a_page_that_is_not_there_yet_keeps_the_room_of_its_line() {
        state = state.copy(pages = mapOf(50 to ScreenState.Loading))
        show()
        val empty = bounds(hasText("من ٦٠٤")).top
        state = state.copy(pages = mapOf(50 to ScreenState.Content(samplePage(50))))
        compose.waitForIdle()
        assertEquals(empty, bounds(hasText("من ٦٠٤")).top, "nothing moved when the page came")
        val word = bounds(hasContentDescription("آل عمران ، الآية ٥٠", substring = true))
        assertTrue(bounds(hasText("سورة آل عمران")).bottom <= word.top, "the line had its room before its words")
    }

    private fun show() = compose.setContent { Reader() }

    @Composable
    private fun Reader() = AppTheme {
        MushafScreen(
            state,
            { intent ->
                intents += intent
                // As the ViewModel does: the page on screen is the current one.
                if (intent is MushafIntent.Shown) state = state.copy(current = intent.page)
            },
        )
    }

    private fun bounds(matcher: SemanticsMatcher): DpRect {
        compose.waitForIdle()
        return compose.onNode(matcher).getBoundsInRoot()
    }

    private companion object {
        val NISA = Surah(4, "النساء", 176, RevelationPlace.Medinan, 92, 77)
        val SCREEN = 390.dp
        val NARROW = 8.dp
        val NORMAL = 16.dp

        /** A bar's first and last controls are within this of the screen's edges. */
        val EDGE = 16.dp
    }
}
