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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The ذِكر page's frame (design v10 W2c; docs/specs/screens.md, "ذِكر"), read and pressed as a screen reader and a
 * finger do: what the top bar and each card say, which part of the radio's card asks for what, that nothing on the
 * page says what is on air, how «قريبًا» is said, and that the radio's card is reached at every size of text and on
 * a phone on its side.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // words are measured as a phone measures them
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class DhikrScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val sent = mutableListOf<DhikrIntent>()
    private var state by mutableStateOf(DhikrUiState())
    private var textScale by mutableStateOf(1f)
    private var onScreen by mutableStateOf(true)

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
    private val saidByItself = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun show() {
        compose.setContent { Scaled { AppTheme { if (onScreen) DhikrScreen(state, { sent += it }) } } }
        compose.waitForIdle()
    }

    private fun radioCard() = compose.onNode(hasText(RADIO) and hasText(STATION) and button)

    private fun dailyCard() = compose.onNode(hasText(DAILY) and hasText(SOON))

    private fun dial() = compose.onNodeWithContentDescription(PLAY)

    @Test
    fun the_top_bar_names_the_page_and_back_leaves_it() {
        show()
        compose.onNodeWithText(TITLE).assertExists()
        compose.onNodeWithContentDescription(BACK).performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.Back), sent)
    }

    @Test
    fun the_radios_card_is_one_button_that_says_its_title_the_station_and_soon() {
        show()
        radioCard().assert(hasText(SOON)).assertHasClickAction().assertIsEnabled()
        // It is stopped: nothing on the page says what is on air, or that a press will play.
        listOf("الآن", "سورة", "على الهواء", "اضغط للاستماع", "تحتاج اتصالًا").forEach { word ->
            compose.onAllNodes(hasText(word, substring = true)).assertCountEquals(0)
        }
    }

    @Test
    fun the_dial_is_stopped_and_is_a_button_of_its_own_with_a_whole_target() {
        show()
        dial().assert(button and quiet).assertIsEnabled()
        dial().assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
        compose.onAllNodesWithContentDescription(STOP).assertCountEquals(0)
        // It stands inside the radio's card, and is not the card.
        val card = radioCard().getBoundsInRoot().rect()
        val target = dial().getBoundsInRoot().rect()
        assertTrue(card.contains(target.center), "the dial $target is in the card $card")
        assertTrue(target.width < card.width && target.height < card.height)
    }

    @Test
    fun a_press_on_the_cards_words_asks_for_the_radios_page_and_a_press_on_the_dial_asks_to_play() {
        show()
        // The dial stands in the card's middle, so the card is pressed on its words, under the dial.
        radioCard().performTouchInput { click(percentOffset(HALF, NEAR_THE_FOOT)) }
        assertEquals(listOf<DhikrIntent>(DhikrIntent.OpenRadio), sent)
        dial().performClick()
        assertEquals(listOf(DhikrIntent.OpenRadio, DhikrIntent.PlayRadio), sent)
    }

    @Test
    fun the_daily_readings_card_is_read_as_one_says_soon_and_is_not_a_button() {
        show()
        dailyCard().assertExists()
        dailyCard().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
        dailyCard().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
        dailyCard().performTouchInput { click() }
        assertEquals(emptyList(), sent, "a tap on it does nothing")
    }

    @Test
    fun the_daily_reading_is_at_the_start_and_the_radio_at_the_end_under_the_top_bar() {
        show()
        val title = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        val daily = dailyCard().getBoundsInRoot().rect()
        val radio = radioCard().getBoundsInRoot().rect()
        assertEquals(daily.top, radio.top, HAIR, "side by side")
        assertTrue(daily.top >= title.bottom, "under the top bar")
        // The page reads from the right: the start is the right side.
        assertTrue(daily.left > radio.right, "«تلاوة اليوم» $daily is at the start, the radio $radio at the end")
    }

    @Test
    fun soon_is_said_in_a_line_of_its_own_that_a_screen_reader_hears_and_then_asks_to_go() {
        show()
        // Each card says it as part of itself; no line says it yet.
        compose.onAllNodes(hasText(SOON)).assertCountEquals(2)
        compose.onAllNodes(saidByItself).assertCountEquals(0)

        state = DhikrUiState(soon = true)
        compose.waitForIdle()
        compose.onNode(saidByItself and (hasText(SOON) or hasAnyDescendant(hasText(SOON)))).assertExists()
        // The cards are as they were under it.
        radioCard().assertExists()
        dailyCard().assertExists()
        assertEquals(emptyList(), sent, "the line has not been shown long enough yet")

        compose.mainClock.advanceTimeBy(SOON_MS)
        compose.waitForIdle()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.SoonShown), sent)

        state = DhikrUiState(soon = false)
        compose.waitForIdle()
        compose.onAllNodes(saidByItself).assertCountEquals(0)
    }

    @Test
    fun a_page_left_while_soon_shows_takes_the_line_down_so_it_is_not_there_on_return() {
        state = DhikrUiState(soon = true)
        show()
        compose.onAllNodes(saidByItself).assertCountEquals(1)
        assertEquals(emptyList(), sent)

        // The person goes to another page before the line's time is over: the timer goes with the page.
        onScreen = false
        compose.waitForIdle()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.SoonShown), sent, "the page said the line is done as it left")
    }

    @Test
    fun from_large_text_the_radios_card_stands_under_the_other_and_still_asks_for_both_things() {
        textScale = LARGEST
        show()
        val daily = dailyCard().getBoundsInRoot().rect()
        val radio = radioCard().getBoundsInRoot().rect()
        assertTrue(radio.top >= daily.bottom, "one over the other at 200%: $daily, $radio")
        assertEquals(daily.width, radio.width, HAIR, "each as wide as the page")
        dial().assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
        dial().performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.PlayRadio), sent)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun on_a_phone_on_its_side_at_the_largest_text_the_radios_card_is_reached_by_scrolling() {
        textScale = LARGEST
        show()
        val screen = compose.onRoot().getBoundsInRoot().rect()
        assertTrue(screen.height <= SHORT, "the screen is short: $screen")
        // The top bar and the two cards, one over the other, are taller than the screen: the radio's card is cut.
        assertNotEquals(whole(radioCard()), radioCard().getBoundsInRoot().rect(), "the card is not all on screen")

        // The page scrolls under its top bar, which stays.
        radioCard().performScrollTo()
        compose.waitForIdle()
        val card = radioCard().getBoundsInRoot().rect()
        assertEquals(whole(radioCard()), card, "all of the card is on the screen now")
        val bar = compose.onNodeWithText(TITLE).getBoundsInRoot().rect()
        assertTrue(bar.top >= 0f && bar.bottom <= card.top, "the top bar $bar stays over the card $card")

        radioCard().performTouchInput { click(percentOffset(HALF, NEAR_THE_FOOT)) }
        dial().performClick()
        assertEquals(listOf(DhikrIntent.OpenRadio, DhikrIntent.PlayRadio), sent)
    }

    /** Where all of [node] is, also the part that the edge of the page cuts. */
    private fun whole(node: SemanticsNodeInteraction) = node.getUnclippedBoundsInRoot().rect()

    private companion object {
        const val TITLE = "الذكر"
        const val BACK = "رجوع"
        const val DAILY = "تلاوة اليوم"
        const val SOON = "قريبًا"
        const val RADIO = "القرآن"
        const val STATION = "علي جابر"
        const val PLAY = "شغّل الإذاعة"
        const val STOP = "أوقف الإذاعة"

        val TARGET = 48.dp
        const val HAIR = 0.5f
        const val HALF = 0.5f
        const val NEAR_THE_FOOT = 0.9f
        const val LARGEST = 2f
        const val SHORT = 360f

        /** How long the line «قريبًا» stays, as on the main page. */
        const val SOON_MS = 4_000L
    }
}
