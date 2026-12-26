package app.albayt.core.voice

import android.app.ActivityManager
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.InVoice
import app.albayt.core.realtime.JoinRefusal
import app.albayt.core.realtime.MicrophoneRefusal
import app.albayt.core.realtime.SentOut
import app.albayt.core.realtime.VoiceName
import app.albayt.core.realtime.VoicePass
import app.albayt.core.realtime.VoiceRoom
import app.albayt.core.realtime.VoiceState
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.ConcurrentHashMap

/**
 * The module itself on a phone or an emulator, with a real voice server (docs/specs/realtime.md, "The voice"). It is
 * run by `tooling/voice-trial/module.ts`, which is the room's other side: it makes the room, stands a reciter in it
 * who sends the reciter's pitch, listens for this phone's own, and is the service that gives and takes this phone's
 * leave. Everything is asked through [RoomVoice], as the app will ask it; the library is reached past it only to
 * measure the sound itself and to put a tone in the microphone's place.
 *
 * Each number is reported as it is measured. A number from an emulator shows that a thing works; it is never a bar
 * (docs/testing/README.md).
 */
@RunWith(AndroidJUnit4::class)
class VoiceOnADeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val asked: Bundle = InstrumentationRegistry.getArguments()
    private val address = requireNotNull(VoiceAddress.of(requireNotNull(asked.getString("url")) { "run it through module.ts" }))
    private val room = VoiceRoom.OfLive(LiveId("the-trial"))
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val ears = ConcurrentHashMap<String, Ear>()
    private var engine: LiveKitEngine? = null

    /** The module as the app binds it, but for the two questions a test answers and the engine it keeps to measure. */
    private val voice = RoomVoice(
        address = address,
        engines = {
            LiveKitEngine(context).also { made ->
                engine = made
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    made.room.events.collect { event ->
                        val track = (event as? RoomEvent.TrackSubscribed)?.track
                        if (track is RemoteAudioTrack) {
                            val who = event.participant.identity?.value.orEmpty()
                            track.addSink(ears.getOrPut(who) { Ear() })
                        }
                    }
                }
            }
        },
        hold = AndroidVoiceHold(context),
        connected = { true },
        microphoneAllowed = { microphoneAllowed(context) },
        localNetworkAllowed = { localNetworkAllowed(context) },
        scope = scope,
    )

    private fun pass(named: String) = VoicePass(room, requireNotNull(asked.getString(named)) { "no $named" }, Moment(0))

    private fun report(what: String, value: Any?) {
        instrumentation.sendStatus(0, Bundle().apply { putString("trial", "$what=$value") })
    }

    private fun now(): InVoice = (voice.state.value as VoiceState.In).now

    private fun hearsNow(hz: Int, withinMs: Long = HEARD_WITHIN_MS) = ears.values.any { it.hearsNow(hz, withinMs) }

    /** Waits until [what] holds; the milliseconds it took, or null when it never did. */
    private suspend fun until(withinMs: Long = WAIT_MS, what: () -> Boolean): Long? {
        val began = SystemClock.elapsedRealtime()
        return withTimeoutOrNull(withinMs) {
            while (!what()) delay(POLL_MS)
            SystemClock.elapsedRealtime() - began
        }
    }

    /** Whether this app holds a microphone open now, by the phone's own word. */
    private fun recording(): Boolean =
        context.getSystemService(AudioManager::class.java).activeRecordingConfigurations.isNotEmpty()

    /** Whether the service that holds the sound stands in the foreground, by the phone's own word. */
    @Suppress("DEPRECATION") // an app is still told of its own services
    private fun held(): Boolean = context.getSystemService(ActivityManager::class.java)
        .getRunningServices(Int.MAX_VALUE)
        .any { it.service.className == VoiceService::class.java.name && it.foreground }

    @After
    fun leave(): Unit = runBlocking {
        voice.leave()
        scope.cancel()
    }

    @Test
    fun aListenerJoinsHearsTheReciterAndIsRefusedTheMicrophone(): Unit = runBlocking {
        val began = SystemClock.elapsedRealtime()
        assertEquals(Answer.Done(Unit), voice.join(pass("pass")))
        val joined = SystemClock.elapsedRealtime() - began
        report("join_ms", joined)
        assertTrue("joining takes under three seconds", joined < JOIN_BAR_MS)
        assertEquals(VoiceName(requireNotNull(asked.getString("self"))), now().self)
        assertFalse("a listener's pass gives no leave", now().hasLeave)
        // The room's word, handed to a phone as it joins: the state's number, as the service wrote it.
        report("number_on_joining", now().number)
        assertEquals(asked.getString("number")?.toLong(), now().number)

        val heardAfter = until { hearsNow(RECITER_HZ) }
        report("first_sound_ms_after_join", heardAfter)
        assertNotNull("the reciter's pitch is in the sound this phone decoded", heardAfter)
        delay(LISTEN_MS)
        report("heard", ears.mapValues { it.value.heard() }.values.toList())
        val heard = ears.mapValues { it.value.heard() }.filterValues { it.isNotEmpty() }
        assertEquals("one person is heard", 1, heard.size)
        assertEquals("at the reciter's pitch alone", setOf(RECITER_HZ), heard.values.single().keys)

        // Who is speaking, by the room's own name for the reciter.
        val reciter = VoiceName(requireNotNull(asked.getString("reciter")))
        report("ms_until_the_reciter_is_named_speaking", until { reciter in now().speaking })
        assertTrue("the reciter is named as speaking", reciter in now().speaking)

        // Held by the service, as a listener.
        report("held_in_the_foreground", held())
        assertTrue("the service that holds the sound stands", held())

        // Without leave the microphone does not open: the module refuses before the library is asked.
        val refused = voice.openMicrophone()
        report("microphone_without_leave", refused)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), refused)
        delay(SETTLE_MS)
        assertFalse("no microphone of this phone is open", recording())
        assertFalse(now().microphoneOpen)
        report("recording_without_leave", recording())

        // The service writes a higher number into the room: the phone is told.
        val told = until { (now().number ?: 0) > (asked.getString("number")?.toLong() ?: 0) }
        report("ms_until_a_new_number_is_seen", told)
        report("number_then", now().number)
        assertNotNull("the room's new word reached the phone", told)

        report("room_says_recorded", engine?.room?.isRecording)
        voice.leave()
        assertEquals(VoiceState.Left, voice.state.value)
        report("ms_until_the_hold_is_let_go", until { !held() })
        assertFalse("nothing holds the sound of a room that was left", held())
    }

    @Test
    fun aPersonGivenLeaveIsHeardUntilTheLeaveIsTaken(): Unit = runBlocking {
        assertEquals(Answer.Done(Unit), voice.join(pass("pass")))
        assertFalse(now().hasLeave)
        // The script outside sees this phone in the room and, as the service, gives it the microphone.
        val given = until { now().hasLeave }
        report("ms_until_leave_is_seen", given)
        assertNotNull("the server's leave reached the phone", given)

        val began = SystemClock.elapsedRealtime()
        assertEquals(Answer.Done(Unit), voice.openMicrophone())
        report("microphone_open_ms", SystemClock.elapsedRealtime() - began)
        assertTrue(now().microphoneOpen)
        val track = engine?.room?.localParticipant?.getTrackPublication(Track.Source.MICROPHONE)?.track as LocalAudioTrack
        track.setAudioBufferCallback(ToneIntoMicrophone(OWN_HZ))
        report("recording_while_open", until(SETTLE_MS) { recording() } != null)
        assertTrue("the phone's microphone is open", recording())
        report("microphone", "open")

        // The script hears this phone's pitch, reads how the phone is held, then takes the leave away.
        val taken = until(SPEAK_MS) { !now().hasLeave }
        report("leave_taken", taken != null)
        assertNotNull("the leave was taken", taken)
        val closed = until(SETTLE_MS) { !now().microphoneOpen }
        report("ms_from_leave_taken_to_microphone_closed", closed)
        assertNotNull("the microphone is said to be closed", closed)
        val letGo = until(LET_GO_MS) { !recording() }
        report("ms_until_the_phones_microphone_is_let_go", letGo)
        assertNotNull("the phone's microphone is let go, not only unsent", letGo)
        assertEquals(Answer.Refused(MicrophoneRefusal.NoLeave), voice.openMicrophone())
        assertTrue("still in the room, as a listener", held())
        delay(SETTLE_MS)
    }

    @Test
    fun aPersonTheServiceRemovesIsOutAndTheirOldPassIsNotTaken(): Unit = runBlocking {
        assertEquals(Answer.Done(Unit), voice.join(pass("pass")))
        // The script removes this person, with the server's revocation, as the service does at "play".
        val out = until(SPEAK_MS) { voice.state.value is VoiceState.Out }
        report("ms_until_removed_is_seen", out)
        assertEquals(VoiceState.Out(room, SentOut.Removed), voice.state.value)
        assertTrue("the sound stays held while a fresh pass may bring the person back", held())
        // The pass they held is refused from now on, and said as that.
        delay(REVOKED_AFTER_MS)
        val again = voice.join(pass("pass"))
        report("the_old_pass", again)
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), again)
        assertEquals(VoiceState.Left, voice.state.value)
        // A fresh one, which the script outside makes once the old is refused and leaves in this app's own folder,
        // brings them back in, as a listener.
        val handed = java.io.File(context.filesDir, "fresh-pass")
        assertNotNull("a fresh pass was handed over", until { handed.exists() && handed.length() > 0 })
        assertEquals(Answer.Done(Unit), voice.join(VoicePass(room, handed.readText().trim(), Moment(0))))
        assertFalse(now().hasLeave)
        report("back_in_with_a_fresh_pass", true)
    }

    @Test
    fun whatTheServerRefusesIsSaidAsWhatItIs(): Unit = runBlocking {
        // Signed with another secret: the server does not take it.
        val forged = voice.join(pass("forged"))
        report("a_pass_signed_by_another", forged)
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), forged)
        assertEquals(VoiceState.Left, voice.state.value)
        // A pass past its time.
        val old = voice.join(pass("old"))
        report("a_pass_past_its_time", old)
        assertEquals(Answer.Refused(JoinRefusal.PassNotTaken), old)
        // A good pass into a room nobody made.
        val nowhere = voice.join(pass("nowhere"))
        report("a_room_nobody_made", nowhere)
        assertEquals(Answer.Failed(Cause.Gone), nowhere)
        assertEquals(VoiceState.Failed(room, Cause.Gone), voice.state.value)
        assertFalse("nothing holds the sound of a room that was never entered", until(SETTLE_MS) { !held() } == null)
    }

    private companion object {
        const val RECITER_HZ = 400
        const val OWN_HZ = 1000
        const val WAIT_MS = 10_000L
        const val LISTEN_MS = 3000L
        const val SPEAK_MS = 30_000L
        const val SETTLE_MS = 1500L
        const val LET_GO_MS = 5000L
        const val REVOKED_AFTER_MS = 1500L
        const val POLL_MS = 10L
        const val HEARD_WITHIN_MS = 300L
        const val JOIN_BAR_MS = 3000L
    }
}
