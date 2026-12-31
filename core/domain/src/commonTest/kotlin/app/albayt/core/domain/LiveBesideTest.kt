package app.albayt.core.domain

import app.albayt.core.audio.OneSound
import app.albayt.core.audio.SurahNames
import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.PlaceHead
import app.albayt.core.live.Refusal
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.live.Way
import app.albayt.core.model.HeardNow
import app.albayt.core.model.HeardPlace
import app.albayt.core.model.Sound
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.standin.StandInPhone
import app.albayt.core.testing.FakeVoice
import app.albayt.core.testing.FakeVoiceDoor
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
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
 * A live heard beside the rest of the app ([LiveBeside]; docs/specs/live-heard-beside.md), over the stand-in's real
 * rules and the live's real sound, with a voice server the test answers for: each way in and out, what there is to say
 * of it meanwhile, going between the page and beside it with no gap in the sound, quick presses that pass each other,
 * and everything that ends it.
 *
 * Whatever happens, two things are held: the service never counts a phone that hears nothing, and the sound of a live
 * the phone stays in is never let go of.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass", "TooManyFunctions") // one test for each way in, each way out, and each thing that is said
class LiveBesideTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")
    private val reciter = house.phone("his-phone")
    private val voice = FakeVoice()
    private val door = FakeVoiceDoor()
    private val sounds = OneSound()
    private val live get() = house.scriptedLive

    private fun sound(dispatchers: TestDispatcherProvider): LiveSound =
        liveSound(voice, door, LiveTurn(sounds, Emptied()), dispatchers)

    private fun beside(dispatchers: TestDispatcherProvider, sound: LiveSound = sound(dispatchers)): LiveBeside =
        LiveBeside(phone.lives, sound, SurahNames { if (it == 2) "البقرة" else null }, phone.session, dispatchers)

    /** The scripted live runs, and [who] holds this phone. */
    private suspend fun TestScope.recited(who: CastMember? = Cast.layla) {
        if (who != null) phone.signInAs(who)
        reciter.signInAs(Cast.reciter)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.asks(StateAsk.Begin)
        runCurrent()
    }

    private suspend fun StandInPhone.asks(ask: Ask, of: LiveId = live) {
        assertIs<Answer.Done<*>>(lives.ask(of, ask), "$ask")
    }

    private suspend fun TestScope.reciterAsks(ask: Ask) {
        reciter.asks(ask)
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    /** What asks of a page is not waited for, as a press is not; and it is asked in that very moment. */
    private fun TestScope.entering(page: LiveBeside.Page): Job =
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { page.enter() }

    /** How this phone is in [of], as the service has it; null when it is not. */
    private fun way(of: LiveId = live): Way? =
        (phone.lives.state.value as? LiveLink.In)?.seen?.view?.takeIf { it.id == of }?.me?.way

    /** How many listen, as the reciter sees it. */
    private fun listeners(): Int = assertIs<LiveLink.In>(reciter.lives.state.value).seen.view.listeners

    private val LiveBeside.now: HeardNow? get() = (state.value as? LiveHeard.On)?.now
    private val inTheRoom: Boolean get() = (voice.state.value as? VoiceState.In)?.room == VoiceRoom.OfLive(live)

    // ---- «استمع»

    @Test
    fun a_press_hears_the_live_where_the_person_is_and_counts_them_once() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        assertEquals(LiveHeard.None, beside.state.value)
        assertTrue(beside.canBeHeard)
        house.slow = 300.milliseconds

        beside.listen(live, title = "تلاوة المساء")
        runCurrent()
        assertEquals(LiveHeard.On(live, "تلاوة المساء", HeardNow.Joining), beside.state.value, "said at the press")
        pass(300.milliseconds)
        assertEquals(LiveHeard.On(live, "تلاوة المساء", HeardNow.Reciting(null)), beside.state.value)
        assertTrue(inTheRoom)
        assertEquals(Way.Card, way(), "beside the live and not inside it")
        assertEquals(before + 1, listeners())

        // A second press on what is heard already asks for nothing.
        beside.listen(live)
        pass(1.seconds)
        assertEquals(1, voice.passes.size)
        assertEquals(before + 1, listeners())
    }

    @Test
    fun what_is_said_follows_the_live_the_reciter_and_this_phones_own_connection() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        reciterAsks(PlaceAsk.MovePlace(Ayah(2, 152)))
        assertEquals(HeardNow.Reciting(HeardPlace("البقرة", 152)), beside.now)
        reciterAsks(StateAsk.StartBreak)
        assertEquals(HeardNow.Break, beside.now)
        reciterAsks(StateAsk.Resume)
        assertEquals(HeardNow.Reciting(HeardPlace("البقرة", 152)), beside.now)

        reciter.dropConnection()
        house.pass(20.seconds)
        runCurrent()
        assertEquals(HeardNow.ReciterAway, beside.now)
        reciter.comeBack()
        runCurrent()
        assertEquals(HeardNow.Break, beside.now, "he is back, and plays when he will")

        // This phone's own, of its live and then of its sound.
        phone.dropConnection()
        runCurrent()
        assertEquals(HeardNow.Returning, beside.now)
        phone.comeBack()
        runCurrent()
        assertEquals(HeardNow.Break, beside.now)
        voice.joins = Answer.Failed(Cause.Lost)
        voice.dropped()
        runCurrent()
        assertEquals(HeardNow.Returning, beside.now)
        voice.joins = Answer.Done(Unit)
        pass(1.seconds)
        assertEquals(HeardNow.Break, beside.now)
        assertEquals(Way.Card, way())
    }

    /** The wheel that follows him: the ayah moves with nothing new from the service. */
    @Test
    fun the_ayah_the_mac_hears_is_the_one_that_is_said_here_too() = runAppTest { dispatchers ->
        recited()
        val link = MutableStateFlow(phone.lives.state.value)
        backgroundScope.launch { phone.lives.state.collect { link.value = it } }
        val lives = object : Lives by phone.lives {
            override val state = link
        }
        val names = SurahNames { if (it == 2) "البقرة" else null }
        val beside = LiveBeside(lives, sound(dispatchers), names, phone.session, dispatchers)
        beside.listen(live)
        reciterAsks(PlaceAsk.MovePlace(Ayah(2, 152)))
        assertEquals(HeardNow.Reciting(HeardPlace("البقرة", 152)), beside.now)
        val seen = assertIs<LiveLink.In>(link.value).seen
        link.value = LiveLink.In(seen.copy(view = seen.view.copy(place = Ayah(2, 153)), head = PlaceHead.Following))
        runCurrent()
        assertEquals(HeardNow.Reciting(HeardPlace("البقرة", 153)), beside.now)
    }

    @Test
    fun a_place_whose_surah_has_no_name_is_not_said() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        reciterAsks(PlaceAsk.MovePlace(Ayah(3, 7)))
        assertEquals(HeardNow.Reciting(null), beside.now)
    }

    @Test
    fun stopped_it_is_silent_at_once_and_the_service_knows() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        house.slow = 2.seconds
        beside.stop()
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value, "not once the service has answered")
        assertEquals(LiveHeard.None, beside.state.value)
        pass(2.seconds)
        assertNull(way())
        assertEquals(before, listeners())
        beside.stop()
        pass(5.seconds)
        assertEquals(LiveHeard.None, beside.state.value, "and once more changes nothing")
    }

    // ---- The page, and beside it

    @Test
    fun the_page_and_back_twenty_times_never_lets_go_of_the_sound() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        val left = mutableListOf<VoiceState>()
        backgroundScope.launch { voice.state.collect { if (it !is VoiceState.In) left += it } }
        runCurrent()
        left.clear()
        repeat(20) {
            val page = beside.page(live)
            entering(page)
            runCurrent()
            assertEquals(Way.Inside, way())
            assertTrue(page.hasTheLive)
            page.closed()
            runCurrent()
            assertEquals(Way.Card, way())
            assertFalse(page.hasTheLive)
        }
        assertEquals(emptyList(), left)
        assertEquals(1, voice.passes.size, "joined once, and never again")
        assertEquals(HeardNow.Reciting(null), beside.now)
    }

    @Test
    fun whichever_of_two_presses_came_last_is_what_stands() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        house.slow = 400.milliseconds

        // «افتح البث», and Back a tenth of a second later.
        val page = beside.page(live)
        entering(page)
        pass(100.milliseconds)
        page.closed()
        pass(5.seconds)
        assertEquals(Way.Card, way())
        assertTrue(inTheRoom)

        // Back, and «افتح البث» a tenth of a second later.
        val first = beside.page(live)
        entering(first)
        pass(5.seconds)
        first.closed()
        pass(100.milliseconds)
        val second = beside.page(live)
        entering(second)
        pass(5.seconds)
        assertEquals(Way.Inside, way())
        assertTrue(second.hasTheLive)

        // Three in one moment: only the last is asked, once what was asked before it is answered.
        second.closed()
        val third = beside.page(live)
        entering(third)
        third.closed()
        beside.stop()
        pass(5.seconds)
        assertNull(way())
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(LiveHeard.None, beside.state.value)
    }

    @Test
    fun a_page_that_closes_before_it_was_entered_leaves_nobody_counted() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        house.slow = 600.milliseconds
        val page = beside.page(live)
        entering(page)
        pass(100.milliseconds)
        page.closed()
        pass(5.seconds)
        assertNull(way())
        assertEquals(before, listeners())
        assertEquals(LiveHeard.None, beside.state.value)
    }

    @Test
    fun a_page_that_heard_nothing_leaves_its_live() = runAppTest { dispatchers ->
        recited()
        val sound = sound(dispatchers)
        val beside = beside(dispatchers, sound)
        voice.joins = Answer.Failed(Cause.Service)
        val page = beside.page(live)
        entering(page)
        runCurrent()
        assertEquals(Way.Inside, way())
        sound.join(live)
        assertIs<SoundState.Failed>(sound.state.value)
        assertEquals(LiveHeard.None, beside.state.value, "the page says why by itself")
        page.closed()
        runCurrent()
        assertNull(way())
        assertEquals(LiveHeard.None, beside.state.value)
    }

    @Test
    fun a_page_that_closes_on_a_sound_that_is_on_its_way_leaves_it_on_its_way() = runAppTest { dispatchers ->
        recited()
        val sound = sound(dispatchers)
        val beside = beside(dispatchers, sound)
        val page = beside.page(live)
        entering(page)
        runCurrent()
        val waits = CompletableDeferred<Unit>()
        voice.joinWaits = waits
        backgroundScope.launch { sound.join(live) }
        runCurrent()
        page.closed()
        runCurrent()
        assertEquals(HeardNow.Joining, beside.now)
        waits.complete(Unit)
        runCurrent()
        assertEquals(HeardNow.Reciting(null), beside.now)
        assertEquals(1, voice.passes.size)
    }

    @Test
    fun a_microphone_that_was_open_is_closed_before_the_service_is_asked() = runAppTest { dispatchers ->
        recited()
        val sound = sound(dispatchers)
        val beside = beside(dispatchers, sound)
        voice.joinsWithLeave = true
        val page = beside.page(live)
        entering(page)
        runCurrent()
        sound.join(live)
        sound.openMicrophone()
        runCurrent()
        assertTrue(assertIs<SoundState.On>(sound.state.value).microphoneOpen)
        house.slow = 3.seconds
        page.closed()
        runCurrent()
        assertFalse(assertIs<SoundState.On>(sound.state.value).microphoneOpen)
        pass(3.seconds)
        assertEquals(Way.Card, way())
    }

    @Test
    fun a_page_is_told_when_the_live_was_stopped_from_outside_it_and_of_nothing_else() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        val page = beside.page(live)
        entering(page)
        runCurrent()
        assertFalse(page.isStopped.value)
        beside.stop()
        runCurrent()
        assertTrue(page.isStopped.value)
        assertNull(way())
        // Entered once more, it is in the live as any page is.
        entering(page)
        runCurrent()
        assertFalse(page.isStopped.value)
        assertEquals(Way.Inside, way())
        beside.listen(live)
        runCurrent()
        assertFalse(page.isStopped.value, "taken, and not stopped")
        assertFalse(page.hasTheLive)
        assertEquals(Way.Card, way())
    }

    @Test
    fun a_page_hears_what_the_rules_said_and_null_where_no_answer_came() = runAppTest { dispatchers ->
        phone.signInAs(Cast.layla)
        val beside = beside(dispatchers)
        assertEquals(Answer.Refused(Refusal.NotBegun), beside.page(live).enter())
        house.failWith(Cause.Service)
        assertEquals(Answer.Failed(Cause.Service), beside.page(live).enter())
        house.failWith(null)
        house.slow = 60.seconds
        assertNull(beside.page(live).enter())
    }

    // ---- No connection

    @Test
    fun going_back_without_a_connection_is_asked_again_until_the_service_has_it() = runAppTest { dispatchers ->
        recited()
        val sound = sound(dispatchers)
        val beside = beside(dispatchers, sound)
        val page = beside.page(live)
        entering(page)
        runCurrent()
        sound.join(live)
        house.failWith(Cause.Service)
        page.closed()
        pass(12.seconds)
        assertTrue(inTheRoom, "it is heard all the while")
        assertEquals(Way.Inside, way(), "as the service still knows it")
        house.failWith(null)
        pass(15.seconds)
        assertEquals(Way.Card, way())
        assertTrue(inTheRoom)
        assertEquals(1, voice.passes.size)
    }

    @Test
    fun a_press_that_does_not_reach_the_service_says_why_and_the_next_one_hears_it() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        house.failWith(Cause.Service)
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Failed(Cause.Service)), beside.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
        house.failWith(null)
        beside.listen(live)
        runCurrent()
        assertEquals(HeardNow.Reciting(null), beside.now)
    }

    @Test
    fun a_phone_that_does_not_come_back_to_its_live_hears_it_no_more_and_says_why() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        phone.dropConnection()
        house.pass(40.seconds)
        runCurrent()
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Failed(Cause.Lost)), beside.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
        phone.comeBack()
        pass(10.seconds)
        assertEquals(before, listeners())
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Failed(Cause.Lost)), beside.state.value, "until asked again")
    }

    // ---- What ends it

    @Test
    fun another_sound_of_the_app_leaves_the_live_and_nothing_is_said_of_it() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        sounds.seat(Sound.Radio) { }
        beside.listen(live)
        runCurrent()
        assertEquals(Sound.Live, sounds.playing.value)
        sounds.take(Sound.Radio)
        runCurrent()
        assertEquals(LiveHeard.None, beside.state.value)
        assertEquals(Sound.Radio, sounds.playing.value)
        assertEquals(VoiceState.Left, voice.state.value)
        assertNull(way(), "whoever hears something else is not a listener")
        assertEquals(before, listeners())
    }

    /** The app swiped away leaves the voice's room, and nobody is there to press anything: the live is left with it. */
    @Test
    fun a_room_that_is_left_from_outside_leaves_the_live_with_nothing_said() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        assertEquals(before + 1, listeners())
        voice.leave()
        pass(5.seconds)
        assertNull(way())
        assertEquals(before, listeners())
        assertEquals(LiveHeard.None, beside.state.value)
        // And the live's page, which closes as the app does, after the sound or before it.
        listOf("after" to true, "before" to false).forEach { (order, soundFirst) ->
            val page = beside.page(live)
            entering(page)
            pass(1.seconds)
            assertEquals(Way.Inside, way(), order)
            if (soundFirst) voice.leave() else page.closed()
            runCurrent()
            if (soundFirst) page.closed() else voice.leave()
            pass(5.seconds)
            assertNull(way(), "the page closed $order the sound")
            assertEquals(before, listeners(), order)
            assertEquals(LiveHeard.None, beside.state.value, order)
        }
    }

    @Test
    fun the_lives_end_ends_it_with_nothing_said() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        reciterAsks(StateAsk.End(keepChat = false))
        assertEquals(LiveHeard.None, beside.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun a_live_that_is_not_there_to_be_heard_is_not_said_to_be() = runAppTest { dispatchers ->
        phone.signInAs(Cast.layla)
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.None, beside.state.value, "it has not begun: the schedule says so")
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(0, voice.passes.size)
    }

    @Test
    fun a_person_put_out_of_the_live_is_told_and_does_not_get_back_in() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        reciterAsks(StageAsk.Remove(Cast.layla.id))
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Removed), beside.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Removed), beside.state.value)
        assertEquals(1, voice.passes.size)
    }

    @Test
    fun what_the_voice_server_says_ends_it_with_its_own_reason() = runAppTest { dispatchers ->
        recited()
        val before = listeners()
        val beside = beside(dispatchers)
        for ((out, why) in listOf(
            SentOut.Elsewhere to WhyNotHeard.OtherPhone,
            SentOut.Closed to WhyNotHeard.RoomClosed,
        )) {
            beside.listen(live)
            runCurrent()
            assertEquals(HeardNow.Reciting(null), beside.now)
            voice.sentOut(out)
            runCurrent()
            assertEquals(LiveHeard.Over(live, why), beside.state.value)
            assertNull(way(), "$out")
            assertEquals(before, listeners())
        }
        voice.joins = Answer.Refused(JoinRefusal.LocalNetworkNotAllowed)
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.Over(live, WhyNotHeard.NeedsLocalNetwork), beside.state.value)
        voice.joins = Answer.Failed(Cause.Service)
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.Over(live, WhyNotHeard.Failed(Cause.Service)), beside.state.value)
        assertEquals(before, listeners())
    }

    // ---- Two lives, two people

    @Test
    fun one_live_at_a_time_whichever_way_the_other_is_asked_for() = runAppTest { dispatchers ->
        recited()
        val other = theOther()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        house.slow = 300.milliseconds
        beside.listen(other, title = "تلاوة الفجر")
        runCurrent()
        assertEquals(LiveHeard.On(other, "تلاوة الفجر", HeardNow.Joining), beside.state.value, "at the press")
        assertEquals(VoiceState.Left, voice.state.value, "and the first is heard no more")
        pass(300.milliseconds)
        house.slow = Duration.ZERO
        assertEquals(LiveHeard.On(other, "تلاوة الفجر", HeardNow.Reciting(null)), beside.state.value)
        assertEquals(VoiceRoom.OfLive(other), assertIs<VoiceState.In>(voice.state.value).room)
        assertEquals(Way.Card, way(other))

        // The first one's own page, over the second heard beside.
        val page = beside.page(live)
        entering(page)
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value, "the page joins its own")
        assertEquals(Way.Inside, way())
        // A page of the second, closed late, takes nothing from the first.
        beside.page(other).closed()
        runCurrent()
        assertEquals(Way.Inside, way())
        assertTrue(page.hasTheLive)
    }

    @Test
    fun a_reciter_who_goes_on_the_air_hears_the_other_live_no_more() = runAppTest { dispatchers ->
        recited(who = null)
        phone.signInAs(Cast.otherReciter)
        val sound = sound(dispatchers)
        val beside = beside(dispatchers, sound)
        beside.listen(live)
        runCurrent()
        assertTrue(inTheRoom)
        // His own page asks the service for itself.
        val own = ofReciter(phone)
        phone.asks(StateAsk.Begin, own)
        runCurrent()
        assertEquals(LiveHeard.None, beside.state.value)
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(Way.Inside, way(own), "and nothing of his own is touched")
        sound.join(own)
        pass(10.seconds)
        assertEquals(VoiceRoom.OfLive(own), assertIs<VoiceState.In>(voice.state.value).room)
    }

    @Test
    fun what_was_said_to_one_person_is_not_said_to_the_next() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers)
        beside.listen(live)
        runCurrent()
        reciterAsks(StageAsk.Remove(Cast.layla.id))
        assertIs<LiveHeard.Over>(beside.state.value)
        phone.session.signOut()
        runCurrent()
        assertEquals(LiveHeard.None, beside.state.value)
    }

    @Test
    fun in_a_build_with_no_voice_there_is_nothing_to_hear_beside_a_live() = runAppTest { dispatchers ->
        recited()
        val beside = beside(dispatchers, NoLiveSound)
        assertFalse(beside.canBeHeard)
        val page = beside.page(live)
        entering(page)
        runCurrent()
        assertEquals(Way.Inside, way())
        assertEquals(LiveHeard.None, beside.state.value)
        page.closed()
        runCurrent()
        assertNull(way(), "left, as it always was")
        beside.listen(live)
        runCurrent()
        assertEquals(LiveHeard.None, beside.state.value)
        assertNull(way())
    }

    /** Another live than the scripted one, on the air. */
    private suspend fun TestScope.theOther(): LiveId {
        val his = house.phone("another-reciter")
        his.signInAs(Cast.otherReciter)
        val other = ofReciter(his)
        his.asks(StateAsk.Begin, other)
        runCurrent()
        return other
    }

    private fun ofReciter(on: StandInPhone): LiveId =
        assertIs<ScheduleState.Known>(on.schedule.state.value).lives
            .first { it.reciter.id == Cast.otherReciter.id }.id
}
