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
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The voice's rules over a library that a test answers for (docs/specs/realtime.md, "The voice"): the state a
 * screen is given, what each word of the voice server means for it, and what holds the sound with the screen off.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomVoiceTest {

    private val room = VoiceRoom.OfLive(LiveId("fajr"))
    private val pass = VoicePass(room, word = "the-word-of-the-pass", Moment(600_000))
    private val address = VoiceAddress.of("wss://voice.example.org")!!

    /** Everything asked of the library and of the hold, in the order it was asked. */
    private val asked = mutableListOf<String>()
    private val engines = mutableListOf<FakeEngine>()
    private val hold = FakeHold(asked)
    private var online = true
    private var microphoneAllowed = true

    private fun TestScope.voice() = RoomVoice(
        address = address,
        engines = { FakeEngine(asked, "engine${engines.size + 1}").also { engines += it } },
        hold = hold,
        connected = { online },
        microphoneAllowed = { microphoneAllowed },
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
    fun `joining holds the sound, shows the pass to the library alone, and ends in the room`() = runTest {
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
    fun `with no connection nothing is asked and the cause is said`() = runTest {
        online = false
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Offline), voice.join(pass))
        assertEquals(VoiceState.Failed(room, Cause.Offline), voice.state.value)
        assertTrue(engines.isEmpty())
        assertNull(hold.speaks)
    }

    @Test
    fun `a phone that does not let the sound be held does not join`() = runTest {
        hold.allowsListening = false
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Permission), voice.join(pass))
        assertEquals(VoiceState.Failed(room, Cause.Permission), voice.state.value)
        assertTrue(engines.isEmpty())
    }

    @Test
    fun `a pass the voice server does not take is a refusal, and another is asked for`() = runTest {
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
    fun `a joining that fails says its cause and never guesses one`() = runTest {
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
    fun `a listener only plays - without leave the microphone is never asked of the library`() = runTest {
        val voice = inRoom(hasLeave = false)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
        assertTrue(asked.isEmpty(), "nothing was asked of the library or of the hold: $asked")
        assertFalse(voice.now().microphoneOpen)
        assertEquals(false, hold.speaks)
    }

    @Test
    fun `a person who speaks is held with the microphone named before the microphone opens`() = runTest {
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
    fun `closing the microphone lets it go and holds the sound as a listener's again`() = runTest {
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
    fun `leave taken from an open microphone closes it at once, and it does not open again`() = runTest {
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
    fun `leave given in the middle lets the microphone open`() = runTest {
        val voice = inRoom(hasLeave = false)
        engines.single().says(EngineEvent.Leave(has = true))
        runCurrent()
        assertTrue(voice.now().hasLeave)
        assertFalse(voice.now().microphoneOpen, "leave is not an open microphone: its person opens it")
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertTrue(voice.now().microphoneOpen)
    }

    @Test
    fun `a microphone closed from outside is let go, and its person may open it again`() = runTest {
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
    fun `a person who does not let the app use the microphone is told so, and nothing opens`() = runTest {
        val voice = inRoom(hasLeave = true)
        microphoneAllowed = false
        assertEquals(Answer.Failed(Cause.Permission), voice.openMicrophone())
        assertTrue(asked.isEmpty(), "$asked")
        assertEquals(false, hold.speaks)
    }

    @Test
    fun `a phone that does not let the microphone be held opens none`() = runTest {
        val voice = inRoom(hasLeave = true)
        hold.allowsSpeaking = false
        assertEquals(Answer.Failed(Cause.Permission), voice.openMicrophone())
        assertFalse("engine1 open" in asked)
        assertEquals(false, hold.speaks)
        assertFalse(voice.now().microphoneOpen)
    }

    @Test
    fun `a microphone the library does not open is closed again and said as the service's failure`() = runTest {
        val voice = inRoom(hasLeave = true)
        engines.single().opening = CompletableDeferred(false)
        assertEquals(Answer.Failed(Cause.Service), voice.openMicrophone())
        assertFalse(voice.now().microphoneOpen)
        assertEquals(false, hold.speaks)
        assertEquals("engine1 close", asked[asked.indexOf("engine1 open") + 1])
    }

    @Test
    fun `leave taken while the microphone is opening leaves it closed`() = runTest {
        val voice = inRoom(hasLeave = true)
        val engine = engines.single()
        engine.opening = CompletableDeferred()
        val opening = async { voice.openMicrophone() }
        runCurrent()
        engine.says(EngineEvent.Leave(has = false))
        runCurrent()
        engine.opening.complete(true)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), opening.await())
        assertFalse(voice.now().microphoneOpen)
        assertFalse(engine.microphoneOpen)
        assertEquals(false, hold.speaks)
    }

    @Test
    fun `outside a room no microphone opens`() = runTest {
        val voice = voice()
        assertEquals(Answer.Failed(Cause.Unexpected), voice.openMicrophone())
        voice.closeMicrophone()
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `who is speaking follows the voice server, by the room's own names`() = runTest {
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
    fun `the room's word is the state's number, taken on joining and only when it rises`() = runTest {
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
    fun `a room with no word carries no number until the service writes one`() = runTest {
        val voice = inRoom(word = null)
        assertNull(voice.now().number)
        engines.single().says(EngineEvent.Word("7"))
        runCurrent()
        assertEquals(7L, voice.now().number)
        assertNull(RoomVoice.stateNumber("1234567890123456789"), "longer than a number of ours can be")
        assertEquals(0L, RoomVoice.stateNumber("0"))
    }

    @Test
    fun `a dropped connection is said, with the room as it last was, until the phone is back`() = runTest {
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

    @Test
    fun `a person the service removed is out, and the sound stays held while a new pass may bring them back`() =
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

    @Test
    fun `a removed person who does not come back is held no longer than the wait`() = runTest {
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
    fun `a removed person who leaves is let go at once`() = runTest {
        val voice = inRoom()
        engines.single().says(EngineEvent.Ended(RoomEnd.Removed))
        runCurrent()
        voice.leave()
        assertNull(hold.speaks)
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun `each way a room ends is said as what it was`() = runTest {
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
    fun `leaving ends the room, and a word of a room already left is nothing`() = runTest {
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
    fun `a phone is in one room at a time - joining another leaves the first`() = runTest {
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
    fun `leaving while joining ends the joining, and it is said as that`() = runTest {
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
    fun `a joining that is cancelled leaves nothing behind`() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        joining.cancelAndJoin()
        assertEquals(VoiceState.Left, voice.state.value)
        assertTrue(engines.single().closed)
        assertNull(hold.speaks)
    }

    @Test
    fun `what the server says before the joining is answered is not lost`() = runTest {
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
    fun `a room that ends while it is being joined is said as its end`() = runTest {
        val voice = voice()
        val joining = async { voice.join(pass) }
        runCurrent()
        engines.single().says(EngineEvent.Ended(RoomEnd.ServerStopped))
        runCurrent()
        assertEquals(Answer.Failed(Cause.Service), joining.await())
        assertEquals(VoiceState.Failed(room, Cause.Service), voice.state.value)
        assertNull(hold.speaks)
    }
}
