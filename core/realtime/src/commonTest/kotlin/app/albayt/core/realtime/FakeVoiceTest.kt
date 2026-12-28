package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.testing.FakeVoice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The voice as a test says it is (`FakeVoice`, `:core:testing`), held to the promises of [Voice] itself, so that a
 * screen tested over it is never shown what the real voice cannot say (docs/specs/realtime.md, "The voice").
 */
class FakeVoiceTest {

    private val room = VoiceRoom.OfLive(LiveId("fajr"))
    private val pass = VoicePass(room, "a-pass", Moment(1))

    private fun FakeVoice.now(): InVoice = assertIs<VoiceState.In>(state.value).now

    @Test
    fun `a joining ends in the room refused or failed as the test says`() = runTest {
        val voice = FakeVoice(VoiceName("me"))
        assertEquals(VoiceState.Left, voice.state.value)
        assertEquals(Answer.Done(Unit), voice.join(pass))
        assertEquals(InVoice(VoiceName("me"), emptySet(), false, false, null), voice.now())
        assertEquals(listOf(pass), voice.passes)

        voice.joins = Answer.Refused(JoinRefusal.PassNotTaken)
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), voice.join(pass))
        assertEquals(VoiceState.Left, voice.state.value)

        voice.joins = Answer.Failed(Cause.Service)
        assertEquals(Answer.Failed(Cause.Service), voice.join(pass))
        assertEquals(VoiceState.Failed(room, Cause.Service), voice.state.value)
    }

    @Test
    fun `a person put out a moment before is that still when the pass is not taken`() = runTest {
        val voice = FakeVoice()
        voice.join(pass)
        voice.sentOut(SentOut.Removed)
        voice.joins = Answer.Refused(JoinRefusal.PassNotTaken)
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), voice.join(pass))
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
        voice.joins = Answer.Done(Unit)
        assertEquals(Answer.Done(Unit), voice.join(pass))
    }

    @Test
    fun `a joining that waits shows it and leaving meanwhile ends it`() = runTest {
        val voice = FakeVoice()
        voice.joinWaits = CompletableDeferred()
        val joining = async { voice.join(pass) }
        runCurrent()
        assertEquals(VoiceState.Joining(room), voice.state.value)
        voice.leave()
        voice.joinWaits?.complete(Unit)
        assertEquals(Answer.Refused(JoinRefusal.Left), joining.await())
        assertEquals(VoiceState.Left, voice.state.value)
    }

    @Test
    fun `a microphone is never open without leave`() = runTest {
        val voice = FakeVoice()
        assertEquals(Answer.Failed(Cause.Unexpected), voice.openMicrophone())
        voice.join(pass)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
        assertFalse(voice.now().microphoneOpen)

        voice.leave(has = true)
        assertFalse(voice.now().microphoneOpen, "leave is not an open microphone")
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        assertTrue(voice.now().microphoneOpen)

        voice.leave(has = false)
        assertFalse(voice.now().microphoneOpen)
        assertFalse(voice.now().hasLeave)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
    }

    @Test
    fun `a mute closes the microphone and its person may open it again unless the phone says no`() = runTest {
        val voice = FakeVoice().apply { joinsWithLeave = true }
        voice.join(pass)
        voice.openMicrophone()
        voice.muted()
        assertFalse(voice.now().microphoneOpen)
        assertTrue(voice.now().hasLeave)
        voice.microphoneFails = Cause.Permission
        assertEquals(Answer.Failed(Cause.Permission), voice.openMicrophone())
        voice.microphoneFails = null
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        voice.closeMicrophone()
        assertFalse(voice.now().microphoneOpen)
    }

    @Test
    fun `who speaks follows the test and the number only rises`() = runTest {
        val voice = FakeVoice()
        voice.join(pass)
        voice.speaking(setOf(VoiceName("the-reciter")))
        assertEquals(setOf(VoiceName("the-reciter")), voice.now().speaking)
        voice.number(4)
        voice.number(3)
        assertEquals(4L, voice.now().number)
        voice.number(9)
        assertEquals(9L, voice.now().number)
    }

    @Test
    fun `a dropped connection and each way a room ends is said as the real voice says it`() = runTest {
        val voice = FakeVoice()
        voice.joinsWithLeave = true
        voice.join(pass)
        voice.number(2)
        voice.openMicrophone()
        voice.dropped()
        val last = assertIs<VoiceState.Reconnecting>(voice.state.value).last
        assertEquals(2L, last.number)
        assertFalse(last.microphoneOpen, "it closes with the connection")
        assertEquals(Answer.Failed(Cause.Lost), voice.openMicrophone())
        // The way back is another joining, and a try that fails leaves the phone on its way.
        voice.joins = Answer.Failed(Cause.Offline)
        assertEquals(Answer.Failed(Cause.Offline), voice.join(pass))
        assertEquals(VoiceState.Reconnecting(room, last), voice.state.value)
        voice.joins = Answer.Done(Unit)
        voice.join(pass)
        assertFalse(voice.now().microphoneOpen, "and does not open by coming back")

        voice.sentOut(SentOut.Removed)
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
        // Out of a room, nothing of a room changes.
        voice.leave(has = true)
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)

        val other = VoiceRoom.OfRequest(PersonId("nour"))
        voice.join(VoicePass(other, "another", Moment(1)))
        voice.lost()
        assertEquals(VoiceState.Failed(other, Cause.Lost), voice.state.value)
    }

    @Test
    fun `the levels are what the test says with this phone's own only while its microphone is open`() = runTest {
        val me = VoiceName("me")
        val reciter = VoiceName("the-reciter")
        val voice = FakeVoice(me).apply { joinsWithLeave = true }
        var seen = emptyMap<VoiceName, Float>()
        voice.sounds(me to 0.6f, reciter to 0.4f)
        assertFalse(voice.isLookedAt)
        backgroundScope.launch { voice.levels.collect { seen = it } }
        runCurrent()
        assertTrue(voice.isLookedAt)
        assertEquals(emptyMap(), seen, "in no room")

        voice.join(pass)
        runCurrent()
        assertEquals(mapOf(reciter to 0.4f), seen)
        voice.openMicrophone()
        runCurrent()
        assertEquals(mapOf(me to 0.6f, reciter to 0.4f), seen)
        voice.muted()
        voice.sounds(reciter to 0.1f)
        runCurrent()
        assertEquals(mapOf(reciter to 0.1f), seen)
    }
}
