package app.albayt.core.voice

import android.media.AudioAttributes
import android.media.AudioManager
import io.livekit.android.AudioType
import io.livekit.android.events.DisconnectReason
import io.livekit.android.room.participant.AudioPresets
import io.livekit.android.room.participant.ParticipantPermission
import io.livekit.android.room.track.Track
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What LiveKit's library is told, held to what the trials fixed (ADR 0058; docs/research/voice-server.md, "The
 * owner's hour, 26 December 2026"). A setting that changes fails here before it reaches a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceSettingsTest {

    private val server = VoiceAddress.of("wss://voice.example.org")!!

    @Test
    fun a_voice_is_sent_as_music_is_at_the_highest_bitrate_for_one_channel_with_no_silence_detection() {
        val sending = VoiceSettings.sending
        assertEquals(AudioPresets.MUSIC_HIGH_QUALITY.maxBitrate, sending.audioBitrate)
        assertEquals(96_000, sending.audioBitrate, "the preset for one channel, not the one for two")
        assertFalse(sending.dtx, "a held note is not silence")
        assertTrue(sending.red, "redundancy on")
        assertFalse(sending.preconnect)
        assertEquals(sending, VoiceSettings.room().audioTrackPublishDefaults)
    }

    @Test
    fun the_librarys_own_cleaning_is_all_on_and_no_other_filter_is_given() {
        val cleaning = VoiceSettings.cleaning
        assertTrue(cleaning.echoCancellation)
        assertTrue(cleaning.noiseSuppression)
        assertTrue(cleaning.autoGainControl)
        assertTrue(cleaning.highPassFilter)
        assertTrue(cleaning.typingNoiseDetection)
        assertEquals(cleaning, VoiceSettings.room().audioTrackCaptureDefaults)
        // No processor of sound but the library's own, and no module of sound of ours.
        val audio = VoiceSettings.overrides().audioOptions!!
        assertNull(audio.audioProcessorOptions)
        assertNull(audio.audioDeviceModule)
        assertNull(audio.javaAudioDeviceModuleCustomizer)
    }

    @Test
    fun the_sound_takes_the_medias_path_not_the_calls() {
        val audio = VoiceSettings.overrides().audioOptions!!
        val path = assertIs<AudioType.MediaAudioType>(audio.audioOutputType)
        assertEquals(AudioManager.MODE_NORMAL, path.audioMode)
        assertEquals(AudioAttributes.USAGE_MEDIA, path.audioAttributes.usage)
        assertEquals(AudioManager.STREAM_MUSIC, path.audioStreamType)
        // The library's own handling of the phone's sound, as in the trials.
        assertNull(audio.audioHandler)
    }

    @Test
    fun the_phones_microphone_is_held_only_while_it_is_sent() {
        assertTrue(VoiceSettings.overrides().audioOptions!!.disableAudioPrewarming)
    }

    @Test
    fun nothing_else_of_the_library_is_replaced_and_nothing_but_sound_is_set() {
        val overrides = VoiceSettings.overrides()
        assertNull(overrides.okHttpClient)
        assertNull(overrides.videoEncoderFactory)
        assertNull(overrides.videoDecoderFactory)
        assertNull(overrides.eglBase)
        assertNull(overrides.peerConnectionFactoryOptions)
        val room = VoiceSettings.room()
        assertNull(room.videoTrackCaptureDefaults)
        assertNull(room.videoTrackPublishDefaults)
        assertNull(room.screenShareTrackCaptureDefaults)
        assertNull(room.screenShareTrackPublishDefaults)
        assertNull(room.e2eeOptions)
    }

    @Test
    fun a_phone_enters_to_listen_and_sends_nothing_by_itself() {
        val entering = VoiceSettings.entering(server)
        assertTrue(entering.autoSubscribe)
        assertFalse(entering.audio, "a listener only plays: the microphone opens when its person opens it")
        assertFalse(entering.video)
        assertFalse(entering.singlePeerConnection, "hearing hangs on nothing this phone sends or offers")
    }

    @Test
    fun the_phone_asks_no_address_server_but_the_voice_server_itself_and_never_googles() {
        val entering = VoiceSettings.entering(server)
        val named = entering.rtcConfig!!.iceServers.flatMap { it.urls }
        // The library reads the server's list, and Google's when the server names none, whenever the app's own
        // list is empty (RTCEngine.makeRTCConfig, 2.32.0). So the app's list is never empty, and names itself.
        assertEquals(listOf("stun:voice.example.org:443"), named)
        assertTrue(named.none { "google" in it || "twilio" in it })
        assertTrue(entering.rtcConfig!!.iceServers.all { it.username.isEmpty() && it.password.isEmpty() })
        // Nothing is merged into it from a second list.
        assertNull(entering.iceServers)

        val onTheWifi = VoiceSettings.entering(VoiceAddress.of("ws://10.0.2.2:7880")!!)
        assertEquals(listOf("stun:10.0.2.2:7880"), onTheWifi.rtcConfig!!.iceServers.flatMap { it.urls })
    }

    @Test
    fun leave_to_send_the_microphone_is_read_as_the_library_reads_it() {
        fun permission(canPublish: Boolean, sources: List<Track.Source>) = ParticipantPermission(
            canPublish = canPublish,
            canSubscribe = true,
            canPublishData = false,
            hidden = false,
            recorder = false,
            canPublishSources = sources,
            canUpdateMetadata = false,
            canSubscribeMetrics = false,
        )
        assertFalse(LiveKitEngine.maySend(null))
        // A listener's pass says outright that it may not publish.
        assertFalse(LiveKitEngine.maySend(permission(false, emptyList())))
        assertFalse(LiveKitEngine.maySend(permission(false, listOf(Track.Source.MICROPHONE))))
        // The reciter's pass names the microphone and nothing else.
        assertTrue(LiveKitEngine.maySend(permission(true, listOf(Track.Source.MICROPHONE))))
        assertTrue(LiveKitEngine.maySend(permission(true, emptyList())))
        assertFalse(LiveKitEngine.maySend(permission(true, listOf(Track.Source.CAMERA))))
    }

    @Test
    fun a_joining_the_server_refused_is_read_by_its_status_and_never_by_its_words() {
        assertEquals(NotJoined.PassRefused, LiveKitEngine.notJoined(401))
        assertEquals(NotJoined.PassRefused, LiveKitEngine.notJoined(403))
        assertEquals(NotJoined.NoSuchRoom, LiveKitEngine.notJoined(404))
        assertEquals(NotJoined.Unreachable, LiveKitEngine.notJoined(null))
        assertEquals(NotJoined.Unreachable, LiveKitEngine.notJoined(503))
        assertEquals(NotJoined.Unknown, LiveKitEngine.notJoined(400))
    }

    @Test
    fun every_way_the_library_says_a_room_ended_has_its_meaning() {
        val meaning = DisconnectReason.entries.associateWith(LiveKitEngine::roomEnd)
        assertEquals(RoomEnd.ByUs, meaning[DisconnectReason.CLIENT_INITIATED])
        assertEquals(RoomEnd.Removed, meaning[DisconnectReason.PARTICIPANT_REMOVED])
        assertEquals(RoomEnd.RoomClosed, meaning[DisconnectReason.ROOM_DELETED])
        assertEquals(RoomEnd.RoomClosed, meaning[DisconnectReason.ROOM_CLOSED])
        assertEquals(RoomEnd.Elsewhere, meaning[DisconnectReason.DUPLICATE_IDENTITY])
        assertEquals(RoomEnd.ServerStopped, meaning[DisconnectReason.SERVER_SHUTDOWN])
        val lost = meaning.filterValues { it == RoomEnd.Lost }.keys
        assertEquals(10, lost.size, "$lost")
        assertEquals(16, meaning.size)
    }
}
