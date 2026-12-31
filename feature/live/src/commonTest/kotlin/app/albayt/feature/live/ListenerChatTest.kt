package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.VerseFonts
import app.albayt.core.live.Ask
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.MessageId
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Reaction
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.model.PageFont
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The chat on the listener's page (design v10 L3i, L3j, L4a, L4e; docs/specs/screens/live.md, "The chat, for whoever
 * listens"), over the stand-in's real rules, with the reciter and another listener on phones of their own. What a chat
 * itself does is [LiveChatTest]'s; this is where it stands on the page, and what the page adds.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListenerChatTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val sound = FakeLiveSound()
    private val reciter = house.phone("his-phone")
    private val other = house.phone("another-phone")
    private val pages = ViewModelStore()
    private val memory = ChatMemory()
    private val live get() = house.scriptedLive

    private suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        who: CastMember? = Cast.layla,
        chat: Boolean = true,
    ): LiveViewModel {
        reciter.signInAs(Cast.reciter)
        other.signInAs(Cast.omar)
        if (who != null) phone.signInAs(who)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        other.lives.ask(live, PresenceAsk.Enter())
        if (chat) reciter.lives.ask(live, ChatAsk.OpenChat)
        val verses = LiveVerses(PagedQuran(), VerseFonts { MutableStateFlow(PageFont.Fallback) }, dispatchers)
        val page = LiveViewModel(
            live,
            phone.lives,
            phone.schedule,
            phone.session,
            verses,
            LivePortions(PagedQuran(), PagedQuran()),
            TypedPlaces(),
            beside(phone.lives, sound, phone.session, dispatchers),
            sound,
            WhatTakesAMicrophone(FakePhoneCalls(), FakeNetworkInfo()),
            FakeNetworkInfo(),
            memory,
            HouseClock(house),
            MutableSharedFlow(),
        ).also { pages.put("live", it) }
        runCurrent()
        does(page, LiveIntent.Shown)
        return page
    }

    private fun TestScope.does(page: LiveViewModel, vararg intents: LiveIntent) = intents.forEach {
        page.onIntent(it)
        runCurrent()
    }

    private fun TestScope.inChat(page: LiveViewModel, vararg does: ChatIntent) =
        does.forEach { does(page, LiveIntent.InChat(it)) }

    private suspend fun TestScope.asks(ask: Ask, by: app.albayt.core.realtime.standin.StandInPhone = reciter) {
        assertIs<Answer.Done<*>>(by.lives.ask(live, ask), "$ask")
        runCurrent()
    }

    private suspend fun TestScope.omarWrites(text: String) =
        asks(ChatAsk.Write(MessageId("omar-$text"), text), by = other)

    private val LiveViewModel.shown get() = state.value
    private fun LiveViewModel.message(text: String) =
        shown.chat.lines.filterIsInstance<ChatLine.Message>().first { it.text == text }

    private fun reports() =
        assertIs<LiveLink.In>(reciter.lives.state.value).seen.view.running?.reportedMessages.orEmpty()

    @Test
    fun while_he_recites_the_chat_is_behind_its_button_and_counts_what_is_new() = runAppTest { dispatchers ->
        val page = page(dispatchers, chat = false)
        assertFalse(page.shown.hasChat)
        does(page, LiveIntent.OpenChat)
        assertFalse(page.shown.chatSheet, "a chat that is off has no button")

        asks(ChatAsk.OpenChat)
        assertTrue(page.shown.hasChat)
        omarWrites("one")
        omarWrites("two")
        assertEquals(2, page.shown.chat.unread)
        does(page, LiveIntent.OpenChat)
        assertTrue(page.shown.chatSheet)
        inChat(page, ChatIntent.InSight(true))
        assertEquals(0, page.shown.chat.unread)
        does(page, LiveIntent.CloseChat)
        assertFalse(page.shown.chatSheet)
    }

    /** "When the reciter presses play, the chat closes": in a break it is on the page, with no sheet over it. */
    @Test
    fun a_break_has_it_on_the_page_and_the_play_closes_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.OpenChat)
        asks(StateAsk.StartBreak)
        assertFalse(page.shown.chatSheet)
        assertTrue(page.shown.hasChat)
        asks(StateAsk.Resume)
        assertFalse(page.shown.hasChat)
        assertFalse(page.shown.chatSheet)
    }

    /** L3j: "the text stays in the field with «أغلق القارئ المحادثة»", behind the button and in a break as well. */
    @Test
    fun closed_over_words_that_were_not_sent_it_stays_with_them() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.OpenChat)
        inChat(page, ChatIntent.Typed("not sent yet"))
        asks(ChatAsk.CloseChat)
        assertTrue(page.shown.chatSheet && page.shown.hasChat)
        assertEquals(Writing.ClosedOnWords, page.shown.chat.writing)
        assertEquals("not sent yet", page.shown.chat.draft)

        // Cleared by their own hand, there is nothing left to stand for.
        inChat(page, ChatIntent.Typed(""))
        assertFalse(page.shown.chatSheet || page.shown.hasChat)
    }

    @Test
    fun a_report_is_said_with_the_way_to_take_it_back_and_a_block_with_where_it_is_kept() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        omarWrites("hello")
        val id = page.message("hello").id
        inChat(page, ChatIntent.OpenMenu(id), ChatIntent.Do(ChatAct.Report))
        assertIs<ChatSaid.ReportSent>(assertIs<LiveSaid.InChat>(page.shown.said).what)
        assertEquals(1, reports().size)
        does(page, LiveIntent.TakeBackReport)
        assertNull(page.shown.said)
        assertEquals(0, reports().size)

        inChat(page, ChatIntent.OpenMenu(id), ChatIntent.Do(ChatAct.Block))
        assertIs<ChatSaid.Done>(assertIs<LiveSaid.InChat>(page.shown.said).what)
        assertTrue(page.shown.chat.lines.none { it is ChatLine.Message })
    }

    /** "A visitor gets the sign-in sheet from «بلّغ» and «احجب»; after signing in, the action is done" (L4e). */
    @Test
    fun what_a_visitor_pressed_is_done_once_they_have_signed_in_and_not_if_they_did_not() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = null)
        omarWrites("hello")
        fun reportsIt() =
            inChat(page, ChatIntent.OpenMenu(page.message("hello").id), ChatIntent.Do(ChatAct.Report))
        reportsIt()
        assertEquals(LiveEffect.SignIn, page.effects.first())
        assertNull(page.shown.chat.menu)
        // They came back without an account: it is let go, and an account later does nothing they did not ask for.
        does(page, LiveIntent.Hidden, LiveIntent.Shown)
        phone.signInAs(Cast.layla)
        runCurrent()
        assertEquals(0, reports().size)

        phone.session.signOut()
        runCurrent()
        reportsIt()
        page.effects.first()
        phone.signInAs(Cast.layla)
        runCurrent()
        does(page, LiveIntent.Retry)
        assertEquals(1, reports().size)
    }

    @Test
    fun somebody_of_the_stage_is_reported_and_blocked_from_their_circle_and_the_reciter_is_not_blocked() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            omarWrites("hello")
            asks(StageAsk.RaiseHand, by = other)
            asks(StateAsk.StartBreak)
            asks(StageAsk.Accept(Cast.omar.id))
            does(page, LiveIntent.OpenPeople, LiveIntent.OpenPerson(Cast.reciter.id))
            assertEquals(listOf(ChatAct.Report), page.shown.person?.acts)
            assertFalse(page.shown.people, "one sheet at a time")
            does(page, LiveIntent.ClosePerson, LiveIntent.OpenPerson(Cast.omar.id))
            assertEquals(listOf(ChatAct.Report, ChatAct.Block), assertNotNull(page.shown.person).acts)
            does(page, LiveIntent.Block)
            assertNull(page.shown.person)
            assertTrue(page.shown.chat.lines.none { it is ChatLine.Message })
        }

    /** M6, from the listener's page: what is done to a person is said by what it was, and never as a block. */
    @Test
    fun whoever_runs_the_live_takes_a_message_away_and_stops_or_removes_its_writer() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = Cast.moderator)
        omarWrites("one")
        omarWrites("two")
        fun open(text: String) = inChat(page, ChatIntent.OpenMenu(page.message(text).id))
        fun done() = assertIs<ChatSaid.Done>(assertIs<LiveSaid.InChat>(page.shown.said).what)
            .let { it.act to it.writer.id }

        open("one")
        assertEquals(
            listOf(ChatAct.Reply, ChatAct.Delete, ChatAct.StopWriting, ChatAct.Remove),
            page.shown.chat.menu?.acts,
        )
        inChat(page, ChatIntent.Do(ChatAct.Delete))
        assertTrue(page.shown.chat.lines.none { it is ChatLine.Message && it.text == "one" })

        open("two")
        inChat(page, ChatIntent.Do(ChatAct.StopWriting))
        assertEquals(ChatAct.StopWriting to Cast.omar.id, done())
        assertIs<Answer.Refused<*>>(other.lives.ask(live, ChatAsk.Write(MessageId("omar-three"), "three")))

        open("two")
        inChat(page, ChatIntent.Do(ChatAct.Remove))
        assertEquals(true, page.shown.chat.menu?.removing, "it is asked once more")
        inChat(page, ChatIntent.Do(ChatAct.Remove))
        assertEquals(ChatAct.Remove to Cast.omar.id, done())
        assertTrue(assertIs<LiveLink.In>(other.lives.state.value).seen.view.me.removed)
    }

    @Test
    fun what_did_not_come_through_is_said_with_its_cause() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        omarWrites("hello")
        house.failWith(Cause.Service)
        inChat(page, ChatIntent.OpenMenu(page.message("hello").id), ChatIntent.Do(ChatAct.Report))
        assertEquals<LiveSaid?>(
            LiveSaid.InChat(ChatSaid.NotDone(Problem.of(Cause.Service))),
            page.shown.said,
        )
    }

    // ---- «أعجبني» and «لم يعجبني»

    private fun sentTo(who: app.albayt.core.realtime.standin.StandInPhone, text: String) =
        assertIs<LiveLink.In>(who.lives.state.value).seen.view.messages.first { it.text == text }

    @Test
    fun a_like_is_counted_for_everyone_and_the_same_press_takes_it_back() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        omarWrites("hello")
        val hello = page.message("hello")
        assertTrue(hello.mayReact)
        assertEquals(0 to null, hello.likes to hello.reaction)

        inChat(page, ChatIntent.Like(hello.id))
        assertEquals(1 to Reaction.Like, page.message("hello").let { it.likes to it.reaction })
        // Its writer and the reciter are sent how many, and not who.
        assertEquals(listOf(1, 1), listOf(other, reciter).map { sentTo(it, "hello").likes })
        assertNull(sentTo(other, "hello").mine)

        inChat(page, ChatIntent.Like(hello.id))
        assertEquals(0 to null, page.message("hello").let { it.likes to it.reaction })
        assertEquals(0, sentTo(reciter, "hello").likes)
        assertNull(page.shown.said, "nothing is said of what shows by itself")
    }

    @Test
    fun ones_own_message_shows_how_many_liked_it_and_is_not_pressed() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        inChat(page, ChatIntent.Typed("mine"), ChatIntent.Send)
        val mine = page.message("mine")
        assertFalse(mine.mayReact)
        asks(ChatAsk.React(mine.id, Reaction.Like), by = other)
        asks(ChatAsk.React(mine.id, Reaction.Like))
        assertEquals(2, page.message("mine").likes)
        inChat(page, ChatIntent.Like(mine.id))
        assertEquals(2 to null, page.message("mine").let { it.likes to it.reaction })
        // Nor is its writer offered «لم يعجبني» of it, or told how many said so.
        asks(ChatAsk.React(mine.id, Reaction.Dislike), by = other)
        inChat(page, ChatIntent.OpenMenu(mine.id))
        assertEquals(listOf(ChatAct.Reply, ChatAct.Delete), page.shown.chat.menu?.acts)
        assertNull(page.message("mine").dislikes)
    }

    @Test
    fun not_liking_it_reaches_those_who_run_the_live_alone_and_is_said_once() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        omarWrites("hello")
        val id = page.message("hello").id
        inChat(page, ChatIntent.Like(id), ChatIntent.OpenMenu(id))
        assertEquals(listOf(ChatAct.Reply, ChatAct.Dislike, ChatAct.Report, ChatAct.Block), page.shown.chat.menu?.acts)

        inChat(page, ChatIntent.Do(ChatAct.Dislike))
        assertEquals<LiveSaid?>(LiveSaid.InChat(ChatSaid.Disliked), page.shown.said)
        // The one takes the other away; and how many did not like it is the reciter's to know, and nobody else's.
        assertEquals(0 to Reaction.Dislike, page.message("hello").let { it.likes to it.reaction })
        assertEquals(1, sentTo(reciter, "hello").dislikes)
        assertNull(sentTo(other, "hello").dislikes)
        assertNull(page.message("hello").dislikes)

        inChat(page, ChatIntent.OpenMenu(id))
        val expected = listOf(ChatAct.Reply, ChatAct.UndoDislike, ChatAct.Report, ChatAct.Block)
        assertEquals(expected, page.shown.chat.menu?.acts)
        inChat(page, ChatIntent.Do(ChatAct.UndoDislike))
        assertEquals(0, sentTo(reciter, "hello").dislikes)
        assertNull(page.message("hello").reaction)
    }

    @Test
    fun a_like_that_did_not_come_through_goes_back_and_says_why() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        omarWrites("hello")
        house.failWith(Cause.Service)
        inChat(page, ChatIntent.Like(page.message("hello").id))
        assertEquals(0 to null, page.message("hello").let { it.likes to it.reaction })
        assertEquals<LiveSaid?>(LiveSaid.InChat(ChatSaid.NotDone(Problem.of(Cause.Service))), page.shown.said)
        house.failWith(null)
        inChat(page, ChatIntent.Like(page.message("hello").id))
        assertEquals(1, sentTo(reciter, "hello").likes)
    }

    @Test
    fun a_visitor_is_asked_to_sign_in_and_one_stopped_from_writing_is_not_offered_it() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = null)
        omarWrites("hello")
        val id = page.message("hello").id
        inChat(page, ChatIntent.Like(id))
        assertEquals(LiveEffect.SignIn, page.effects.first())
        assertEquals(0 to null, page.message("hello").let { it.likes to it.reaction })
        assertEquals(0, sentTo(reciter, "hello").likes)

        phone.signInAs(Cast.layla)
        runCurrent()
        asks(ChatAsk.StopWriting(Cast.layla.id))
        assertFalse(page.message("hello").mayReact)
        inChat(page, ChatIntent.Like(id), ChatIntent.OpenMenu(id))
        assertEquals(0, sentTo(reciter, "hello").likes)
        assertEquals(listOf(ChatAct.Report, ChatAct.Block), page.shown.chat.menu?.acts)
    }

    /** What is typed outlives the page in the same live, and nothing of a live outlives the live. */
    @Test
    fun the_words_in_the_field_are_there_when_the_page_is_come_back_to_and_gone_with_the_live() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            inChat(page, ChatIntent.Typed("half a"))
            phone.dropConnection()
            runCurrent()
            phone.comeBack()
            runCurrent()
            assertEquals("half a", page.shown.chat.draft)
            asks(StateAsk.End(keepChat = false))
            assertEquals("", page.shown.chat.draft)
            assertEquals(emptyList(), page.shown.chat.lines)
        }
}
