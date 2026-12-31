package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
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
import kotlin.test.assertTrue

/**
 * The radio's dock in the reader (docs/specs/screens/reader.md, "The radio on the Mushaf page"), laid out in the real
 * reader and read as a finger and a screen reader meet it: where it stands, what it says in each state, its two
 * parts and what each asks for, that it is the page's one control of the radio and never stands with the player bar,
 * and that it holds at the largest text on the narrowest phone and on a phone on its side.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class RadioOnPageTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    /** Page 50 of آل عمران, with the radio heard and the page's ayah on air. */
    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..51).associateWith { ScreenState.Content(samplePage(it)) },
            radio = RadioOnPage(heard = true, surah = "آل عمران"),
            onAirAyah = sampleAyah(50),
        ),
    )

    @Test
    fun the_dock_stands_between_the_page_and_its_page_bar_with_the_station_the_surah_on_air_and_stop() {
        show()
        val words = bounds(WORDS)
        val stop = bounds(STOP)
        val pageBar = bounds(hasText("من ٦٠٤"))
        val lastLine = thePagesAyah()
        assertTrue(words.top >= lastLine.bottom, "the dock is under the page's last line: $words, $lastLine")
        assertTrue(words.bottom <= pageBar.top, "and over the page bar: $words, $pageBar")
        // Right to left: the words at the dock's start, stop at its end.
        assertTrue(words.left >= stop.right, "stop is at the end: $words, $stop")
        assertTrue(stop.left >= EDGE && words.right <= SCREEN - EDGE, "inside the page's sides: $words, $stop")
        // It is the radio's one control on the page, and the recitation has none.
        compose.onAllNodes(STOP).assertCountEquals(1)
        compose.onAllNodes(hasContentDescription("أغلق المشغّل")).assertCountEquals(0)
        compose.onAllNodes(hasText("١×")).assertCountEquals(0)
    }

    @Test
    fun its_words_ask_for_the_radios_page_and_its_stop_stops_and_each_is_a_whole_target() {
        show()
        listOf(bounds(WORDS), bounds(STOP)).forEach { part ->
            assertTrue(part.height >= TARGET && part.width >= TARGET, "a whole target: $part")
        }
        compose.onNode(WORDS).performClick()
        compose.onNode(STOP).performClick()
        assertEquals(listOf(MushafIntent.OpenRadio, MushafIntent.StopRadio), asked())
        // A screen reader hears the station and the line as one button, and stop by what it does.
        compose.onNode(WORDS).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, ROLE_BUTTON))
        compose.onNode(STOP).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun a_tap_on_the_dock_beside_its_parts_does_nothing_while_one_on_the_paper_hides_the_top_bar() {
        show()
        val words = bounds(WORDS)
        // In the dock's own margin, beside its frame.
        tap(x = BESIDE, y = words.top + words.height / 2)
        assertEquals(emptyList(), asked(), "the dock is not the page's paper")
        // On the page bar under it, between its two ends: that is the page's own, outside the words.
        val pageBar = bounds(hasText("من ٦٠٤"))
        tap(x = SCREEN / 2, y = pageBar.top + pageBar.height / 2)
        assertEquals(listOf<MushafIntent>(MushafIntent.TapOutside), asked())
    }

    @Test
    fun while_the_sound_is_on_its_way_the_dock_says_so_and_its_button_still_stops() {
        state = state.copy(radio = RadioOnPage(heard = false), onAirAyah = null)
        show()
        compose.onNode(hasText(STATION) and hasText("يُحمَّل الصوت")).assertExists()
        compose.onAllNodes(hasText("على الهواء", substring = true)).assertCountEquals(0)
        compose.onNode(STOP).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "يُحمَّل الصوت"))
        compose.onNode(STOP).performClick()
        assertEquals(listOf<MushafIntent>(MushafIntent.StopRadio), asked())
    }

    @Test
    fun without_the_surahs_name_the_dock_says_on_air_alone_and_never_an_ayah() {
        state = state.copy(radio = RadioOnPage(heard = true, surah = null))
        show()
        compose.onNode(hasText(STATION) and hasText("على الهواء")).assertExists()
        // The ayah on air is lit on the page; the dock names none, in any state.
        compose.onAllNodes(hasText("الآية", substring = true)).assertCountEquals(0)
    }

    @Test
    fun a_radio_that_is_off_has_no_dock_and_the_page_has_its_height_back() {
        show()
        val with = bounds(hasText("من ٦٠٤")).top
        val line = thePagesAyah().bottom
        state = state.copy(radio = null, onAirAyah = null)
        compose.waitForIdle()
        compose.onAllNodes(STOP).assertCountEquals(0)
        compose.onAllNodes(hasText(STATION)).assertCountEquals(0)
        assertEquals(with, bounds(hasText("من ٦٠٤")).top, "the page bar stands where it stood")
        assertTrue(thePagesAyah().bottom > line, "the page's lines have the dock's room")
    }

    @Test
    fun a_recitation_has_the_slot_with_its_own_bar_and_the_dock_is_not_drawn_with_it() {
        val ayah = sampleAyah(50)
        state = state.copy(
            radio = null,
            onAirAyah = null,
            playback = PlaybackState(PlayScope.FromHere(ayah), ayah, playing = true),
            playingSurah = "آل عمران",
        )
        show()
        compose.onAllNodes(hasContentDescription("أغلق المشغّل")).assertCountEquals(1)
        compose.onAllNodes(STOP).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_both_parts_are_whole_and_the_page_keeps_its_lines() {
        show(fontScale = 2f)
        val words = bounds(WORDS)
        val stop = bounds(STOP)
        // In whole pixels: at a place that is no whole dp, a float says a target of 48 is a hair less.
        val drawn = compose.onNode(STOP).fetchSemanticsNode().size
        val target = with(compose.density) { TARGET.roundToPx() }
        assertTrue(drawn.height >= target && drawn.width >= target, "stop is a whole target: $stop")
        assertTrue(words.height >= TARGET, "so are the words: $words")
        assertTrue(stop.left >= 0.dp && words.right <= NARROW_SCREEN, "nothing is off the screen: $words, $stop")
        assertTrue(words.left >= stop.right, "the words end before stop: $words, $stop")
        val pageBar = bounds(hasText("من ٦٠٤"))
        assertTrue(words.bottom <= pageBar.top, "the dock is over the page bar: $words, $pageBar")
        val last = thePagesAyah()
        assertTrue(last.bottom <= words.top, "all fifteen lines are over the dock: $last, $words")
        assertTrue(last.top > bounds(hasContentDescription("رجوع")).bottom, "and under the top bar")
        // A screen reader still hears the line whole, though it is cut for the eye.
        compose.onNode(WORDS).assertExists()
    }

    @Test
    @Config(qualifiers = "w844dp-h390dp-land-xxhdpi")
    fun on_a_phone_on_its_side_the_dock_stays_at_the_foot_under_the_scrolled_page() {
        show()
        val words = bounds(WORDS)
        val stop = bounds(STOP)
        assertTrue(words.bottom <= SIDEWAYS_HEIGHT && stop.bottom <= SIDEWAYS_HEIGHT, "on the screen: $words, $stop")
        assertTrue(words.top > SIDEWAYS_HEIGHT / 2, "at its foot: $words")
        assertTrue(stop.height >= TARGET && stop.width >= TARGET && words.height >= TARGET, "whole targets")
        assertTrue(words.left >= stop.right, "stop is at the end: $words, $stop")
        compose.onNode(STOP).performClick()
        assertEquals(listOf<MushafIntent>(MushafIntent.StopRadio), asked())
    }

    /** What was asked of the reader, the pages' own coming and going left out. */
    private fun asked(): List<MushafIntent> = intents.filterNot { it is MushafIntent.Shown }

    /** The open page's one ayah, which fills its fifteen lines: its foot is the foot of the page's last line. */
    private fun thePagesAyah(): DpRect {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(hasContentDescription("آل عمران ، الآية ٥٠", substring = true))
        return nodes[0].getBoundsInRoot()
    }

    private fun tap(x: Dp, y: Dp) {
        compose.onAllNodes(isRoot())[0].performTouchInput { click(Offset(x.toPx(), y.toPx())) }
        compose.waitForIdle()
    }

    private fun show(fontScale: Float = 1f) = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            AppTheme { MushafScreen(state, { intents += it }) }
        }
    }

    private fun bounds(matcher: SemanticsMatcher): DpRect {
        compose.waitForIdle()
        return compose.onNode(matcher).getBoundsInRoot()
    }

    private companion object {
        const val STATION = "علي جابر"

        /** The dock's words are one thing to press: the station over the line that says what is on air. */
        val WORDS: SemanticsMatcher = hasText(STATION) and hasText("على الهواء ، الآن: سورة آل عمران")
        val STOP: SemanticsMatcher = hasContentDescription("أوقف الإذاعة")
        val ROLE_BUTTON = Role.Button

        val SCREEN = 390.dp
        val NARROW_SCREEN = 320.dp
        val SIDEWAYS_HEIGHT = 390.dp
        val TARGET = 48.dp

        /** The dock's frame begins 10 from the page's sides; its words and its stop are inside it. */
        val EDGE = 10.dp

        /** A point in the dock's own margin, beside its frame. */
        val BESIDE = 4.dp
    }
}
