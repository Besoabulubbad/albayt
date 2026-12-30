package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The live's pieces (design v10 W2, W2b, W2d, S0, L3a, L3c, L3g, L6a), laid out for real and read from the
 * semantics tree: what a screen reader meets on the live's card and on the stage, how large each thing is to
 * touch, where the card's two buttons stand at each text size, and that a card with no way in draws no button.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class LivePiecesTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val anyButton = SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)
    private val noop: () -> Unit = {}

    private fun DpRect.rect() = Rect(left.value, top.value, right.value, bottom.value)

    @Composable
    private fun Scaled(textScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, textScale), content = content)
    }

    @Test
    fun the_lives_card_is_read_as_one_with_what_its_number_counts_and_its_two_buttons_apart() {
        var listened = 0
        var joined = 0
        compose.setContent {
            AppTheme {
                LiveCard(
                    reciter = RECITER,
                    title = TITLE,
                    line = LINE,
                    listeners = COUNT,
                    listenersSaid = COUNT_SAID,
                    listen = LiveAct(LISTEN, { listened++ }, AppIcon.Play),
                    join = LiveAct(JOIN, { joined++ }),
                )
            }
        }
        // One thing: who recites, how many listen (in words that say what is counted), the title and the line.
        compose.onNode(hasText(RECITER) and hasText(COUNT_SAID) and hasText(TITLE) and hasText(LINE)).assertExists()
        compose.onAllNodesWithText(COUNT).assertCountEquals(0)

        compose.onNode(hasText(LISTEN) and button).performClick()
        compose.onNode(hasText(JOIN) and button).performClick()
        assertEquals(1, listened)
        assertEquals(1, joined)
        listOf(LISTEN, JOIN).forEach { words ->
            val target = compose.onNode(hasText(words) and button).getBoundsInRoot().rect()
            assertTrue(target.height >= VISIBLE - HAIR, "$words is ${target.height} high")
        }
    }

    @Test
    fun the_cards_two_buttons_stand_side_by_side_and_one_over_the_other_from_mid_text() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            Scaled(scale) {
                AppTheme {
                    LiveCard(RECITER, TITLE, listen = LiveAct(LISTEN, noop), join = LiveAct(JOIN, noop))
                }
            }
        }
        fun place(words: String) = compose.onNode(hasText(words) and button).getBoundsInRoot().rect()
        assertEquals(place(LISTEN).center.y, place(JOIN).center.y, HAIR, "side by side at 100%")
        assertTrue(place(JOIN).width > place(LISTEN).width, "the main button takes the rest of the card")

        scale = MID
        assertTrue(place(JOIN).bottom <= place(LISTEN).top + HAIR, "from 130% the main button stands over the other")
        assertEquals(place(JOIN).width, place(LISTEN).width, HAIR, "each as wide as the card")
    }

    @Test
    fun the_cards_buttons_stay_where_they_are_whatever_its_line_says() {
        val lines = listOf(LINE, "تستمع الآن", "انقطع اتصال القارئ ، ننتظر عودته", null)
        var line by mutableStateOf<String?>(LINE)
        var scale by mutableStateOf(1f)
        compose.setContent {
            Scaled(scale) {
                AppTheme {
                    Box(Modifier.width(NARROW.dp)) {
                        LiveCard(
                            RECITER,
                            TITLE,
                            line = line,
                            lineOnAir = line == "تستمع الآن",
                            lineRoom = lines.filterNotNull(),
                            listen = LiveAct(LISTEN, noop, AppIcon.Play),
                            join = LiveAct(JOIN, noop),
                        )
                    }
                }
            }
        }
        listOf(1f, MID, LARGEST).forEach { size ->
            scale = size
            val places = lines.map { said ->
                line = said
                compose.waitForIdle()
                // The lines that only keep the room are not heard: a screen reader is told the one that is drawn.
                val heard = compose.onNode(hasText(TITLE)).fetchSemanticsNode().config[SemanticsProperties.Text]
                assertEquals(listOfNotNull(RECITER, TITLE, said), heard.map { it.text })
                listOf(LISTEN, JOIN).map { compose.onNode(hasText(it) and button).getBoundsInRoot().rect() }
            }
            assertEquals(1, places.toSet().size, "at $size the buttons moved: $places")
        }
    }

    @Test
    fun why_a_live_is_not_heard_is_said_by_itself_and_a_standing_line_is_not() {
        var news by mutableStateOf(false)
        compose.setContent {
            AppTheme { LiveCard(RECITER, TITLE, join = LiveAct(JOIN, noop), note = NOTE, noteIsNews = news) }
        }
        val said = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
        compose.onAllNodes(said).assertCountEquals(0)
        news = true
        compose.onNode(hasText(NOTE) and said).assertExists()
    }

    @Test
    fun a_card_with_no_way_in_says_so_in_words_and_draws_no_button() {
        compose.setContent { AppTheme { LiveCard(RECITER, TITLE, line = LINE, note = NOTE) } }
        compose.onNodeWithText(NOTE).assertExists()
        compose.onAllNodes(anyButton).assertCountEquals(0)
    }

    @Test
    fun the_choice_says_what_a_press_does_in_each_state_and_is_a_whole_target() {
        var on by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        var pressed = 0
        compose.setContent {
            AppTheme {
                ChoiceButton(
                    label = if (on) REMINDED else REMIND,
                    on = on,
                    onClick = { pressed++ },
                    icon = AppIcon.Reminders,
                    undoes = UNDO,
                    enabled = enabled,
                )
            }
        }
        compose.onNode(hasText(REMIND) and button).performClick()
        assertEquals(1, pressed)
        assertTrue(compose.onNodeWithText(REMIND).getBoundsInRoot().rect().height >= VISIBLE - HAIR)

        on = true
        val chosen = compose.onNode(hasText(REMINDED) and button)
        chosen.performClick()
        assertEquals(2, pressed)
        val does = chosen.fetchSemanticsNode().config[SemanticsActions.OnClick].label
        assertEquals(UNDO, does, "a screen reader is told what a press on the chosen button does")

        enabled = false
        compose.onNode(button).assertIsNotEnabled()
        compose.onNodeWithText(REMINDED).performClick()
        assertEquals(2, pressed, "a button that is busy does nothing")
    }

    @Test
    fun the_stages_strip_is_one_button_that_says_who_speaks() {
        var opened = 0
        compose.setContent {
            AppTheme {
                StageStrip(
                    speaker = StagePerson("أنس"),
                    line = "يقرأ الآن",
                    others = listOf(StagePerson("أحمد"), StagePerson("ليلى"), StagePerson("عمر"), StagePerson("سارة")),
                    said = STRIP_SAID,
                    more = "+٤",
                    quiet = true,
                    onOpen = { opened++ },
                )
            }
        }
        val strip = compose.onNode(hasContentDescription(STRIP_SAID) and button)
        strip.performClick()
        assertEquals(1, opened)
        assertTrue(strip.getBoundsInRoot().rect().height >= TARGET - HAIR)
        // The letters, the name and «+٤» are a drawing: the strip's own words say it all.
        compose.onAllNodesWithText("أنس").assertCountEquals(0)
        compose.onAllNodesWithText("+٤").assertCountEquals(0)
    }

    @Test
    fun a_strip_that_opens_nothing_is_heard_the_same_and_is_not_a_button() {
        compose.setContent {
            AppTheme { StageStrip(StagePerson("أنس"), "يقرأ الآن", emptyList(), said = STRIP_SAID) }
        }
        compose.onNodeWithContentDescription(STRIP_SAID).assertExists()
        compose.onAllNodes(anyButton).assertCountEquals(0)
    }

    @Test
    fun each_person_of_the_grid_is_heard_once_with_their_role_and_their_microphone() {
        var pressed = 0
        val reciting = PersonVoice.Heard()
        compose.setContent {
            AppTheme {
                Column {
                    StageGrid(
                        listOf(
                            StageSeat(StagePerson("أنس"), PersonMic.Open, MIC_OPEN, PersonRole.Reciter, reciting),
                            StageSeat(StagePerson("أحمد"), PersonMic.Closed, MIC_CLOSED, PersonRole.Moderator),
                            StageSeat(StagePerson("سارة"), PersonMic.Closed, MIC_CLOSED, onClick = { pressed++ }),
                            StageSeat(StagePerson("نور"), PersonMic.Closed, MIC_CLOSED),
                            StageSeat(
                                StagePerson("ليلى"),
                                PersonMic.Open,
                                MIC_OPEN,
                                PersonRole.Moderator,
                                PersonVoice.Heard(),
                                now = SPEAKS,
                            ),
                        ),
                    )
                }
            }
        }
        compose.onNode(hasContentDescription("أنس ، قارئ") and hasStateDescription(MIC_OPEN)).assertExists()
        compose.onNode(hasContentDescription("أحمد ، مشرف") and hasStateDescription(MIC_CLOSED)).assertExists()
        // Whoever is said to be heard has that as their state, and their role all the while.
        compose.onNode(hasContentDescription("ليلى ، مشرف") and hasStateDescription(SPEAKS)).assertExists()
        // The name under a circle is for the eye: a screen reader hears each person once.
        compose.onAllNodesWithText("أحمد").assertCountEquals(0)

        val person = compose.onNode(hasContentDescription("سارة") and button)
        person.performClick()
        assertEquals(1, pressed)
        val target = person.getBoundsInRoot().rect()
        assertTrue(target.width >= TARGET - HAIR && target.height >= TARGET - HAIR)
    }

    @Test
    fun the_round_button_is_a_target_of_48_and_says_its_state_in_every_look() {
        var look by mutableStateOf(RoundActLook.Plain)
        var mark by mutableStateOf<RoundMark?>(null)
        var state by mutableStateOf<String?>(null)
        var pressed = 0
        compose.setContent {
            AppTheme { Column { RoundAct(AppIcon.Hand, HAND, { pressed++ }, look = look, mark = mark, state = state) } }
        }
        fun target() = compose.onNode(hasContentDescription(HAND) and button).getBoundsInRoot().rect()
        val plain = target()
        assertEquals(TARGET, plain.width, HAIR)
        assertEquals(TARGET, plain.height, HAIR)

        look = RoundActLook.On
        mark = RoundMark.Check
        state = SENT
        compose.onNode(hasContentDescription(HAND) and hasStateDescription(SENT) and button).performClick()
        assertEquals(1, pressed)
        assertEquals(plain, target(), "the mark stands outside the button and does not move it")

        look = RoundActLook.Mic
        mark = RoundMark.Count("٣")
        compose.onNode(hasContentDescription(HAND) and button).performClick()
        assertEquals(2, pressed)
        // The count is drawn; the button's state says it in words.
        compose.onAllNodesWithText("٣").assertCountEquals(0)
    }

    @Test
    fun the_bottom_rows_wide_button_takes_the_rest_and_goes_over_the_round_one_at_large_text() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            Scaled(scale) {
                AppTheme {
                    LiveBottomRow(
                        round = { RoundAct(AppIcon.Hand, HAND, noop) },
                        wide = { Button(ASK, noop) },
                    )
                }
            }
        }
        fun round() = compose.onNode(hasContentDescription(HAND) and button).getBoundsInRoot().rect()
        fun wide() = compose.onNode(hasText(ASK) and button).getBoundsInRoot().rect()
        assertEquals(round().center.y, wide().center.y, HAIR)
        assertEquals(SCREEN - GUTTER, wide().right.coerceAtLeast(round().right), HAIR, "it reaches the page's side")

        scale = LARGE
        assertTrue(wide().bottom <= round().top + HAIR, "from 150% the wide button stands over the round one")
        assertEquals(SCREEN - 2 * GUTTER, wide().width, HAIR)
    }

    @Test
    fun the_hand_stands_alone_in_its_own_place_and_off_it_says_so_and_takes_no_press() {
        var beside by mutableStateOf(true)
        var on by mutableStateOf(true)
        var pressed = 0
        compose.setContent {
            AppTheme {
                LiveBottomRow(
                    round = { RoundAct(AppIcon.Hand, HAND, { pressed++ }, enabled = on) },
                    wide = if (beside) ({ Button(ASK, noop) }) else null,
                )
            }
        }
        val hand = compose.onNode(hasContentDescription(HAND) and button)
        val withTheOther = hand.getBoundsInRoot().rect()
        beside = false
        assertEquals(withTheOther, hand.getBoundsInRoot().rect(), "alone it is where it is beside the wide button")

        on = false
        hand.assertIsNotEnabled()
        assertFalse(SemanticsActions.OnClick in hand.fetchSemanticsNode().config)
        assertEquals(0, pressed)
    }

    @Test
    fun a_seats_row_has_the_microphone_and_the_way_down_and_is_as_tall_as_the_hands() {
        var scale by mutableStateOf(1f)
        var on by mutableStateOf(true)
        var wide by mutableStateOf(SCREEN)
        val pressed = mutableListOf<String>()
        compose.setContent {
            Scaled(scale) {
                AppTheme {
                    Column(Modifier.width(wide.dp)) {
                        LiveBottomRow({ RoundAct(AppIcon.Hand, HAND, noop) }, modifier = Modifier.testTag("hand"))
                        SeatRow(
                            OwnMicrophone(MicrophoneLook.Open, CLOSE_MIC, MIC_OPEN, { pressed += CLOSE_MIC }),
                            LiveAct(DOWN, { pressed += DOWN }),
                            Modifier.testTag("seat"),
                            enabled = on,
                        )
                    }
                }
            }
        }
        val microphone = compose.onNode(hasContentDescription(CLOSE_MIC) and hasStateDescription(MIC_OPEN) and button)
        fun down() = compose.onNode((hasText(DOWN) or hasContentDescription(DOWN)) and button)
        fun tall(tag: String) = compose.onNodeWithTag(tag).getBoundsInRoot().rect().height
        assertEquals(tall("hand"), tall("seat"), HAIR, "what stands over the row does not move from one to the other")
        microphone.performClick()
        down().performClick()
        assertEquals(listOf(CLOSE_MIC, DOWN), pressed)

        scale = LARGE
        assertEquals(microphone.getBoundsInRoot().rect().center.y, down().getBoundsInRoot().rect().center.y, HAIR)
        scale = LARGEST
        wide = NARROW
        assertTrue(microphone.getBoundsInRoot().bottom <= down().getBoundsInRoot().top + 1.dp, "they no longer fit")
        on = false
        down().assertIsNotEnabled()
    }

    @Test
    fun the_pill_that_is_off_keeps_its_words_and_the_reciters_line_has_its_one_button() {
        var started = 0
        compose.setContent {
            AppTheme {
                Column {
                    OnAirPill(LOST, off = true)
                    WarningLine(WARNING)
                    ReciterStrip(STRIP_TITLE, line = STRIP_LINE, action = LiveAct(NEW, { started++ }))
                }
            }
        }
        compose.onNodeWithText(LOST).assertExists()
        compose.onNodeWithText(WARNING).assertExists()
        compose.onNode(hasText(STRIP_TITLE) and hasText(STRIP_LINE)).assertExists()
        compose.onNode(hasText(NEW) and button).performClick()
        assertEquals(1, started)
    }

    @Test
    fun a_stepper_names_its_two_buttons_says_its_value_as_one_thing_and_stops_at_its_ends() {
        var value = 1
        compose.setContent {
            AppTheme {
                Stepper(
                    value = "الحزب $value",
                    onLess = if (value > 1) ({ value-- }) else null,
                    onMore = { value++ },
                    lessLabel = "الحزب السابق",
                    moreLabel = "الحزب التالي",
                    line = "من أول المصحف",
                    said = "الحزب $value ، من أول المصحف",
                )
            }
        }
        compose.onNodeWithText("الحزب 1 ، من أول المصحف").assertExists()
        // At its first value the way down is off, and is still named; the way up is a whole target.
        compose.onNodeWithContentDescription("الحزب السابق").assertIsNotEnabled()
        val more = compose.onNodeWithContentDescription("الحزب التالي")
        val target = more.getBoundsInRoot().rect()
        assertTrue(target.height >= WHOLE - HAIR && target.width >= WHOLE - HAIR, "the way up is $target")
        more.performClick()
        compose.runOnIdle { assertEquals(2, value) }
    }

    // ---- A stepper's button that is held

    private var stepped by mutableStateOf(FIRST)

    /** A stepper from [FIRST] to [LAST], as a page holds one: each button is off where the value has nowhere to go. */
    private fun aStepper() {
        stepped = FIRST
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AppTheme {
                Stepper(
                    value = "السورة $stepped",
                    onLess = if (stepped > FIRST) ({ stepped-- }) else null,
                    onMore = if (stepped < LAST) ({ stepped++ }) else null,
                    lessLabel = LESS,
                    moreLabel = MORE,
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
    }

    private fun hold(label: String) = compose.onNodeWithContentDescription(label).performTouchInput { down(center) }

    private fun lift(label: String) = compose.onNodeWithContentDescription(label).performTouchInput { up() }

    private fun pass(ms: Long) = compose.mainClock.advanceTimeBy(ms)

    @Test
    fun one_press_of_a_steppers_button_moves_the_value_by_one_and_so_does_a_screen_readers() {
        aStepper()
        compose.onNodeWithContentDescription(MORE).performClick()
        pass(SECOND)
        assertEquals(FIRST + 1, stepped)
        // A finger that rests a moment short of the wait and lifts has pressed once, and no more.
        hold(MORE)
        pass(HOLD_WAIT - SHORT)
        assertEquals(FIRST + 1, stepped, "nothing moves before the wait is over")
        lift(MORE)
        pass(SECOND)
        assertEquals(FIRST + 2, stepped)
        // A screen reader's activation is one step, whatever a finger can do by holding.
        compose.onNodeWithContentDescription(MORE).performSemanticsAction(SemanticsActions.OnClick)
        pass(SECOND)
        assertEquals(FIRST + 3, stepped)
        compose.onNodeWithContentDescription(LESS).performSemanticsAction(SemanticsActions.OnClick)
        pass(SECOND)
        assertEquals(FIRST + 2, stepped)
    }

    @Test
    fun a_button_that_is_held_repeats_faster_the_longer_it_is_held_and_stops_when_the_finger_lifts() {
        aStepper()
        hold(MORE)
        pass(HOLD_WAIT + SHORT)
        assertEquals(FIRST + 1, stepped, "the first move comes when the wait is over")
        // The first second of repeating, and the second: the waits shorten, so the second holds more moves.
        pass(SECOND - SHORT)
        val afterOne = stepped
        pass(SECOND)
        val afterTwo = stepped
        val first = afterOne - FIRST
        val second = afterTwo - afterOne
        assertTrue(first in 12..15, "a second of holding moved $first")
        assertTrue(second > first, "it goes faster: $first, then $second")
        // At its fastest a move comes every forty milliseconds, and never sooner.
        pass(SECOND)
        val atItsFastest = SECOND.toInt() / FASTEST
        assertTrue(stepped - afterTwo in atItsFastest - 1..atItsFastest + 1, "a second moved ${stepped - afterTwo}")
        // The finger lifts: it stops there, and the lift is not one press more.
        val left = stepped
        lift(MORE)
        pass(3 * SECOND)
        assertEquals(left, stepped)
        // A press after it moves by one again.
        compose.onNodeWithContentDescription(MORE).performClick()
        pass(SECOND)
        assertEquals(left + 1, stepped)
    }

    @Test
    fun the_last_of_a_hundred_and_fourteen_is_a_few_seconds_of_holding_away_and_a_hold_stops_at_the_end() {
        aStepper()
        hold(MORE)
        pass(HOLD_TO_THE_END)
        assertEquals(LAST, stepped, "held for ${HOLD_TO_THE_END / SECOND} seconds")
        compose.onNodeWithContentDescription(MORE).assertIsNotEnabled()
        // Held on, at the end: nothing more happens, and the lift does nothing either.
        pass(3 * SECOND)
        lift(MORE)
        pass(SECOND)
        assertEquals(LAST, stepped)
        // The way back works at once, by a press and by a hold.
        hold(LESS)
        pass(HOLD_WAIT + SECOND)
        lift(LESS)
        assertTrue(stepped < LAST - 5, "the way down moved to $stepped")
    }

    @Test
    fun a_finger_that_leaves_the_button_stops_it_and_a_button_that_is_off_does_nothing() {
        aStepper()
        val more = compose.onNodeWithContentDescription(MORE)
        more.performTouchInput { down(center) }
        pass(HOLD_WAIT + SECOND)
        assertTrue(stepped > FIRST + 1)
        // The finger slides off the button without lifting: from the next frame on the value stays where it is.
        more.performTouchInput { moveBy(Offset(0f, FAR)) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val reached = stepped
        pass(3 * SECOND)
        assertEquals(reached, stepped)
        more.performTouchInput { up() }
        pass(SECOND)
        assertEquals(reached, stepped)

        // Back at its first value the way down is off: pressed or held, nothing moves.
        hold(LESS)
        pass(HOLD_TO_THE_END)
        lift(LESS)
        pass(SECOND)
        assertEquals(FIRST, stepped)
        compose.onNodeWithContentDescription(LESS).assertIsNotEnabled()
        hold(LESS)
        pass(3 * SECOND)
        lift(LESS)
        compose.onNodeWithContentDescription(LESS).performClick()
        pass(SECOND)
        assertEquals(FIRST, stepped)
    }

    private companion object {
        /** The surahs, as the page that sets a live steps through them. */
        const val FIRST = 1
        const val LAST = 114
        const val LESS = "السورة السابقة"
        const val MORE = "السورة التالية"

        /** The design system's own numbers for a held stepper (`BoardTimes`), as a person's finger meets them. */
        const val HOLD_WAIT = 400L
        const val FASTEST = 40
        const val SECOND = 1000L
        const val SHORT = 20L

        /** Long enough to reach the 114th from the first: the wait, the quickening, then twenty-five a second. */
        const val HOLD_TO_THE_END = 6 * SECOND

        /** Well outside a button of 48. */
        const val FAR = 400f

        /** A whole target to touch. */
        const val WHOLE = 48f
        const val RECITER = "القارئ: أنس"
        const val TITLE = "تلاوة المساء"
        const val LINE = "الحزب ٣"
        const val COUNT = "١٬٤٢٠"
        const val COUNT_SAID = "١٬٤٢٠ يستمعون"
        const val LISTEN = "استمع"
        const val JOIN = "ادخل البث"
        const val NOTE = "الاستماع والدخول قريبًا"
        const val REMIND = "ذكّرني"
        const val REMINDED = "طُلب التذكير"
        const val UNDO = "ألغِ التذكير"
        const val STRIP_SAID = "أنس يقرأ الآن ، ٩ على المنصة"
        const val MIC_OPEN = "الميكروفون مفتوح"
        const val SPEAKS = "يتحدث الآن"
        const val MIC_CLOSED = "الميكروفون مغلق"
        const val HAND = "اطلب الانضمام"
        const val SENT = "أُرسل"
        const val ASK = "اسأل عن الآية ١٥٢"
        const val CLOSE_MIC = "أغلق الميكروفون"
        const val DOWN = "غادر المنصة"
        const val LOST = "انقطع الاتصال"
        const val WARNING = "انقطع اتصال القارئ ، ننتظر عودته"
        const val STRIP_TITLE = "لك دور القارئ في البيت"
        const val STRIP_LINE = "بثك القادم غدًا ٦:٠٠ ص"
        const val NEW = "بث جديد"

        const val TARGET = 48f
        const val VISIBLE = 44f
        const val SCREEN = 390f
        const val NARROW = 320f
        const val GUTTER = 16f
        const val MID = 1.3f
        const val LARGE = 1.5f
        const val LARGEST = 2f

        /** Half a pixel on the test's screen, in dp. */
        const val HAIR = 0.34f
    }
}
