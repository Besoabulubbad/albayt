package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.SleepTimer
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «إعدادات الإذاعة» (design v10 R3; docs/specs/screens/dhikr.md, "The radio's settings (R3)"), the sheet the gear of
 * the radio's own page opens, read and pressed as a screen reader and a finger do: its title, the timer's four
 * segments and what each is heard as, the time left while a timer counts, its one switch, that the three switches
 * which would do nothing today are not there, and that all of it is whole at 320 dp at the largest text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class RadioSettingsTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<RadioIntent>()
    private var state by mutableStateOf(RadioUiState())
    private var textScale by mutableStateOf(1f)

    private val saidByItself = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
    private val chosen = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)
    private val notChosen = SemanticsMatcher.expectValue(SemanticsProperties.Selected, false)
    private val segment = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val switch = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

    private val onAir = RadioAir.Playing(surah = "البقرة", next = "آل عمران")

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    /** The radio's page with its settings open over it. */
    private fun show(
        air: RadioAir = RadioAir.Stopped,
        timer: SleepTimer? = SleepTimer.Off,
        left: Int? = null,
        autoplay: Boolean? = false,
    ) {
        state = RadioUiState(air, timer, left, autoplay, settingsOpen = true)
        compose.setContent { Scaled { AppTheme { RadioScreen(state, { sent += it }, still = true) } } }
        compose.waitForIdle()
    }

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    /** Where all of [node] is, also the part that an edge cuts. */
    private fun whole(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot().rect()

    @Test
    fun the_settings_are_a_sheet_with_its_title_the_timers_four_segments_and_one_switch() {
        show(onAir, SleepTimer.Thirty)
        compose.onNode(hasText(SETTINGS) and heading).assertExists()
        compose.onNode(hasText("مؤقت النوم") and heading).assertExists()
        // «١٥ د» is drawn, and heard whole; the one that holds is the one selected.
        compose.onNode(hasText("مطفأ") and hasContentDescription("مطفأ") and notChosen and segment).assertExists()
        compose.onNode(hasText("١٥ د") and hasContentDescription("١٥ دقيقة") and notChosen and segment).assertExists()
        compose.onNode(hasText("٣٠ د") and hasContentDescription("٣٠ دقيقة") and chosen and segment).assertExists()
        compose.onNode(hasText("ساعة") and hasContentDescription("ساعة") and notChosen and segment).assertExists()
        compose.onAllNodes(segment).assertCountEquals(SEGMENTS)
        compose.onAllNodes(chosen).assertCountEquals(1)
        // One switch: the three that would do nothing today are not drawn.
        compose.onAllNodes(switch).assertCountEquals(1)
        compose.onNode(hasText(AUTOPLAY) and hasText("تكمل آخر محطة") and switch).assertExists()
        val waiting = listOf("أوقفها عند بدء البث", "توفير البيانات", "أظهرها على شاشة القفل")
        waiting.forEach { assertEquals(0, says(it), it) }
    }

    @Test
    fun a_press_on_a_segment_chooses_it_and_the_one_that_holds_can_be_pressed_too() {
        show(onAir, SleepTimer.Thirty)
        compose.onNode(hasText("ساعة") and segment).performClick()
        compose.onNode(hasText("٣٠ د") and segment and chosen).performClick()
        compose.onNode(hasText("مطفأ") and segment).performClick()
        compose.onNode(hasText("١٥ د") and segment).performClick()
        assertEquals(
            listOf<RadioIntent>(
                RadioIntent.ChooseTimer(SleepTimer.Sixty),
                RadioIntent.ChooseTimer(SleepTimer.Thirty),
                RadioIntent.ChooseTimer(SleepTimer.Off),
                RadioIntent.ChooseTimer(SleepTimer.Fifteen),
            ),
            sent,
            "each press asks for its choice, and none closes the sheet",
        )
        // The segment follows the state, not the press.
        state = state.copy(sleepTimer = SleepTimer.Sixty)
        compose.waitForIdle()
        compose.onNode(hasText("ساعة") and segment).assert(chosen)
        compose.onAllNodes(chosen).assertCountEquals(1)
    }

    @Test
    fun while_a_timer_counts_the_settings_say_the_time_left_in_the_rows_words_and_never_by_themselves() {
        show(onAir, SleepTimer.Thirty, left = 12)
        // Once in the row under the sheet, once in the sheet.
        assertEquals(2, says("بقيت ١٢ دقيقة"))
        listOf(1 to "بقيت دقيقة واحدة", 2 to "بقيت دقيقتان", 5 to "بقيت ٥ دقائق", 0 to "حتى نهاية الآية").forEach {
            state = state.copy(sleepMinutesLeft = it.first)
            compose.waitForIdle()
            assertEquals(2, says(it.second), it.second)
        }
        compose.onAllNodes(saidByItself).assertCountEquals(0)

        // With none counting, the sheet says no time: the segment that holds says the choice.
        state = state.copy(sleepMinutesLeft = null)
        compose.waitForIdle()
        assertEquals(0, says("بقيت"))
        assertEquals(0, says("حتى نهاية الآية"))
    }

    /** The design's answers of 30 December 2026, "The radio's sheet with one switch". */
    @Test
    @Config(sdk = [36], qualifiers = "w260dp-h844dp-xxhdpi")
    fun where_the_label_and_the_time_left_no_longer_share_a_line_the_time_is_under_the_label_over_the_segments() {
        textScale = LARGEST
        show(onAir, SleepTimer.Thirty, left = 12)
        val screen = compose.onRoot().getBoundsInRoot().rect()
        val label = whole(compose.onNode(hasText("مؤقت النوم") and heading))
        // The time left is said twice, in the page's row and in the sheet: the sheet's is the lower one.
        val left = compose.onAllNodes(hasText("بقيت ١٢ دقيقة"))
        val inSheet = (0 until left.fetchSemanticsNodes().size).map { whole(left[it]) }.maxBy { it.top }
        val segments = whole(compose.onNode(hasText("مطفأ") and segment))
        assertTrue(inSheet.top >= label.bottom, "under the label: $label $inSheet")
        assertTrue(inSheet.bottom <= segments.top, "over the segments: $inSheet $segments")
        assertTrue(abs(inSheet.right - label.right) <= PIXEL, "from the line's start, as the label: $label $inSheet")
        listOf(label, inSheet).forEach {
            assertTrue(it.left >= screen.left && it.right <= screen.right, "inside the screen: $it")
        }
    }

    @Test
    fun the_switch_is_a_whole_row_that_says_whether_it_is_on_and_a_press_asks_for_the_other() {
        show()
        val row = compose.onNode(hasText(AUTOPLAY) and switch)
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "مغلق"))
            .assertHeightIsAtLeast(TARGET)
            .performClick()
        assertEquals(listOf<RadioIntent>(RadioIntent.Autoplay(on = true)), sent)

        state = state.copy(autoplay = true)
        compose.waitForIdle()
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "مفعّل")).performClick()
        assertEquals(RadioIntent.Autoplay(on = false), sent.last())
    }

    @Test
    fun the_sheet_does_not_open_before_the_kept_choices_are_read() {
        show(timer = null, autoplay = null)
        assertEquals(0, says(AUTOPLAY))
        compose.onAllNodes(segment).assertCountEquals(0)

        state = state.copy(sleepTimer = SleepTimer.Fifteen, autoplay = true)
        compose.waitForIdle()
        compose.onNode(hasText("١٥ د") and segment).assert(chosen)
        compose.onNode(hasText(AUTOPLAY) and switch)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "مفعّل"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h568dp-xhdpi")
    fun at_320_and_the_largest_text_the_sheets_segments_and_switch_are_all_inside_the_screen_and_pressed() {
        textScale = LARGEST
        show(onAir, SleepTimer.Thirty, left = 12, autoplay = true)
        val screen = compose.onRoot().getBoundsInRoot().rect()
        val segments = listOf("مطفأ", "١٥ د", "٣٠ د", "ساعة").map { compose.onNode(hasText(it) and segment) }
        val toggle = compose.onNode(hasText(AUTOPLAY) and switch)
        (segments + toggle).forEach { part ->
            // Nothing of it is cut by the sheet's edge or the screen's.
            val at = part.getBoundsInRoot().rect()
            assertEquals(whole(part), at, "all of it shows")
            assertTrue(at.left >= 0f && at.right <= screen.right && at.bottom <= screen.bottom, "$at in $screen")
        }
        toggle.assertHeightIsAtLeast(TARGET)
        segments.last().performClick()
        toggle.performClick()
        assertEquals(
            listOf(RadioIntent.ChooseTimer(SleepTimer.Sixty), RadioIntent.Autoplay(on = false)),
            sent,
        )
    }

    private companion object {
        const val SETTINGS = "إعدادات الإذاعة"
        const val AUTOPLAY = "شغّلها عند فتح ذِكر"
        const val SEGMENTS = 4
        const val LARGEST = 2f

        /** A pixel, at 3 pixels a dp, and a little for rounding. */
        const val PIXEL = 0.4f
        val TARGET = 48.dp
    }
}
