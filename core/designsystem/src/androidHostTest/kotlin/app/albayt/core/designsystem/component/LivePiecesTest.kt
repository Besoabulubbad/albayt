package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
        compose.setContent {
            AppTheme {
                Column {
                    StageGrid(
                        listOf(
                            StageSeat(StagePerson("أنس"), PersonMic.Open, MIC_OPEN, PersonRole.Reciter, true),
                            StageSeat(StagePerson("أحمد"), PersonMic.Closed, MIC_CLOSED, PersonRole.Moderator),
                            StageSeat(StagePerson("سارة"), PersonMic.Closed, MIC_CLOSED, onClick = { pressed++ }),
                            StageSeat(StagePerson("نور"), PersonMic.Closed, MIC_CLOSED),
                        ),
                    )
                }
            }
        }
        compose.onNode(hasContentDescription("أنس ، قارئ") and hasStateDescription(MIC_OPEN)).assertExists()
        compose.onNode(hasContentDescription("أحمد ، مشرف") and hasStateDescription(MIC_CLOSED)).assertExists()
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

    private companion object {
        /** A whole target to touch. */
        const val WHOLE = 48f
        const val RECITER = "القارئ: أنس"
        const val TITLE = "تلاوة المساء"
        const val LINE = "الحزب ٣"
        const val COUNT = "١٬٤٢٠"
        const val COUNT_SAID = "١٬٤٢٠ يستمعون"
        const val LISTEN = "استمع"
        const val JOIN = "انضم للبث"
        const val NOTE = "الاستماع والدخول قريبًا"
        const val REMIND = "ذكّرني"
        const val REMINDED = "طُلب التذكير"
        const val UNDO = "ألغِ التذكير"
        const val STRIP_SAID = "أنس يقرأ الآن ، ٩ على المنصة"
        const val MIC_OPEN = "الميكروفون مفتوح"
        const val MIC_CLOSED = "الميكروفون مغلق"
        const val HAND = "اطلب الانضمام"
        const val SENT = "أُرسل"
        const val ASK = "اسأل عن الآية ١٥٢"
        const val LOST = "انقطع الاتصال"
        const val WARNING = "انقطع اتصال القارئ ، ننتظر عودته"
        const val STRIP_TITLE = "لك دور القارئ في البيت"
        const val STRIP_LINE = "بثك القادم غدًا ٦:٠٠ ص"
        const val NEW = "بث جديد"

        const val TARGET = 48f
        const val VISIBLE = 44f
        const val SCREEN = 390f
        const val GUTTER = 16f
        const val MID = 1.3f
        const val LARGE = 1.5f

        /** Half a pixel on the test's screen, in dp. */
        const val HAIR = 0.34f
    }
}
