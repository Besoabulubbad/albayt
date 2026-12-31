package app.albayt.feature.live

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DrawnVerse
import app.albayt.core.designsystem.component.LocalVerseProbe
import app.albayt.core.designsystem.component.VerseProbe
import app.albayt.core.domain.SoundState
import app.albayt.core.live.Ayah
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.feature.live.LiveSaid.Pressed
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The page of whoever runs a live they do not recite (design v10 M1, M2, M2b, M5; docs/specs/screens/live.md, "The
 * moderator's tools"), laid out for real and read and pressed as a finger and a screen reader do.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ToolsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf(LiveUiState())
    private var textScale by mutableStateOf(1f)
    private val asked = mutableListOf<LiveIntent>()
    private val drawn = mutableListOf<DrawnVerse>()
    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun show(
        tools: ToolsAre? = TOOLS,
        place: PlaceShown = LiveSamples.wheel(1),
        phase: Phase = Phase.Reciting,
        stage: List<OnStage> = STAGE,
        standing: Standing = Standing.Listens(HandIs.Down),
        said: LiveSaid? = null,
        returning: Boolean = false,
    ) = opens(
        LiveUiState(
            title = "تلاوة المساء",
            page = LivePage.OnAir(
                OnAirLive(phase, 1420, stage, seats = 9, chatOpen = false, place = place),
                returning,
            ),
            signedIn = true,
            sound = SoundState.On(),
            standing = standing,
            asks = true,
            tools = tools,
            said = said,
        ),
    )

    private fun opens(state: LiveUiState) {
        val first = shown == LiveUiState()
        shown = state
        if (first) {
            compose.setContent {
                val density = LocalDensity.current
                // The text size is set before the page is opened, and each size opens it anew.
                key(textScale) {
                    CompositionLocalProvider(
                        LocalDensity provides Density(density.density, textScale),
                        LocalVerseProbe provides VerseProbe { drawn += it },
                    ) { AppTheme { LiveScreen(shown, { asked += it }, still = true) } }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun named(words: String) = compose.onNode((hasText(words) or hasContentDescription(words)) and button)

    private fun press(it: SemanticsNodeInteraction): LiveIntent {
        asked.clear()
        it.performClick()
        compose.waitForIdle()
        return asked.single()
    }

    private fun does(words: String): ToolIntent = (press(named(words)) as LiveIntent.Tool).does

    private fun gone(words: String) = compose
        .onAllNodes(hasText(words, substring = true) or hasContentDescription(words, substring = true))
        .assertCountEquals(0)

    /** The ayah in the band as it was last drawn whole: the verses are laid out on a thread of their own. */
    private fun ofBand(): DrawnVerse {
        fun isIt(it: DrawnVerse) = it.words.size == LiveSamples.ayah143.words.size
        compose.waitUntil(WAIT) {
            compose.waitForIdle()
            drawn.any(::isIt)
        }
        return drawn.last(::isIt)
    }

    private fun tap(at: Offset): List<LiveIntent> {
        asked.clear()
        compose.onRoot().performTouchInput { click(at) }
        compose.waitForIdle()
        return asked.toList()
    }

    // M1.

    @Test
    fun beside_what_a_listener_has_there_are_the_two_steps_the_stage_and_the_nudge() {
        show()
        assertEquals(ToolIntent.Back, does(BACK))
        assertEquals(ToolIntent.On, does(ON))
        assertEquals(ToolIntent.Nudge, does("نكز القارئ"))
        assertEquals(LiveIntent.Ask, press(named(ASK)))
        val stage = compose.onNode(hasContentDescription(STAGE_NAME) and hasStateDescription("طلبا انضمام"))
        assertEquals(LiveIntent.Tool(ToolIntent.OpenStage), press(stage))
        // Everything of the wheel is there as a listener has it.
        compose.onNode(hasContentDescription("البقرة ١٤٣ ، ", substring = true)).assertExists()
        compose.onNodeWithText("نكز القارئ").getBoundsInRoot().let { nudge ->
            assertTrue(nudge.left < named(ASK).getBoundsInRoot().left, "the wide one is at the end")
        }

        show(tools = null)
        listOf(BACK, ON, "نكز القارئ", STAGE_NAME).forEach(::gone)
        named("اطلب الانضمام").assertExists()
    }

    @Test
    fun what_cannot_be_done_now_is_off_and_says_so() {
        show(TOOLS.copy(goesBack = false))
        named(BACK).assertIsNotEnabled()
        assertEquals(ToolIntent.On, does(ON))

        show(TOOLS.copy(goesBack = false, goesOn = false, nudges = false), place = PlaceShown.None)
        listOf(BACK, ON, "نكز القارئ").forEach { named(it).assertIsNotEnabled() }
        named(STAGE_NAME).assertExists()

        show(returning = true)
        listOf(BACK, ON, "نكز القارئ", STAGE_NAME, ASK).forEach { named(it).assertIsNotEnabled() }
    }

    @Test
    fun in_a_break_nothing_moves_the_place_or_nudges_and_the_stage_is_open_to_them() {
        show(place = LiveSamples.wheel(1, fixed = FixedWhy.Chosen), phase = Phase.Break)
        listOf(BACK, ON, "نكز القارئ").forEach(::gone)
        assertEquals(ToolIntent.OpenStage, does(STAGE_NAME))
        assertEquals(LiveIntent.Ask, press(named(ASK)))
    }

    // M2, M2b.

    @Test
    fun a_word_of_the_recited_ayah_is_marked_by_a_press_and_named_by_the_button() {
        show()
        val words = ofBand().words
        assertEquals(listOf<LiveIntent>(mark(1)), tap(words[0].box.center))
        assertEquals(listOf<LiveIntent>(mark(9)), tap(words[8].box.center))
        assertEquals(listOf<LiveIntent>(LiveIntent.Tool(ToolIntent.LetGo)), tap(words.last().box.center))

        show(TOOLS.copy(marked = MarkedWord(HERE, 4)))
        assertEquals(ToolIntent.Nudge, does("انكز عند هذه الكلمة"))
        compose.onNode(hasStateDescription(MARKED)).assertExists()
        // What a screen reader is offered on the ayah marks the next word, and takes the mark away.
        val offered = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        fun does(label: String): LiveIntent {
            asked.clear()
            compose.runOnUiThread { offered.first { it.label == label }.action() }
            return asked.single()
        }
        assertEquals(mark(5), does("علّم الكلمة التالية"))
        assertEquals(LiveIntent.Tool(ToolIntent.LetGo), does("أزل العلامة"))
    }

    @Test
    fun a_listener_and_a_phone_that_returns_mark_no_word() {
        show(tools = null)
        val word = ofBand().words[2].box.center
        assertEquals(emptyList(), tap(word))
        show(returning = true)
        assertEquals(emptyList(), tap(word))
    }

    /** A mistake is often heard as the recitation has gone on: the words are of the ayah they rolled back to. */
    @Test
    fun a_word_of_the_ayah_the_wheel_was_rolled_to_is_marked_as_of_that_ayah() {
        show(place = LiveSamples.wheel(1, reciter = 0))
        val word = ofBand().words[2].box.center
        assertEquals(listOf<LiveIntent>(LiveIntent.Tool(ToolIntent.Mark(MarkedWord(HERE, 3)))), tap(word))
    }

    @Test
    fun a_nudge_is_said_by_itself_with_the_way_to_take_it_back_and_its_word_keeps_the_line() {
        show(said = LiveSaid.Nudged(HERE, word = 4, 5.seconds))
        compose.onNodeWithText("نُكز القارئ عند هذه الكلمة ، الآية ١٤٣.").assertExists()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertExists()
        compose.onNode(hasStateDescription(MARKED)).assertExists()
        named("نكز القارئ").assertExists()
        assertEquals(ToolIntent.TakeBackNudge, does("تراجع"))
        show(said = LiveSaid.Nudged(HERE, word = null, 5.seconds))
        compose.onNodeWithText("نُكز القارئ عند الآية ١٤٣.").assertExists()
        assertEquals(ToolIntent.TakeBackNudge, does("تراجع"))
        mapOf(
            LiveSaid.NudgeTooSoon to "نكزة واحدة كل عشر ثوانٍ ، انتظر قليلًا.",
            LiveSaid.NudgeStays to "فات وقت التراجع ، ووصلت النكزة إلى القارئ.",
            LiveSaid.NotDone(Pressed.Nudge, SERVICE) to
                "تعذّر إرسال النكزة ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
            LiveSaid.NotDone(Pressed.TakeBackNudge, SERVICE) to
                "تعذّر التراجع عن النكزة ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
            LiveSaid.NotDone(Pressed.MovePlace, SERVICE) to
                "تعذّر نقل الموضع ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
            LiveSaid.NotDone(Pressed.OnTheStage, SERVICE) to
                "تعذّر ذلك ، الخدمة لا تستجيب الآن ، حاول بعد قليل.",
        ).forEach { (said, words) ->
            show(said = said)
            compose.onNodeWithText(words).assertExists()
            compose.onAllNodes(hasText("تراجع") and button).assertCountEquals(0)
        }
    }

    // M5.

    @Test
    fun the_stage_opens_with_who_asks_and_who_is_on_it_and_what_one_press_does_about_each() {
        show(TOOLS.copy(stage = true), LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break)
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        listOf("في البث", "طلبات الانضمام ٢", "على المنصة").forEach {
            compose.onNode(hasText(it) and heading).assertExists()
        }
        compose.onNodeWithText("٣ من ٩").assertExists()
        compose.onNode(hasText("هدى") and hasText("منذ ٤ دقائق")).assertExists()
        assertEquals(ToolIntent.Accept(HUDA), does("اقبل الطلب: \u2068هدى\u2069"))
        assertEquals(ToolIntent.Decline(ZAYD), does("ارفض الطلب: \u2068زيد\u2069"))
        assertEquals(ToolIntent.Mute(SARA), does("اكتم الميكروفون: \u2068سارة\u2069"))
        assertEquals(ToolIntent.TakeDown(SARA), does("أنزِل عن المنصة: \u2068سارة\u2069"))
        // One whose microphone is closed is not muted; the reciter is only read.
        gone("اكتم الميكروفون: \u2068عمر\u2069")
        gone("أنزِل عن المنصة: \u2068أحمد\u2069")
        compose.onNode(hasText("أحمد") and hasText("قارئ") and hasClickAction()).assertDoesNotExist()
        val sara = compose.onNode(hasText("سارة") and hasText("الميكروفون مفتوح") and button)
        assertEquals(LiveIntent.Tool(ToolIntent.OpenPerson(SARA)), press(sara))
        // Their hand is the way here, so their own request is here.
        assertEquals(LiveIntent.Hand, press(named("اطلب الانضمام")))
    }

    @Test
    fun while_he_recites_the_requests_stand_there_off_and_a_line_says_when() {
        show(TOOLS.copy(stage = true))
        listOf("اقبل الطلب: \u2068هدى\u2069", "ارفض الطلب: \u2068هدى\u2069").forEach { named(it).assertIsNotEnabled() }
        compose.onNodeWithText("تُجاب الطلبات في الاستراحة.").assertExists()
        assertEquals(ToolIntent.TakeDown(SARA), does("أنزِل عن المنصة: \u2068سارة\u2069"))
    }

    @Test
    fun a_full_stage_takes_no_one_more_and_still_answers_no() {
        val nine = STAGE + (4..9).map { OnStage(PersonId("p$it"), "شخص $it", null, micOpen = false, isReciter = false) }
        show(TOOLS.copy(stage = true), LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break, nine)
        named("اقبل الطلب: \u2068هدى\u2069").assertIsNotEnabled()
        assertEquals(ToolIntent.Decline(HUDA), does("ارفض الطلب: \u2068هدى\u2069"))
        compose.onNodeWithText("المنصة ممتلئة. أنزِل أحدًا لتقبل طلبًا.").assertExists()
    }

    @Test
    fun what_may_be_done_about_a_person_says_what_comes_of_it_and_removing_is_asked_once_more() {
        val open = TOOLS.copy(stage = true, about = AboutPerson(SARA))
        fun shows(tools: ToolsAre) =
            show(tools, LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break)
        shows(open)
        assertEquals(ToolIntent.Mute(SARA), does("اكتم الميكروفون"))
        assertEquals(ToolIntent.TakeDown(SARA), does("أنزِل عن المنصة"))
        assertEquals(ToolIntent.AskRemove, does("أخرِج من البث"))
        shows(open.copy(about = AboutPerson(SARA, removing = true)))
        compose.onNodeWithText("إخراج من البث؟").assertExists()
        assertEquals(ToolIntent.Remove(SARA), does("أخرِج"))
        assertEquals(ToolIntent.ClosePerson, does("تراجع"))
        // While one of them is on its way nothing takes another press.
        shows(open.copy(about = AboutPerson(SARA, removing = true), busy = true))
        named("أخرِج").assertIsNotEnabled()
    }

    /** One line, over the sheet that stands in front: never under it, and never twice. */
    @Test
    fun what_did_not_come_through_is_said_over_the_sheet_it_was_pressed_in() {
        val stage = TOOLS.copy(stage = true)
        val sheets = listOf(stage to "في البث", stage.copy(about = AboutPerson(SARA)) to "أخرِج من البث")
        val states = listOf(
            Phase.Reciting to LiveSamples.wheel(1),
            Phase.Break to LiveSamples.wheel(1, fixed = FixedWhy.Chosen),
        )
        for ((phase, place) in states) {
            for ((open, itsWords) in sheets) {
                show(open, place, phase, said = LiveSaid.NotDone(Pressed.OnTheStage, SERVICE))
                val line = compose.onNodeWithText("تعذّر ذلك", substring = true).getBoundsInRoot()
                val sheet = compose.onNodeWithText(itsWords).getBoundsInRoot()
                assertTrue(line.top >= 0.dp && line.bottom <= sheet.top, "$phase, $itsWords: $line over $sheet")
            }
        }
        // Without a sheet it has its own place over the foot.
        show(TOOLS, said = LiveSaid.NotDone(Pressed.MovePlace, SERVICE))
        val line = compose.onNodeWithText("تعذّر نقل الموضع", substring = true).getBoundsInRoot()
        val hand = named(STAGE_NAME).getBoundsInRoot()
        assertTrue(line.bottom <= hand.top && line.top > hand.top / 2, "$line over $hand")
    }

    /** The bar says it on every other screen, and M5's own head is as drawn there. */
    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-land-xxhdpi")
    fun on_a_short_screen_the_stage_says_how_many_listen() {
        show()
        gone("يستمعون")
        show(TOOLS.copy(stage = true))
        compose.onNodeWithText("٣ من ٩ ، ١٬٤٢٠ يستمعون").assertExists()
    }

    // With the chat on (L3i, L4a, M6).

    @Test
    fun in_a_break_with_the_chat_on_the_way_to_the_stage_is_beside_its_field_and_there_once() {
        opens(aBreakWith(theChat()).copy(tools = TOOLS))
        assertEquals(ToolIntent.OpenStage, does(STAGE_NAME))
        val hand = named(STAGE_NAME).getBoundsInRoot()
        val field = compose.onNode(hasSetTextAction()).getBoundsInRoot()
        assertTrue(hand.top < field.bottom && hand.bottom > field.top, "$hand, beside $field")
        gone("اطلب الانضمام")

        // On the stage themselves they have their own row under it, and no second hand.
        opens(aBreakWith(theChat(), Standing.Seated(OwnMicrophoneIs.Closed)).copy(tools = TOOLS))
        compose.onAllNodes(hasContentDescription(STAGE_NAME)).assertCountEquals(1)
        val seat = compose.onNode(hasText("غادر المنصة") and button).getBoundsInRoot()
        assertTrue(seat.top >= compose.onNode(hasSetTextAction()).getBoundsInRoot().bottom, "their own row: $seat")

        // Stopped from writing by another who runs the live: there is no field, and the hand is in the foot.
        opens(aBreakWith(theChat().copy(writing = Writing.Stopped)).copy(tools = TOOLS))
        compose.onAllNodes(hasContentDescription(STAGE_NAME)).assertCountEquals(1)
        assertEquals(ToolIntent.OpenStage, does(STAGE_NAME))
    }

    @Test
    fun while_he_recites_with_the_chat_on_its_button_joins_the_hand_and_the_nudge() {
        opens(recitesWith(theChat().copy(unread = 3)).copy(tools = TOOLS))
        assertEquals<LiveIntent>(LiveIntent.OpenChat, press(named("المحادثة")))
        assertEquals(ToolIntent.OpenStage, does(STAGE_NAME))
        assertEquals(ToolIntent.Nudge, does("نكز القارئ"))
        assertEquals<LiveIntent>(LiveIntent.Ask, press(named(ASK)))
    }

    @Test
    fun a_message_has_what_whoever_runs_the_live_does_with_it_and_not_what_a_listener_does() {
        val acts = listOf(ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove)
        val menu = ChatMenu(sarasMessage, acts)
        opens(aBreakWith(theChat().copy(menu = menu)).copy(tools = TOOLS))
        for ((words, act) in listOf(
            "احذف الرسالة" to ChatAct.Delete,
            "أوقف الكتابة حتى نهاية البث" to ChatAct.StopWriting,
            "أخرِج من البث" to ChatAct.Remove,
        )) {
            val row = compose.onNode(hasText(words, substring = true) and button)
            assertEquals<LiveIntent>(LiveIntent.InChat(ChatIntent.Do(act)), press(row), words)
        }
        listOf("بلّغ", "احجب").forEach { compose.onAllNodes(hasText(it) and button).assertCountEquals(0) }
        // Removing cannot be undone: it is asked once more.
        opens(aBreakWith(theChat().copy(menu = menu.copy(removing = true))).copy(tools = TOOLS))
        assertEquals<LiveIntent>(LiveIntent.InChat(ChatIntent.Do(ChatAct.Remove)), press(named("أخرِج")))

        // And what was done to whom is said, as the reciter's own page says it: never that they are blocked.
        for ((act, words) in listOf(
            ChatAct.StopWriting to "أُوقفت الكتابة حتى نهاية البث: \u2068سارة\u2069",
            ChatAct.Remove to "خارج البث الآن: \u2068سارة\u2069",
        )) {
            val said = LiveSaid.InChat(ChatSaid.Done(act, sarasMessage.by))
            opens(aBreakWith(theChat()).copy(tools = TOOLS, said = said))
            compose.onNodeWithText(words).assertExists()
        }
    }

    // Every size.

    /** They press a word and then the button: it must be where it was, whatever it now says. */
    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h740dp-xxhdpi")
    fun marking_a_word_never_moves_a_button_with_the_chat_on_or_off() {
        for (chat in listOf(ChatIs(), theChat())) {
            for (scale in listOf(1f, 1.3f, 1.5f, 2f)) {
                textScale = scale
                opens(recitesWith(chat).copy(tools = TOOLS))
                val others = listOf(BACK, ON, ASK, STAGE_NAME)
                val before = others.map { named(it).getBoundsInRoot() }
                val nudge = named("نكز القارئ").getBoundsInRoot()
                val marked = TOOLS.copy(marked = MarkedWord(HERE, 4))
                opens(recitesWith(chat).copy(tools = marked))
                assertEquals(before, others.map { named(it).getBoundsInRoot() }, "at $scale, chat on ${chat.isOpen}")
                val now = named("انكز عند هذه الكلمة").getBoundsInRoot()
                assertEquals(nudge.left, now.left, "at $scale")
                assertEquals(nudge.right, now.right, "at $scale")
                // Two lines are not an even number of pixels taller than one: its middle may be half a pixel off.
                assertEquals((nudge.top + nudge.bottom).value / 2, (now.top + now.bottom).value / 2, PIXEL, "at $scale")
                assertTrue(now.left >= 0.dp && now.right <= 320.dp && now.bottom <= 740.dp, "at $scale: $now")
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h640dp-xxhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_every_tool_is_reached_and_the_ayah_is_read() {
        textScale = 2f
        show(TOOLS.copy(marked = MarkedWord(HERE, 4)))
        for (words in listOf(BACK, ON, "انكز عند هذه الكلمة", ASK, STAGE_NAME)) {
            val at = named(words).getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom <= 640.dp, "$words: $at")
        }
        aWholeLineIsSeen()
        show(TOOLS.copy(stage = true), LiveSamples.wheel(1, fixed = FixedWhy.Chosen), Phase.Break)
        for (words in listOf("اقبل الطلب: \u2068زيد\u2069", "أنزِل عن المنصة: \u2068عمر\u2069", "اطلب الانضمام")) {
            val at = named(words).performScrollTo().getBoundsInRoot()
            assertTrue(at.left >= 0.dp && at.right <= 320.dp && at.bottom <= 640.dp, "$words: $at")
        }
    }

    /** A phone on its side has the width for all of it in one line, and no height to give but to the ayah. */
    @Test
    @Config(sdk = [36], qualifiers = "w640dp-h360dp-land-xxhdpi")
    fun on_its_side_the_tools_are_one_line_and_the_ayah_is_read_at_every_text_size() {
        for (scale in listOf(2f, 1.5f, 1.3f, 1f)) {
            drawn.clear()
            textScale = scale
            show()
            val hand = named(STAGE_NAME).getBoundsInRoot()
            for (words in listOf(BACK, ON, "نكز القارئ")) {
                val at = named(words).getBoundsInRoot()
                val middle = (at.top + at.bottom) / 2
                assertTrue(middle > hand.top && middle < hand.bottom, "$words in the hand's own line at $scale")
                assertTrue(at.left >= 0.dp && at.right <= 640.dp && at.bottom <= 360.dp, "$words at $scale: $at")
            }
            aWholeLineIsSeen()
            // Marked or not, nothing moves: the longer words had their room before.
            val nudge = named("نكز القارئ").getBoundsInRoot()
            show(TOOLS.copy(marked = MarkedWord(HERE, 4)))
            assertEquals(nudge, named("انكز عند هذه الكلمة").getBoundsInRoot(), "$scale")
        }
    }

    /** The band's own first line stands whole between the bar and the foot. */
    private fun aWholeLineIsSeen() {
        val line = ofBand().words.first().box
        val room = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))
            .fetchSemanticsNode().boundsInRoot
        assertTrue(line.top >= room.top - 1f && line.bottom <= room.bottom + 1f, "a line at $line, in $room")
    }

    private companion object {
        const val WAIT = 20_000L
        val HERE = Ayah(2, 143)
        val HUDA = PersonId("huda")
        val ZAYD = PersonId("zayd")
        val SARA = PersonId("sara")
        val SERVICE = Problem.of(Cause.Service)
        const val BACK = "انقل الموضع إلى الآية السابقة"
        const val ON = "انقل الموضع إلى الآية التالية"
        const val STAGE_NAME = "طلبات الانضمام والمنصة"

        /** One of an xxhdpi screen's, in dp. */
        const val PIXEL = 0.34f
        const val ASK = "اسأل عن الآية ١٤٣"

        /** The fourth word of the ayah as it is written, isolated from the line around it. */
        val MARKED = "الكلمة المعلّمة: \u2068${LiveSamples.ayah143.words[3].text}\u2069"

        fun mark(word: Int) = LiveIntent.Tool(ToolIntent.Mark(MarkedWord(HERE, word)))

        val TOOLS = ToolsAre(
            requests = listOf(JoinRequest(HUDA, "هدى", null, 4), JoinRequest(ZAYD, "زيد", 9, 0)),
            seats = 9,
            goesBack = true,
            goesOn = true,
            nudges = true,
        )
        val STAGE = listOf(
            OnStage(PersonId("ahmad"), "أحمد", 12, micOpen = true, isReciter = true),
            OnStage(SARA, "سارة", 25, micOpen = true, isReciter = false),
            OnStage(PersonId("omar"), "عمر", null, micOpen = false, isReciter = false),
        )
    }
}
