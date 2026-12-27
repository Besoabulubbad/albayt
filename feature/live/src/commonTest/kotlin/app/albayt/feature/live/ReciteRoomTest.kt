package app.albayt.feature.live

import androidx.lifecycle.ViewModelStore
import app.albayt.core.common.Cause
import app.albayt.core.domain.LiveLeaving
import app.albayt.core.domain.LivePortions
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The room of a break as its reciter has it (design v10 S5 with M5's requests; docs/specs/screens/live.md, "The room of
 * a break"), over the stand-in for the service, which runs the real rules, with other people's own phones: who asks to
 * join and what each is answered, the full stage, what he may do about a person, and what play does to all of it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReciteRoomTest {

    private val house = StandInHouse()
    private val phone = house.phone("his-phone")
    private val sound = FakeLiveSound()
    private val pages = ViewModelStore()
    private val beats = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val live = house.scriptedLive

    private suspend fun TestScope.inABreak(dispatchers: TestDispatcherProvider): ReciteViewModel {
        phone.signInAs(Cast.reciter)
        phone.schedule.refresh()
        val quran = PagedQuran()
        val page = ReciteViewModel(
            live,
            phone.lives,
            phone.schedule,
            phone.session,
            ReadMushaf(quran, StillReading()),
            LivePortions(quran, quran),
            NoPageFonts(),
            LiveLeaving(phone.lives, dispatchers),
            sound,
            HouseClock(house),
            beats,
        ).also { pages.put("recite", it) }
        runCurrent()
        does(page, ReciteIntent.Begin)
        sound.state.value = SoundState.On(maySpeak = true)
        does(page, ReciteIntent.StartBreak)
        assertEquals(Phase.Break, page.on.phase)
        return page
    }

    private fun TestScope.does(page: ReciteViewModel, intent: ReciteIntent) {
        page.onIntent(intent)
        runCurrent()
    }

    /** Another person, inside the live from a phone of their own. */
    private suspend fun TestScope.comes(who: CastMember): StandInPhone = house.phone("phone-of-${who.id.value}").also {
        it.signInAs(who)
        it.lives.ask(live, PresenceAsk.Enter())
        runCurrent()
    }

    private suspend fun TestScope.asks(phone: StandInPhone, ask: StageAsk) {
        phone.lives.ask(live, ask)
        runCurrent()
    }

    private val ReciteViewModel.on: RecitedLive get() = assertNotNull(state.value.live, "${state.value.page}")
    private fun ReciteViewModel.names() = on.stage.map { it.name }
    private fun ReciteViewModel.asking() = on.requests.map { it.name }
    private fun StandInPhone.me() = assertIs<LiveLink.In>(lives.state.value).seen.view.me

    @Test
    fun a_request_is_shown_with_its_name_and_its_wait_and_accepted_it_is_a_seat() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        assertEquals(listOf<String?>("أحمد"), page.names(), "he alone is on the stage")
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        house.pass(3.minutes)
        val nour = comes(Cast.nour)
        asks(nour, StageAsk.RaiseHand)
        val waiting = page.on.requests.map { it.name to it.minutes }
        assertEquals(listOf<Pair<String?, Int>>("سارة" to 3, "نور" to 0), waiting)

        does(page, ReciteIntent.Accept(Cast.sara.id))
        assertEquals(listOf<String?>("أحمد", "سارة"), page.names())
        assertEquals(listOf<String?>("نور"), page.asking())
        assertFalse(assertNotNull(sara.me().seat).micOpen, "whoever is accepted opens the microphone themselves")
        asks(sara, StageAsk.OpenMic)
        assertTrue(page.on.stage.last().micOpen)

        does(page, ReciteIntent.Decline(Cast.nour.id))
        assertEquals(emptyList(), page.asking())
        assertNull(nour.me().seat)
        assertNull(page.state.value.said, "what was done needs no word")
    }

    @Test
    fun a_request_taken_back_as_he_answers_it_is_nothing_to_be_told_of() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        asks(sara, StageAsk.TakeBackHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        assertNull(page.state.value.said)
        assertEquals(listOf<String?>("أحمد"), page.names())
        // One that did not arrive is said, with its cause, and the request stands.
        asks(sara, StageAsk.RaiseHand)
        house.failWith(Cause.Offline)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        assertIs<ReciteSaid.NotDone>(page.state.value.said)
        house.failWith(null)
        assertEquals(listOf<String?>("سارة"), page.asking())
    }

    @Test
    fun a_full_stage_is_known_and_a_seat_that_empties_opens_it() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val all = Cast.everyone.filter { it.id != Cast.reciter.id }.take(page.on.seats)
        all.forEach { asks(comes(it), StageAsk.RaiseHand) }
        all.dropLast(1).forEach { does(page, ReciteIntent.Accept(it.id)) }
        assertEquals(page.on.seats, page.on.stage.size)
        assertTrue(page.on.isFull)
        assertEquals(1, page.on.requests.size, "the last request waits for a seat")

        does(page, ReciteIntent.OpenPerson(all.first().id))
        does(page, ReciteIntent.TakeDown)
        assertFalse(page.on.isFull)
        does(page, ReciteIntent.Accept(all.last().id))
        assertEquals(emptyList(), page.asking())
    }

    @Test
    fun what_he_may_do_about_a_person_is_done_and_closes_with_it() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        asks(sara, StageAsk.OpenMic)

        does(page, ReciteIntent.OpenPerson(Cast.reciter.id))
        assertNull(page.state.value.about, "he does nothing about himself from here")
        does(page, ReciteIntent.OpenPerson(Cast.sara.id))
        assertEquals(AboutPerson(Cast.sara.id), page.state.value.about)
        does(page, ReciteIntent.Mute)
        assertNull(page.state.value.about)
        assertFalse(page.on.stage.last().micOpen)

        // Removing is asked once more, and going back from it does nothing.
        does(page, ReciteIntent.OpenPerson(Cast.sara.id))
        does(page, ReciteIntent.AskRemove)
        assertEquals(AboutPerson(Cast.sara.id, removing = true), page.state.value.about)
        does(page, ReciteIntent.ClosePerson)
        assertEquals(2, page.on.stage.size)
        does(page, ReciteIntent.OpenPerson(Cast.sara.id))
        assertFalse(assertNotNull(page.state.value.about).removing)
        does(page, ReciteIntent.AskRemove)
        does(page, ReciteIntent.Remove)
        assertEquals(1, page.on.stage.size)
        assertTrue(sara.me().removed)
        assertNull(page.state.value.about)
    }

    @Test
    fun a_person_who_leaves_the_stage_while_their_sheet_is_open_closes_it() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        does(page, ReciteIntent.OpenPerson(Cast.sara.id))
        asks(sara, StageAsk.ComeDown)
        assertNull(page.state.value.about)
    }

    @Test
    fun play_leaves_the_room_and_closes_every_microphone_but_his() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        asks(sara, StageAsk.OpenMic)
        assertTrue(page.on.othersOnStage)
        does(page, ReciteIntent.GoTo(BreakPlace.Room))
        assertEquals(BreakPlace.Room, page.state.value.place)

        does(page, ReciteIntent.Resume)
        assertEquals(Phase.Reciting, page.on.phase)
        assertEquals(BreakPlace.Page, page.state.value.place, "he reads from the page")
        assertEquals(listOf(true, false), page.on.stage.map { it.micOpen })
        does(page, ReciteIntent.GoTo(BreakPlace.Room))
        assertEquals(BreakPlace.Page, page.state.value.place, "there is no room while he recites")
        // A hand raised meanwhile waits for the break.
        val nour = comes(Cast.nour)
        asks(nour, StageAsk.RaiseHand)
        does(page, ReciteIntent.StartBreak)
        assertEquals(listOf<String?>("نور"), page.asking())
    }

    @Test
    fun back_from_the_room_is_the_page_and_from_the_page_the_question() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        does(page, ReciteIntent.GoTo(BreakPlace.Room))
        does(page, ReciteIntent.Back)
        assertEquals(BreakPlace.Page, page.state.value.place)
        assertNull(page.state.value.sheet)
        does(page, ReciteIntent.Back)
        assertEquals(LeavingSheet.End, page.state.value.sheet)
    }

    @Test
    fun who_speaks_in_the_break_is_known_by_the_rooms_own_names() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        var heard = VoicesHeard()
        backgroundScope.launch { page.heard.collect { heard = it } }
        runCurrent()
        val names: Map<PersonId, VoiceName> = assertIs<LiveLink.In>(phone.lives.state.value).seen.voices
        sound.levels.value = SoundLevels(voices = mapOf(assertNotNull(names[Cast.sara.id]) to 0.7f))
        advanceTimeBy(1.seconds)
        assertEquals(setOf(Cast.sara.id), heard.speaking)
        assertEquals(0.7f, heard.levels[Cast.sara.id])
    }
}
