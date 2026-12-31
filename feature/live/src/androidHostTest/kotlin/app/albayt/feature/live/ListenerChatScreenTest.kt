package app.albayt.feature.live

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DrawnVerse
import app.albayt.core.designsystem.component.KeyboardRoom
import app.albayt.core.designsystem.component.LocalVerseProbe
import app.albayt.core.designsystem.component.VerseProbe
import app.albayt.core.live.MessageId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Reported
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The chat on the listener's page, laid out for real and pressed as a finger does (design v10 L3i, L3j, L4a, L4b, L4e,
 * L6c): that everything it holds is on the page and reached, at a size of phone and of text where it is hard. What
 * comes of each press is [ListenerChatTest]'s.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ListenerChatScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val asked = mutableListOf<LiveIntent>()
    private var state by mutableStateOf(LiveUiState())
    private lateinit var view: View

    /** The page as the app's shell has it, which ends above the keyboard while they write. */
    private fun show(first: LiveUiState, textScale: Float = 1f) {
        state = first
        compose.setContent {
            view = LocalView.current
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, textScale)) {
                AppTheme(reducedMotion = true) {
                    KeyboardRoom(Modifier.fillMaxSize()) {
                        // What they press: that a chat came in sight is no press.
                        val press = { does: LiveIntent ->
                            if ((does as? LiveIntent.InChat)?.does !is ChatIntent.InSight) asked += does
                        }
                        LiveScreen(state, onIntent = { press(it) }, still = true)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun becomes(next: LiveUiState) {
        state = next
        compose.waitForIdle()
    }

    private fun keyboard(height: Float) {
        compose.runOnUiThread {
            val pixels = (height * view.resources.displayMetrics.density).roundToInt()
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, pixels))
                .setVisible(WindowInsets.Type.ime(), height > 0f)
                .build()
            view.rootView.findViewById<View>(android.R.id.content).dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
    }

    private fun shows(words: String) = compose
        .onAllNodes(hasText(words, substring = true) or hasContentDescription(words, substring = true))
        .fetchSemanticsNodes().isNotEmpty()

    private fun see(vararg words: String) = words.forEach { assertTrue(shows(it), "«$it» is not on the page") }
    private fun gone(vararg words: String) = words.forEach { assertTrue(!shows(it), "«$it» is on the page") }
    private fun act(words: String) = compose.onNode((hasText(words) or hasContentDescription(words)) and button)
    private fun chat(does: ChatIntent): LiveIntent = LiveIntent.InChat(does)
    private fun newest() = compose.onNode(hasContentDescription("مريم عبد الرحمن ، ٨:٢٤ ، جزاكم الله خيرًا"))
    private val field get() = compose.onNode(hasSetTextAction())

    @Test
    fun a_break_has_the_ayah_the_newest_message_the_hand_and_the_field_in_sight_together() {
        show(aBreakWith(theChat()))
        see("اختارها القارئ", "البقرة")
        newest().assertIsDisplayed()
        field.assertIsDisplayed()
        act("اطلب الانضمام").performClick()
        field.performTextInput("سؤال")
        // It has its place beside the hand, which the question about an ayah gives up (L4a).
        gone("اسأل عن الآية")
        assertEquals(listOf(LiveIntent.Hand, chat(ChatIntent.Typed("سؤال"))), asked)
        becomes(aBreakWith(theChat().copy(draft = "سؤال", typed = 4)))
        act("أرسل الرسالة").performClick()
        assertEquals(chat(ChatIntent.Send), asked.last())
    }

    @Test
    fun a_message_and_a_circle_of_the_stage_each_open_what_may_be_done() {
        show(aBreakWith(theChat()))
        act("سارة ، خيارات الرسالة").performClick()
        assertEquals(chat(ChatIntent.OpenMenu(MessageId("2"))), asked.last())
        becomes(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, forAListener))))
        see("يصل بلاغك للمشرفين.", "يصل للمشرفين وحدهم ، ولا يراه غيرهم.")
        compose.onNode(hasText("لم يعجبني", substring = true) and button).performClick()
        assertEquals(chat(ChatIntent.Do(ChatAct.Dislike)), asked.last())
        compose.onNode(hasText("احجب", substring = true) and button).performClick()
        assertEquals(chat(ChatIntent.Do(ChatAct.Block)), asked.last())

        becomes(aBreakWith(theChat()).copy(people = true))
        compose.onNode(hasContentDescription("سارة") and button).performClick()
        assertEquals<LiveIntent>(LiveIntent.OpenPerson(PersonId("sara")), asked.last())
        becomes(aBreakWith(theChat()).copy(person = PersonMenu(sara, listOf(ChatAct.Report, ChatAct.Block))))
        compose.onNode(hasText("بلّغ", substring = true) and button).performClick()
        assertEquals<LiveIntent>(LiveIntent.Report, asked.last())
    }

    @Test
    fun a_messages_menu_has_the_message_at_its_head_and_the_answer_first_and_alone() {
        show(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, forAListener))))
        // The person sees what they act on: whose it is and its words, heard as the sheet's heading.
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        val head = compose.onNode(hasContentDescription("سارة ، ${sarasMessage.text}") and heading).getBoundsInRoot()
        val reply = compose.onNode(hasText("ردّ") and button).getBoundsInRoot()
        val next = compose.onNode(hasText("لم يعجبني", substring = true) and button).getBoundsInRoot()
        assertTrue(head.bottom <= reply.top && reply.bottom < next.top, "the head, «ردّ», then the others apart")
        gone("تُحذف كل الرسائل عند نهاية البث.")

        // One's own: «ردّ», «احذف», and that every message goes at the live's end.
        val own = ChatMenu(sarasMessage.copy(mine = true), listOf(ChatAct.Reply, ChatAct.Delete))
        becomes(aBreakWith(theChat().copy(menu = own)))
        see("تُحذف كل الرسائل عند نهاية البث.")
        compose.onNode(hasText("احذف") and button).performClick()
        assertEquals(chat(ChatIntent.Do(ChatAct.Delete)), asked.last())

        // A visitor answers nothing: their menu has no «ردّ».
        val visitors = ChatMenu(sarasMessage, listOf(ChatAct.Dislike, ChatAct.Report, ChatAct.Block))
        becomes(aBreakWith(theChat().copy(writing = Writing.NeedsAccount, menu = visitors)))
        assertEquals(0, compose.onAllNodes(hasText("ردّ") and button).fetchSemanticsNodes().size)
        compose.onNode(hasText("بلّغ", substring = true) and button).assertIsDisplayed()
    }

    @Test
    fun a_screen_reader_does_what_a_messages_menu_holds_by_the_messages_own_actions() {
        val lines = theChat().lines.map {
            if ((it as? ChatLine.Message)?.id?.value == "2") it.copy(acts = forAListener) else it
        }
        show(aBreakWith(theChat().copy(lines = lines)))
        val offered = compose.onNode(hasContentDescription("سارة ، ٨:٢٤", substring = true) and hasAnyCustomAction)
            .fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("ردّ", "لم يعجبني", "بلّغ", "احجب"), offered.map { it.label })
        offered[2].action()
        assertEquals(chat(ChatIntent.DoWith(MessageId("2"), ChatAct.Report)), asked.last())
    }

    private val hasAnyCustomAction = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)

    @Test
    fun the_list_says_once_how_a_message_is_answered_and_one_who_floods_is_told_to_slow_down() {
        val lines = theChat().lines.let { it.take(2) + ChatLine.Hint + it.drop(2) }
        show(aBreakWith(theChat().copy(lines = lines)))
        see("اضغط مطولًا على رسالة لتردّ عليها.")
        gone("تمهّل قليلًا")

        becomes(aBreakWith(theChat().copy(draft = "شكرًا", typed = 5, tooSoon = true)))
        see("تمهّل قليلًا")
        gone("اضغط مطولًا")
        // The words are in the field, and the button sends nothing.
        compose.onNode(hasContentDescription("أرسل الرسالة") and button).assertIsNotEnabled()
        becomes(aBreakWith(theChat().copy(draft = "شكرًا", typed = 5)))
        gone("تمهّل قليلًا")
        act("أرسل الرسالة").performClick()
        assertEquals(chat(ChatIntent.Send), asked.last())
    }

    @Test
    fun the_hand_of_a_message_likes_it_and_says_how_many_did() {
        show(aBreakWith(theChat()))
        // Nobody's yet: the hand alone. One's own: said so, with how many.
        act("مريم عبد الرحمن ، أعجبني").performClick()
        assertEquals(chat(ChatIntent.Like(MessageId("5"))), asked.last())
        compose.onNode(hasContentDescription("سارة ، أعجبني") and hasStateDescription("أعجبك") and hasText("٣"))
            .performClick()
        assertEquals(chat(ChatIntent.Like(MessageId("2"))), asked.last())
        compose.onNode(hasContentDescription("ليلى ، أعجبني") and hasText("١٢")).assertIsDisplayed()
        // A listener is told of nobody how many did not like their words.
        gone("لم يعجب ٢")

        becomes(aBreakWith(theChat()).copy(said = LiveSaid.InChat(ChatSaid.Disliked)))
        see("وصل رأيك للمشرفين.")
        becomes(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, listOf(ChatAct.UndoDislike)))))
        compose.onNode(hasText("تراجع عن «لم يعجبني»") and button).performClick()
        assertEquals(chat(ChatIntent.Do(ChatAct.UndoDislike)), asked.last())
    }

    @Test
    fun an_answer_begins_from_the_menu_stands_over_the_field_and_is_let_go_and_a_name_is_chosen_there() {
        show(aBreakWith(theChat().copy(menu = ChatMenu(sarasMessage, forAListener))))
        compose.onNode(hasText("ردّ") and button).performClick()
        assertEquals(chat(ChatIntent.Do(ChatAct.Reply)), asked.last())
        val answering = theChat().copy(
            lines = theChat().lines + anAnswer,
            draft = "شكرًا @",
            typed = 7,
            replyingTo = Quoted(sarasMessage.id, sarasMessage.by, sarasMessage.text),
            names = listOf(Writer(PersonId("3"), "يوسف", null)),
        )
        becomes(aBreakWith(answering))
        // What is answered is over the field, and never on it; its ✕ lets it go.
        val over = compose.onNode(hasContentDescription("ردّ على سارة ، ${sarasMessage.text}")).getBoundsInRoot()
        assertTrue(over.bottom <= field.getBoundsInRoot().top, "$over, over ${field.getBoundsInRoot()}")
        act("إلغاء الردّ").performClick()
        assertEquals(chat(ChatIntent.CancelReply), asked.last())
        act("اذكر يوسف").performClick()
        assertEquals(chat(ChatIntent.Name(PersonId("3"))), asked.last())
        // In the list, an answer has what it answers over it, to be pressed.
        compose.onNode(hasContentDescription("ردّ على سارة: ${sarasMessage.text}") and button).assertExists()
        // Nothing stands over the field of one who answers nobody and names nobody.
        becomes(aBreakWith(theChat()))
        gone("ردّ على سارة", "اذكر يوسف")
    }

    @Test
    fun oneself_is_nobody_to_report() {
        show(aBreakWith(theChat(), Standing.Seated(OwnMicrophoneIs.Closed)).copy(people = true))
        compose.onNode(hasContentDescription("سارة") and button).assertIsDisplayed()
        compose.onNode(hasContentDescription("ليلى") and !hasClickAction()).assertIsDisplayed()
    }

    @Test
    fun a_report_is_taken_back_from_its_line() {
        show(aBreakWith(theChat()).copy(said = reportedLine))
        see("وصل بلاغك للمشرفين.")
        act("تراجع").performClick()
        assertEquals<LiveIntent>(LiveIntent.TakeBackReport, asked.last())
        // It is over the field and the hand, and never on them.
        val line = compose.onNode(hasText("وصل بلاغك للمشرفين.")).getBoundsInRoot()
        assertTrue(line.bottom <= field.getBoundsInRoot().top, "$line, over ${field.getBoundsInRoot()}")
        act("اطلب الانضمام").performClick()
        assertEquals<LiveIntent>(LiveIntent.Hand, asked.last())
        becomes(state.copy(said = LiveSaid.InChat(ChatSaid.Done(ChatAct.Block, sarasMessage.by))))
        see("تم الحجب.")
        gone("تراجع")
    }

    @Test
    fun while_he_recites_the_button_says_what_is_new_and_opens_the_sheet_under_the_ayah() {
        show(recitesWith(theChat().copy(unread = 3)))
        val round = act("المحادثة")
        assertEquals("٣ رسائل جديدة", round.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        see("اسأل عن الآية", "اطلب الانضمام")
        round.performClick()
        assertEquals<LiveIntent>(LiveIntent.OpenChat, asked.last())
        becomes(recitesWith(theChat()).copy(chatSheet = true))
        newest().assertIsDisplayed()
        field.assertIsDisplayed()
        val screen = compose.onRoot().getBoundsInRoot()
        val first = compose.onNode(hasText("المحادثة")).getBoundsInRoot()
        assertTrue(first.top > screen.bottom * UPPER, "the sheet begins at ${first.top}, over the wheel")
    }

    @Test
    fun what_is_said_of_a_report_while_he_recites_is_said_in_the_sheet_and_once() {
        show(recitesWith(theChat()).copy(chatSheet = true, said = reportedLine))
        val line = compose.onNode(hasText("وصل بلاغك للمشرفين."))
        line.assertIsDisplayed()
        val said = line.getBoundsInRoot()
        assertTrue(said.top > compose.onNode(hasText("المحادثة")).getBoundsInRoot().bottom, "in the sheet: $said")
        assertTrue(said.bottom <= field.getBoundsInRoot().top, "over the field: $said")
        act("تراجع").performClick()
        assertEquals<LiveIntent>(LiveIntent.TakeBackReport, asked.last())
    }

    @Test
    fun somebody_stopped_from_writing_reads_on_and_keeps_their_hand() {
        show(aBreakWith(theChat().copy(writing = Writing.Stopped)))
        see("أوقف المشرف الكتابة لك حتى نهاية البث")
        newest().assertIsDisplayed()
        assertTrue(compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty())
        act("اطلب الانضمام").assertIsDisplayed().performClick()
        assertEquals<LiveIntent>(LiveIntent.Hand, asked.last())
    }

    @Test
    fun closed_on_words_that_were_not_sent_they_are_still_there_to_be_read() {
        show(aBreakWith(ChatIs(draft = "هل نقف هنا؟", typed = 11, writing = Writing.ClosedOnWords)))
        see("أغلق القارئ المحادثة", "هل نقف هنا؟")
        gone("أرسل الرسالة وهي مغلقة")
    }

    /** L4b: "Nothing is hidden: speaker, ayah, chat and field are all still on screen". */
    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun with_the_keyboard_up_the_speaker_the_ayah_the_newest_message_and_the_field_are_all_in_sight() {
        show(aBreakWith(theChat()))
        field.requestFocus()
        keyboard(height = 260f)
        field.assertIsFocused()
        field.assertIsDisplayed()
        newest().assertIsDisplayed()
        compose.onNode(hasContentDescription("القارئ", substring = true) and button).assertIsDisplayed()
        compose.onNode(hasContentDescription(LiveSamples.verses[1].spoken, substring = true)).assertIsDisplayed()
        val end = compose.onRoot().getBoundsInRoot().bottom - 260.dp
        assertTrue(field.getBoundsInRoot().bottom <= end, "over the keyboard")
        keyboard(height = 0f)
        see("اختارها القارئ")
    }

    /** Two whole lines at every size of text, with the rest under a finger: a line of an ayah is never cut through. */
    @Test
    fun the_two_lines_of_the_ayah_are_whole_at_every_size_of_text() {
        var scale by mutableStateOf(1f)
        val drawn = mutableListOf<DrawnVerse>()
        val page = aBreakWith(theChat())
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale),
                LocalVerseProbe provides VerseProbe { drawn += it },
            ) {
                AppTheme {
                    val voices = Voices(remember { mutableStateOf(VoicesHeard()) }, there = true)
                    WhileWriting(page.page as LivePage.OnAir, page, AppFormatter(AppLanguage.Arabic), voices) {}
                }
            }
        }
        for (each in listOf(1f, 1.3f, 1.5f, 2f)) {
            scale = each
            compose.waitForIdle()
            val room = compose.onNode(hasContentDescription(LiveSamples.verses[1].spoken, substring = true))
                .fetchSemanticsNode().boundsInRoot
            val words = drawn.last().words.map { it.box }
            val whole = words.count { it.bottom <= room.bottom + 1 }
            val below = words.count { it.top >= room.bottom - 1 }
            assertTrue(whole > 0 && below > 0, "at $each: $whole words in the two lines, and $below under them")
            assertEquals(words.size, whole + below, "at $each some are cut through: $room, $words")
        }
    }

    /** Z4: a phone on its side, and the largest text on the narrowest: what is written is seen as it is written. */
    @Test
    @Config(qualifiers = "w740dp-h360dp-land-xxhdpi")
    fun on_its_side_with_the_keyboard_up_what_is_written_and_the_newest_message_are_in_sight() = seesWhatTheyWrite(200f)

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi")
    fun at_the_largest_text_on_the_narrowest_phone_too() = seesWhatTheyWrite(260f, textScale = 2f)

    private fun seesWhatTheyWrite(height: Float, textScale: Float = 1f) {
        show(aBreakWith(theChat()), textScale)
        field.requestFocus()
        keyboard(height)
        field.assertIsFocused()
        // The bar has given its room.
        gone("تلاوة المساء")
        val end = compose.onRoot().getBoundsInRoot().bottom - height.dp
        val written = field.getBoundsInRoot()
        assertTrue(written.bottom <= end && written.bottom - written.top >= 40.dp, "$written, over $end")
        newest().assertIsDisplayed()
        field.performTextInput("نعم")
        assertEquals(chat(ChatIntent.Typed("نعم")), asked.last())
        keyboard(height = 0f)
        see("تلاوة المساء")
    }

    private companion object {
        /** The part of the page the sheet leaves the wheel. */
        const val UPPER = 0.35f
        val reportedLine = LiveSaid.InChat(
            ChatSaid.ReportSent(Reported.AMessage(MessageId("2"))),
        )
    }
}
