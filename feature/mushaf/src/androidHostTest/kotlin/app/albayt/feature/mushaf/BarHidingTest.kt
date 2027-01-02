package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.ui.ScreenState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The reader's top bar hides by itself (design answers, B.6; docs/specs/screens.md, "The reader's bars hide by
 * themselves"), with real touches on the real screen: when it leaves, what brings it back, that its room stays and
 * the page never moves, and that the line over the page and the page bar never leave.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class BarHidingTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..52).associateWith { ScreenState.Content(wordPage(it)) },
        ),
    )

    @Test
    fun the_bar_leaves_four_seconds_after_the_last_touch_and_the_page_s_own_lines_stay() {
        show()
        assertBar(shown = true)
        pass(ALMOST)
        assertBar(shown = true)
        // A touch that asks for nothing, a finger drawn down the page, starts the wait again.
        touch { stroke() }
        assertEquals(emptyList<MushafIntent>(), barIntents())
        pass(ALMOST)
        assertBar(shown = true)
        pass(REST - ALMOST)
        assertBar(shown = false)
        assertEquals(listOf<MushafIntent>(MushafIntent.Rested), barIntents())
        // The line over the page and the page bar are the page's, not the bar's: they are still on the screen.
        PAGE_LINES.forEach { bounds(hasText(it)) }
    }

    @Test
    fun the_wait_does_not_run_while_a_finger_is_on_the_screen() {
        show()
        touch { down(center) }
        pass(REST * 2)
        assertBar(shown = true)
        // It leaves the screen away from where it came down: the touch asked for nothing.
        touch {
            moveBy(Offset(0f, STROKE.toPx()))
            up()
        }
        assertEquals(emptyList<MushafIntent>(), intents.filterNot { it is MushafIntent.Shown })
        pass(ALMOST)
        assertBar(shown = true)
        pass(REST - ALMOST)
        assertBar(shown = false)
    }

    @Test
    fun a_hidden_bar_keeps_its_room_so_the_page_never_moves_and_a_tap_on_its_room_brings_it_back() {
        show()
        val back = bounds(hasContentDescription(BACK))
        val page = pageBounds()
        pass(REST)
        assertBar(shown = false)
        assertEquals(page, pageBounds(), "nothing moved or changed its size when the bar left")

        // Where «رجوع» was: the control is not there to be pressed, and the tap is one outside the words.
        intents.clear()
        touch { click(Offset((back.left + back.right).toPx() / 2, (back.top + back.bottom).toPx() / 2)) }
        assertEquals(listOf<MushafIntent>(MushafIntent.TapOutside), intents)
        assertBar(shown = true)
        assertEquals(page, pageBounds(), "nor when it came back")
    }

    @Test
    fun a_tap_outside_the_words_hides_the_bar_and_the_next_one_shows_it() {
        show()
        intents.clear()
        // On the line over the page, on the page bar's words, between its two ends, and between two words of a line.
        tap(bounds(hasText("سورة آل عمران")))
        assertBar(shown = false)
        tap(bounds(hasText("من ٦٠٤")))
        assertBar(shown = true)
        tapOutside()
        assertBar(shown = false)
        val first = bounds(ayah(FIRST_ON_A_LINE))
        val second = bounds(ayah(FIRST_ON_A_LINE + 1))
        touch { click(Offset((first.left + second.right).toPx() / 2, (first.top + first.bottom).toPx() / 2)) }
        assertBar(shown = true)
        assertEquals(List<MushafIntent>(4) { MushafIntent.TapOutside }, intents, "each tap is told once")
    }

    @Test
    fun a_tap_on_the_top_bar_between_its_controls_hides_it_and_a_tap_on_the_player_bar_does_nothing() {
        state = state.copy(
            playback = PlaybackState(scope = PlayScope.FromHere(sampleAyah(1)), current = sampleAyah(1)),
            playingSurah = "آل عمران",
        )
        show()
        intents.clear()
        // The bar between two of its controls, and its caption, which asks for the reciter and for nothing of the page.
        val (one, other) = listOf("الآية السابقة", "الآية التالية").map { bounds(hasContentDescription(it)) }
            .sortedBy { it.left }
        touch { click(Offset(one.right.toPx() + 1, (one.top + one.bottom).toPx() / 2)) }
        touch { click(Offset(other.left.toPx() - 1, (one.top + one.bottom).toPx() / 2)) }
        assertEquals(emptyList<MushafIntent>(), intents, "the player bar is not paper")
        tap(bounds(hasText("آل عمران ١")))
        assertEquals(listOf<MushafIntent>(MushafIntent.AskReciter), intents)
        intents.clear()
        assertBar(shown = true)

        touch { click(Offset(centerX, IN_THE_BAR.toPx())) }
        assertEquals(listOf<MushafIntent>(MushafIntent.TapOutside), intents)
        assertBar(shown = false)
    }

    @Test
    fun a_tap_on_an_ayah_brings_the_bar_back_and_it_stays_while_the_ayah_is_selected() {
        show()
        pass(REST)
        assertBar(shown = false)
        intents.clear()
        tap(bounds(ayah(FIRST_ON_A_LINE)))
        assertEquals(1, intents.size, "the tap is the word's alone: $intents")
        assertEquals(AyahSpan(sampleAyah(FIRST_ON_A_LINE), sampleAyah(FIRST_ON_A_LINE)), state.selection)
        assertBar(shown = true)
        pass(REST * 3)
        assertBar(shown = true)

        // A tap outside the words clears the selection, as before; the bar is still there, and waits again.
        tapOutside()
        assertNull(state.selection)
        assertBar(shown = true)
        pass(ALMOST)
        assertBar(shown = true)
        pass(REST - ALMOST)
        assertBar(shown = false)
    }

    @Test
    fun a_page_turn_hides_the_bar_and_the_next_page_stands_where_the_first_stood() {
        show()
        val pageBar = bounds(hasText("الصفحة ٥٠"))
        // The Mushaf opens right to left: the next page comes from the left.
        touch { swipeRight() }
        assertEquals(51, state.current)
        assertBar(shown = false)
        assertEquals(pageBar, bounds(hasText("الصفحة ٥١")))
    }

    @Test
    fun the_bar_never_leaves_with_a_screen_reader_a_notice_or_a_page_that_is_not_there() {
        val held = listOf(
            state.copy(screenReader = true),
            state.copy(notice = Notice.Copied),
            state.copy(pages = state.pages + (50 to ScreenState.Loading)),
            state.copy(pages = state.pages + (50 to ScreenState.Offline(cached = null))),
        )
        show()
        for (holding in held) {
            state = holding
            compose.waitForIdle()
            pass(REST * 2)
            assertBar(shown = true)
        }
        assertEquals(emptyList<MushafIntent>(), barIntents(), "the wait does not even run")
    }

    @Test
    fun with_the_hiding_turned_off_the_bar_stays_until_the_person_taps_outside_the_words() {
        state = state.copy(look = ReadingLook(hideBars = false))
        show()
        pass(REST * 2)
        assertBar(shown = true)
        touch { swipeRight() }
        assertEquals(51, state.current)
        assertBar(shown = true)
        tapOutside()
        assertBar(shown = false)
    }

    private fun show() = compose.setContent {
        AppTheme {
            MushafScreen(
                state,
                { intent ->
                    intents += intent
                    state = state.after(intent)
                },
            )
        }
    }

    private fun barIntents() = intents.filterIsInstance<MushafIntent.Bar>()

    /** The bar is there with all three controls, or none of them is there for a finger or a screen reader. */
    private fun assertBar(shown: Boolean) {
        compose.waitForIdle()
        CONTROLS.forEach { compose.onAllNodes(hasContentDescription(it)).assertCountEquals(if (shown) 1 else 0) }
    }

    /** Where the page's own parts are: the line over it, a word in its middle, and the page bar. */
    private fun pageBounds(): List<DpRect> =
        PAGE_LINES.map { bounds(hasText(it)) } + bounds(ayah(FIRST_ON_A_LINE)) + bounds(ayah(LAST))

    /** The stop of ayah [number]: here it is one word, said after the ayah's name («آل عمران ، الآية ١٥، أول»). */
    private fun ayah(number: Int): SemanticsMatcher {
        val digits = number.toString().map { '٠' + (it - '0') }.joinToString("")
        return hasContentDescription("الآية $digits،", substring = true)
    }

    /** Where what [matcher] finds is on the screen. The pages beside the open one are laid out too, out of sight. */
    private fun bounds(matcher: SemanticsMatcher): DpRect {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(matcher)
        val seen = nodes.fetchSemanticsNodes().indices.map { nodes[it].getBoundsInRoot() }
            .filter { it.left >= 0.dp && it.right <= SCREEN && it.right > it.left }
        return seen.single()
    }

    private fun tap(place: DpRect) =
        touch { click(Offset((place.left + place.right).toPx() / 2, (place.top + place.bottom).toPx() / 2)) }

    /** A tap that is surely outside the words: in the page bar, between its two ends. */
    private fun tapOutside() {
        val bar = bounds(hasText("من ٦٠٤"))
        touch { click(Offset(centerX, (bar.top + bar.bottom).toPx() / 2)) }
    }

    /** A finger drawn down the upright page, where nothing scrolls: it is not a tap and turns no page. */
    private fun TouchInjectionScope.stroke() {
        down(center)
        moveBy(Offset(0f, STROKE.toPx()))
        up()
    }

    private fun pass(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun touch(gesture: TouchInjectionScope.() -> Unit) {
        // The ayah bar is a window of its own while it shows: the page is the first root.
        compose.onAllNodes(isRoot())[0].performTouchInput(gesture)
        compose.waitForIdle()
    }

    private companion object {
        const val BACK = "رجوع"
        val CONTROLS = listOf(BACK, "ابحث", "إعدادات القراءة")
        val PAGE_LINES = listOf("سورة آل عمران", "الجزء ٣ ، الحزب ٥", "الصفحة ٥٠", "من ٦٠٤")

        /** The design's wait, and a time safely short of it: a tap and the frames around it take a little. */
        const val REST = 4_000L
        const val ALMOST = 3_500L

        val SCREEN = 390.dp

        /** Inside the top bar's 60, between back and search. */
        val IN_THE_BAR = 30.dp

        /** Longer than a line is tall, so the finger leaves the word it came down on. */
        val STROKE = 80.dp

        /** The first word of the eighth line, and the page's last word. */
        const val FIRST_ON_A_LINE = 15
        const val LAST = 30
    }
}
