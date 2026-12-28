package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The radio's dial and the cards of the ذِكر page (design v10 R1, R2, W2c, E3), laid out for real and read from the
 * semantics tree: what a screen reader meets in each state, how large the dial's button is to touch, which part of
 * the card does what, and where the two cards stand at each text size.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class RadioPiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val quiet = SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription)
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val noop: () -> Unit = {}

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    @Test
    fun the_dials_button_says_what_a_press_does_and_its_state_in_each_state() {
        var state by mutableStateOf(DialState.Stopped)
        var pressed = 0
        compose.setContent { AppTheme { Dial(state, labels, { pressed++ }, still = true) } }

        compose.onNode(hasContentDescription(PLAY) and quiet and button).assertIsEnabled().performClick()
        assertEquals(1, pressed)

        state = DialState.Loading
        compose.onNode(hasContentDescription(STOP) and hasStateDescription(LOADING) and button).performClick()
        assertEquals(2, pressed, "a press while it loads is a press on stop")
        compose.onAllNodesWithContentDescription(PLAY).assertCountEquals(0)

        state = DialState.Playing
        compose.onNode(hasContentDescription(STOP) and quiet and button).performClick()
        assertEquals(3, pressed)

        state = DialState.Off
        compose.onNode(hasContentDescription(PLAY) and hasStateDescription(OFF) and button).assertIsNotEnabled()
        compose.onNodeWithContentDescription(PLAY).performClick()
        assertEquals(3, pressed, "a dial that is off does nothing")
    }

    @Test
    fun the_dial_gives_a_screen_reader_its_button_and_nothing_else() {
        compose.setContent { AppTheme { Dial(DialState.Playing, labels, noop, still = true) } }
        // The button alone: the ring, the ticks and the mark are a drawing.
        compose.onAllNodes(isRoot().not()).assertCountEquals(1)
        compose.onNode(isRoot().not()).assert(hasContentDescription(STOP) and button)
    }

    @Test
    fun the_dials_button_is_a_target_of_48_at_the_cards_size_and_larger_on_the_page() {
        var size by mutableStateOf(DialSize.Card)
        compose.setContent { AppTheme { Dial(DialState.Stopped, labels, noop, size = size) } }
        val card = compose.onNodeWithContentDescription(PLAY).getBoundsInRoot().rect()
        assertEquals(TARGET, card.width, HAIR, "48 wide to touch, though the disc is 37")
        assertEquals(TARGET, card.height, HAIR)

        size = DialSize.Widget
        val widget = compose.onNodeWithContentDescription(PLAY).getBoundsInRoot().rect()
        assertEquals(TARGET, widget.width, HAIR)

        size = DialSize.Page
        val page = compose.onNodeWithContentDescription(PLAY).getBoundsInRoot().rect()
        assertEquals(PAGE_BUTTON, page.width, HAIR, "the page's button is its own target")
        assertEquals(PAGE_BUTTON, page.height, HAIR)
    }

    @Test
    fun the_dial_keeps_its_size_at_every_text_size() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            Scaled(scale) { AppTheme { Column { Dial(DialState.Stopped, labels, noop, Modifier, DialSize.Page) } } }
        }
        fun dial() = compose.onNodeWithContentDescription(PLAY).getBoundsInRoot().rect()
        val plain = dial()
        scale = LARGEST
        assertEquals(plain, dial(), "a drawing without words does not grow with the text")
    }

    @Test
    fun a_dial_held_still_says_that_it_is_loading_all_the_same() {
        // Held still by its caller, and held still by the theme: the words do not depend on the ring turning.
        var byTheme by mutableStateOf(false)
        compose.setContent {
            AppTheme(reducedMotion = byTheme) { Dial(DialState.Loading, labels, noop, still = !byTheme) }
        }
        compose.onNode(hasContentDescription(STOP) and hasStateDescription(LOADING)).assertExists()
        byTheme = true
        compose.onNode(hasContentDescription(STOP) and hasStateDescription(LOADING)).assertExists()
    }

    @Test
    fun a_dial_whose_ring_turns_still_answers_a_press() {
        var pressed = 0
        compose.setContent { AppTheme { Dial(DialState.Loading, labels, { pressed++ }) } }
        compose.onNode(hasContentDescription(STOP) and hasStateDescription(LOADING)).performClick()
        assertEquals(1, pressed)
    }

    @Test
    fun the_radios_card_says_what_plays_and_its_dial_and_the_rest_of_it_do_two_things() {
        var dial = 0
        var opened = 0
        compose.setContent {
            AppTheme {
                StationCard(TITLE, STATION, NOW, DialState.Playing, labels, { dial++ }, { opened++ }, still = true)
            }
        }
        // One button that says the title, the station and what is on; the dial's button apart from it.
        val card = compose.onNode(hasText(TITLE) and hasText(STATION) and hasText(NOW) and button)
        // The dial stands in the card's middle, so the card is pressed on its words, under the dial.
        card.assertHasClickAction().performTouchInput { click(percentOffset(HALF, NEAR_THE_FOOT)) }
        assertEquals(1, opened, "the card opens the radio")
        assertEquals(0, dial)

        compose.onNodeWithContentDescription(STOP).performClick()
        assertEquals(1, dial, "the dial plays or stops in place")
        assertEquals(1, opened, "and does not open the radio")

        val target = compose.onNodeWithContentDescription(STOP).getBoundsInRoot().rect()
        assertEquals(TARGET, target.width, HAIR)
        assertEquals(TARGET, target.height, HAIR)
    }

    @Test
    fun the_radios_card_with_no_connection_still_opens_and_its_dial_is_off() {
        var dial = 0
        var opened = 0
        compose.setContent {
            AppTheme { StationCard(TITLE, STATION, OFF, DialState.Off, labels, { dial++ }, { opened++ }) }
        }
        compose.onNode(hasContentDescription(PLAY) and hasStateDescription(OFF)).assertIsNotEnabled()
        compose.onNode(hasText(STATION) and button).performTouchInput { click(percentOffset(HALF, NEAR_THE_FOOT)) }
        assertEquals(1, opened)
        // A touch on the dial that is off does nothing at all: it neither plays nor opens the radio.
        compose.onNodeWithContentDescription(PLAY).performClick()
        assertEquals(1, opened)
        assertEquals(0, dial, "it never plays")
    }

    @Test
    fun the_card_that_keeps_a_place_is_read_as_one_and_is_not_a_button() {
        compose.setContent { AppTheme { SoonCard(SOON_TITLE, SOON, AppIcon.DailyReading) } }
        val card = compose.onNode(hasText(SOON_TITLE) and hasText(SOON))
        card.assertExists()
        card.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
        card.assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    @Test
    fun the_two_cards_stand_side_by_side_and_one_over_the_other_from_large_text() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            Scaled(scale) {
                AppTheme {
                    Column(Modifier.fillMaxSize()) {
                        CardPair(
                            first = { SoonCard(SOON_TITLE, SOON, AppIcon.DailyReading) },
                            second = { StationCard(TITLE, STATION, NOW, DialState.Stopped, labels, noop, noop) },
                        )
                    }
                }
            }
        }
        fun soon() = compose.onNode(hasText(SOON_TITLE) and hasText(SOON)).getBoundsInRoot().rect()
        fun radio() = compose.onNode(hasText(STATION) and button).getBoundsInRoot().rect()

        for (beside in listOf(1f, MID)) {
            scale = beside
            val first = soon()
            val second = radio()
            assertEquals(first.top, second.top, HAIR, "side by side at $beside")
            assertEquals(first.height, second.height, HAIR, "and equally tall")
            assertTrue(first.height >= PAIR_CARD, "at least 176 high: $first")
            assertEquals(first.width, second.width, HAIR, "two equal columns")
            // The page reads from the right: the first card is at the start, the second 8 to its left.
            assertEquals(GAP, first.left - second.right, HAIR, "8 between them")
            assertEquals(SCREEN - GUTTER, first.right, HAIR, "16 from the screen's side")
            assertEquals(GUTTER, second.left, HAIR)
        }

        for (stacked in listOf(LARGE, LARGEST)) {
            scale = stacked
            val first = soon()
            val second = radio()
            assertEquals(GAP, second.top - first.bottom, HAIR, "one over the other at $stacked, 8 apart")
            assertEquals(SCREEN - 2 * GUTTER, first.width, HAIR, "each as wide as the page")
            assertEquals(first.width, second.width, HAIR)
        }
    }

    @Test
    fun the_radios_head_reads_the_button_and_its_lines_and_offers_a_way_on_when_given_one() {
        var again = 0
        var state by mutableStateOf(DialState.Playing)
        compose.setContent {
            AppTheme {
                val off = state == DialState.Off
                RadioHead(
                    station = STATION,
                    state = state,
                    labels = labels,
                    onDial = noop,
                    line = if (off) OFF_LINE else NOW,
                    next = if (off) null else NEXT,
                    action = if (off) AGAIN else null,
                    onAction = { again++ },
                    still = true,
                )
            }
        }
        compose.onNodeWithContentDescription(STOP).assertHasClickAction()
        compose.onNodeWithText(STATION).assertExists()
        compose.onNodeWithText(NOW).assertExists()
        compose.onNodeWithText(NEXT).assertExists()
        compose.onAllNodes(hasText(AGAIN)).assertCountEquals(0)

        state = DialState.Off
        compose.onNode(hasContentDescription(PLAY) and hasStateDescription(OFF)).assertIsNotEnabled()
        compose.onNodeWithText(OFF_LINE).assertExists()
        compose.onAllNodes(hasText(NEXT)).assertCountEquals(0)
        compose.onNodeWithText(AGAIN).performClick()
        assertEquals(1, again)
    }

    @Test
    fun an_option_box_is_a_radio_button_that_says_whether_it_is_chosen_and_a_muted_one_cannot_be_chosen() {
        var chosen by mutableStateOf(0)
        compose.setContent {
            AppTheme {
                Column {
                    OptionBox(STATION, chosen == 0, { chosen = 0 }, subtitle = NOW) { OnAirBars() }
                    OptionBox(OTHER, chosen == 1, { chosen = 1 })
                    OptionBox(LATER, chosen == 2, { chosen = 2 }, subtitle = SOON, enabled = false)
                }
            }
        }
        val radio = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        compose.onNode(hasText(STATION) and hasText(NOW) and radio).assertIsSelected()
        compose.onNode(hasText(OTHER) and radio).assertIsNotSelected().performClick()
        assertEquals(1, chosen)
        compose.onNode(hasText(OTHER) and radio).assertIsSelected()
        compose.onNode(hasText(STATION) and radio).assertIsNotSelected()

        compose.onNode(hasText(LATER) and radio).assertIsNotEnabled().performClick()
        assertEquals(1, chosen, "a station that is not there yet cannot be chosen")
        val box = compose.onNode(hasText(OTHER) and radio).getBoundsInRoot().rect()
        assertTrue(box.height >= TARGET, "a box of one line is still 48 to touch: $box")
    }

    private val labels = DialLabels(play = PLAY, stop = STOP, loading = LOADING, off = OFF)

    private companion object {
        const val PLAY = "شغّل الإذاعة"
        const val STOP = "أوقف الإذاعة"
        const val LOADING = "يُحمَّل الصوت"
        const val OFF = "تحتاج اتصالًا"
        const val OFF_LINE = "الإذاعة تحتاج اتصالًا"
        const val TITLE = "القرآن"
        const val STATION = "علي جابر"
        const val NOW = "الآن: سورة البقرة"
        const val NEXT = "بعدها: سورة آل عمران"
        const val AGAIN = "أعد المحاولة"
        const val SOON_TITLE = "تلاوة اليوم"
        const val SOON = "قريبًا"
        const val OTHER = "محطة ثانية"
        const val LATER = "محطة ثالثة"

        const val TARGET = 48f
        const val PAGE_BUTTON = 74f
        const val PAIR_CARD = 176f
        const val SCREEN = 390f
        const val GUTTER = 16f
        const val GAP = 8f
        const val MID = 1.3f
        const val LARGE = 1.5f
        const val LARGEST = 2f

        /** Where a card is pressed to press the card and not the dial in its middle. */
        const val HALF = 0.5f
        const val NEAR_THE_FOOT = 0.95f

        /** Half a pixel on the test's screen, in dp. */
        const val HAIR = 0.34f
    }
}
