package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.MessageId
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reaction
import app.albayt.core.live.Reported
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The chat of a live from one phone, over the stand-in for the service, which runs the real rules, with other people
 * writing from phones of their own: what is typed is never lost, a message is one message, and each person may do what
 * the rules give them and is offered nothing else.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveChatTest {

    private val house = StandInHouse()
    private val live = house.scriptedLive
    private val reciter = house.phone("his-phone")
    private val memory = ChatMemory()
    private var ids = 0

    /** A page that shows the chat and nothing else: it is told of the live as its pages are, and keeps what is said. */
    private inner class Shown(val phone: StandInPhone, scope: TestScope, memory: ChatMemory) : LiveChat.Page {
        val said = mutableListOf<ChatSaid>()
        var signIns = 0
        private val works = mutableListOf<Job>()
        private val scope = scope.backgroundScope
        val chat = LiveChat(live, phone.lives, memory, this, HouseClock(house)) { MessageId("message-${ids++}") }

        init {
            works += this.scope.launch {
                phone.lives.state.collect { link ->
                    when (link) {
                        is LiveLink.In -> chat.seen(link.seen, returning = false)
                        is LiveLink.Returning -> chat.seen(link.seen, returning = true)
                        else -> Unit
                    }
                }
            }
        }

        val now: ChatIs get() = chat.chat
        val messages: List<ChatLine.Message> get() = now.lines.filterIsInstance<ChatLine.Message>()
        val read: List<String> get() = messages.map { it.text }

        override fun launch(work: suspend () -> Unit): Job = scope.launch { work() }.also { works += it }
        override fun changed() = Unit
        override fun say(said: ChatSaid) {
            this.said += said
        }

        override fun signIn() {
            signIns++
        }

        /** The page is left, and what it was doing with it. */
        fun leave() = works.forEach { it.cancel() }
    }

    private suspend fun TestScope.onAir(chat: Boolean = true) {
        reciter.signInAs(Cast.reciter)
        reciter.lives.ask(live, StateAsk.Begin)
        reciter.lives.ask(live, StateAsk.StartBreak)
        if (chat) reciter.lives.ask(live, ChatAsk.OpenChat)
        runCurrent()
    }

    private suspend fun TestScope.comes(who: CastMember, memory: ChatMemory = ChatMemory()): Shown {
        val phone = house.phone("phone-of-${who.id.value}")
        phone.signInAs(who)
        phone.lives.ask(live, PresenceAsk.Enter())
        return Shown(phone, this, memory).also { runCurrent() }
    }

    private fun TestScope.does(page: Shown, vararg intents: ChatIntent) {
        intents.forEach { page.chat.does(it) }
        runCurrent()
    }

    private fun TestScope.writes(page: Shown, text: String) = does(page, ChatIntent.Typed(text), ChatIntent.Send)

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    private suspend fun TestScope.reciterAsks(ask: ChatAsk) {
        reciter.lives.ask(live, ask)
        runCurrent()
    }

    private fun Shown.menuOf(text: String): ChatMenu {
        chat.does(ChatIntent.OpenMenu(messages.first { it.text == text }.id))
        return assertNotNull(now.menu)
    }

    // ---- Writing

    @Test
    fun a_message_leaves_the_field_at_once_and_arrives_in_its_order_with_who_wrote_it() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val omar = comes(Cast.omar)
        assertEquals(Writing.Open, sara.now.writing)
        house.slow = 1.seconds
        writes(sara, "  السلام عليكم  ")
        writes(sara, "كيف الصوت؟")
        assertEquals("", sara.now.draft)
        assertEquals(listOf("السلام عليكم", "كيف الصوت؟"), sara.read)
        assertTrue(sara.messages.all { it.mine && it.sending == Sending.OnItsWay })
        assertEquals(emptyList(), omar.read)
        pass(1.seconds)
        assertEquals(listOf(Sending.Arrived, Sending.OnItsWay), sara.messages.map { it.sending })
        pass(1.seconds)
        assertEquals(listOf("السلام عليكم", "كيف الصوت؟"), omar.read, "one after another, as they were written")
        assertTrue(sara.messages.all { it.sending == Sending.Arrived })
        assertEquals(Writer(Cast.sara.id, "سارة", omar.messages.first().by.picture), omar.messages.first().by)
        assertFalse(omar.messages.any { it.mine })
        assertEquals(emptyList(), sara.said)
    }

    @Test
    fun one_that_did_not_arrive_says_why_and_is_tried_again_as_the_same_message() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val omar = comes(Cast.omar)
        house.failWith(Cause.Offline)
        writes(sara, "هل يُسمع الصوت؟")
        val held = sara.messages.single()
        assertEquals(Sending.NotSent(Problem.of(Cause.Offline), mayAgain = true), held.sending)
        house.failWith(null)
        runCurrent()
        does(sara, ChatIntent.Again(held.id))
        assertEquals(Sending.Arrived, sara.messages.single().sending)
        assertEquals(held.id, omar.messages.single().id)
        // Asked for once more, because the word that it arrived was lost, it is still one message.
        sara.phone.lives.ask(live, ChatAsk.Write(held.id, held.text))
        runCurrent()
        assertEquals(1, omar.messages.size)

        // One that is not wanted any more goes, and nobody ever saw it.
        house.failWith(Cause.Service)
        writes(sara, "لا شيء")
        assertEquals(listOf(ChatAct.Delete), sara.menuOf("لا شيء").acts)
        does(sara, ChatIntent.Do(ChatAct.Delete))
        assertEquals(1, sara.messages.size)
        house.failWith(null)
        runCurrent()
        assertEquals(1, omar.messages.size)
    }

    @Test
    fun a_phone_that_is_cut_off_keeps_what_was_sent_and_sends_it_when_it_is_back() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val omar = comes(Cast.omar)
        sara.phone.dropConnection()
        runCurrent()
        writes(sara, "أنا معكم")
        assertEquals(Sending.OnItsWay, sara.messages.single().sending)
        assertEquals(emptyList(), omar.read)
        sara.phone.comeBack()
        runCurrent()
        assertEquals(listOf("أنا معكم"), omar.read)
        assertEquals(Sending.Arrived, sara.messages.single().sending)
    }

    @Test
    fun the_chat_closed_while_they_write_leaves_their_words_in_the_field() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        does(sara, ChatIntent.Typed("ما معنى هذه الكلمة"))
        reciterAsks(ChatAsk.CloseChat)
        assertFalse(sara.now.isOpen)
        assertEquals(Writing.ClosedOnWords, sara.now.writing)
        assertEquals("ما معنى هذه الكلمة", sara.now.draft)
        does(sara, ChatIntent.Send)
        assertEquals("ما معنى هذه الكلمة", sara.now.draft, "nothing is sent into a closed chat")
        reciterAsks(ChatAsk.OpenChat)
        assertEquals(Writing.Open, sara.now.writing)
        does(sara, ChatIntent.Send)
        assertEquals(listOf("ما معنى هذه الكلمة"), sara.read)

        // Closed as it was sent, it is in the field again; and with nothing typed there is no field.
        house.slow = 1.seconds
        writes(sara, "سؤال آخر")
        house.served(ChatAsk.CloseChat)
        pass(1.seconds)
        assertEquals("سؤال آخر", sara.now.draft)
        assertEquals(Writing.ClosedOnWords, sara.now.writing)
        does(sara, ChatIntent.Typed(""))
        assertEquals(Writing.Closed, sara.now.writing)
    }

    /** The reciter's own press reaches the service before what was sent a moment earlier. */
    private suspend fun StandInHouse.served(ask: ChatAsk) {
        val slowly = slow
        slow = Duration.ZERO
        reciter.lives.ask(live, ask)
        slow = slowly
    }

    @Test
    fun a_message_is_one_paragraph_and_no_longer_than_it_may_be() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        does(sara, ChatIntent.Typed("سطر\nوسطر\r\nوآخر"))
        assertEquals("سطر وسطر وآخر", sara.now.draft)
        does(sara, ChatIntent.Typed("ب".repeat(299)))
        assertEquals(299, sara.now.typed)
        does(sara, ChatIntent.Typed("ب".repeat(500)))
        assertEquals(300, sara.now.typed)
        assertEquals(300, sara.now.longest)
        assertEquals(250, sara.now.countedFrom)
        // A picture is one character, as the rules count it, and is never cut in half.
        does(sara, ChatIntent.Typed("ب".repeat(299) + "🌙🌙"))
        assertEquals(300, sara.now.typed)
        assertTrue(sara.now.draft.endsWith("🌙"))
        does(sara, ChatIntent.Send)
        assertEquals(Sending.Arrived, sara.messages.single().sending, "the rules take what the field held")
        writes(sara, "   \n ")
        assertEquals(1, sara.messages.size, "nothing but spaces is not sent")
    }

    @Test
    fun the_page_left_and_come_back_to_has_what_was_typed_and_the_end_of_the_live_forgets_it() = runAppTest {
        onAir()
        val here = comes(Cast.sara, memory)
        house.slow = 1.seconds
        writes(here, "أُرسلت وأُغلقت الصفحة")
        does(here, ChatIntent.Typed("لم تكتمل"))
        here.leave()
        house.slow = Duration.ZERO
        val back = Shown(here.phone, this, memory).also { runCurrent() }
        assertEquals("لم تكتمل", back.now.draft)
        assertEquals(Sending.NotSent(why = null, mayAgain = true), back.messages.single().sending)
        does(back, ChatIntent.Again(back.messages.single().id))
        assertEquals(Sending.Arrived, back.messages.single().sending)

        // Another person on the same phone is not shown it.
        back.leave()
        here.phone.session.signOut()
        here.phone.signInAs(Cast.nour)
        here.phone.lives.ask(live, PresenceAsk.Enter())
        val another = Shown(here.phone, this, memory).also { runCurrent() }
        assertEquals("", another.now.draft)

        another.chat.gone(over = true)
        assertEquals("", memory.of(live, Cast.sara.id).draft)
        assertEquals(ChatIs(), another.now)
    }

    @Test
    fun a_person_stopped_from_writing_is_told_and_a_visitor_is_shown_the_way_in() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        writes(sara, "كلام")
        reciter.lives.ask(live, ChatAsk.StopWriting(Cast.sara.id))
        runCurrent()
        assertEquals(Writing.Stopped, sara.now.writing)
        assertEquals(listOf("كلام"), sara.read, "and goes on reading")

        val visitor = house.phone("a-visitor")
        visitor.lives.ask(live, PresenceAsk.Enter())
        val reads = Shown(visitor, this, ChatMemory()).also { runCurrent() }
        assertEquals(Writing.NeedsAccount, reads.now.writing)
        does(reads, ChatIntent.SignIn)
        assertEquals(1, reads.signIns)
        reads.menuOf("كلام")
        does(reads, ChatIntent.Do(ChatAct.Report))
        assertEquals(2, reads.signIns, "a report needs an account, and is asked for by one")
    }

    @Test
    fun nothing_that_is_printed_has_a_word_of_what_people_wrote() = runAppTest {
        onAir()
        val sara = comes(Cast.sara, memory)
        house.failWith(Cause.Service)
        writes(sara, "سِرّ بيني وبينكم")
        does(sara, ChatIntent.Typed("ولم يكتمل السِرّ"))
        sara.menuOf("سِرّ بيني وبينكم")
        val printed = listOf(sara.now, sara.now.menu, sara.now.lines, memory.of(live, Cast.sara.id).unsent)
        printed.forEach { assertFalse("سِرّ" in it.toString(), "$it") }
        house.failWith(null)
    }

    // ---- Reading

    @Test
    fun what_is_new_is_what_others_wrote_since_it_was_last_in_sight() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        writes(omar, "قبل أن تدخل")
        val sara = comes(Cast.sara)
        assertEquals(1, sara.messages.size, "whoever comes late reads what the live still has")
        assertEquals(0, sara.now.unread, "and nothing of it is new")
        writes(omar, "أولى")
        writes(omar, "ثانية")
        writes(sara, "مني")
        assertEquals(2, sara.now.unread)
        does(sara, ChatIntent.InSight(true))
        assertEquals(0, sara.now.unread)
        writes(omar, "ثالثة")
        assertEquals(0, sara.now.unread, "it is read as it comes")
        does(sara, ChatIntent.InSight(false))
        writes(omar, "رابعة")
        assertEquals(1, sara.now.unread)
    }

    @Test
    fun where_the_chat_was_opened_stands_between_the_messages_for_those_who_saw_it() = runAppTest {
        onAir(chat = false)
        val sara = comes(Cast.sara)
        val his = Shown(reciter, this, ChatMemory()).also { runCurrent() }
        assertFalse(sara.now.isOpen)
        does(his, ChatIntent.Turn(open = true))
        assertTrue(sara.now.isOpen)
        writes(sara, "أولى")
        does(his, ChatIntent.Turn(open = false))
        house.pass(5.seconds)
        does(his, ChatIntent.Turn(open = true))
        writes(sara, "ثانية")
        val opened = sara.now.lines.map { if (it is ChatLine.Message) it.text else "opened" }
        assertEquals(listOf("opened", "أولى", "opened", "ثانية"), opened)
        assertTrue(sara.now.lines.filterIsInstance<ChatLine.Opened>().all { it.byTheReciter })
        assertEquals(listOf("أولى", "ثانية"), his.now.lines.map { assertIs<ChatLine.Message>(it).text })

        // A phone that hears of it with what was written since says it before that, and once where nothing was written.
        repeat(2) {
            does(his, ChatIntent.Turn(open = false))
            does(his, ChatIntent.Turn(open = true))
        }
        assertEquals(1, sara.now.lines.count { it is ChatLine.Opened && it.nth > 2 })
        val before = assertIs<LiveLink.In>(sara.phone.lives.state.value).seen
        does(his, ChatIntent.Turn(open = false))
        val closed = assertIs<LiveLink.In>(sara.phone.lives.state.value).seen
        val heard = LiveChat(live, sara.phone.lives, ChatMemory(), sara, HouseClock(house))
        heard.seen(closed, returning = false)
        val since = before.view.messages.last().copy(id = MessageId("since"), text = "ثالثة")
        heard.seen(before.copy(view = before.view.copy(messages = before.view.messages + since)), returning = false)
        val lines = heard.chat.lines.map { if (it is ChatLine.Message) it.text else "opened" }
        assertEquals(listOf("أولى", "ثانية", "opened", "ثالثة"), lines)
        does(his, ChatIntent.Turn(open = true))

        // Opened by a moderator while he is away, it is not said to be his doing.
        val khalid = comes(Cast.moderator)
        does(his, ChatIntent.Turn(open = false))
        reciter.dropConnection()
        house.pass(11.seconds)
        runCurrent()
        does(khalid, ChatIntent.Turn(open = true))
        assertEquals(Phase.ReciterAway, sara.phone.view().phase)
        assertFalse(assertIs<ChatLine.Opened>(sara.now.lines.last()).byTheReciter)
    }

    private fun StandInPhone.view() = assertIs<LiveLink.In>(lives.state.value).seen.view

    // ---- What may be done with a message

    /** «أعجبني» and «لم يعجبني» are offered where the service knows them, and not by an app ahead of its service. */
    @Test
    fun a_service_from_before_the_likes_is_not_asked_for_them() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        assertTrue(sara.messages.single().mayReact)
        val seen = assertIs<LiveLink.In>(sara.phone.lives.state.value).seen
        sara.chat.seen(seen.copy(view = seen.view.copy(reactions = false)), returning = false)
        val message = sara.messages.single()
        assertFalse(message.mayReact)
        assertEquals(listOf(ChatAct.Reply, ChatAct.Report, ChatAct.Block), sara.menuOf("كلام").acts)
        does(sara, ChatIntent.CloseMenu, ChatIntent.Like(message.id))
        assertNull(sara.messages.single().reaction, "a press that could not be there asks nothing")
        assertEquals(0, assertIs<LiveLink.In>(omar.phone.lives.state.value).seen.view.messages.single().likes)
    }

    /**
     * A press shows at once and stands, over a phone that is cut off as over one that is answered late: nothing blinks
     * back, a second press waits for the first one's answer, and what the live says afterwards is what shows.
     */
    @Test
    fun a_press_stands_until_the_live_has_answered_and_then_the_live_is_what_shows() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        val id = sara.messages.single().id
        does(sara, ChatIntent.Like(id))
        assertEquals(1 to Reaction.Like, sara.messages.single().let { it.likes to it.reaction })
        // Somebody else likes it too: hers is counted once, with theirs.
        reciterAsks(ChatAsk.React(id, Reaction.Like))
        assertEquals(2 to Reaction.Like, sara.messages.single().let { it.likes to it.reaction })
        // Taken back from her other phone, it is taken back here: the live is what shows, and not her old press.
        val other = house.phone("sara-other").also { it.signInAs(Cast.sara) }
        other.lives.ask(live, PresenceAsk.Enter())
        assertIs<Answer.Done<*>>(other.lives.ask(live, ChatAsk.React(id, null)))
        runCurrent()
        assertEquals(1 to null, sara.messages.single().let { it.likes to it.reaction })
        does(sara, ChatIntent.Like(id))
        assertEquals(2 to Reaction.Like, sara.messages.single().let { it.likes to it.reaction })
        assertEquals(emptyList(), sara.said)
    }

    @Test
    fun each_person_is_offered_what_the_rules_give_them_and_no_more() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val khalid = comes(Cast.moderator)
        val his = Shown(reciter, this, ChatMemory()).also { runCurrent() }
        writes(sara, "من سارة")
        writes(his, "من القارئ")
        assertEquals(LivePart.Reciter, sara.messages.last().by.part)
        assertNull(sara.messages.first().by.part)
        assertEquals(listOf(ChatAct.Reply, ChatAct.Delete), sara.menuOf("من سارة").acts)
        val ofHis = listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report)
        assertEquals(ofHis, sara.menuOf("من القارئ").acts, "nobody blocks the reciter")
        val runs = listOf(ChatAct.Reply, ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove)
        assertEquals(runs, his.menuOf("من سارة").acts)
        assertEquals(runs, khalid.menuOf("من سارة").acts)
        assertEquals(listOf(ChatAct.Reply, ChatAct.Delete), khalid.menuOf("من القارئ").acts)

        his.menuOf("من سارة")
        does(his, ChatIntent.Do(ChatAct.StopWriting))
        assertEquals(ChatAct.StopWriting, assertIs<ChatSaid.Done>(his.said.single()).act)
        val expected = listOf(ChatAct.Reply, ChatAct.Delete, ChatAct.Remove)
        assertEquals(expected, his.menuOf("من سارة").acts, "it is so already")
        // Removing cannot be undone: it is asked once more, in the same menu.
        does(his, ChatIntent.Do(ChatAct.Remove))
        assertTrue(assertNotNull(his.now.menu).removing)
        assertFalse(sara.phone.view().me.removed)
        does(his, ChatIntent.Do(ChatAct.Remove))
        assertNull(his.now.menu)
        assertTrue(sara.phone.view().me.removed)

        his.menuOf("من سارة")
        does(khalid, ChatIntent.OpenMenu(khalid.messages.first().id), ChatIntent.Do(ChatAct.Delete))
        assertEquals(listOf("من القارئ"), his.read)
        assertNull(his.now.menu, "the menu of a message that is gone closes")
    }

    @Test
    fun one_who_runs_the_live_is_known_by_their_messages_and_is_not_blocked() = runAppTest {
        onAir()
        val sara = comes(Cast.sara)
        val khalid = comes(Cast.moderator)
        writes(khalid, "بدأت الاستراحة")
        assertEquals(LivePart.Moderator, sara.messages.single().by.part)
        assertEquals(listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report), sara.menuOf("بدأت الاستراحة").acts)
        // A service older than the app does not say it: then nothing stands beside the name, and the rules refuse it.
        val seen = assertIs<LiveLink.In>(sara.phone.lives.state.value).seen
        sara.chat.seen(seen.copy(view = seen.view.copy(moderators = emptySet())), returning = false)
        assertNull(sara.messages.single().by.part)
        assertTrue(ChatAct.Block in sara.menuOf("بدأت الاستراحة").acts)
        does(sara, ChatIntent.Do(ChatAct.Block))
        assertEquals(ChatSaid.NotDone(null), sara.said.single())
        assertEquals(listOf("بدأت الاستراحة"), sara.read, "what they write is still read")
    }

    @Test
    fun a_report_is_one_press_can_be_taken_back_and_leaves_the_message_with_who_reported_it() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        sara.menuOf("كلام")
        does(sara, ChatIntent.Do(ChatAct.Report))
        val about = assertIs<ChatSaid.ReportSent>(sara.said.single()).about
        assertEquals(Reported.AMessage(omar.messages.single().id), about)
        assertEquals(listOf("كلام"), sara.read)
        val expected = listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Block)
        assertEquals(expected, sara.menuOf("كلام").acts, "it is reported once")
        sara.chat.takeBack(about)
        runCurrent()
        assertEquals(listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report, ChatAct.Block), sara.menuOf("كلام").acts)
        assertEquals(emptyList(), omar.said, "and nobody is told who reported")
    }

    @Test
    fun a_blocked_person_is_read_no_more_from_the_press_on_and_again_if_it_did_not_come_through() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "أولى")
        house.failWith(Cause.Service)
        runCurrent()
        sara.menuOf("أولى")
        sara.chat.does(ChatIntent.Do(ChatAct.Block))
        assertEquals(emptyList(), sara.read)
        runCurrent()
        assertEquals(listOf("أولى"), sara.read)
        assertEquals(ChatSaid.NotDone(Problem.of(Cause.Service)), sara.said.single())
        house.failWith(null)
        runCurrent()
        sara.menuOf("أولى")
        does(sara, ChatIntent.Do(ChatAct.Block))
        writes(omar, "ثانية")
        assertEquals(emptyList(), sara.read)
        assertEquals(0, sara.now.unread)
        assertEquals(listOf("أولى", "ثانية"), omar.read, "the one who is blocked sees nothing of it")
        // Taken back in the settings, what they wrote is read again.
        sara.phone.account.unblock(Cast.omar.id)
        writes(omar, "ثالثة")
        assertEquals(listOf("أولى", "ثانية", "ثالثة"), sara.read)
    }

    // ---- An answer, and a name

    @Test
    fun an_answer_carries_the_message_it_answers_and_its_writer_is_told_it_is_to_them() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        val khalid = comes(Cast.moderator)
        writes(omar, "كيف الصوت؟")
        val asked = sara.messages.single().id
        sara.menuOf("كيف الصوت؟")
        does(sara, ChatIntent.Do(ChatAct.Reply))
        assertNull(sara.now.menu)
        assertEquals("كيف الصوت؟", sara.now.replyingTo?.text)
        assertEquals(Cast.omar.id, sara.now.replyingTo?.by?.id)
        writes(sara, "واضح")
        assertNull(sara.now.replyingTo, "the next one answers nothing")
        val hers = sara.messages.last()
        assertEquals(Quoted(asked, hers.quote?.by, "كيف الصوت؟"), hers.quote)
        assertNull(hers.toMe, "what she wrote is not said to her")
        assertEquals(ToMe.Answers, omar.messages.last().toMe)
        assertEquals("كيف الصوت؟", omar.messages.last().quote?.text)
        assertNull(khalid.messages.last().toMe)
        assertEquals("كيف الصوت؟", khalid.messages.last().quote?.text)
        writes(sara, "وأنتم؟")
        assertNull(sara.messages.last().quote)
    }

    @Test
    fun an_answer_that_is_let_go_is_words_to_everybody_and_one_whose_message_goes_stays_without_it() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "أولى")
        writes(omar, "ثانية")
        sara.menuOf("أولى")
        does(sara, ChatIntent.Do(ChatAct.Reply), ChatIntent.CancelReply)
        assertNull(sara.now.replyingTo)
        writes(sara, "لا ردّ")
        assertNull(omar.messages.last().quote)
        // An answer that arrived, and then what it answers is deleted: it stays, and says it is here no more.
        val second = sara.messages.first { it.text == "ثانية" }.id
        sara.menuOf("ثانية")
        does(sara, ChatIntent.Do(ChatAct.Reply))
        writes(sara, "ردّ")
        sara.menuOf("أولى")
        does(sara, ChatIntent.Do(ChatAct.Reply), ChatIntent.Typed("نصف ما أكتب"))
        omar.menuOf("ثانية")
        does(omar, ChatIntent.Do(ChatAct.Delete))
        omar.menuOf("أولى")
        does(omar, ChatIntent.Do(ChatAct.Delete))
        assertEquals(Quoted(second), sara.messages.last().quote)
        assertNull(sara.now.replyingTo, "what she was answering is gone")
        assertEquals("نصف ما أكتب", sara.now.draft, "and her words are kept")
    }

    @Test
    fun a_blocked_person_is_not_quoted_and_is_not_offered_as_a_name() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        val khalid = comes(Cast.moderator)
        writes(omar, "كلام")
        val his = khalid.messages.single().id
        khalid.menuOf("كلام")
        does(khalid, ChatIntent.Do(ChatAct.Reply))
        writes(khalid, "نعم")
        sara.menuOf("كلام")
        does(sara, ChatIntent.Do(ChatAct.Block))
        assertEquals(listOf("نعم"), sara.read)
        assertEquals(Quoted(his), sara.messages.single().quote)
        does(sara, ChatIntent.Typed("@"))
        assertFalse(Cast.omar.id in sara.now.names.map { it.id })
        assertTrue(Cast.moderator.id in sara.now.names.map { it.id })
    }

    @Test
    fun a_name_is_chosen_after_its_sign_and_whoever_is_named_is_told() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        val khalid = comes(Cast.moderator)
        writes(omar, "السلام عليكم")
        does(sara, ChatIntent.Typed("شكرًا"))
        assertEquals(emptyList(), sara.now.names, "nobody is offered before the sign")
        does(sara, ChatIntent.Typed("شكرًا @"))
        val offered = sara.now.names.map { it.id }
        assertEquals(Cast.omar.id, offered.first(), "who wrote last comes first")
        assertTrue(Cast.reciter.id in offered)
        assertFalse(Cast.sara.id in offered, "nobody names themselves")
        does(sara, ChatIntent.Typed("شكرًا @ع"))
        assertEquals(listOf(Cast.omar.id), sara.now.names.map { it.id })
        does(sara, ChatIntent.Name(Cast.omar.id))
        assertEquals("شكرًا @عمر ", sara.now.draft)
        assertEquals(emptyList(), sara.now.names)
        does(sara, ChatIntent.Typed("شكرًا @عمر على السؤال"), ChatIntent.Send)
        val place = listOf(6..9)
        assertEquals(place, sara.messages.last().names)
        assertEquals("@عمر", sara.messages.last().text.substring(6, 10))
        assertEquals(ToMe.Names, omar.messages.last().toMe)
        assertEquals(place, khalid.messages.last().names)
        assertNull(khalid.messages.last().toMe)
        assertNull(sara.messages.last().toMe)
    }

    @Test
    fun a_name_that_is_written_over_names_nobody_and_letters_typed_by_hand_name_nobody() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        does(sara, ChatIntent.Typed("@ع"), ChatIntent.Name(Cast.omar.id))
        does(sara, ChatIntent.Typed("@عم صحيح"), ChatIntent.Send)
        assertEquals(emptyList(), omar.messages.last().names)
        assertNull(omar.messages.last().toMe)
        writes(sara, "@عمر بلا اختيار")
        assertEquals(emptyList(), omar.messages.last().names)
        // A sign in the middle of a word, an address, asks for nobody.
        does(sara, ChatIntent.Typed("a@ع"))
        assertEquals(emptyList(), sara.now.names)
        does(sara, ChatIntent.Typed("@عمر ثم"))
        assertEquals(emptyList(), sara.now.names, "a name is one word while it is looked for")
    }

    @Test
    fun an_answer_with_a_name_that_was_not_sent_comes_back_to_the_field_as_it_was() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        sara.menuOf("كلام")
        does(sara, ChatIntent.Do(ChatAct.Reply), ChatIntent.Typed("@ع"), ChatIntent.Name(Cast.omar.id))
        house.slow = 1.seconds
        does(sara, ChatIntent.Typed("@عمر نعم"), ChatIntent.Send)
        assertEquals("كلام", sara.messages.last().quote?.text, "it shows what it answers while it is on its way")
        assertEquals(listOf(0..3), sara.messages.last().names)
        // The chat is closed before it arrives: her words are hers again, with what they answered and whom they named.
        house.served(ChatAsk.CloseChat)
        pass(1.seconds)
        assertEquals("@عمر نعم", sara.now.draft)
        house.slow = Duration.ZERO
        reciterAsks(ChatAsk.OpenChat)
        assertEquals("كلام", sara.now.replyingTo?.text)
        does(sara, ChatIntent.Send)
        assertEquals(ToMe.Answers, omar.messages.last().toMe)
        assertEquals(listOf(0..3), omar.messages.last().names)
    }

    /** An answer and a name are offered where the service knows them, and not by an app ahead of its service. */
    @Test
    fun a_service_from_before_the_answers_is_not_asked_for_them() = runAppTest {
        onAir()
        val omar = comes(Cast.omar)
        val sara = comes(Cast.sara)
        writes(omar, "كلام")
        assertTrue(sara.messages.single().mayReply)
        val seen = assertIs<LiveLink.In>(sara.phone.lives.state.value).seen
        sara.chat.seen(seen.copy(view = seen.view.copy(replies = false)), returning = false)
        assertFalse(sara.messages.single().mayReply)
        assertEquals(listOf(ChatAct.Dislike, ChatAct.Report, ChatAct.Block), sara.menuOf("كلام").acts)
        does(sara, ChatIntent.CloseMenu, ChatIntent.Typed("@"))
        assertEquals(emptyList(), sara.now.names)
    }
}
