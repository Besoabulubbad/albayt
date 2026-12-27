package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.LiveView
import app.albayt.core.live.MessageId
import app.albayt.core.live.Phase
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The chat of his live as the reciter has it, over the stand-in for the service and its real rules, with people who
 * listen and write from phones of their own (design v10 S3d, S5, M6): he alone turns it on and off, his play closes it
 * for everyone with the microphones, and what he writes and does in it reaches them.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReciteChatTest : ReciterInABreak() {

    private var ids = 0

    private suspend fun TestScope.writes(phone: StandInPhone, text: String) =
        asks(phone, ChatAsk.Write(MessageId("theirs-${ids++}"), text))

    private fun StandInPhone.view(): LiveView = assertIs<LiveLink.In>(lives.state.value).seen.view
    private fun StandInPhone.reads(): List<String> = view().messages.map { it.text }

    private val ReciteViewModel.chat: ChatIs get() = state.value.chat
    private val ReciteViewModel.messages get() = chat.lines.filterIsInstance<ChatLine.Message>()

    private fun TestScope.inChat(page: ReciteViewModel, vararg intents: ChatIntent) =
        intents.forEach { does(page, ReciteIntent.InChat(it)) }

    private fun TestScope.acts(page: ReciteViewModel, on: String, act: ChatAct) {
        inChat(page, ChatIntent.OpenMenu(page.messages.first { it.text == on }.id), ChatIntent.Do(act))
    }

    @Test
    fun he_turns_it_on_and_off_in_a_break_and_while_he_recites_and_his_play_closes_it() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        assertFalse(sara.view().chatOpen, "a break does not open it by itself")
        inChat(page, ChatIntent.Turn(open = true))
        assertTrue(page.chat.isOpen && sara.view().chatOpen)
        writes(sara, "السلام عليكم")
        assertEquals(1, page.chat.unread)

        // Play closes it in the same step as the microphones, and he may open it again while he recites.
        does(page, ReciteIntent.Resume)
        assertEquals(Phase.Reciting, sara.view().phase)
        assertFalse(page.chat.isOpen || sara.view().chatOpen)
        assertEquals(0, page.chat.unread, "nothing calls him to a chat that is off")
        does(page, ReciteIntent.OpenChat)
        assertTrue(page.state.value.chatSheet)
        inChat(page, ChatIntent.Turn(open = true), ChatIntent.InSight(true))
        writes(sara, "الصوت واضح")
        assertEquals(listOf("السلام عليكم", "الصوت واضح"), page.messages.map { it.text })
        assertEquals(0, page.chat.unread, "he reads it as it comes")
        does(page, ReciteIntent.CloseChat)
        assertFalse(page.state.value.chatSheet)

        // A break finds it as it was, in the room: the sheet is for the page he recites from.
        does(page, ReciteIntent.OpenChat)
        does(page, ReciteIntent.StartBreak)
        assertFalse(page.state.value.chatSheet)
        assertTrue(page.chat.isOpen)
        does(page, ReciteIntent.OpenChat)
        assertFalse(page.state.value.chatSheet)
        assertEquals(BreakPlace.Room, page.state.value.place)
        inChat(page, ChatIntent.Turn(open = false))
        assertFalse(sara.view().chatOpen)
    }

    @Test
    fun the_switch_follows_his_finger_and_goes_back_when_it_did_not_come_through() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        house.failWith(Cause.Offline)
        page.onIntent(ReciteIntent.InChat(ChatIntent.Turn(open = true)))
        assertTrue(page.chat.isTurnedOn, "at once")
        assertFalse(page.chat.isOpen, "and nothing is said to be open that is not")
        testScheduler.runCurrent()
        assertFalse(page.chat.isTurnedOn)
        assertEquals(ReciteSaid.NotDone(Problem.of(Cause.Offline)), page.state.value.said)
        house.failWith(null)
    }

    @Test
    fun he_writes_in_the_room_and_what_he_typed_waits_for_him_through_a_recitation() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        inChat(page, ChatIntent.Turn(open = true), ChatIntent.Typed("نبدأ من الآية ١٥١"), ChatIntent.Send)
        assertEquals(listOf("نبدأ من الآية ١٥١"), sara.reads())
        assertEquals(LivePart.Reciter, page.messages.single().by.part)
        assertEquals("", page.chat.draft)

        inChat(page, ChatIntent.Typed("ثم نعود إلى"))
        does(page, ReciteIntent.Resume)
        does(page, ReciteIntent.StartBreak)
        assertEquals(Writing.ClosedOnWords, page.chat.writing)
        inChat(page, ChatIntent.Turn(open = true))
        assertEquals("ثم نعود إلى", page.chat.draft)
        assertEquals(Writing.Open, page.chat.writing)
        assertTrue(page.chat.lines.none { it is ChatLine.Opened }, "nobody tells him that he opened it")
    }

    @Test
    fun he_takes_a_message_away_stops_its_writer_and_removes_them() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        val omar = comes(Cast.omar)
        inChat(page, ChatIntent.Turn(open = true))
        writes(sara, "أولى")
        writes(sara, "ثانية")
        writes(omar, "من عمر")
        acts(page, on = "أولى", ChatAct.Delete)
        assertEquals(listOf("ثانية", "من عمر"), omar.reads())
        assertNull(page.state.value.said, "it is gone from the list, and that says it")

        acts(page, on = "ثانية", ChatAct.StopWriting)
        assertTrue(sara.view().me.stoppedWriting)
        assertEquals(ReciteSaid.DoneInChat(ChatAct.StopWriting, "سارة"), page.state.value.said)
        writes(sara, "ثالثة")
        assertEquals(listOf("ثانية", "من عمر"), omar.reads())

        acts(page, on = "ثانية", ChatAct.Remove)
        assertTrue(assertNotNull(page.chat.menu).removing)
        assertFalse(sara.view().me.removed)
        inChat(page, ChatIntent.Do(ChatAct.Remove))
        assertTrue(sara.view().me.removed)
        assertEquals(ReciteSaid.DoneInChat(ChatAct.Remove, "سارة"), page.state.value.said)
    }

    @Test
    fun the_end_of_the_live_leaves_nothing_of_it_on_his_phone() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        inChat(page, ChatIntent.Turn(open = true))
        writes(sara, "كلام")
        inChat(page, ChatIntent.Typed("لم يُرسل"))
        phone.lives.ask(live, StateAsk.End(keepChat = false))
        testScheduler.runCurrent()
        assertIs<RecitePage.Ended>(page.state.value.page)
        assertEquals(emptyList(), page.chat.lines)
        assertEquals("", page.chat.draft)
        assertEquals("", memory.of(live, Cast.reciter.id).draft)
    }
}
