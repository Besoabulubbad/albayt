package app.albayt.tooling.voiceclient

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CopyOnWriteArrayList

/**
 * The trial on a phone or an emulator (docs/research/voice-server.md). It is run by `tooling/voice-trial/emulator.ts`,
 * which makes the room, stands a reciter in it who sends the reciter's pitch, and hands this test its address and a
 * listener's pass. Each number is reported as it is measured; what is asserted is what must hold on any device.
 */
@RunWith(AndroidJUnit4::class)
class VoiceTrialTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val asked: Bundle = InstrumentationRegistry.getArguments()
    private val url: String = requireNotNull(asked.getString("url")) { "run it through tooling/voice-trial/emulator.ts" }
    private val pass: String = requireNotNull(asked.getString("pass"))
    private var client: VoiceClient? = null

    private fun report(what: String, value: Any?) {
        instrumentation.sendStatus(0, Bundle().apply { putString("trial", "$what=$value") })
    }

    @After
    fun leave() {
        client?.leave()
    }

    @Test
    fun a_listener_joins_hears_the_reciter_and_may_not_speak(): Unit = runBlocking {
        val voice = VoiceClient(context, speaker = false).also { client = it }
        val joined = voice.join(url, pass)
        report("join_ms", joined)
        val heardAfter = voice.waitToHear(RECITER_HZ, WAIT_MS)
        report("first_sound_ms_after_join", heardAfter)
        assertNotNull("the reciter's pitch is in the sound this phone decoded", heardAfter)
        delay(LISTEN_MS)
        report("heard", voice.heard().values.toList())
        assertEquals("one person is heard", 1, voice.heard().size)
        assertEquals("at the reciter's pitch alone", setOf(RECITER_HZ), voice.heard().values.single().keys)
        assertTrue("joining takes under three seconds", joined < JOIN_BAR_MS)
        // With a listener's pass the microphone does not open.
        assertEquals(false, voice.hasLeave())
        val refused = voice.openMicrophone(OWN_HZ)
        report("microphone_without_leave", refused)
        assertNotNull(refused)
        report("room_says_recorded", voice.room.isRecording)
    }

    @Test
    fun a_person_given_the_microphone_is_heard_until_the_leave_is_taken(): Unit = runBlocking {
        val voice = VoiceClient(context, speaker = true).also { client = it }
        report("join_ms", voice.join(url, pass))
        // The script outside sees this phone in the room and asks the server to give it the microphone.
        assertTrue("the server gave leave", voice.leaveGiven(WAIT_MS))
        assertNull("the microphone opens", voice.openMicrophone(OWN_HZ))
        report("microphone", "open")
        // The script listens for this phone's pitch, then takes the leave away; the phone is told.
        val began = System.currentTimeMillis()
        while (voice.hasLeave() && System.currentTimeMillis() - began < SPEAK_MS) delay(POLL_MS)
        report("leave_taken", !voice.hasLeave())
        delay(SETTLE_MS)
        report("log", voice.log.joinToString("; "))
    }

    @Test
    fun the_room_takes_the_sound_from_another_player_and_does_not_give_way_by_itself(): Unit = runBlocking {
        val audio = context.getSystemService(AudioManager::class.java)
        // Another player of this phone, as the radio would be: media, with the sound for itself.
        val radioHeard = CopyOnWriteArrayList<Int>()
        val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        val radio = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(media)
            .setOnAudioFocusChangeListener { radioHeard += it }
            .build()
        assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, audio.requestAudioFocus(radio))

        val voice = VoiceClient(context, speaker = false).also { client = it }
        val roomHeard = CopyOnWriteArrayList<Int>()
        voice.room.audioSwitchHandler?.registerOnAudioFocusChangeListener { roomHeard += it }
        voice.join(url, pass)
        assertNotNull(voice.waitToHear(RECITER_HZ, WAIT_MS))
        delay(SETTLE_MS)
        report("radio_told_when_the_room_began", radioHeard.toList())

        // The radio takes the sound back, as when a person presses play on it.
        val again = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(media)
            .setOnAudioFocusChangeListener { radioHeard += it }
            .build()
        assertEquals(AudioManager.AUDIOFOCUS_REQUEST_GRANTED, audio.requestAudioFocus(again))
        delay(LISTEN_MS)
        report("room_told_when_the_radio_began", roomHeard.toList())
        report("room_still_heard_after_losing_the_sound", voice.hearsNow(RECITER_HZ))
        audio.abandonAudioFocusRequest(again)
        audio.abandonAudioFocusRequest(radio)
    }

    private companion object {
        const val RECITER_HZ = 400
        const val OWN_HZ = 1000
        const val WAIT_MS = 10_000L
        const val LISTEN_MS = 3000L
        const val SPEAK_MS = 20_000L
        const val SETTLE_MS = 1000L
        const val POLL_MS = 20L
        const val JOIN_BAR_MS = 3000L
    }
}
