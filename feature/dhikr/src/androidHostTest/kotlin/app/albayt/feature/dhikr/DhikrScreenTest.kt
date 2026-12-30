package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import app.albayt.core.domain.DailyDay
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
 * The ذِكر page (design v10 W2c; docs/specs/screens.md, "ذِكر"), read and pressed as a screen reader and a finger
 * do: what the top bar and each card say, what the radio's card says in each state of the radio, which part of it
 * asks for what, what the card «تلاوة اليوم» says and opens, and that the radio's card is reached at every size of
 * text and on a phone on its side.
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
    private var daily by mutableStateOf<DailyDay?>(day(read = 3))

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
    private val saidByItself = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    private fun show(radio: RadioAir = RadioAir.Stopped) {
        state = DhikrUiState(radio)
        compose.setContent {
            Scaled {
                AppTheme {
                    DhikrScreen(
                        state,
                        { sent += it },
                        still = true,
                        daily = daily,
                        nextDaily = daily?.upcoming(dailyAt(12)),
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun radioCard() = compose.onNode(hasText(RADIO) and hasText(STATION) and button)

    /** Once the reading is begun the card is heard as one sentence, which begins with its title. */
    private fun dailyCard() =
        compose.onNode((hasText(DAILY) or hasContentDescription(DAILY, substring = true)) and button)

    private fun dial(label: String = PLAY) = compose.onNodeWithContentDescription(label)

    private fun says(word: String) = compose.onAllNodes(hasText(word, substring = true)).fetchSemanticsNodes().size

    @Test
    fun the_announcement_line_stands_under_the_bar_and_over_the_cards_and_has_nothing_to_press() {
        show()
        assertEquals(0, says(LINE))
        state = DhikrUiState(announcement = LINE)
        for (scale in listOf(1f, 2f)) {
            textScale = scale
            compose.waitForIdle()
            val line = compose.onNode(hasText(LINE))
            val card = radioCard().getUnclippedBoundsInRoot()
            assertTrue(line.getUnclippedBoundsInRoot().bottom <= card.top, "over the cards, at $scale")
            assertEquals(0, compose.onAllNodes(hasText(LINE) and button).fetchSemanticsNodes().size)
        }
        state = DhikrUiState()
        compose.waitForIdle()
        assertEquals(0, says(LINE), "gone with its switch")
    }

    @Test
    fun the_top_bar_names_the_page_and_back_leaves_it() {
        show()
        compose.onNodeWithText(TITLE).assertExists()
        compose.onNodeWithContentDescription(BACK).performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.Back), sent)
    }

    @Test
    fun stopped_the_radios_card_is_one_button_that_says_press_to_listen_and_nothing_of_the_air() {
        show()
        radioCard().assert(hasText(PRESS)).assertHasClickAction().assertIsEnabled()
        // It is stopped: nothing on the page says what is on air.
        listOf("الآن", "سورة", "على الهواء", "تحتاج اتصالًا", LOADING).forEach { assertEquals(0, says(it), it) }
        dial().assert(button and quiet).assertIsEnabled()
        compose.onAllNodesWithContentDescription(STOP).assertCountEquals(0)
    }

    @Test
    fun on_air_the_card_names_the_surah_and_its_dial_stops_the_radio() {
        show(RadioAir.Playing(surah = "البقرة", next = "آل عمران"))
        radioCard().assert(hasText("الآن: سورة البقرة"))
        assertEquals(0, says(PRESS))
        assertEquals(0, says("آل عمران"), "the card says what is on air, not what comes after it")
        // A radio has no pause: the two bars are heard as the stop.
        dial(STOP).assert(button and quiet).assertIsEnabled().performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.PlayRadio), sent)
        compose.onAllNodesWithContentDescription(PLAY).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("أوقف").assertCountEquals(0)
    }

    @Test
    fun on_air_with_a_surah_whose_name_cannot_be_read_the_card_says_only_that_it_is_on_air() {
        show(RadioAir.Playing(surah = null, next = null))
        radioCard().assert(hasText("على الهواء"))
        assertEquals(0, says("سورة"))
    }

    @Test
    fun while_the_sound_is_on_its_way_the_card_says_so_and_the_dial_is_the_stop_with_its_state() {
        show(RadioAir.Loading)
        radioCard().assert(hasText(LOADING))
        dial(STOP).assert(button).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, LOADING))
        dial(STOP).performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.PlayRadio), sent)
    }

    @Test
    fun after_a_failure_the_card_says_which_and_its_dial_is_the_play_again_so_a_press_tries_again() {
        show(RadioAir.NoConnection)
        radioCard().assert(hasText("تحتاج اتصالًا"))
        dial().assert(button and quiet).assertIsEnabled().performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.PlayRadio), sent)

        state = DhikrUiState(RadioAir.Failed)
        compose.waitForIdle()
        radioCard().assert(hasText("تعذّر تشغيل الإذاعة"))
        dial().assertIsEnabled().performClick()
        assertEquals(listOf<DhikrIntent>(DhikrIntent.PlayRadio, DhikrIntent.PlayRadio), sent)
    }

    @Test
    fun the_dial_is_a_button_of_its_own_with_a_whole_target_inside_the_card_in_every_state() {
        show()
        val states = listOf(
            RadioAir.Stopped to PLAY,
            RadioAir.Loading to STOP,
            RadioAir.Playing("البقرة", "آل عمران") to STOP,
            RadioAir.NoConnection to PLAY,
            RadioAir.Failed to PLAY,
        )
        states.forEach { (radio, label) ->
            state = DhikrUiState(radio)
            compose.waitForIdle()
            dial(label).assertWidthIsAtLeast(TARGET).assertHeightIsAtLeast(TARGET)
            // It stands inside the radio's card, and is not the card.
            val card = radioCard().getBoundsInRoot().rect()
            val target = dial(label).getBoundsInRoot().rect()
            assertTrue(card.contains(target.center), "the dial $target is in the card $card, $radio")
            assertTrue(target.width < card.width && target.height < card.height)
        }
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
    fun the_daily_readings_card_is_one_button_that_says_the_hizb_how_far_and_what_comes_next_and_opens_its_page() {
        show()
        dailyCard().assertExists()
        dailyCard().assert(
            hasContentDescription("تلاوة اليوم ، الحزب ٣ ، ٣ من ١٠ صفحات ، التلاوة القادمة المساء ، ٥:٥٠ م"),
        )
        dailyCard().performTouchInput { click() }
        assertEquals(listOf<DhikrIntent>(DhikrIntent.OpenDaily), sent)
    }

    @Test
    fun before_the_beginning_the_card_says_what_the_reading_is_and_unread_it_has_its_title_alone() {
        daily = day(begun = false)
        show()
        dailyCard().assert(hasText("ثلاث تلاوات في اليوم ، حزب في كل تلاوة.") and hasText("ابدأ"))
        assertEquals(0, says("الحزب"), "no hizb is said before the beginning")
        daily = null
        compose.waitForIdle()
        dailyCard().assertExists()
        assertEquals(0, says("الحزب"))
        assertEquals(0, says("ابدأ"))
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
    fun nothing_says_soon_and_no_line_is_said_by_itself_whatever_is_pressed() {
        show()
        assertEquals(0, says(SOON), "the daily reading is built: its card keeps no place any more")
        compose.onAllNodes(saidByItself).assertCountEquals(0)
        radioCard().performTouchInput { click(percentOffset(HALF, NEAR_THE_FOOT)) }
        dial().performClick()
        dailyCard().performTouchInput { click() }
        compose.waitForIdle()
        compose.onAllNodes(saidByItself).assertCountEquals(0)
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
        const val LINE = "بث جديد غدًا بعد الفجر"
        const val TITLE = "الذكر"
        const val BACK = "رجوع"
        const val DAILY = "تلاوة اليوم"
        const val SOON = "قريبًا"
        const val RADIO = "القرآن"
        const val STATION = "علي جابر"
        const val PRESS = "اضغط للاستماع"
        const val LOADING = "يُحمَّل الصوت"
        const val PLAY = "شغّل الإذاعة"
        const val STOP = "أوقف الإذاعة"

        val TARGET = 48.dp
        const val HAIR = 0.5f
        const val HALF = 0.5f
        const val NEAR_THE_FOOT = 0.9f
        const val LARGEST = 2f
        const val SHORT = 360f
    }
}
