package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.MicrophoneOpening
import app.albayt.core.domain.SoundState
import app.albayt.core.domain.SoundStop
import app.albayt.core.domain.VerseFonts
import app.albayt.core.live.Ask
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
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
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The hand, the seat and the microphone of a person who listens (design v10 L3g, L4c, X2; docs/specs/screens/live.md,
 * "The hand, and speaking"), over the stand-in for the service, which runs the real rules, with the reciter and the
 * others on phones of their own. The sound answers as the voice server does: leave to speak comes only after the live
 * let a microphone open, and is taken by putting the person out.
 *
 * Three things are held here whatever happens: nobody but the reciter is sent during the recitation; a microphone opens
 * by itself as its person is accepted and as the recitation pauses, told of first, and at no other moment; and it is
 * shown closed before its sound has stopped, never after.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "TooManyFunctions") // one test for each thing the person does, or that happens to them
class LiveSeatTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val reciter = house.phone("his-phone")
    private val sound = FakeLiveSound()
    private val calls = FakePhoneCalls()
    private val network = FakeNetworkInfo()
    private val pages = ViewModelStore()

    /** Off: a voice server that is late with taking a leave, or never does. */
    private var takesLeave = true
    private val live get() = house.scriptedLive

    private suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        who: CastMember? = Cast.layla,
        leave: MicrophoneLeave = MicrophoneLeave.Allowed,
        phase: Phase = Phase.Break,
    ): LiveViewModel {
        reciter.signInAs(Cast.reciter)
        if (who != null) phone.signInAs(who)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        if (phase == Phase.Break) reciter.lives.ask(live, StateAsk.StartBreak)
        return madeAnew(dispatchers, leave)
    }

    /** The page alone, over whatever the live already is for its person. */
    private fun TestScope.madeAnew(
        dispatchers: TestDispatcherProvider,
        leave: MicrophoneLeave = MicrophoneLeave.Allowed,
    ): LiveViewModel {
        sound.joins = SoundState.On()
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
            WhatTakesAMicrophone(calls, network),
            network,
            ChatMemory(),
            HouseClock(house),
            MutableSharedFlow(),
        ).also { pages.put("live", it) }
        runCurrent()
        does(page, LiveIntent.Shown)
        does(page, LiveIntent.MicrophoneIs(leave))
        followsTheLive()
        return page
    }

    /**
     * The voice server follows the live, as the service orders it (`voiceFollows`): leave when the live lets this
     * person's microphone open, and out of the room when the recitation goes on or the seat is gone, to come back in as
     * a listener.
     */
    private fun TestScope.followsTheLive() = backgroundScope.launch {
        var held = false
        phone.lives.state.collect { link ->
            val view = (link as? LiveLink.In)?.seen?.view ?: return@collect
            val seat = view.me.seat
            val mayNoMore = view.phase == Phase.Reciting || seat == null
            if (!mayNoMore && seat?.micOpen == true) {
                held = true
                sound.leave(true)
            } else if (held && takesLeave && mayNoMore) {
                held = false
                sound.state.value = SoundState.Joining
                sound.state.value = SoundState.On()
            }
        }
    }

    private fun TestScope.does(page: LiveViewModel, intent: LiveIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    private suspend fun TestScope.reciterAsks(ask: Ask) {
        assertIs<Answer.Done<*>>(reciter.lives.ask(live, ask), "$ask")
        runCurrent()
    }

    /** The page of a person whose hand was accepted in a break: they are heard, where the phone allows it already. */
    private suspend fun TestScope.accepted(
        dispatchers: TestDispatcherProvider,
        leave: MicrophoneLeave = MicrophoneLeave.Allowed,
    ): LiveViewModel {
        val page = page(dispatchers, leave = leave)
        does(page, LiveIntent.Hand)
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        return page
    }

    private suspend fun TestScope.speaking(dispatchers: TestDispatcherProvider): LiveViewModel {
        val page = accepted(dispatchers)
        isHeard(page)
        return page
    }

    /** ... who closed their microphone. */
    private suspend fun TestScope.seated(dispatchers: TestDispatcherProvider): LiveViewModel {
        val page = speaking(dispatchers)
        does(page, LiveIntent.Microphone)
        isClosed(page)
        return page
    }

    private fun isHeard(page: LiveViewModel) {
        assertEquals(OwnMicrophoneIs.Open, page.microphone)
        assertTrue(sound.isSent && seenOpen())
    }

    private fun isClosed(page: LiveViewModel, why: String? = null) {
        assertEquals(OwnMicrophoneIs.Closed, page.microphone, why)
        assertFalse(sound.isSent || seenOpen(), why)
    }

    /** What takes the phone from its person, and gives it back. */
    private class Takes(val what: String, val begins: suspend () -> Unit, val ends: suspend () -> Unit)

    private fun takes(page: LiveViewModel) = listOf(
        Takes(LEFT, { page.onIntent(LiveIntent.Hidden) }, { page.onIntent(LiveIntent.Shown) }),
        Takes("a call", { calls.calling.value = true }, { calls.calling.value = false }),
        Takes("no connection", { network.connected.value = false }, { network.connected.value = true }),
    )

    /** The reciter goes on, and pauses once more. */
    private suspend fun TestScope.recitesAndPauses() {
        reciterAsks(StateAsk.Resume)
        assertFalse(sound.isSent, "during the recitation nobody else is heard")
        reciterAsks(StateAsk.StartBreak)
    }

    private val LiveViewModel.standing get() = state.value.standing
    private val LiveViewModel.hand get() = assertIs<Standing.Listens>(standing).hand
    private val LiveViewModel.microphone get() = assertIs<Standing.Seated>(standing).microphone
    private val LiveViewModel.said get() = state.value.said

    /** Whether everyone else is shown this person's microphone open. */
    private fun seenOpen(): Boolean =
        stage().any { it.person == Cast.layla.id && it.micOpen }

    private fun stage() = assertIs<LiveLink.In>(reciter.lives.state.value).seen.view.stage

    private fun hands(): List<PersonId> =
        assertIs<LiveLink.In>(reciter.lives.state.value).seen.view.running?.hands.orEmpty().map { it.person }

    // ---- The hand (L3g)

    @Test
    fun one_press_raises_the_hand_says_so_for_five_seconds_and_a_second_takes_it_back() = runAppTest { dispatchers ->
        val page = page(dispatchers, phase = Phase.Reciting)
        assertEquals(HandIs.Down, page.hand)

        does(page, LiveIntent.Hand)
        assertEquals(HandIs.Up, page.hand, "in the recitation too: it waits for the break")
        assertEquals(listOf(Cast.layla.id), hands())
        assertEquals<LiveSaid?>(LiveSaid.HandSent(stageFull = false), page.said)
        pass(5.seconds)
        assertNull(page.said)
        assertEquals(HandIs.Up, page.hand)

        does(page, LiveIntent.Hand)
        assertEquals(HandIs.Down, page.hand)
        assertEquals(emptyList(), hands())
        assertNull(page.said, "the hand shows it, and no line is needed")
    }

    @Test
    fun taken_back_from_its_own_line_the_line_goes_with_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Hand)
        assertIs<LiveSaid.HandSent>(page.said)
        does(page, LiveIntent.Hand)
        assertNull(page.said)
        assertEquals(HandIs.Down, page.hand)
    }

    @Test
    fun a_press_on_its_way_shows_so_and_takes_no_second() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        house.slow = 600.milliseconds
        does(page, LiveIntent.Hand)
        assertEquals(HandIs.OnItsWay, page.hand, "not said to be sent before the live has it")
        assertNull(page.said)
        does(page, LiveIntent.Hand)
        pass(600.milliseconds)
        assertEquals(HandIs.Up, page.hand, "one request, and not one taken back")
        assertEquals(listOf(Cast.layla.id), hands())
    }

    @Test
    fun a_full_stage_takes_the_request_and_the_line_says_it_is_full() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        // Eight more beside the reciter: nine, the whole stage.
        val others = Cast.everyone.filter { it != Cast.reciter && it != Cast.layla }.take(LiveNumbers().stageSeats - 1)
        others.forEach { who ->
            val theirs = house.phone("phone-of-${who.id.value}").also { it.signInAs(who) }
            theirs.lives.ask(live, PresenceAsk.Enter())
            theirs.lives.ask(live, StageAsk.RaiseHand)
            reciterAsks(StageAsk.Accept(who.id))
        }
        does(page, LiveIntent.Hand)
        assertEquals<LiveSaid?>(LiveSaid.HandSent(stageFull = true), page.said)
        assertEquals(HandIs.Up, page.hand)
        assertEquals(Refusal.StageFull, (reciter.lives.ask(live, StageAsk.Accept(Cast.layla.id)) as Answer.Refused).why)
        // A seat empties, and the request that waited is accepted.
        reciterAsks(StageAsk.TakeDown(others.first().id))
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        isHeard(page)
    }

    @Test
    fun a_request_that_does_not_come_through_is_said_with_each_cause_and_the_hand_stays_as_it_was() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            Cause.entries.forEach { cause ->
                house.failWith(cause)
                does(page, LiveIntent.Hand)
                assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.RaiseHand, Problem.of(cause)), page.said, "$cause")
                assertEquals(HandIs.Down, page.hand)
            }
            house.failWith(null)
            does(page, LiveIntent.Hand)
            assertEquals(HandIs.Up, page.hand)
            house.failWith(Cause.Service)
            does(page, LiveIntent.Hand)
            assertEquals<LiveSaid?>(
                LiveSaid.NotDone(Pressed.TakeBackHand, Problem.of(Cause.Service)),
                page.said,
            )
            assertEquals(HandIs.Up, page.hand, "it is still raised")
        }

    @Test
    fun a_hand_waits_through_the_recitation_and_the_next_break() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Hand)
        reciterAsks(StateAsk.Resume)
        assertEquals(HandIs.Up, page.hand)
        assertEquals(
            Refusal.NotDuringRecitation,
            (reciter.lives.ask(live, StageAsk.Accept(Cast.layla.id)) as Answer.Refused).why,
        )
        reciterAsks(StateAsk.StartBreak)
        assertEquals(HandIs.Up, page.hand)
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        isHeard(page)
    }

    @Test
    fun declined_it_returns_to_the_plain_hand_with_no_word() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Hand)
        reciterAsks(StageAsk.Decline(Cast.layla.id))
        assertEquals(HandIs.Down, page.hand)
        assertNull(page.said, "the line of a request that is no more goes with it")
        does(page, LiveIntent.Hand)
        assertEquals(HandIs.Up, page.hand, "and it may be raised again")
    }

    @Test
    fun a_hand_raised_from_another_phone_of_theirs_is_shown_and_taken_back_from_this_one() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val other = house.phone("their-other-phone").also { it.signInAs(Cast.layla) }
        other.lives.ask(live, PresenceAsk.Enter())
        other.lives.ask(live, StageAsk.RaiseHand)
        runCurrent()
        assertEquals(HandIs.Up, page.hand)
        does(page, LiveIntent.Hand)
        assertEquals(HandIs.Down, page.hand)

        // Accepted there, the seat is there: this phone says so, opens nothing, and can still give it up.
        other.lives.ask(live, StageAsk.RaiseHand)
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        assertEquals(OwnMicrophoneIs.OnAnotherPhone, page.microphone)
        assertNull(page.state.value.seatSheet, "the phone's question is the other phone's to ask")
        does(page, LiveIntent.Microphone)
        assertEquals(0, sound.asked)
        does(page, LiveIntent.AskLeaveStage)
        does(page, LiveIntent.LeaveStage)
        assertEquals(HandIs.Down, page.hand)
    }

    @Test
    fun a_visitor_who_raises_a_hand_is_offered_the_way_in() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = null)
        assertEquals(HandIs.Down, page.hand)
        does(page, LiveIntent.Hand)
        assertEquals(LiveEffect.SignIn, page.effects.first())
        assertEquals(HandIs.Down, page.hand)
    }

    @Test
    fun a_build_with_no_sound_for_a_live_offers_no_hand() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        sound.state.value = SoundState.NotBuilt
        runCurrent()
        assertEquals(Standing.None, page.standing, "nobody there could be heard")
        sound.state.value = SoundState.On()
        runCurrent()
        assertEquals(HandIs.Down, page.hand)
    }

    /** His own live, opened as a listener's page from a second phone of his: his seat is not one that was accepted. */
    @Test
    fun the_lives_own_reciter_is_offered_none_and_nothing_here_touches_his_microphone() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = Cast.reciter)
        assertEquals(Standing.None, page.standing)
        listOf(LiveIntent.Hand, LiveIntent.Microphone, LiveIntent.AskLeaveStage, LiveIntent.LeaveStage).forEach {
            does(page, it)
        }
        assertEquals(Standing.None, page.standing)
        assertNull(page.state.value.seatSheet)
        assertEquals(0, sound.asked)
        assertEquals(listOf(Cast.reciter.id), stage().map { it.person }, "he is where he was")
    }

    // ---- Accepted, and the phone's own question (X2)

    @Test
    fun accepted_they_are_told_that_it_is_open_before_anybody_hears_them() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Hand)
        sound.openingWaits = CompletableDeferred()
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        assertEquals<LiveSaid?>(LiveSaid.AcceptedOpen, page.said)
        assertEquals(OwnMicrophoneIs.Opening, page.microphone, "and not shown open before it is")
        assertFalse(sound.isSent)
        assertNull(page.state.value.seatSheet, "the phone has the leave already")
        sound.openingWaits?.complete(Unit)
        runCurrent()
        isHeard(page)
        assertTrue(page.state.value.isFollowed, "the screen does not lock under a person who speaks")

        does(page, LiveIntent.Microphone)
        isClosed(page)
        assertNull(page.said, "a line that says it is open goes as it closes, and their own press needs no word")
        val asked = sound.asked
        pass(60.seconds)
        assertEquals(asked, sound.asked, "however long they wait")
        does(page, LiveIntent.Microphone)
        isHeard(page)
        assertNull(page.said)
    }

    @Test
    fun the_phones_question_comes_only_once_they_are_accepted_and_a_yes_opens_it() = runAppTest { dispatchers ->
        val page = page(dispatchers, leave = MicrophoneLeave.NotAsked)
        does(page, LiveIntent.Hand)
        assertNull(page.state.value.seatSheet, "raising a hand asks the phone for nothing")
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        assertEquals(SeatSheet.AskMicrophone, page.state.value.seatSheet)
        isClosed(page)

        does(page, LiveIntent.AllowMicrophone)
        assertNull(page.state.value.seatSheet)
        assertEquals(LiveEffect.AskMicrophone(orSettings = false), page.effects.first())
        // The phone's own question takes the page's place, and is answered before the page is back in it.
        does(page, LiveIntent.Hidden)
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.Allowed))
        isClosed(page)
        does(page, LiveIntent.Shown)
        isHeard(page)
        assertEquals<LiveSaid?>(LiveSaid.AcceptedOpen, page.said)
    }

    @Test
    fun a_yes_after_the_app_was_left_or_in_the_phones_settings_opens_nothing() = runAppTest { dispatchers ->
        val page = accepted(dispatchers, leave = MicrophoneLeave.NotAsked)
        does(page, LiveIntent.AllowMicrophone)
        does(page, LiveIntent.Hidden)
        does(page, LiveIntent.Shown)
        // The question was closed with no answer, and the app left: what is allowed after is no answer to it.
        does(page, LiveIntent.Hidden)
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.Allowed))
        does(page, LiveIntent.Shown)
        isClosed(page)
        assertEquals<LiveSaid?>(LiveSaid.MayOpen, page.said)
        recitesAndPauses()
        isHeard(page)
    }

    @Test
    fun a_yes_that_comes_once_he_recites_opens_it_at_his_next_pause() = runAppTest { dispatchers ->
        val page = accepted(dispatchers, leave = MicrophoneLeave.NotAsked)
        does(page, LiveIntent.AllowMicrophone)
        reciterAsks(StateAsk.Resume)
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.Allowed))
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone)
        assertFalse(sound.isSent || seenOpen())
        reciterAsks(StateAsk.StartBreak)
        isHeard(page)
        assertEquals<LiveSaid?>(LiveSaid.NowOpen, page.said)
    }

    @Test
    fun not_now_gives_the_seat_back_and_closing_the_sheet_keeps_it() = runAppTest { dispatchers ->
        val page = accepted(dispatchers, leave = MicrophoneLeave.NotAsked)
        does(page, LiveIntent.CloseSeatSheet)
        assertNull(page.state.value.seatSheet)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        does(page, LiveIntent.Microphone)
        assertEquals(SeatSheet.AskMicrophone, page.state.value.seatSheet, "their press opens it again")
        assertEquals(0, sound.asked)

        does(page, LiveIntent.NotNowMicrophone)
        assertEquals(HandIs.Down, page.hand)
        assertEquals<LiveSaid?>(LiveSaid.CameDown, page.said)
    }

    @Test
    fun refused_once_and_for_good_they_keep_the_seat_and_each_has_its_way_out() = runAppTest { dispatchers ->
        val page = accepted(dispatchers, leave = MicrophoneLeave.NotAsked)
        does(page, LiveIntent.AllowMicrophone)
        page.effects.first()
        // The phone shows its question once more, and a second "no" sends nobody to the settings by itself.
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.RefusedOnce))
        assertEquals(OwnMicrophoneIs.RefusedOnce, page.microphone)
        does(page, LiveIntent.Microphone)
        assertEquals(LiveEffect.AskMicrophone(orSettings = false), page.effects.first())
        // Where it asks no more, they are the one way.
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.RefusedForGood))
        assertEquals(OwnMicrophoneIs.RefusedForGood, page.microphone)
        does(page, LiveIntent.Microphone)
        assertEquals(LiveEffect.AskMicrophone(orSettings = true), page.effects.first())
        // Allowed in the phone's settings, on the way back: the app was left, and it is theirs to open.
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.Allowed))
        isClosed(page)
        assertEquals<LiveSaid?>(LiveSaid.MayOpen, page.said)
        does(page, LiveIntent.Microphone)
        isHeard(page)
    }

    @Test
    fun refused_once_and_then_allowed_from_its_own_line_it_opens_and_says_so() = runAppTest { dispatchers ->
        val page = accepted(dispatchers, leave = MicrophoneLeave.RefusedOnce)
        assertEquals(OwnMicrophoneIs.RefusedOnce, page.microphone)
        does(page, LiveIntent.Microphone)
        does(page, LiveIntent.MicrophoneIs(MicrophoneLeave.Allowed))
        isHeard(page)
        assertEquals<LiveSaid?>(LiveSaid.NowOpen, page.said)
    }

    @Test
    fun a_leave_the_phone_took_back_is_asked_for_again_and_the_live_is_not_left_thinking_it_open() =
        runAppTest { dispatchers ->
            val page = seated(dispatchers)
            sound.opening = MicrophoneOpening.NotAllowedByPhone
            does(page, LiveIntent.Microphone)
            assertEquals(SeatSheet.AskMicrophone, page.state.value.seatSheet)
            assertEquals(OwnMicrophoneIs.Closed, page.microphone)
            assertFalse(seenOpen())
        }

    // ---- Opening, and what stands in its way

    @Test
    fun opening_waits_for_the_live_and_then_for_the_voice_servers_leave() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        house.slow = 300.milliseconds
        val asked = sound.asked
        does(page, LiveIntent.Microphone)
        assertEquals(OwnMicrophoneIs.Opening, page.microphone)
        assertEquals(asked, sound.asked, "nothing of the phone's opens before the live said so")
        pass(300.milliseconds)
        assertEquals(OwnMicrophoneIs.Open, page.microphone)
    }

    @Test
    fun a_press_while_it_opens_is_a_change_of_mind() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        sound.openingWaits = CompletableDeferred()
        does(page, LiveIntent.Microphone)
        assertEquals(OwnMicrophoneIs.Opening, page.microphone)
        does(page, LiveIntent.Microphone)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        sound.openingWaits?.complete(Unit)
        runCurrent()
        assertFalse(sound.isSent || seenOpen(), "what was on its way opens nothing any more")
    }

    @Test
    fun one_that_does_not_open_says_why_by_each_cause_and_the_live_is_told_it_is_closed() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        Cause.entries.forEach { cause ->
            sound.opening = MicrophoneOpening.Failed(cause)
            does(page, LiveIntent.Microphone)
            assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.OpenMicrophone, Problem.of(cause)), page.said, "$cause")
            assertEquals(OwnMicrophoneIs.Closed, page.microphone)
            assertFalse(seenOpen(), "$cause")
        }
        house.failWith(Cause.Offline)
        does(page, LiveIntent.Microphone)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.OpenMicrophone, Problem.of(Cause.Offline)), page.said)
    }

    @Test
    fun without_the_voice_servers_leave_it_gives_up_after_five_seconds_and_says_so() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        sound.joins = null
        // A voice server that never gives it: nothing follows the live here.
        val none = FakeLiveSound(SoundState.On())
        val seat = seatOver(none)
        seat.press()
        pass(5.seconds)
        runCurrent()
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.OpenMicrophone, Problem.of(Cause.Service)), seat.said)
        assertFalse(none.isSent)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
    }

    /** The live has it open from before a cut, and the leave went with the room: it is closed there and opened. */
    @Test
    fun a_microphone_the_live_thinks_open_is_opened_anew_so_that_leave_is_given_again() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        // The room let the phone go and took it back, and the live could not be told meanwhile.
        house.failWith(Cause.Service)
        sound.state.value = SoundState.Joining
        runCurrent()
        assertEquals(OwnMicrophoneIs.NoSound, page.microphone)
        does(page, LiveIntent.Hidden)
        sound.state.value = SoundState.On()
        runCurrent()
        does(page, LiveIntent.Shown)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        house.failWith(null)
        does(page, LiveIntent.Microphone)
        isHeard(page)
    }

    // ---- The recitation goes on: nobody but the reciter

    @Test
    fun when_the_reciter_presses_play_it_is_closed_at_once_said_and_cannot_be_opened() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StateAsk.Resume)
        assertFalse(sound.isSent || seenOpen())
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone, "they keep the seat")
        assertEquals<LiveSaid?>(LiveSaid.ClosedForRecitation, page.said)

        val asked = sound.asked
        does(page, LiveIntent.Microphone)
        assertEquals(asked, sound.asked, "a press opens nothing")
        pass(60.seconds)
        assertFalse(sound.isSent || seenOpen(), "nor does time")
    }

    /** The phone does not wait to be silenced: it closes on the live's own word, whatever the voice server does. */
    @Test
    fun it_closes_by_itself_as_he_goes_on_while_the_voice_server_still_lets_it_speak() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        takesLeave = false
        reciterAsks(StateAsk.Resume)
        assertTrue((sound.state.value as SoundState.On).maySpeak, "it could still be heard")
        assertFalse(sound.isSent || seenOpen())
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone)
        does(page, LiveIntent.Microphone)
        pass(30.seconds)
        assertFalse(sound.isSent)
    }

    /** The voice server puts them out before the live is said to recite: the phone shows it on the first of the two. */
    @Test
    fun put_out_of_the_room_it_is_shown_closed_before_the_live_says_why() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        sound.state.value = SoundState.Joining
        runCurrent()
        assertEquals(OwnMicrophoneIs.NoSound, page.microphone)
        assertNull(page.said, "nothing is guessed")
        reciterAsks(StateAsk.Resume)
        assertEquals<LiveSaid?>(LiveSaid.ClosedForRecitation, page.said, "and the live says it a moment later")
    }

    @Test
    fun one_that_is_opening_as_he_presses_play_does_not_open() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        sound.openingWaits = CompletableDeferred()
        does(page, LiveIntent.Microphone)
        reciterAsks(StateAsk.Resume)
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone)
        sound.openingWaits?.complete(Unit)
        runCurrent()
        assertFalse(sound.isSent)
    }

    /** Whatever opened it, a sound that is sent and was not wanted is closed: the page's own last word. */
    @Test
    fun a_microphone_nobody_pressed_is_closed_the_moment_it_is_sent() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        listOf(Phase.Break, Phase.Reciting).forEach { phase ->
            if (phase == Phase.Reciting) reciterAsks(StateAsk.Resume)
            sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = true)
            runCurrent()
            assertFalse(sound.isSent, "$phase")
            assertFalse(page.standing.isOpen)
        }
    }

    /** A page left in the app's history while its person recites a live of their own: the app has one sound. */
    @Test
    fun in_another_live_a_microphone_is_not_this_pages_to_close() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = Cast.otherReciter)
        val plan = Plan("تلاوة الليل", Portion.Hizb(4), LocalDay(20_000), minute = 1200)
        val own = assertIs<Answer.Done<LiveId>>(phone.schedule.set(plan, at = null)).value
        assertIs<Answer.Done<*>>(phone.lives.ask(own, StateAsk.Begin))
        runCurrent()
        assertEquals(Standing.None, page.standing)
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = true)
        runCurrent()
        assertTrue(sound.isSent, "it is open in the live he recites")
    }

    /** What closed it from outside says so a moment later: the live is not told meanwhile, and is when nothing came. */
    @Test
    fun one_closed_from_outside_waits_for_the_lives_own_word_before_the_live_is_told() = runAppTest { dispatchers ->
        speaking(dispatchers)
        sound.leave(false)
        runCurrent()
        assertTrue(seenOpen(), "it may be the reciter who goes on, and his word is on its way")
        pass(2.seconds)
        assertFalse(seenOpen(), "nobody said anything: the live is told")
    }

    // ---- The recitation pauses: it comes back as its person left it

    @Test
    fun at_each_pause_it_is_open_again_and_they_are_told_first() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        repeat(3) {
            reciterAsks(StateAsk.Resume)
            assertFalse(sound.isSent || seenOpen())
            sound.openingWaits = CompletableDeferred()
            reciterAsks(StateAsk.StartBreak)
            assertEquals<LiveSaid?>(LiveSaid.NowOpen, page.said)
            assertFalse(sound.isSent, "told before anybody hears")
            sound.openingWaits?.complete(Unit)
            runCurrent()
            isHeard(page)
        }
    }

    @Test
    fun closed_by_their_own_press_it_stays_closed_at_every_pause_until_their_own_press() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        repeat(2) {
            recitesAndPauses()
            pass(10.seconds)
            isClosed(page)
        }
        does(page, LiveIntent.Microphone)
        isHeard(page)
        recitesAndPauses()
        isHeard(page)
    }

    @Test
    fun muted_it_stays_closed_at_every_pause_until_their_own_press() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StageAsk.Mute(Cast.layla.id))
        repeat(2) {
            recitesAndPauses()
            pass(10.seconds)
            isClosed(page)
        }
        does(page, LiveIntent.Microphone)
        recitesAndPauses()
        isHeard(page)
    }

    /** The app left, a call and a cut are nobody's wish: closed for the rest of the break, open at the next pause. */
    @Test
    fun what_closed_it_in_a_break_holds_for_that_break_and_not_for_the_next() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        val lost = Takes("the live was lost", { phone.dropConnection() }, { phone.comeBack() })
        (takes(page) + lost).forEach {
            val what = it.what
            it.begins()
            runCurrent()
            assertFalse(sound.isSent, what)
            it.ends()
            runCurrent()
            pass(20.seconds)
            isClosed(page, "$what: over, and still the same break")
            recitesAndPauses()
            isHeard(page)
        }
    }

    /** A pause that finds the phone taken passes: nothing opens as its person comes back to it. */
    @Test
    fun a_pause_that_comes_while_the_phone_is_taken_opens_nothing_then_or_later() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        takes(page).forEach {
            val what = it.what
            reciterAsks(StateAsk.Resume)
            it.begins()
            runCurrent()
            val asked = sound.asked
            reciterAsks(StateAsk.StartBreak)
            assertEquals<LiveSaid?>(LiveSaid.MayOpen, page.said, "$what: closed, and theirs to open")
            pass(10.seconds)
            assertEquals(asked, sound.asked, what)
            assertFalse(seenOpen(), "$what: the live was not even asked")
            it.ends()
            runCurrent()
            pass(1.seconds)
            isClosed(page, what)
            // Read once they are back in front; whoever was there all along has read it.
            assertEquals<LiveSaid?>(LiveSaid.MayOpen.takeIf { what == LEFT }, page.said, what)
            does(page, LiveIntent.Microphone)
            isHeard(page)
        }
    }

    @Test
    fun accepted_while_the_phone_is_taken_it_is_closed_and_said_to_be() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Hand)
        does(page, LiveIntent.Hidden)
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        pass(60.seconds)
        isClosed(page)
        does(page, LiveIntent.Shown)
        isClosed(page, "coming back opens nothing")
        assertEquals<LiveSaid?>(LiveSaid.Accepted, page.said)
        recitesAndPauses()
        isHeard(page)
    }

    /** Every play puts who might speak out of the room, and a short recitation is over before they are back in it. */
    @Test
    fun a_pause_waits_for_a_sound_on_its_way_back_and_not_for_one_that_stays_away() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StateAsk.Resume)
        sound.state.value = SoundState.Joining
        reciterAsks(StateAsk.StartBreak)
        pass(2.seconds)
        assertFalse(seenOpen(), "the live is not told of what cannot be yet")
        sound.state.value = SoundState.On()
        runCurrent()
        isHeard(page)

        reciterAsks(StateAsk.Resume)
        sound.state.value = SoundState.Joining
        reciterAsks(StateAsk.StartBreak)
        pass(6.seconds)
        sound.state.value = SoundState.On()
        runCurrent()
        pass(5.seconds)
        isClosed(page, "the moment is over")
    }

    /** A play takes their leave first and is said after it, and they are back in the room between the two. */
    @Test
    fun whoever_is_back_in_the_room_before_the_play_is_said_opens_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        listOf(0.seconds, 500.milliseconds, 1900.milliseconds).forEach { later ->
            sound.state.value = SoundState.Joining
            runCurrent()
            sound.state.value = SoundState.On()
            runCurrent()
            pass(later)
            assertFalse(sound.isSent, "$later")
            assertEquals(OwnMicrophoneIs.Closed, page.microphone, "$later: and it is not on its way to open")
            reciterAsks(StateAsk.Resume)
            assertEquals<LiveSaid?>(LiveSaid.ClosedForRecitation, page.said, "$later")
            pass(5.seconds)
            assertFalse(sound.isSent || seenOpen(), "$later")
            assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone, "$later")
            // It was the recitation that closed it: the next pause opens it as they left it.
            reciterAsks(StateAsk.StartBreak)
            isHeard(page)
        }
    }

    /** The live is given two seconds to say why it closed a microphone, and no moment of them once that is known. */
    @Test
    fun a_microphone_closed_right_after_a_play_and_a_pause_is_told_to_the_live_at_once() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        sound.state.value = SoundState.Joining
        runCurrent()
        sound.state.value = SoundState.On()
        runCurrent()
        assertTrue(seenOpen(), "the live is given its time to say what it closed it for")
        reciterAsks(StateAsk.Resume)
        reciterAsks(StateAsk.StartBreak)
        isHeard(page)
        does(page, LiveIntent.Hidden)
        assertFalse(sound.isSent || seenOpen())
    }

    /** A play and a pause while this phone was not told of either: it was put out of the room, and is back in it. */
    @Test
    fun a_recitation_too_short_to_be_seen_ends_in_a_pause_all_the_same() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        sound.state.value = SoundState.Joining
        runCurrent()
        assertFalse(sound.isSent)
        sound.state.value = SoundState.On()
        runCurrent()
        pass(1900.milliseconds)
        assertFalse(sound.isSent, "the word of a play may still be on its way")
        pass(200.milliseconds)
        isHeard(page)
        assertEquals<LiveSaid?>(LiveSaid.NowOpen, page.said)

        // And a phone that is back only after that time.
        sound.state.value = SoundState.Joining
        runCurrent()
        assertFalse(sound.isSent)
        pass(3.seconds)
        sound.state.value = SoundState.On()
        runCurrent()
        isHeard(page)
        assertEquals<LiveSaid?>(LiveSaid.NowOpen, page.said)

        // As they left it, here too; and a sound that failed and is back is no pause.
        does(page, LiveIntent.Microphone)
        sound.state.value = SoundState.Joining
        runCurrent()
        sound.state.value = SoundState.On()
        runCurrent()
        isClosed(page)
        does(page, LiveIntent.Microphone)
        sound.state.value = SoundState.Failed(Cause.Lost)
        runCurrent()
        sound.state.value = SoundState.Joining
        runCurrent()
        sound.state.value = SoundState.On()
        runCurrent()
        pass(5.seconds)
        isClosed(page, "the connection closed it, for the rest of this break")
    }

    @Test
    fun a_pause_that_ends_before_the_sound_is_back_opens_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StateAsk.Resume)
        sound.state.value = SoundState.Joining
        reciterAsks(StateAsk.StartBreak)
        reciterAsks(StateAsk.Resume)
        sound.state.value = SoundState.On()
        runCurrent()
        pass(5.seconds)
        assertFalse(sound.isSent || seenOpen())
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone)
    }

    @Test
    fun a_pause_while_the_phone_was_away_from_the_live_opens_nothing_on_its_return() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StateAsk.Resume)
        phone.dropConnection()
        runCurrent()
        reciterAsks(StateAsk.StartBreak)
        phone.comeBack()
        runCurrent()
        pass(10.seconds)
        isClosed(page)
        recitesAndPauses()
        isHeard(page)
    }

    /** A page made anew finds the seat and does not know how its microphone was left, nor whether they were muted. */
    @Test
    fun a_seat_this_page_did_not_see_being_given_waits_for_a_press() = runAppTest { dispatchers ->
        reciter.signInAs(Cast.reciter)
        phone.signInAs(Cast.layla)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        phone.lives.ask(live, PresenceAsk.Enter())
        phone.lives.ask(live, StageAsk.RaiseHand)
        reciter.lives.ask(live, StateAsk.StartBreak)
        reciter.lives.ask(live, StageAsk.Accept(Cast.layla.id))
        reciter.lives.ask(live, StateAsk.Resume)
        val page = madeAnew(dispatchers)
        assertEquals(OwnMicrophoneIs.HeldClosed, page.microphone)
        reciterAsks(StateAsk.StartBreak)
        pass(10.seconds)
        isClosed(page)
        does(page, LiveIntent.Microphone)
        isHeard(page)
    }

    @Test
    fun one_that_does_not_open_at_a_pause_says_why_and_the_next_pause_tries_again() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StateAsk.Resume)
        sound.opening = MicrophoneOpening.Failed(Cause.Service)
        reciterAsks(StateAsk.StartBreak)
        isClosed(page, "and the live is told so")
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.OpenMicrophone, Problem.of(Cause.Service)), page.said)
        sound.opening = null
        recitesAndPauses()
        isHeard(page)
    }

    /** From a hand to the way out: ask, accepted, speak, the recitation, the pause, down, listen, ask again, leave. */
    @Test
    fun the_whole_way_up_down_and_out_of_the_live() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        recitesAndPauses()
        isHeard(page)
        does(page, LiveIntent.AskLeaveStage)
        does(page, LiveIntent.LeaveStage)
        assertEquals(HandIs.Down, page.hand)
        assertFalse(sound.isSent)
        assertIs<LivePage.OnAir>(page.state.value.page)
        assertIs<SoundState.On>(sound.state.value, "among the listeners, and hearing the live")
        recitesAndPauses()
        assertEquals(HandIs.Down, page.hand)
        assertFalse(sound.isSent, "a pause opens nothing for somebody who has no seat")
        does(page, LiveIntent.Hand)
        assertEquals(listOf(Cast.layla.id), hands())
        reciterAsks(StageAsk.Accept(Cast.layla.id))
        isHeard(page)
        // Back asks first: a seat is one of nine, and is not lost to a press by mistake.
        does(page, LiveIntent.Back)
        assertEquals(SeatSheet.LeaveStage, page.state.value.seatSheet)
        isHeard(page)
        does(page, LiveIntent.LeaveStage)
        assertEquals(LiveEffect.Back, page.effects.first(), "said to leave it, the page closes")
        pages.clear()
        runCurrent()
        assertFalse(sound.isSent)
        assertIs<SoundState.On>(sound.state.value, "and the live is heard beside the app")
        assertEquals(listOf(Cast.reciter.id), stage().map { it.person })
        assertEquals(emptyList(), hands())
    }

    @Test
    fun back_from_a_seat_that_is_kept_after_all_closes_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        val gone = mutableListOf<LiveEffect>()
        backgroundScope.launch { page.effects.collect { gone += it } }
        does(page, LiveIntent.Back)
        does(page, LiveIntent.CloseSeatSheet)
        assertNull(page.state.value.seatSheet)
        isHeard(page)
        // «غادر المنصة» pressed later is about the seat alone.
        does(page, LiveIntent.AskLeaveStage)
        does(page, LiveIntent.LeaveStage)
        assertEquals(HandIs.Down, page.hand)
        assertEquals(emptyList(), gone)
        // Whoever has no seat goes back at once.
        does(page, LiveIntent.Back)
        assertEquals(listOf<LiveEffect>(LiveEffect.Back), gone)
    }

    // ---- What closes it, and that its end opens nothing

    @Test
    fun it_is_shown_closed_before_its_sound_has_stopped() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        val slow = CompletableDeferred<Unit>()
        sound.closingWaits = slow
        does(page, LiveIntent.Microphone)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone, "at once")
        assertTrue(sound.isSent, "while the phone is still letting it go")
        slow.complete(Unit)
        runCurrent()
        assertFalse(sound.isSent || seenOpen())
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
    }

    @Test
    fun leaving_the_app_closes_it_and_coming_back_says_so_and_opens_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        does(page, LiveIntent.Hidden)
        assertFalse(sound.isSent || seenOpen())
        pass(60.seconds)
        assertEquals<LiveSaid?>(LiveSaid.ClosedAway, page.said, "the line waits for its person")

        does(page, LiveIntent.Shown)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        assertFalse(sound.isSent)
        assertEquals<LiveSaid?>(LiveSaid.ClosedAway, page.said)
        pass(5.seconds)
        assertNull(page.said)
        does(page, LiveIntent.Microphone)
        assertTrue(sound.isSent)
    }

    @Test
    fun a_call_closes_it_and_its_end_opens_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        calls.calling.value = true
        runCurrent()
        assertFalse(sound.isSent || seenOpen())
        assertEquals<LiveSaid?>(LiveSaid.ClosedByCall, page.said)
        // Pressed while the phone is still called, it is closed again and says why.
        does(page, LiveIntent.Microphone)
        assertFalse(sound.isSent || page.standing.isOpen)
        calls.calling.value = false
        runCurrent()
        assertFalse(sound.isSent)
        does(page, LiveIntent.Microphone)
        assertTrue(sound.isSent)
    }

    @Test
    fun a_lost_connection_closes_it_and_its_return_opens_nothing() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        // The phone's own word comes first, long before the library's.
        network.connected.value = false
        runCurrent()
        assertFalse(sound.isSent || page.standing.isOpen)
        assertEquals<LiveSaid?>(LiveSaid.ClosedByCut, page.said)
        network.connected.value = true
        runCurrent()
        assertFalse(sound.isSent)

        // The sound's own connection.
        does(page, LiveIntent.Microphone)
        assertTrue(sound.isSent)
        sound.state.value = SoundState.On(maySpeak = true, microphoneOpen = true, returning = true)
        runCurrent()
        assertEquals(OwnMicrophoneIs.NoSound, page.microphone)
        assertEquals<LiveSaid?>(LiveSaid.ClosedByCut, page.said)
        sound.state.value = SoundState.On(maySpeak = true)
        runCurrent()
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        assertFalse(sound.isSent || seenOpen())
    }

    @Test
    fun a_live_lost_and_returned_to_finds_the_seat_and_the_microphone_closed_in_one_line() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        phone.dropConnection()
        runCurrent()
        assertFalse(sound.isSent || page.standing.isOpen)
        phone.comeBack()
        runCurrent()
        assertEquals(OwnMicrophoneIs.Closed, page.microphone, "within the rules' thirty seconds the seat is theirs")
        assertEquals<LiveSaid?>(LiveSaid.ReturnedClosed, page.said)
        assertFalse(sound.isSent || seenOpen())
    }

    /** The order of a real cut: the phone knows it first and closes the microphone, and the live a second later. */
    @Test
    fun a_cut_the_phone_knew_of_before_the_live_is_returned_from_with_the_same_line() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        network.connected.value = false
        runCurrent()
        assertEquals<LiveSaid?>(LiveSaid.ClosedByCut, page.said)
        assertFalse(sound.isSent || page.standing.isOpen)
        phone.dropConnection()
        runCurrent()
        network.connected.value = true
        phone.comeBack()
        runCurrent()
        assertEquals<LiveSaid?>(LiveSaid.ReturnedClosed, page.said)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)

        // Opened since, and closed by its own person: the next return is a return.
        does(page, LiveIntent.Microphone)
        assertTrue(sound.isSent)
        does(page, LiveIntent.Microphone)
        phone.dropConnection()
        runCurrent()
        phone.comeBack()
        runCurrent()
        assertEquals<LiveSaid?>(LiveSaid.Returned, page.said)
    }

    @Test
    fun a_seat_and_a_hand_that_did_not_outlive_the_time_away_are_said_to_be_gone() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        away(page)
        assertEquals<LiveSaid?>(LiveSaid.SeatGone, page.said)
        assertEquals(HandIs.Down, page.hand)

        does(page, LiveIntent.Hand)
        away(page)
        assertEquals<LiveSaid?>(LiveSaid.HandGone, page.said)
        assertEquals(HandIs.Down, page.hand)
        // With neither, a return is a return.
        away(page)
        assertNull(page.said)
    }

    /** The phone is away for longer than the rules wait, and its person enters again. */
    private suspend fun TestScope.away(page: LiveViewModel) {
        phone.dropConnection()
        house.pass(31.seconds)
        runCurrent()
        assertIs<LivePage.ConnectionLost>(page.state.value.page)
        assertEquals(Standing.None, page.standing)
        phone.comeBack()
        does(page, LiveIntent.Retry)
        assertIs<LivePage.OnAir>(page.state.value.page)
    }

    @Test
    fun another_sound_that_begins_closes_it_and_the_sounds_own_line_says_why() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        sound.state.value = SoundState.Stopped(SoundStop.OtherSound)
        runCurrent()
        assertEquals(OwnMicrophoneIs.NoSound, page.microphone)
        assertFalse(seenOpen())
        assertNull(page.said)
    }

    // ---- What whoever runs the live does

    @Test
    fun muted_they_are_told_and_may_open_it_again() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StageAsk.Mute(Cast.layla.id))
        assertEquals(OwnMicrophoneIs.Closed, page.microphone)
        assertFalse(sound.isSent)
        assertEquals<LiveSaid?>(LiveSaid.Muted, page.said)
        does(page, LiveIntent.Microphone)
        assertTrue(sound.isSent && seenOpen())
    }

    @Test
    fun taken_down_they_are_told_and_have_the_hand_again() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        does(page, LiveIntent.AskLeaveStage)
        reciterAsks(StageAsk.TakeDown(Cast.layla.id))
        assertEquals(HandIs.Down, page.hand)
        assertFalse(sound.isSent)
        assertEquals<LiveSaid?>(LiveSaid.TakenDown, page.said)
        assertNull(page.state.value.seatSheet, "a question about a seat that is gone goes with it")
    }

    @Test
    fun removed_they_are_out_of_the_live_and_its_sound() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        reciterAsks(StageAsk.Remove(Cast.layla.id))
        assertEquals(LivePage.Removed, page.state.value.page)
        assertEquals(Standing.None, page.standing)
        assertFalse(sound.isSent)
    }

    // ---- Coming down

    @Test
    fun leaving_the_stage_is_asked_once_and_the_microphone_closes_before_the_answer() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        does(page, LiveIntent.AskLeaveStage)
        assertEquals(SeatSheet.LeaveStage, page.state.value.seatSheet)
        assertTrue(sound.isSent, "a question changes nothing")
        does(page, LiveIntent.CloseSeatSheet)
        assertTrue(sound.isSent)

        does(page, LiveIntent.AskLeaveStage)
        house.slow = 600.milliseconds
        does(page, LiveIntent.LeaveStage)
        assertFalse(sound.isSent)
        assertEquals<Standing>(Standing.Seated(OwnMicrophoneIs.NoSound, leaving = true), page.standing)
        pass(600.milliseconds)
        assertEquals(HandIs.Down, page.hand)
        assertEquals<LiveSaid?>(LiveSaid.CameDown, page.said)
    }

    @Test
    fun a_way_down_that_does_not_come_through_says_why_and_the_microphone_stays_closed() = runAppTest { dispatchers ->
        val page = speaking(dispatchers)
        house.failWith(Cause.Service)
        does(page, LiveIntent.LeaveStage)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.LeaveStage, Problem.of(Cause.Service)), page.said)
        assertEquals(OwnMicrophoneIs.Closed, page.microphone, "still on the stage")
        assertFalse(sound.isSent)
        assertTrue(seenOpen(), "the live could not be told")
        house.failWith(null)
        pass(5.seconds)
        assertFalse(seenOpen(), "and is told as soon as it can be")
    }

    @Test
    fun they_may_come_down_during_the_recitation_too() = runAppTest { dispatchers ->
        val page = seated(dispatchers)
        reciterAsks(StateAsk.Resume)
        does(page, LiveIntent.AskLeaveStage)
        does(page, LiveIntent.LeaveStage)
        assertEquals(HandIs.Down, page.hand)
        assertEquals<LiveSaid?>(LiveSaid.CameDown, page.said)
    }

    @Test
    fun closing_the_page_leaves_the_stage_and_its_microphone_with_the_live() = runAppTest { dispatchers ->
        speaking(dispatchers)
        pages.clear()
        runCurrent()
        assertFalse(sound.isSent)
        assertEquals(listOf(Cast.reciter.id), stage().map { it.person })
    }

    /** A seat over a sound of its own, for what no voice server that follows the live would do. */
    private fun TestScope.seatOver(of: LiveSound) = object : OwnSeat.Page {
        var said: LiveSaid? = null
        private val seat = OwnSeat(live, phone.lives, of, WhatTakesAMicrophone(calls, network).now, this)

        fun press() {
            seat.seen(assertIs<LiveLink.In>(phone.lives.state.value).seen.view, returning = false)
            seat.microphoneIs(MicrophoneLeave.Allowed)
            seat.microphonePressed()
        }
        override fun launch(work: suspend () -> Unit) = backgroundScope.launch { work() }
        override fun look() = Unit
        override fun changed() = Unit
        override fun say(said: LiveSaid) {
            this.said = said
        }
        override fun theHandIsDown() = Unit
        override fun theMicrophoneOpens() = Unit
        override fun theMicrophoneCloses() = Unit
        override fun askThePhone(orSettings: Boolean) = Unit
        override fun signIn() = Unit
    }

    private companion object {
        const val LEFT = "the app was left"
    }
}
