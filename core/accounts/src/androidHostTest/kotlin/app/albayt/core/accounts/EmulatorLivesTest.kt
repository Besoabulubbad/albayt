package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveId
import app.albayt.core.live.LiveView
import app.albayt.core.live.LocalDay
import app.albayt.core.live.MessageId
import app.albayt.core.live.Phase
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.StageAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.ScheduleState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * A live on real phones' own code, with nothing between them but the functions and the room's word: the app's
 * requests and Firebase's own library against the emulator suite, the program beside the voice server standing in
 * for itself ([MadeUpMac]). No phone is made to return to the app here, as the contract's are: what one does
 * reaches the others by the way it does on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorLivesTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterTest
    fun ended() = quiet.cancel()

    /** One phone, with the voice room it is in: the one of the live it was last told to hear. */
    private class There(val phone: EmulatorPhone, val hears: MutableStateFlow<LiveId?>) {
        val accounts get() = phone.accounts
        val lives get() = phone.accounts.lives
        val view: LiveView
            get() = (lives.state.value as? LiveLink.In)?.seen?.view ?: fail("not in a live: ${lives.state.value}")
    }

    private suspend fun EmulatorHouse.there(name: String, role: Role = Role.Member): There {
        val hears = MutableStateFlow<LiveId?>(null)
        val owner = role.takeIf { it.isOwner }
        val phone = signedIn(Person(name, "$name السعيد"), owner, sound = mac.soundOf(hears))
        if (role == Role.Reciter || role == Role.Moderator) give(phone, role)
        return There(phone, hears)
    }

    private suspend fun There.did(live: LiveId, ask: Ask) = assertEquals(
        Answer.Done(Unit),
        lives.ask(live, ask),
        "$ask",
    )

    /** Waits on this Mac's own clock, not the test's, until the phone shows [what]; how long it took. */
    private suspend fun There.shows(what: String, within: Duration = 20.seconds, so: (LiveLink) -> Boolean): Duration {
        val from = TimeSource.Monotonic.markNow()
        val shown = withContext(Dispatchers.Default) { withTimeoutOrNull(within) { lives.state.first(so) } }
        assertNotNull(shown, "never shown: $what; it is ${lives.state.value}")
        return from.elapsedNow()
    }

    private suspend fun There.showsLive(what: String, so: (LiveView) -> Boolean): Duration =
        shows(what) { link -> link is LiveLink.In && so(link.seen.view) }

    @Test
    fun a_live_is_begun_followed_and_ended_with_the_rooms_word_alone_between_the_phones() = runTest(
        timeout = 5.minutes,
    ) {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        val house = EmulatorHouse(quiet)
        val reciter = house.there("أحمد", Role.Reciter)
        val listener = house.there("ريم")
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        assertEquals(Answer.Refused(Refusal.NotBegun), listener.lives.ask(live, PresenceAsk.Enter()))
        reciter.did(live, StateAsk.Begin)
        assertEquals(Phase.Reciting, reciter.view.phase)
        assertTrue(house.mac.orders.any { it.kind == "MakeRoom" && it.room == live.value })
        listener.did(live, PresenceAsk.Enter())
        // The pass into the sound is given to this phone, by the name it entered with.
        assertNotNull(listener.accounts.voice.ask(VoiceRoom.OfLive(live)).valueOrNull(), "a pass")
        assertNotNull(reciter.accounts.voice.ask(VoiceRoom.OfLive(live)).valueOrNull(), "a pass")
        listener.hears.value = live
        reciter.hears.value = live
        reciter.showsLive("the one who entered") { it.listeners == 1 }

        val took = (1..5).map { ayah ->
            withContext(Dispatchers.Default) { delay(700.milliseconds) }
            val from = TimeSource.Monotonic.markNow()
            reciter.did(live, PlaceAsk.MovePlace(Ayah(2, 254 + ayah)))
            listener.showsLive("the place") { it.place == Ayah(2, 254 + ayah) }
            from.elapsedNow()
        }
        println("from the reciter's press to the listener's phone: ${took.map { it.inWholeMilliseconds }} ms")
        reciter.did(live, StateAsk.StartBreak)
        listener.showsLive("the break") { it.phase == Phase.Break }
        assertEquals(Ayah(2, 259), listener.view.place, "the last one recited is the break's")
        // A hand, a seat, a microphone, and its leave taken as he goes on.
        listener.did(live, StageAsk.RaiseHand)
        reciter.showsLive("the hand") { it.running?.hands.orEmpty().size == 1 }
        reciter.did(live, StageAsk.Accept(listener.view.me.person))
        listener.showsLive("the seat") { it.me.seatIsHere }
        listener.did(live, StageAsk.OpenMic)
        reciter.did(live, StateAsk.Resume)
        assertEquals(listOf("GiveLeave", "TakeLeave"), house.mac.orders.map { it.kind }.filter { "Leave" in it })
        listener.showsLive(
            "the recitation",
        ) { it.phase == Phase.Reciting && it.stage.count { seat -> seat.micOpen } == 1 }

        reciter.did(live, StateAsk.End())
        listener.showsLive("the end") { it.phase == Phase.Ended }
        assertEquals(EndReason.ByTheReciter, listener.view.endReason)
        val schedule = assertIs<ScheduleState.Known>(reciter.accounts.schedule.state.value)
        assertTrue(schedule.lives.none { it.id == live })
        assertEquals(Answer.Refused(Refusal.LiveEnded), listener.lives.ask(live, PresenceAsk.Leave))
        assertEquals(LiveLink.Out, listener.lives.state.value)
        assertNull(house.document("plans/${live.value}"))
    }

    @Test
    fun a_lost_connection_is_returned_from_and_a_phone_that_was_let_go_enters_again() = runTest(timeout = 5.minutes) {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        val house = EmulatorHouse(quiet)
        val reciter = house.there("أحمد", Role.Reciter)
        val listeners = listOf(house.there("ريم"), house.there("نور"), house.there("سلمى"))
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        reciter.did(live, StateAsk.Begin)
        listeners.forEach { it.did(live, PresenceAsk.Enter()) }
        // The whole house is cut off: each phone says that it is returning, with the live as it was last seen.
        house.failWith(Cause.Offline)
        reciter.shows("returning") { it is LiveLink.Returning }
        listeners.first().shows("returning") { it is LiveLink.Returning }
        // Longer than the rules' ten seconds without him: he is away, and enters again to a break by himself.
        house.passQuietly(12.seconds)
        house.failWith(null)
        listeners.first().shows("back") { it is LiveLink.In }
        reciter.showsLive("the break he returned to") { it.phase == Phase.Break && it.me.isReciter }
        reciter.did(live, StateAsk.Resume)
        assertEquals(Phase.Reciting, reciter.view.phase)
        reciter.did(live, StateAsk.End())
    }

    @Test
    fun without_the_program_on_the_mac_no_live_begins_and_its_reciter_is_told_why() = runTest(timeout = 5.minutes) {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        val house = EmulatorHouse(quiet)
        val reciter = house.there("أحمد", Role.Reciter)
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        house.mac.leaves()
        assertEquals(Answer.Refused(Refusal.VoiceNotThere), reciter.lives.ask(live, StateAsk.Begin))
        assertEquals(LiveLink.Out, reciter.lives.state.value)
        assertNull(house.document("liveStates/${live.value}"))
    }

    @Test
    fun an_account_deleted_from_another_phone_leaves_the_live_and_nothing_of_it_there() = runTest(timeout = 5.minutes) {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        val house = EmulatorHouse(quiet)
        val reciter = house.there("أحمد", Role.Reciter)
        val person = Person("ريم", "ريم السعيد")
        val here = There(house.signedIn(person), MutableStateFlow(null))
        val elsewhere = house.signedIn(person)
        val live = assertNotNull(reciter.accounts.schedule.set(PLAN, at = null).valueOrNull())
        reciter.did(live, StateAsk.Begin)
        here.did(live, PresenceAsk.Enter())
        reciter.did(live, StateAsk.StartBreak)
        reciter.did(live, ChatAsk.OpenChat)
        // Words that stand nowhere else in a live: «كلمة» alone is in the line under a question's subject.
        here.did(live, ChatAsk.Write(MessageId("m1"), WRITTEN))
        val id = here.view.me.person.value
        assertEquals(Answer.Done(Unit), elsewhere.accounts.session.deleteAccount())
        val kept = assertNotNull(house.document("liveStates/${live.value}")).toString()
        assertFalse(id in kept || WRITTEN in kept, "nothing of them is in the live")
        // Their message is a record beside it, and what stays there says only that it is gone.
        val message = assertNotNull(house.document("liveStates/${live.value}/chat/m1")).toString()
        assertFalse(id in message || WRITTEN in message || "ريم" in message, "nor in its chat")
        // Their other phone learns of it as it next says that it is there.
        here.shows("out of the live") { it == LiveLink.Out }
        assertIs<SessionState.SignedOut>(here.accounts.session.state.value)
        reciter.did(live, StateAsk.End())
    }

    private companion object {
        val PLAN = Plan("تلاوة", Portion.Hizb(1), LocalDay(0), minute = 0)
        const val WRITTEN = "كلام من سيحذف حسابه"
    }
}
