package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.LiveVerses
import app.albayt.core.domain.VerseFonts
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.Notice
import app.albayt.core.live.PersonId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.model.PageFont
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeNetworkInfo
import app.albayt.core.testing.FakePhoneCalls
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.testTimeSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * What a moderator does in a live from the listener's page (design v10 M1, M2, M2b, M5; docs/specs/screens/live.md,
 * "The moderator's tools"), over the stand-in for the service, which runs the real rules, with the reciter and the
 * others each on a phone of their own: what is done is read where it is meant to arrive.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("TooManyFunctions") // one test for each thing a moderator does or is told
class OwnToolsTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val reciter = house.phone("his-phone")
    private val pages = ViewModelStore()
    private val live get() = house.scriptedLive

    /** What the reciter's phone was told of nudges, in order. */
    private val toldHim = ArrayList<Notice>()

    private suspend fun TestScope.page(
        dispatchers: TestDispatcherProvider,
        who: CastMember? = Cast.moderator,
        at: Ayah = HERE,
        lives: Lives = phone.lives,
    ): LiveViewModel {
        reciter.signInAs(Cast.reciter)
        backgroundScope.launch {
            reciter.lives.told.collect { if (it is Notice.Nudged || it is Notice.NudgeTakenBack) toldHim += it }
        }
        if (who != null) phone.signInAs(who)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(live, StateAsk.Begin)
        reciter.lives.ask(live, PlaceAsk.MovePlace(at))
        val verses = LiveVerses(PagedQuran(), VerseFonts { MutableStateFlow(PageFont.Fallback) }, dispatchers)
        val sound = FakeLiveSound()
        val page = LiveViewModel(
            live,
            lives,
            phone.schedule,
            phone.session,
            verses,
            LivePortions(PagedQuran(), PagedQuran()),
            beside(lives, sound, phone.session, dispatchers),
            sound,
            WhatTakesAMicrophone(FakePhoneCalls(), FakeNetworkInfo()),
            FakeNetworkInfo(),
            ChatMemory(),
            HouseClock(house),
            MutableSharedFlow(),
            testTimeSource,
        ).also { pages.put("live", it) }
        runCurrent()
        does(page, LiveIntent.Shown)
        return page
    }

    private fun TestScope.does(page: LiveViewModel, intent: LiveIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    private fun TestScope.does(page: LiveViewModel, intent: ToolIntent) = does(page, LiveIntent.Tool(intent))

    /** Time goes by for the phone and for the service. */
    private suspend fun TestScope.pass(time: Duration) {
        house.pass(time)
        advanceTimeBy(time)
        runCurrent()
    }

    private suspend fun TestScope.does(phone: StandInPhone, ask: Ask) {
        assertIs<Answer.Done<*>>(phone.lives.ask(live, ask), "$ask")
        runCurrent()
    }

    /** Another person, inside the live from a phone of their own. */
    private suspend fun TestScope.comes(who: CastMember): StandInPhone {
        val phone = house.phone("phone-of-${who.id.value}").also { it.signInAs(who) }
        does(phone, PresenceAsk.Enter())
        return phone
    }

    private val LiveViewModel.tools get() = assertNotNull(state.value.tools, "${state.value.page}")
    private val LiveViewModel.said get() = state.value.said
    private val LiveViewModel.on get() = assertIs<LivePage.OnAir>(state.value.page).live
    private val LiveViewModel.at get() = assertIs<PlaceShown.At>(on.place)
    private val LiveViewModel.names get() = on.stage.map { it.name }
    private fun StandInPhone.sees(): LiveView = assertIs<LiveLink.In>(lives.state.value).seen.view

    @Test
    fun only_whoever_runs_the_live_and_does_not_recite_it_has_the_tools() = runAppTest { dispatchers ->
        val page = page(dispatchers, who = null)
        assertNull(page.state.value.tools, "a visitor")
        for (who in Cast.everyone) {
            phone.session.signOut()
            phone.signInAs(who)
            runCurrent()
            assertEquals(who.role.moderates, page.state.value.tools != null, "${who.role}")
            if (who.role.moderates) continue
            // And nothing is done by a press that should not be there.
            does(page, ToolIntent.On)
            does(page, ToolIntent.Nudge)
            assertEquals(HERE, reciter.sees().place)
        }
        assertEquals(emptyList(), toldHim)
    }

    // The place.

    @Test
    fun each_press_moves_the_place_by_one_ayah_for_everyone_and_the_wheel_with_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        assertTrue(page.tools.goesBack && page.tools.goesOn)
        does(page, ToolIntent.On)
        assertEquals(NEXT, reciter.sees().place)
        assertEquals(NEXT.ayah, page.at.band.key.ayah)
        does(page, ToolIntent.Back)
        does(page, ToolIntent.Back)
        assertEquals(Ayah(2, 141), reciter.sees().place)
        assertNull(page.said, "what was done needs no word")
    }

    /** Pressed quickly on a slow network: every press is an ayah, and nobody is shown a step back. */
    @Test
    fun quick_presses_are_each_an_ayah_and_the_live_is_told_where_they_end() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val places = ArrayList<Ayah?>()
        backgroundScope.launch {
            reciter.lives.state.collect { link -> (link as? LiveLink.In)?.let { places += it.seen.view.place } }
        }
        house.slow = 700.milliseconds
        repeat(5) { does(page, ToolIntent.On) }
        repeat(6) { pass(700.milliseconds) }
        assertEquals(Ayah(2, 147), reciter.sees().place)
        assertEquals(places.distinct(), places.distinct().sortedBy { it?.ayah }, "it only went on: $places")
        assertEquals(147, page.at.band.key.ayah)
    }

    @Test
    fun a_step_brings_the_wheel_back_to_the_recitation() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.Browse(page.at.band.place - 4, moving = false))
        assertTrue(page.at.browsing)
        does(page, ToolIntent.On)
        assertFalse(page.at.browsing)
        assertEquals(NEXT.ayah, page.at.band.key.ayah)
    }

    @Test
    fun there_is_no_step_beyond_the_first_ayah_or_the_last_nor_without_a_place() = runAppTest { dispatchers ->
        val page = page(dispatchers, at = Ayah(1, 1))
        assertFalse(page.tools.goesBack)
        assertTrue(page.tools.goesOn)
        does(page, ToolIntent.Back)
        assertEquals(Ayah(1, 1), reciter.sees().place)
        does(reciter, PlaceAsk.MovePlace(Ayah(2, 286)))
        assertTrue(page.tools.goesBack)
        assertFalse(page.tools.goesOn, "the small Mushaf of these tests ends there")
        // From one surah into the next.
        does(reciter, PlaceAsk.MovePlace(Ayah(1, 7)))
        does(page, ToolIntent.On)
        assertEquals(Ayah(2, 1), reciter.sees().place)
    }

    @Test
    fun a_step_that_did_not_come_through_is_said_and_the_next_begins_from_where_the_live_is() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            for (cause in Cause.entries) {
                house.failWith(cause)
                does(page, ToolIntent.On)
                assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.MovePlace, Problem.of(cause)), page.said, "$cause")
                assertEquals(HERE, reciter.sees().place)
            }
            house.failWith(null)
            does(page, ToolIntent.On)
            assertEquals(NEXT, reciter.sees().place)
        }

    /** He pressed the same ayah himself as they did: it is done, by whoever it was. */
    @Test
    fun an_ayah_the_live_is_at_already_is_no_fault() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        house.slow = 1.seconds
        does(page, ToolIntent.On)
        house.slow = Duration.ZERO
        does(reciter, PlaceAsk.MovePlace(NEXT))
        pass(1.seconds)
        assertNull(page.said)
        assertEquals(NEXT, reciter.sees().place)
        does(page, ToolIntent.On)
        assertEquals(Ayah(2, 144), reciter.sees().place)
    }

    /**
     * The Mac that hears him comes to the very ayah of their last press before it was told: it is told all the same,
     * since only a person's word holds the place against what is heard late.
     */
    @Test
    fun where_the_mac_follows_a_step_is_told_whatever_ayah_it_comes_to_meanwhile() = runAppTest { dispatchers ->
        val asked = ArrayList<Ask>()
        val followed = object : Lives by phone.lives {
            override val state = phone.lives.state.map { link ->
                if (link is LiveLink.In) link.copy(seen = link.seen.copy(head = PlaceHead.Following)) else link
            }.stateIn(backgroundScope, SharingStarted.Eagerly, phone.lives.state.value)

            override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> {
                if (ask is PlaceAsk) asked += ask
                return phone.lives.ask(live, ask)
            }
        }
        val page = page(dispatchers, lives = followed)
        house.slow = 1.seconds
        does(page, ToolIntent.On)
        does(page, ToolIntent.On)
        house.slow = Duration.ZERO
        does(reciter, PlaceAsk.MovePlace(Ayah(2, 144)))
        pass(1.seconds)
        pass(1.seconds)
        assertEquals(listOf<Ask>(PlaceAsk.MovePlace(NEXT), PlaceAsk.MovePlace(Ayah(2, 144))), asked)
        assertEquals(Ayah(2, 144), reciter.sees().place)
    }

    // The nudge.

    @Test
    fun a_nudge_is_at_the_ayah_that_is_recited_and_reaches_the_reciter_alone() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val others = ArrayList<Notice>()
        val other = comes(Cast.otherModerator)
        backgroundScope.launch { other.lives.told.collect { others += it } }
        runCurrent()
        does(page, ToolIntent.Nudge)
        assertEquals(listOf<Notice>(Notice.Nudged(HERE, null, Cast.moderator.id)), toldHim)
        assertEquals(emptyList(), others)
        val said = assertIs<LiveSaid.Nudged>(page.said)
        assertEquals(HERE to null, said.ayah to said.word)
        pass(5.seconds)
        assertNull(page.said, "«تراجع» stands for as long as the service takes it")
    }

    @Test
    fun a_word_that_was_marked_is_where_the_nudge_lands_and_goes_with_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 2)))
        assertEquals(MarkedWord(HERE, 2), page.tools.marked)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 3)))
        does(page, ToolIntent.Nudge)
        assertEquals(listOf<Notice>(Notice.Nudged(HERE, 3, Cast.moderator.id)), toldHim)
        assertEquals(3, assertIs<LiveSaid.Nudged>(page.said).word)
        assertNull(page.tools.marked)
    }

    @Test
    fun the_mark_goes_by_a_second_press_by_a_press_elsewhere_by_a_step_and_by_a_break() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val word = MarkedWord(HERE, 2)
        does(page, ToolIntent.Mark(word))
        does(page, ToolIntent.Mark(word))
        assertNull(page.tools.marked)
        does(page, ToolIntent.Mark(word))
        does(page, ToolIntent.LetGo)
        assertNull(page.tools.marked)
        does(page, ToolIntent.Mark(word))
        does(page, ToolIntent.On)
        assertNull(page.tools.marked)
        // A press that landed on the ayah as it left the wheel marks nothing of the next.
        does(page, ToolIntent.Mark(word))
        assertNull(page.tools.marked)
        does(page, ToolIntent.Mark(MarkedWord(NEXT, 1)))
        assertEquals(MarkedWord(NEXT, 1), page.tools.marked)
        does(reciter, StateAsk.StartBreak)
        assertNull(page.tools.marked)
        assertFalse(page.tools.nudges || page.tools.goesBack || page.tools.goesOn, "nothing is recited in a break")
        does(page, ToolIntent.Nudge)
        assertEquals(emptyList(), toldHim)
    }

    /** The recitation goes on by itself between the mark and the nudge: the word is still the one that was meant. */
    @Test
    fun a_mark_holds_the_wheel_on_its_ayah_as_he_reads_on_and_the_nudge_is_there() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 2)))
        does(reciter, PlaceAsk.MovePlace(NEXT))
        assertEquals(HERE.ayah to NEXT.ayah, page.at.band.key.ayah to page.at.reciter.key.ayah)
        assertEquals(MarkedWord(HERE, 2), page.tools.marked)
        // He goes back over it, and on again: the wheel is still theirs.
        does(reciter, PlaceAsk.MovePlace(HERE))
        does(reciter, PlaceAsk.MovePlace(NEXT))
        assertEquals(MarkedWord(HERE, 2), page.tools.marked)
        does(page, ToolIntent.Nudge)
        assertEquals(listOf<Notice>(Notice.Nudged(HERE, 2, Cast.moderator.id)), toldHim)
        assertNull(page.tools.marked)
        assertEquals(HERE to 2, assertIs<LiveSaid.Nudged>(page.said).let { it.ayah to it.word })
    }

    @Test
    fun the_wheel_goes_on_twenty_seconds_after_a_mark_and_the_mark_goes_with_its_ayah() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 2)))
        does(reciter, PlaceAsk.MovePlace(NEXT))
        pass(19.seconds)
        assertEquals(MarkedWord(HERE, 2), page.tools.marked)
        pass(1.seconds)
        assertNull(page.tools.marked)
        assertEquals(NEXT.ayah, page.at.band.key.ayah)
        does(page, ToolIntent.Nudge)
        assertEquals(listOf<Notice>(Notice.Nudged(NEXT, null, Cast.moderator.id)), toldHim)
    }

    /** A mistake is heard as the wheel has gone on already: they roll back to it, and mark it there. */
    @Test
    fun a_word_of_the_ayah_they_rolled_to_can_be_marked_and_rolling_on_takes_it_away() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(reciter, PlaceAsk.MovePlace(NEXT))
        val before = page.at.band.place - 1
        does(page, LiveIntent.Browse(before, moving = false))
        does(page, ToolIntent.Mark(MarkedWord(NEXT, 1)))
        assertNull(page.tools.marked, "that ayah is not in the band")
        does(page, ToolIntent.Mark(MarkedWord(HERE, 3)))
        assertEquals(MarkedWord(HERE, 3), page.tools.marked)
        does(page, LiveIntent.Browse(before - 1, moving = true))
        assertNull(page.tools.marked)
        does(page, LiveIntent.Browse(before, moving = false))
        does(page, ToolIntent.Mark(MarkedWord(HERE, 3)))
        does(page, ToolIntent.Nudge)
        assertEquals(listOf<Notice>(Notice.Nudged(HERE, 3, Cast.moderator.id)), toldHim)
    }

    @Test
    fun one_nudge_in_ten_seconds_is_said_and_the_next_goes_when_they_are_over() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Nudge)
        pass(9.seconds)
        does(page, ToolIntent.Nudge)
        assertEquals<LiveSaid?>(LiveSaid.NudgeTooSoon, page.said)
        assertEquals(1, toldHim.size)
        pass(1.seconds)
        does(page, ToolIntent.Nudge)
        assertIs<LiveSaid.Nudged>(page.said)
        assertEquals(2, toldHim.size)
    }

    /** The ten seconds are the service's to count: from another phone of theirs too. */
    @Test
    fun a_nudge_from_their_other_phone_a_moment_ago_counts_here() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val other = comes(Cast.moderator)
        does(other, PlaceAsk.Nudge(HERE, 1))
        does(page, ToolIntent.Nudge)
        assertEquals<LiveSaid?>(LiveSaid.NudgeTooSoon, page.said)
        assertEquals(1, toldHim.size)
        // And one moderator's ten seconds are not another's.
        does(comes(Cast.otherModerator), PlaceAsk.Nudge(HERE, 1))
        assertEquals(2, toldHim.size)
    }

    @Test
    fun taken_back_in_time_it_is_gone_from_the_reciter_and_too_late_it_stays() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Nudge)
        pass(4.seconds)
        does(page, ToolIntent.TakeBackNudge)
        assertEquals<Notice>(Notice.NudgeTakenBack(Cast.moderator.id), toldHim.last())
        assertNull(page.said)
        pass(10.seconds)
        does(page, ToolIntent.Nudge)
        // As the last of the five seconds goes by on the way.
        house.pass(6.seconds)
        does(page, ToolIntent.TakeBackNudge)
        assertEquals<LiveSaid?>(LiveSaid.NudgeStays, page.said)
        assertIs<Notice.Nudged>(toldHim.last())
    }

    /** A slow network takes the time of the line, not of the service's five seconds; but it can always be read. */
    @Test
    fun the_line_lasts_as_long_as_the_nudge_can_be_taken_back_counted_from_the_press() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        house.slow = 1500.milliseconds
        does(page, ToolIntent.Nudge)
        assertNull(page.said)
        pass(1500.milliseconds)
        assertEquals(3500.milliseconds, assertIs<LiveSaid.Nudged>(page.said).long)
        pass(10.seconds)
        house.slow = 4.seconds
        does(page, ToolIntent.Nudge)
        pass(4.seconds)
        assertEquals(3.seconds, assertIs<LiveSaid.Nudged>(page.said).long)
    }

    @Test
    fun a_nudge_that_did_not_come_through_says_why_and_may_be_pressed_again_at_once() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        for (cause in Cause.entries) {
            house.failWith(cause)
            does(page, ToolIntent.Nudge)
            assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.Nudge, Problem.of(cause)), page.said, "$cause")
        }
        assertEquals(emptyList(), toldHim)
        house.failWith(null)
        does(page, ToolIntent.Nudge)
        assertEquals(1, toldHim.size)
        house.failWith(Cause.Service)
        does(page, ToolIntent.TakeBackNudge)
        val problem = Problem.of(Cause.Service)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.TakeBackNudge, problem), page.said)
    }

    // The stage.

    @Test
    fun who_asks_is_shown_with_how_long_they_waited_and_answered_in_a_break() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val sara = comes(Cast.sara)
        does(sara, StageAsk.RaiseHand)
        pass(3.minutes)
        val nour = comes(Cast.nour)
        does(nour, StageAsk.RaiseHand)
        assertEquals(listOf("سارة" to 3, "نور" to 0), page.tools.requests.map { it.name to it.minutes })

        does(page, ToolIntent.OpenStage)
        does(page, ToolIntent.Accept(Cast.sara.id))
        assertNull(page.said, "answered in the break: the sheet says so, and its buttons are off")
        assertNull(sara.sees().me.seat)

        does(reciter, StateAsk.StartBreak)
        assertTrue(page.tools.stage, "the sheet stays as the recitation pauses")
        does(page, ToolIntent.Accept(Cast.sara.id))
        assertNotNull(sara.sees().me.seat)
        does(page, ToolIntent.Decline(Cast.nour.id))
        assertFalse(nour.sees().me.handUp)
        assertEquals(emptyList(), page.tools.requests)
        assertEquals(listOf<String?>("أحمد", "سارة"), page.names)
        assertNull(page.said)
        does(page, ToolIntent.CloseStage)
        assertFalse(page.tools.stage)
    }

    /** The strip, and on a short screen the bar's line: a listener's opens who is there, to look at (L3c). */
    @Test
    fun a_press_on_who_is_there_opens_the_stage_for_whoever_runs_the_live() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, LiveIntent.OpenPeople)
        assertTrue(page.tools.stage)
        assertFalse(page.state.value.people)
        assertTrue(page.state.value.isCovered, "Back closes the sheet, and asks nobody on the stage whether they leave")
        does(page, ToolIntent.CloseStage)
        assertFalse(page.tools.stage)
        assertFalse(page.state.value.isCovered)

        phone.session.signOut()
        phone.signInAs(Cast.layla)
        runCurrent()
        does(page, LiveIntent.OpenPeople)
        assertNull(page.state.value.tools)
        assertTrue(page.state.value.people)
    }

    @Test
    fun a_request_another_moderator_answered_first_is_nothing_to_be_told_of() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val sara = comes(Cast.sara)
        does(sara, StageAsk.RaiseHand)
        does(reciter, StateAsk.StartBreak)
        house.slow = 1.seconds
        does(page, ToolIntent.Accept(Cast.sara.id))
        house.slow = Duration.ZERO
        does(comes(Cast.otherModerator), StageAsk.Decline(Cast.sara.id))
        pass(1.seconds)
        assertNull(page.said)
        assertFalse(page.tools.busy)
        assertNull(sara.sees().me.seat)
    }

    @Test
    fun a_person_of_the_stage_is_muted_taken_down_and_removed_and_removing_is_asked_twice() =
        runAppTest { dispatchers ->
            val page = page(dispatchers)
            does(reciter, StateAsk.StartBreak)
            val sara = onTheStage(Cast.sara)
            val omar = onTheStage(Cast.omar)
            does(sara, StageAsk.OpenMic)
            does(page, ToolIntent.OpenStage)
            // From the row itself.
            does(page, ToolIntent.Mute(Cast.sara.id))
            assertFalse(assertNotNull(sara.sees().me.seat).micOpen)
            does(page, ToolIntent.TakeDown(Cast.sara.id))
            assertNull(sara.sees().me.seat)

            // And from the person's own sheet.
            does(page, ToolIntent.OpenPerson(Cast.omar.id))
            assertEquals(AboutPerson(Cast.omar.id), page.tools.about)
            does(page, ToolIntent.AskRemove)
            assertEquals(AboutPerson(Cast.omar.id, removing = true), page.tools.about)
            does(page, ToolIntent.ClosePerson)
            assertNotNull(omar.sees().me.seat, "going back from it does nothing")
            does(page, ToolIntent.OpenPerson(Cast.omar.id))
            does(page, ToolIntent.AskRemove)
            does(page, ToolIntent.Remove(Cast.omar.id))
            assertTrue(omar.sees().me.removed)
            assertNull(page.tools.about)
            assertTrue(page.tools.stage, "the stage stays open")
            assertEquals(listOf<String?>("أحمد"), page.names)
        }

    @Test
    fun a_person_who_leaves_the_stage_while_their_sheet_is_open_closes_it() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(reciter, StateAsk.StartBreak)
        val sara = onTheStage(Cast.sara)
        does(page, ToolIntent.OpenStage)
        does(page, ToolIntent.OpenPerson(Cast.sara.id))
        does(sara, StageAsk.ComeDown)
        assertNull(page.tools.about)
        assertTrue(page.tools.stage)
        // Pressed as they went down by themselves: it is so already.
        for (act in listOf(ToolIntent.Mute(Cast.sara.id), ToolIntent.TakeDown(Cast.sara.id))) {
            does(page, act)
            assertNull(page.said, "$act")
        }
    }

    @Test
    fun what_is_asked_of_the_stage_and_fails_is_said_and_one_press_at_a_time_is_sent() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(reciter, StateAsk.StartBreak)
        val sara = onTheStage(Cast.sara)
        does(page, ToolIntent.OpenPerson(Cast.sara.id))
        house.failWith(Cause.Service)
        does(page, ToolIntent.TakeDown(Cast.sara.id))
        val problem = Problem.of(Cause.Service)
        assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.OnTheStage, problem), page.said)
        assertEquals(AboutPerson(Cast.sara.id), page.tools.about, "it can be pressed again")
        house.failWith(null)
        house.slow = 1.seconds
        does(page, ToolIntent.Mute(Cast.sara.id))
        assertTrue(page.tools.busy)
        does(page, ToolIntent.TakeDown(Cast.sara.id))
        house.slow = Duration.ZERO
        pass(1.seconds)
        assertFalse(page.tools.busy)
        assertNotNull(sara.sees().me.seat, "the second press was not taken")
    }

    // What takes the tools away.

    @Test
    fun a_phone_cut_off_shows_them_off_and_has_them_again_when_it_is_back() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Mark(MarkedWord(HERE, 2)))
        phone.dropConnection()
        runCurrent()
        assertTrue(assertIs<LivePage.OnAir>(page.state.value.page).returning)
        assertFalse(page.tools.goesBack || page.tools.goesOn || page.tools.nudges)
        does(page, ToolIntent.Nudge)
        assertEquals(emptyList(), toldHim)
        phone.comeBack()
        runCurrent()
        assertTrue(page.tools.goesBack && page.tools.goesOn && page.tools.nudges)
        does(page, ToolIntent.Nudge)
        assertEquals(1, toldHim.size)
    }

    @Test
    fun they_go_with_the_role_and_with_the_live() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        does(page, ToolIntent.Nudge)
        does(page, ToolIntent.OpenStage)
        val owner = house.phone("owners-phone").also { it.signInAs(Cast.topOwner) }
        owner.house.setRole(Cast.moderator.id, Role.Member)
        runCurrent()
        assertNull(page.state.value.tools)
        assertNull(page.said, "«تراجع» would be refused")
        assertIs<LivePage.OnAir>(page.state.value.page, "they listen on")
        owner.house.setRole(Cast.moderator.id, Role.Moderator)
        runCurrent()
        assertFalse(page.tools.stage, "given again, nothing opens by itself")
        does(reciter, StateAsk.End(keepChat = false))
        assertNull(page.state.value.tools)
    }

    /** Every refusal the service has for each act, in a request that was on its way as it became so. */
    @Test
    fun what_the_live_says_by_itself_is_not_said_again_and_the_rest_is() = runAppTest { dispatchers ->
        page(dispatchers)
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        fun saidOf(why: Refusal, act: ToolIntent): LiveSaid? {
            var heard: LiveSaid? = null
            val refusing = object : Lives by phone.lives {
                override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> = Answer.Refused(why)
            }
            val tools = OwnTools(
                live,
                refusing,
                object : OwnTools.Page {
                    override val reciterAt = 0
                    override val inTheBand = Ayah(2, 142)
                    override fun verse(place: Int) = Ayah(2, 142 + place).takeIf { place in 0..1 }
                    override fun launch(work: suspend () -> Unit) = backgroundScope.launch { work() }
                    override fun changed() = Unit
                    override fun say(said: LiveSaid) {
                        heard = said
                    }
                    override fun theNudgeIsGone() = Unit
                    override fun backToTheReciter() = Unit
                    override fun holdTheWheel() = Unit
                },
                testTimeSource,
            )
            tools.seen(seen, returning = false)
            tools.does(act)
            runCurrent()
            return heard
        }
        val unexpected = Problem.of(Cause.Unexpected)
        val sara = PersonId("sara")
        for (why in listOf(Refusal.LiveEnded, Refusal.NotAModerator, Refusal.Removed)) {
            assertNull(saidOf(why, ToolIntent.Nudge), "$why")
            assertNull(saidOf(why, ToolIntent.TakeBackNudge), "$why")
            assertNull(saidOf(why, ToolIntent.Accept(sara)), "$why")
        }
        assertNull(saidOf(Refusal.NotDuringBreak, ToolIntent.Nudge), "the break came first")
        assertNull(saidOf(Refusal.NothingThere, ToolIntent.TakeBackNudge))
        assertNull(saidOf(Refusal.StageFull, ToolIntent.Accept(sara)), "the sheet says so")
        assertNull(saidOf(Refusal.AlreadySo, ToolIntent.Mute(sara)))
        assertNull(saidOf(Refusal.NoSuchPerson, ToolIntent.Mute(sara)), "they left the stage first")
        assertNull(saidOf(Refusal.NoSuchPerson, ToolIntent.Remove(sara)), "or the live")
        val notHim = LiveSaid.NotDone(Pressed.OnTheStage, unexpected)
        assertEquals<LiveSaid?>(notHim, saidOf(Refusal.NotTheReciterEver, ToolIntent.Mute(sara)))
        assertEquals<LiveSaid?>(
            LiveSaid.NotDone(Pressed.Nudge, unexpected),
            saidOf(Refusal.NotForTheReciter, ToolIntent.Nudge),
        )
    }

    /** Somebody with a seat, accepted by the reciter himself. */
    private suspend fun TestScope.onTheStage(who: CastMember): StandInPhone {
        val phone = comes(who)
        does(phone, StageAsk.RaiseHand)
        does(reciter, StageAsk.Accept(who.id))
        return phone
    }

    private companion object {
        val HERE = Ayah(2, 142)
        val NEXT = Ayah(2, 143)
    }
}
