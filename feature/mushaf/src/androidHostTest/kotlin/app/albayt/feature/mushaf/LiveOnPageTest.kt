package app.albayt.feature.mushaf

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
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
 * The dock of a live in the reader (docs/specs/live-heard-beside.md, "The dock"), laid out in the real reader and read
 * as a finger and a screen reader meet it: where it stands, every line it may have, what its two parts ask for, and
 * that it holds at the largest text on the narrowest phone. How its frame lies on a phone on its side, and what a tap
 * beside its parts does, are the radio's, whose frame it is ([RadioOnPageTest]).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class LiveOnPageTest {

    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<MushafIntent>()

    private var state by mutableStateOf(
        MushafUiState(
            opening = 50,
            look = ReadingLook(),
            current = 50,
            fonts = inDigitalKhatt,
            pages = (49..51).associateWith { ScreenState.Content(samplePage(it)) },
            live = LiveOnPage(TITLE, HeardNow.Reciting(HeardPlace("البقرة", 152))),
        ),
    )

    @Test
    fun the_dock_stands_over_the_page_bar_with_the_lives_title_its_place_and_the_square_at_its_end() {
        show()
        val words = bounds(hasText(TITLE) and hasText("مباشر ، تلاوة ، البقرة ١٥٢"))
        val stop = bounds(STOP)
        assertTrue(words.bottom <= bounds(hasText("من ٦٠٤")).top, "over the page bar")
        assertTrue(words.left >= stop.right, "stop is at the end: $words, $stop")
        listOf(words, stop).forEach { part ->
            assertTrue(part.height >= TARGET && part.width >= TARGET, "a whole target: $part")
        }
        // It is the page's one control of the one sound.
        compose.onAllNodes(STOP).assertCountEquals(1)
        compose.onAllNodes(hasContentDescription("أوقف الإذاعة")).assertCountEquals(0)
        compose.onAllNodes(hasContentDescription("أغلق المشغّل")).assertCountEquals(0)

        compose.onNode(hasText(TITLE)).performClick()
        compose.onNode(STOP).performClick()
        assertEquals(listOf(MushafIntent.OpenLive, MushafIntent.StopLive), asked())
    }

    @Test
    fun every_state_of_the_live_has_its_own_line_and_the_same_square() {
        show()
        val lines = mapOf(
            HeardNow.Reciting(HeardPlace("آل عمران", 7)) to "مباشر ، تلاوة ، آل عمران ٧",
            HeardNow.Reciting(null) to "مباشر ، تلاوة",
            HeardNow.Break to "مباشر ، استراحة",
            HeardNow.ReciterAway to "انقطع اتصال القارئ",
            HeardNow.Returning to "انقطع الاتصال ، نعيد المحاولة.",
            HeardNow.Joining to JOINING,
        )
        lines.forEach { (now, line) ->
            state = state.copy(live = LiveOnPage(TITLE, now))
            compose.waitForIdle()
            compose.onNode(hasText(TITLE) and hasText(line)).assertExists("$now")
            compose.onNode(STOP).assertExists("$now")
        }
        // On its way: a screen reader hears that of the button too, which stops all the same.
        compose.onNode(STOP).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, JOINING))
        compose.onNode(STOP).performClick()
        assertEquals(listOf<MushafIntent>(MushafIntent.StopLive), asked())
    }

    @Test
    fun a_live_with_no_title_yet_is_named_by_what_it_is() {
        state = state.copy(live = LiveOnPage(null, HeardNow.Joining))
        show()
        compose.onNode(hasText("البث المباشر") and hasText(JOINING)).assertExists()
    }

    @Test
    fun a_recitation_has_the_slot_with_its_own_bar_and_the_lives_dock_is_not_drawn_with_it() {
        val ayah = sampleAyah(50)
        state = state.copy(
            playback = PlaybackState(PlayScope.FromHere(ayah), ayah, playing = true),
            playingSurah = "آل عمران",
        )
        show()
        compose.onAllNodes(hasContentDescription("أغلق المشغّل")).assertCountEquals(1)
        compose.onAllNodes(STOP).assertCountEquals(0)
    }

    @Test
    fun a_sound_that_stopped_is_said_in_the_line_at_the_pages_foot() {
        state = state.copy(live = null, notice = Notice.LiveNotHeard)
        show()
        compose.onNode(hasText("توقّف صوت البث.")).assertExists()
        compose.onAllNodes(STOP).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_both_parts_are_whole() {
        show(fontScale = 2f)
        val words = bounds(hasText(TITLE))
        val stop = bounds(STOP)
        // In whole pixels: at a place that is no whole dp, a float says a target of 48 is a hair less.
        val drawn = compose.onNode(STOP).fetchSemanticsNode().size
        val target = with(compose.density) { TARGET.roundToPx() }
        assertTrue(drawn.height >= target && drawn.width >= target, "stop is a whole target: $stop")
        assertTrue(words.height >= TARGET, "so are the words: $words")
        assertTrue(stop.left >= 0.dp && words.right <= NARROW_SCREEN, "nothing is off the screen: $words, $stop")
        assertTrue(words.left >= stop.right, "the words end before stop: $words, $stop")
        assertTrue(words.bottom <= bounds(hasText("من ٦٠٤")).top, "the dock is over the page bar")
    }

    /** What was asked of the reader, the pages' own coming and going left out. */
    private fun asked(): List<MushafIntent> = intents.filterNot { it is MushafIntent.Shown }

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
        const val TITLE = "تلاوة المساء"
        const val JOINING = "جارٍ وصل الصوت"
        val STOP: SemanticsMatcher = hasContentDescription("أوقف البث")
        val NARROW_SCREEN = 320.dp
        val TARGET = 48.dp
    }
}
