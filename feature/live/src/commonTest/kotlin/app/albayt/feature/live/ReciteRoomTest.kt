package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.domain.SoundLevels
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.StageAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The room of a break as its reciter has it (design v10 S5 with M5's requests; docs/specs/screens/live.md, "The room of
 * a break"), over the stand-in for the service, which runs the real rules, with other people's own phones: who asks to
 * join and what each is answered, the full stage, what he may do about a person, and what play does to all of it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReciteRoomTest : ReciterInABreak() {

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
        assertFalse(assertNotNull(sara.me().seat).micOpen, "a seat begins closed: their phone opens it")
        asks(sara, StageAsk.OpenMic)
        assertTrue(page.on.stage.last().micOpen)

        aMoment()
        does(page, ReciteIntent.Decline(Cast.nour.id))
        assertEquals(emptyList(), page.asking())
        assertNull(nour.me().seat)
        assertNull(page.state.value.said, "what was done needs no word")
    }

    /** The row that was answered goes, and the next person's is under the finger by the second tap. */
    @Test
    fun a_double_tap_answers_one_person_and_never_the_next() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        for (who in listOf(Cast.sara, Cast.nour)) asks(comes(who), StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        does(page, ReciteIntent.Accept(Cast.nour.id))
        assertEquals(listOf<String?>("أحمد", "سارة"), page.names())
        assertEquals(listOf<String?>("نور"), page.asking())
        aMoment()
        does(page, ReciteIntent.Accept(Cast.nour.id))
        assertEquals(listOf<String?>("أحمد", "سارة", "نور"), page.names())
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
        aMoment()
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
        for (who in all.dropLast(1)) {
            does(page, ReciteIntent.Accept(who.id))
            aMoment()
        }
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

    /** She went down as he pressed: what he asked for is so, and there is nothing to be told of. */
    @Test
    fun a_person_who_goes_down_as_he_takes_them_down_is_no_fault() = runAppTest { dispatchers ->
        val page = inABreak(dispatchers)
        val sara = comes(Cast.sara)
        asks(sara, StageAsk.RaiseHand)
        does(page, ReciteIntent.Accept(Cast.sara.id))
        does(page, ReciteIntent.OpenPerson(Cast.sara.id))
        house.slow = 1.seconds
        does(page, ReciteIntent.TakeDown)
        house.slow = Duration.ZERO
        asks(sara, StageAsk.ComeDown)
        advanceTimeBy(1.seconds)
        runCurrent()
        assertNull(page.state.value.said)
        assertNull(page.state.value.about)
        assertEquals(1, page.on.stage.size)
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
