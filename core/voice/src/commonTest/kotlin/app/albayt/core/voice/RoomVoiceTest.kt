package app.albayt.core.voice

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.MicrophoneRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The voice's rules over a library that a test answers for (docs/specs/realtime.md, "The voice"): the state a
 * screen is given, what each word of the voice server means for it, and what holds the sound with the screen off.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // one test for each thing the library, the server or the person does
class RoomVoiceTest {

    private val room = VoiceRoom.OfLive(LiveId("fajr"))
    private val pass = VoicePass(room, word = "the-word-of-the-pass", Moment(600_000))

    /** Everything asked of the library and of the hold, in the order it was asked. */
    private val asked = mutableListOf<String>()
    private val engines = mutableListOf<FakeEngine>()
    private val hold = FakeHold(asked)
    private var online = true
    private var microphoneAllowed = true

    /** What the phone's microphone hears in a check; one that ends is one the phone does not give. */
    private var microphone: Flow<Float> = MutableStateFlow(0.4f)
    private var localNetworkAllowed = true
    private var address = VoiceAddress.of("wss://voice.example.org")!!

    private fun TestScope.voice() = RoomVoice(
        address = address,
        engines = { FakeEngine(asked, "engine${engines.size + 1}").also { engines += it } },
        hold = hold,
        phone = object : VoicePhone {
            override suspend fun connected() = online
            override fun microphoneAllowed() = microphoneAllowed
            override fun microphone() = microphone.onStart { asked += "check opens" }.onCompletion {
                // A phone takes a moment to let its microphone go.
                withContext(NonCancellable) { delay(LETS_GO_IN) }
                asked += "check lets go"
            }
            override fun localNetworkAllowed() = localNetworkAllowed
        },
        scope = backgroundScope,
        rejoinWithin = 15.seconds,
    )

    /** A phone in the room, as a listener or with leave to speak. */
    private suspend fun TestScope.inRoom(hasLeave: Boolean = false, word: String? = null): RoomVoice {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.last().lets(hasLeave = hasLeave, word = word)
        assertEquals(Answer.Done(Unit), joining.await())
        asked.clear()
        return voice
    }

    private fun RoomVoice.now(): InVoice = assertIs<VoiceState.In>(state.value).now

    @Test
    fun joining_holds_the_sound_shows_the_pass_to_the_library_alone_and_ends_in_the_room() = runTest {
        val voice = voice()
        assertEquals(VoiceState.Left, voice.state.value)
        val joining = async { voice.join(pass) }
        runCurrent()
        assertEquals(VoiceState.Joining(room), voice.state.value)
        // The sound is held before the library is asked, while the app is on screen.
        assertEquals(listOf("hold listener", "engine1 join"), asked)
        assertEquals(address to "the-word-of-the-pass", engines.single().joinedWith)

        engines.single().lets(self = "me-in-fajr")
        assertEquals(Answer.Done(Unit), joining.await())
        val now = voice.now()
        assertEquals(VoiceName("me-in-fajr"), now.self)
        assertEquals(InVoice(VoiceName("me-in-fajr"), emptySet(), hasLeave = false, microphoneOpen = false, null), now)
        assertEquals(false, hold.speaks)
        // No state ever holds the pass's word.
        assertFalse("the-word-of-the-pass" in voice.state.value.toString())
    }

    @Test
    fun with_no_connection_nothing_is_asked_and_the_cause_is_said() = runTest {
        online = false
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Offline), voice.join(pass))
        assertEquals(VoiceState.Failed(room, Cause.Offline), voice.state.value)
        assertTrue(engines.isEmpty())
        assertNull(hold.speaks)
    }

    @Test
    fun a_phone_that_does_not_let_the_sound_be_held_does_not_join() = runTest {
        hold.allowsListening = false
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Permission), voice.join(pass))
        assertEquals(VoiceState.Failed(room, Cause.Permission), voice.state.value)
        assertTrue(engines.isEmpty())
    }

    @Test
    fun a_voice_server_on_the_house_s_own_network_is_not_tried_before_the_person_lets_the_phone_reach_it() = runTest {
        address = VoiceAddress.of("ws://192.168.1.23:7880")!!
        localNetworkAllowed = false
        val voice = voice()
        assertEquals(Answer.Refused(JoinRefusal.LocalNetworkNotAllowed), voice.join(pass))
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engines.isEmpty(), "nothing was sent")
        assertTrue(asked.isEmpty(), "$asked")
        // Let, it joins.
        localNetworkAllowed = true
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.single().lets()
        assertEquals(Answer.Done(Unit), joining.await())
    }

    @Test
    fun a_voice_server_outside_the_house_asks_nothing_of_the_local_network() = runTest {
        localNetworkAllowed = false
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.single().lets()
        assertEquals(Answer.Done(Unit), joining.await())
    }

    @Test
    fun a_pass_the_voice_server_does_not_take_is_a_refusal_and_another_is_asked_for() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.single().joining.complete(JoinResult.Not(NotJoined.PassRefused))
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), joining.await())
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engines.single().closed)
        assertNull(hold.speaks)
    }

    @Test
    fun a_joining_that_fails_says_its_cause_and_never_guesses_one() = runTest {
        suspend fun failing(why: NotJoined, onlineAfter: Boolean = true): Pair<Answer<Unit, JoinRefusal>, VoiceState> {
            online = true
            val voice = voice()
            val joining = async { voice.join(pass) }
            runCurrent()
            online = onlineAfter
            engines.last().joining.complete(JoinResult.Not(why))
            return joining.await() to voice.state.value
        }
        assertEquals(Answer.Failed(Cause.Gone) to VoiceState.Failed(room, Cause.Gone), failing(NotJoined.NoSuchRoom))
        assertEquals(
            Answer.Failed(Cause.Service) to VoiceState.Failed(room, Cause.Service),
            failing(NotJoined.Unreachable),
        )
        // The connection went while it was asked: that is what is said.
        assertEquals(
            Answer.Failed(Cause.Offline) to VoiceState.Failed(room, Cause.Offline),
            failing(NotJoined.Unreachable, onlineAfter = false),
        )
        assertEquals(
            Answer.Failed(Cause.Unexpected) to VoiceState.Failed(room, Cause.Unexpected),
            failing(NotJoined.Unknown),
        )
        assertTrue(engines.all { it.closed })
        assertNull(hold.speaks)
    }

    @Test
    fun a_listener_only_plays_without_leave_the_microphone_is_never_asked_of_the_library() = runTest {
        val voice = inRoom(hasLeave = false)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
        assertTrue(asked.isEmpty(), "nothing was asked of the library or of the hold: $asked")
        assertFalse(voice.now().microphoneOpen)
        assertEquals(false, hold.speaks)
    }

    @Test
    fun a_person_who_speaks_is_held_with_the_microphone_named_before_the_microphone_opens() = runTest {
        val voice = inRoom(hasLeave = true)
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        // What the owner's phone showed on 26 December 2026: held as playback alone, the microphone was cut when
        // the screen went off. The hold names the microphone first, and only then is the microphone opened.
        assertEquals(listOf("hold speaker", "engine1 open"), asked)
        assertEquals(true, hold.speaks)
        assertTrue(voice.now().microphoneOpen)
        // Asked again, it is open already.
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertEquals(listOf("hold speaker", "engine1 open"), asked)
    }

    @Test
    fun closing_the_microphone_lets_it_go_and_holds_the_sound_as_a_listener_s_again() = runTest {
        val voice = inRoom(hasLeave = true)
        voice.openMicrophone()
        asked.clear()
        voice.closeMicrophone()
        assertEquals(listOf("engine1 close", "hold listener"), asked)
        assertFalse(voice.now().microphoneOpen)
        assertTrue(voice.now().hasLeave)
        assertEquals(false, hold.speaks)
    }

    @Test
    fun leave_taken_from_an_open_microphone_closes_it_at_once_and_it_does_not_open_again() = runTest {
        val voice = inRoom(hasLeave = true)
        voice.openMicrophone()
        asked.clear()
        engines.single().says(EngineEvent.Leave(has = false))
        runCurrent()
        assertFalse(voice.now().hasLeave)
        assertFalse(voice.now().microphoneOpen)
        assertEquals(listOf("engine1 close", "hold listener"), asked)
        assertEquals(false, hold.speaks)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
        assertFalse("engine1 open" in asked)
    }

    @Test
    fun leave_given_in_the_middle_lets_the_microphone_open() = runTest {
        val voice = inRoom(hasLeave = false)
        engines.single().says(EngineEvent.Leave(has = true))
        runCurrent()
        assertTrue(voice.now().hasLeave)
        assertFalse(voice.now().microphoneOpen, "leave is not an open microphone: its person opens it")
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertTrue(voice.now().microphoneOpen)
    }

    @Test
    fun a_microphone_closed_from_outside_is_let_go_and_its_person_may_open_it_again() = runTest {
        val voice = inRoom(hasLeave = true)
        voice.openMicrophone()
        asked.clear()
        engines.single().says(EngineEvent.MicrophoneClosed)
        runCurrent()
        assertFalse(voice.now().microphoneOpen)
        assertTrue(voice.now().hasLeave)
        assertEquals(listOf("engine1 close", "hold listener"), asked)
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertTrue(voice.now().microphoneOpen)
        assertEquals(true, hold.speaks)
    }

    @Test
    fun a_person_who_does_not_let_the_app_use_the_microphone_is_told_so_and_nothing_opens() = runTest {
        val voice = inRoom(hasLeave = true)
        microphoneAllowed = false
        assertEquals(Answer.Failed(Cause.Permission), voice.openMicrophone())
        assertTrue(asked.isEmpty(), "$asked")
        assertEquals(false, hold.speaks)
    }

    @Test
    fun a_phone_that_does_not_let_the_microphone_be_held_opens_none() = runTest {
        val voice = inRoom(hasLeave = true)
        hold.allowsSpeaking = false
        assertEquals(Answer.Failed(Cause.Permission), voice.openMicrophone())
        assertFalse("engine1 open" in asked)
        assertEquals(false, hold.speaks)
        assertFalse(voice.now().microphoneOpen)
    }

    @Test
    fun a_microphone_the_library_does_not_open_is_closed_again_and_said_as_the_service_s_failure() = runTest {
        val voice = inRoom(hasLeave = true)
        engines.single().opening = CompletableDeferred(MicrophoneSending.NotTaken)
        assertEquals(Answer.Failed(Cause.Service), voice.openMicrophone())
        assertFalse(voice.now().microphoneOpen)
        assertEquals(false, hold.speaks)
        assertEquals("engine1 close", asked[asked.indexOf("engine1 open") + 1])
    }

    @Test
    fun leave_taken_while_the_microphone_is_opening_leaves_it_closed() = runTest {
        val voice = inRoom(hasLeave = true)
        val engine = engines.single()
        engine.opening = CompletableDeferred()
        val opening = async { voice.openMicrophone() }
        runCurrent()
        engine.says(EngineEvent.Leave(has = false))
        runCurrent()
        engine.opening.complete(MicrophoneSending.Sent)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), opening.await())
        assertFalse(voice.now().microphoneOpen)
        assertFalse(engine.microphoneOpen)
        assertEquals(false, hold.speaks)
    }

    @Test
    fun outside_a_room_no_microphone_opens() = runTest {
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Unexpected), voice.openMicrophone())
        voice.closeMicrophone()
        assertTrue(asked.isEmpty())
    }

    @Test
    fun who_is_speaking_follows_the_voice_server_by_the_room_s_own_names() = runTest {
        val voice = inRoom()
        engines.single().says(EngineEvent.Speaking(setOf("reciter-in-fajr")))
        runCurrent()
        assertEquals(setOf(VoiceName("reciter-in-fajr")), voice.now().speaking)
        engines.single().says(EngineEvent.Speaking(setOf("reciter-in-fajr", "me-in-this-room")))
        runCurrent()
        assertEquals(setOf(VoiceName("reciter-in-fajr"), VoiceName("me-in-this-room")), voice.now().speaking)
        engines.single().says(EngineEvent.Speaking(emptySet()))
        runCurrent()
        assertTrue(voice.now().speaking.isEmpty())
    }

    @Test
    fun the_room_s_word_is_the_state_s_number_taken_on_joining_and_only_when_it_rises() = runTest {
        val voice = inRoom(word = "12")
        assertEquals(12L, voice.now().number)
        val engine = engines.single()
        suspend fun after(word: String?): Long? {
            engine.says(EngineEvent.Word(word))
            runCurrent()
            return voice.now().number
        }
        assertEquals(13L, after("13"))
        // Late, repeated, or not a number at all: order of arrival means nothing.
        assertEquals(13L, after("11"))
        assertEquals(13L, after("13"))
        assertEquals(13L, after(""))
        assertEquals(13L, after(null))
        assertEquals(13L, after("{\"phase\":\"Reciting\"}"))
        assertEquals(13L, after("-14"))
        assertEquals(13L, after("14.5"))
        assertEquals(13L, after("١٤"))
        assertEquals(40L, after("40"))
    }

    @Test
    fun a_room_with_no_word_carries_no_number_until_the_service_writes_one() = runTest {
        val voice = inRoom(word = null)
        assertNull(voice.now().number)
        engines.single().says(EngineEvent.Word("7"))
        runCurrent()
        assertEquals(7L, voice.now().number)
        assertNull(RoomVoice.stateNumber("1234567890123456789"), "longer than a number of ours can be")
        assertEquals(0L, RoomVoice.stateNumber("0"))
    }

    @Test
    fun a_dropped_connection_is_said_with_the_room_as_it_last_was_until_the_phone_is_back() = runTest {
        val voice = inRoom(hasLeave = true, word = "3")
        val engine = engines.single()
        engine.says(EngineEvent.Reconnecting)
        runCurrent()
        val away = assertIs<VoiceState.Reconnecting>(voice.state.value)
        assertEquals(3L, away.last.number)
        assertEquals(Answer.Failed(Cause.Lost), voice.openMicrophone())
        // What changes meanwhile is kept.
        engine.says(EngineEvent.Word("4"))
        engine.says(EngineEvent.Reconnected)
        runCurrent()
        assertEquals(4L, voice.now().number)
        assertTrue(voice.now().hasLeave)
    }

    /** The library sends again, after a connection it made anew, whatever it sent before (LiveKitEngine). */
    @Test
    fun a_microphone_closed_while_the_connection_was_dropped_is_not_opened_by_its_return() = runTest {
        val voice = inRoom(hasLeave = true)
        voice.openMicrophone()
        val engine = engines.single()
        engine.says(EngineEvent.MicrophoneSent)
        runCurrent()
        assertTrue(engine.microphoneOpen && voice.now().microphoneOpen, "what was asked for stays open")

        engine.says(EngineEvent.Reconnecting)
        runCurrent()
        voice.closeMicrophone()
        assertFalse(assertIs<VoiceState.Reconnecting>(voice.state.value).last.microphoneOpen)

        engine.says(EngineEvent.Reconnected)
        runCurrent()
        engine.microphoneOpen = true
        engine.says(EngineEvent.MicrophoneSent)
        runCurrent()
        assertFalse(engine.microphoneOpen, "the library sent it again by itself, and it was taken back")
        assertFalse(voice.now().microphoneOpen)

        // Its person opens it.
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        engine.says(EngineEvent.MicrophoneSent)
        runCurrent()
        assertTrue(engine.microphoneOpen && voice.now().microphoneOpen)
    }

    @Test
    fun a_microphone_that_is_sent_before_its_opening_was_answered_is_left_alone() = runTest {
        val voice = inRoom(hasLeave = true)
        val engine = engines.single()
        engine.opening = CompletableDeferred()
        val opening = async { voice.openMicrophone() }
        runCurrent()
        engine.says(EngineEvent.MicrophoneSent)
        runCurrent()
        engine.opening.complete(MicrophoneSending.Sent)
        assertEquals(Answer.Done(Unit), opening.await())
        assertTrue(engine.microphoneOpen && voice.now().microphoneOpen)
    }

    @Test
    fun a_person_the_service_removed_is_out_and_the_sound_stays_held_while_a_new_pass_may_bring_them_back() =
        runTest {
            val voice = inRoom(hasLeave = true)
            voice.openMicrophone()
            asked.clear()
            engines.single().says(EngineEvent.Ended(RoomEnd.Removed))
            runCurrent()
            assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
            assertTrue(engines.single().closed)
            // Held still, and as a listener's: the microphone is no longer named.
            assertEquals(false, hold.speaks)
            assertFalse("release" in asked)

            // The fresh pass, perhaps with the screen off: the hold was never let go, so it needs no new leave.
            advanceTimeBy(5.seconds)
            val joining = async { voice.join(VoicePass(room, "a-fresh-pass", Moment(1_200_000))) }
            runCurrent()
            engines.last().lets(hasLeave = false)
            assertEquals(Answer.Done(Unit), joining.await())
            assertFalse("release" in asked)
            assertFalse(voice.now().hasLeave)
            advanceTimeBy(60.seconds)
            runCurrent()
            assertEquals(false, hold.speaks, "in the room again, the sound stays held")
            assertFalse("release" in asked)
        }

    /** The page would say "open" over silence: the connection is made anew, by the same way back as after a removal. */
    @Test
    fun a_microphone_nothing_leaves_is_not_open_and_the_dead_connection_is_made_anew_once() = runTest {
        val voice = inRoom(hasLeave = true)
        suspend fun back() {
            val joining = async { voice.join(VoicePass(room, "a-fresh-pass", Moment(1_200_000))) }
            runCurrent()
            engines.last().lets(hasLeave = true)
            assertEquals(Answer.Done(Unit), joining.await())
        }
        engines.last().opening = CompletableDeferred(MicrophoneSending.NothingLeaves)
        assertEquals(Answer.Failed(Cause.Lost), voice.openMicrophone())
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
        assertTrue(engines.last().closed)
        assertFalse(engines.last().microphoneOpen)
        assertEquals(false, hold.speaks, "held still, as a listener's")

        // The new one is dead too: said, and not made anew over and over. The next press tries once more.
        back()
        engines.last().opening = CompletableDeferred(MicrophoneSending.NothingLeaves)
        assertEquals(Answer.Failed(Cause.Lost), voice.openMicrophone())
        assertFalse(voice.now().microphoneOpen)
        assertEquals(Answer.Failed(Cause.Lost), voice.openMicrophone())
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)

        back()
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertTrue(voice.now().microphoneOpen)
    }

    @Test
    fun a_removed_person_who_does_not_come_back_is_held_no_longer_than_the_wait() = runTest {
        val voice = inRoom()
        engines.single().says(EngineEvent.Ended(RoomEnd.Removed))
        runCurrent()
        advanceTimeBy(14.seconds)
        runCurrent()
        assertEquals(false, hold.speaks)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertNull(hold.speaks)
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
    }

    @Test
    fun a_removed_person_who_leaves_is_let_go_at_once() = runTest {
        val voice = inRoom()
        engines.single().says(EngineEvent.Ended(RoomEnd.Removed))
        runCurrent()
        voice.leave()
        assertNull(hold.speaks)
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun each_way_a_room_ends_is_said_as_what_it_was() = runTest {
        suspend fun ending(how: RoomEnd, onlineThen: Boolean = true): VoiceState {
            online = true
            val voice = inRoom()
            online = onlineThen
            engines.last().says(EngineEvent.Ended(how))
            runCurrent()
            assertTrue(engines.last().closed)
            assertNull(hold.speaks, "nothing holds the sound of a room that is over ($how)")
            return voice.state.value
        }
        assertEquals(VoiceState.Out(room, SentOut.Closed), ending(RoomEnd.RoomClosed))
        assertEquals(VoiceState.Out(room, SentOut.Elsewhere), ending(RoomEnd.Elsewhere))
        assertEquals(VoiceState.Failed(room, Cause.Service), ending(RoomEnd.ServerStopped))
        assertEquals(VoiceState.Failed(room, Cause.Lost), ending(RoomEnd.Lost))
        assertEquals(VoiceState.Failed(room, Cause.Offline), ending(RoomEnd.Lost, onlineThen = false))
    }

    @Test
    fun leaving_ends_the_room_and_a_word_of_a_room_already_left_is_nothing() = runTest {
        val voice = inRoom(hasLeave = true)
        voice.openMicrophone()
        val engine = engines.single()
        voice.leave()
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engine.closed)
        assertNull(hold.speaks)
        engine.says(EngineEvent.Leave(has = true))
        engine.says(EngineEvent.Ended(RoomEnd.Lost))
        runCurrent()
        assertEquals(VoiceState.Left, voice.state.value)
        // Leaving twice is leaving.
        voice.leave()
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun a_phone_is_in_one_room_at_a_time_joining_another_leaves_the_first() = runTest {
        val voice = inRoom()
        val other = VoiceRoom.OfRequest(PersonId("nour"))
        val joining = async { voice.join(VoicePass(other, "another-pass", Moment(600_000))) }
        runCurrent()
        assertTrue(engines.first().closed)
        assertEquals(VoiceState.Joining(other), voice.state.value)
        engines.last().lets()
        assertEquals(Answer.Done(Unit), joining.await())
        assertEquals(other, assertIs<VoiceState.In>(voice.state.value).room)
        assertEquals(2, engines.size)
    }

    @Test
    fun leaving_while_joining_ends_the_joining_and_it_is_said_as_that() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        voice.leave()
        assertEquals(Answer.Refused(JoinRefusal.Left), joining.await())
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engines.single().closed)
        assertNull(hold.speaks)
    }

    @Test
    fun a_joining_that_is_cancelled_leaves_nothing_behind() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        joining.cancelAndJoin()
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engines.single().closed)
        assertNull(hold.speaks)
    }

    @Test
    fun what_the_server_says_before_the_joining_is_answered_is_not_lost() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        val engine = engines.single()
        engine.says(EngineEvent.Leave(has = true))
        engine.says(EngineEvent.Word("9"))
        engine.says(EngineEvent.Speaking(setOf("reciter-in-fajr")))
        runCurrent()
        assertEquals(VoiceState.Joining(room), voice.state.value)
        engine.lets(hasLeave = false, word = "8")
        assertEquals(Answer.Done(Unit), joining.await())
        assertEquals(
            InVoice(VoiceName("me-in-this-room"), setOf(VoiceName("reciter-in-fajr")), true, false, 9L),
            voice.now(),
        )
    }

    @Test
    fun a_room_that_ends_while_it_is_being_joined_is_said_as_its_end() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.single().says(EngineEvent.Ended(RoomEnd.ServerStopped))
        runCurrent()
        assertEquals(Answer.Failed(Cause.Service), joining.await())
        assertEquals(VoiceState.Failed(room, Cause.Service), voice.state.value)
        assertNull(hold.speaks)
    }

    // ---- How loud each voice is

    @Test
    fun the_levels_are_the_rooms_and_are_measured_only_while_somebody_looks() = runTest {
        val voice = inRoom()
        val engine = engines.last()
        engine.levels.value = mapOf("reciter-in-fajr" to 0.5f)
        runCurrent()
        assertEquals(0, engine.levels.subscriptionCount.value, "nobody looks: nothing is measured")

        val seen = mutableListOf<Map<VoiceName, Float>>()
        val looking = backgroundScope.launch { voice.levels.collect { seen += it } }
        runCurrent()
        assertEquals(1, engine.levels.subscriptionCount.value)
        assertEquals(mapOf(VoiceName("reciter-in-fajr") to 0.5f), seen.last())
        assertEquals(emptyMap(), seen.first(), "a page has something to draw before the first sound comes")

        looking.cancelAndJoin()
        runCurrent()
        assertEquals(0, engine.levels.subscriptionCount.value, "nobody looks any more")
    }

    @Test
    fun this_phones_own_level_is_there_only_while_its_microphone_is_sent() = runTest {
        val voice = inRoom(hasLeave = true)
        val engine = engines.last()
        val me = VoiceName("me-in-this-room")
        var seen = emptyMap<VoiceName, Float>()
        backgroundScope.launch { voice.levels.collect { seen = it } }
        // Whatever the library says of a microphone that is not open is not said on.
        engine.levels.value = mapOf(me.value to 0.7f, "another" to 0.2f)
        runCurrent()
        assertEquals(mapOf(VoiceName("another") to 0.2f), seen)

        voice.openMicrophone()
        runCurrent()
        assertEquals(0.7f, seen[me])

        // A moderator's mute.
        engine.says(EngineEvent.MicrophoneClosed)
        runCurrent()
        assertNull(seen[me])

        voice.openMicrophone()
        runCurrent()
        assertEquals(0.7f, seen[me])
        engine.says(EngineEvent.Leave(has = false))
        runCurrent()
        assertNull(seen[me], "the leave was taken")
    }

    @Test
    fun out_of_a_room_and_while_the_connection_is_dropped_there_are_no_levels() = runTest {
        val voice = voice()
        var seen: Map<VoiceName, Float>? = null
        backgroundScope.launch { voice.levels.collect { seen = it } }
        runCurrent()
        assertEquals(emptyMap(), seen, "before any room")

        val joining = async { voice.join(pass) }
        runCurrent()
        val engine = engines.last()
        engine.levels.value = mapOf("reciter-in-fajr" to 0.5f)
        engine.lets()
        joining.await()
        runCurrent()
        assertEquals(setOf(VoiceName("reciter-in-fajr")), seen?.keys, "the same collector, once in the room")

        engine.says(EngineEvent.Reconnecting)
        runCurrent()
        assertEquals(emptyMap(), seen, "nothing is heard until it is back")
        engine.says(EngineEvent.Reconnected)
        runCurrent()
        assertEquals(setOf(VoiceName("reciter-in-fajr")), seen?.keys)

        voice.leave()
        runCurrent()
        assertEquals(emptyMap(), seen)
        assertEquals(0, engine.levels.subscriptionCount.value, "the room that was left is not measured")
    }

    // ---- The microphone before a room

    @Test
    fun the_checks_microphone_is_open_only_while_somebody_looks_and_nothing_of_it_goes_out() = runTest {
        val voice = voice()
        assertEquals(emptyList(), asked, "nobody looks: the microphone is not touched")
        val seen = mutableListOf<Float?>()
        val looking = launch { voice.microphoneBeforeARoom.collect { seen += it } }
        runCurrent()
        assertEquals(listOf(null, 0.4f), seen, "nothing to draw until it is open")
        assertEquals(listOf("check opens"), asked, "no library, and no hold on the sound")
        looking.cancelAndJoin()
        assertEquals(listOf("check opens", "check lets go"), asked)
    }

    @Test
    fun the_rooms_microphone_opens_only_once_the_checks_is_let_go() = runTest {
        val voice = voice()
        var seen: Float? = null
        backgroundScope.launch { voice.microphoneBeforeARoom.collect { seen = it } }
        runCurrent()
        assertEquals(0.4f, seen)

        // Whoever looks goes on looking: the joining itself takes the microphone from the check.
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.last().lets(hasLeave = true)
        joining.await()
        val opening = async { voice.openMicrophone() }
        runCurrent()
        assertFalse("engine1 open" in asked, "the check has not let go of it yet: $asked")
        assertEquals(Answer.Done(Unit), opening.await())
        assertTrue(asked.indexOf("check lets go") < asked.indexOf("engine1 open"), "$asked")
        runCurrent()
        assertNull(seen, "in a room there is nothing to check")

        // Out of the room again, whoever looks is shown it again.
        voice.leave()
        runCurrent()
        assertEquals(0.4f, seen)
        assertEquals(2, asked.count { it == "check opens" })
    }

    @Test
    fun without_the_persons_leave_or_a_microphone_there_is_nothing_to_draw() = runTest {
        microphoneAllowed = false
        val voice = voice()
        var seen: Float? = 1f
        val looking = launch { voice.microphoneBeforeARoom.collect { seen = it } }
        runCurrent()
        assertNull(seen)
        assertEquals(emptyList(), asked, "without leave the microphone is not touched")
        looking.cancelAndJoin()

        microphoneAllowed = true
        microphone = flowOf(0.3f)
        seen = 1f
        backgroundScope.launch { voice.microphoneBeforeARoom.collect { seen = it } }
        advanceTimeBy(1.seconds)
        assertNull(seen, "taken away while it was looked at")
    }

    private companion object {
        val LETS_GO_IN = 300.milliseconds
    }
}
