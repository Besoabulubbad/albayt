package app.albayt.tooling.voiceclient

import android.content.Context
import android.os.SystemClock
import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKit
import io.livekit.android.LiveKitOverrides
import io.livekit.android.RoomOptions
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.room.Room
import io.livekit.android.room.participant.AudioPresets
import io.livekit.android.room.participant.AudioTrackPublishDefaults
import io.livekit.android.room.track.LocalAudioTrack
import io.livekit.android.room.track.LocalAudioTrackOptions
import io.livekit.android.room.track.RemoteAudioTrack
import io.livekit.android.room.track.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import livekit.org.webrtc.PeerConnection
import java.util.concurrent.ConcurrentHashMap

/**
 * One phone in one room of the voice server: it joins with a pass, hears whoever the server lets through, and opens
 * its microphone when it is asked to. It decides nothing about who may speak: it asks, and the server answers.
 *
 * The pass is never logged. [speaker] chooses how Android is told to treat the sound: as a call, for a person who
 * speaks, or as media, for a person who only listens (LiveKit's own two presets).
 */
/**
 * [cleaning] is how much of the library's own cleaning a person's voice is given, for the owner's hour to compare by
 * ear: 0 none (the microphone as it is: every keystroke and the room's echo with it), 1 the echo and the low rumble
 * taken out, 2 also noise taken out and the loudness evened.
 */
class VoiceClient(context: Context, speaker: Boolean, recitation: Boolean = false, cleaning: Int = 0) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val ears = ConcurrentHashMap<String, Ear>()
    private var events: Job? = null

    /** What happened, in order, for whoever reads the trial: no pass, no address of a person. */
    val log = java.util.concurrent.CopyOnWriteArrayList<String>()

    val room: Room = LiveKit.create(
        appContext = context.applicationContext,
        // A tone is not speech: the filters that clean a voice would thin it. A reciter's settings are not tried here.
        options = RoomOptions(
            audioTrackCaptureDefaults = LocalAudioTrackOptions(
                noiseSuppression = cleaning >= 2,
                echoCancellation = cleaning >= 1,
                autoGainControl = cleaning >= 2,
                highPassFilter = cleaning >= 1,
                typingNoiseDetection = cleaning >= 2,
            ),
            // A recitation is sent as music is, not as a telephone's speech: the library's highest preset for one
            // channel, with no silence detection (a held note is not silence). Found in the owner's hour, 26 December
            // 2026: with the defaults his voice reached the Mac "clear but bad quality ... it feels like old".
            audioTrackPublishDefaults = if (recitation) {
                AudioTrackPublishDefaults(
                    audioBitrate = AudioPresets.MUSIC_HIGH_QUALITY.maxBitrate,
                    dtx = false,
                    red = true,
                )
            } else {
                AudioTrackPublishDefaults()
            },
        ),
        overrides = LiveKitOverrides(
            audioOptions = AudioOptions(
                // The call's path narrows and quiets the sound on many phones; a recitation takes the media's.
                audioOutputType = if (speaker && !recitation) AudioType.CallAudioType() else AudioType.MediaAudioType(),
            ),
        ),
    )

    /**
     * Joins, and says how long it took in milliseconds. The phone is told to ask no server but the voice server
     * itself for a way through: no list of its own, so none of Google's (the library's default when it is given none).
     */
    suspend fun join(url: String, pass: String): Long {
        events = scope.launch { room.events.collect { onEvent(it) } }
        val began = SystemClock.elapsedRealtime()
        room.connect(
            url = url,
            token = pass,
            options = ConnectOptions(
                autoSubscribe = true,
                rtcConfig = PeerConnection.RTCConfiguration(emptyList()),
            ),
        )
        return SystemClock.elapsedRealtime() - began
    }

    private fun onEvent(event: RoomEvent) {
        when (event) {
            is RoomEvent.TrackSubscribed -> {
                val track = event.track
                if (track is RemoteAudioTrack) {
                    val who = event.participant.identity?.value.orEmpty()
                    track.addSink(ears.getOrPut(who) { Ear() })
                    log += "subscribed to $who"
                }
            }
            is RoomEvent.TrackUnpublished -> log += "unpublished by ${event.participant.identity?.value}"
            is RoomEvent.ParticipantPermissionsChanged ->
                log += "leave to speak: ${event.newPermissions?.canPublish}"
            is RoomEvent.Disconnected -> log += "disconnected: ${event.reason}"
            is RoomEvent.Reconnecting -> log += "reconnecting"
            is RoomEvent.Reconnected -> log += "reconnected"
            is RoomEvent.RecordingStatusChanged -> log += "the room says it is recorded: ${room.isRecording}"
            else -> Unit
        }
    }

    /** Whether the server, as this phone was told, lets it publish. */
    fun hasLeave(): Boolean = room.localParticipant.permissions?.canPublish == true

    /** Waits until the server gives this phone leave to speak; false when it did not within [withinMs]. */
    suspend fun leaveGiven(withinMs: Long): Boolean = withTimeoutOrNull(withinMs) {
        while (!hasLeave()) delay(POLL_MS)
        true
    } ?: false

    /**
     * Opens the microphone, with a tone added to it. Null when the server took the track; otherwise why it did not.
     * LiveKit's library checks the phone's leave before it asks the server, so a phone without leave is stopped
     * here by the library; what the server itself answers to a client that asks anyway is tried from outside
     * (tooling/voice-trial/voice.test.ts).
     */
    suspend fun openMicrophone(toneHz: Int): String? = try {
        val opened = room.localParticipant.setMicrophoneEnabled(true)
        val track = room.localParticipant.getTrackPublication(Track.Source.MICROPHONE)?.track as? LocalAudioTrack
        // A pitch below zero asks for the microphone alone: a person's own voice, for the owner's hour.
        if (toneHz > 0) track?.setAudioBufferCallback(ToneIntoMicrophone(toneHz))
        if (opened && track != null) null else "not opened: the library gave no track"
    } catch (refused: io.livekit.android.room.track.TrackException.PublishException) {
        refused.message ?: "refused"
    }

    suspend fun closeMicrophone() {
        room.localParticipant.setMicrophoneEnabled(false)
    }

    /** For each person heard, the pitches and how many blocks of sound held each. */
    fun heard(): Map<String, Map<Int, Int>> = ears.mapValues { it.value.heard() }.filterValues { it.isNotEmpty() }

    /** Whether any person's sound holds this pitch right now. */
    fun hearsNow(hz: Int, withinMs: Long = HEARD_WITHIN_MS): Boolean = ears.values.any { it.hearsNow(hz, withinMs) }

    /** Waits for a pitch to be heard; the milliseconds it took, or null when it never came. */
    suspend fun waitToHear(hz: Int, withinMs: Long): Long? {
        val began = SystemClock.elapsedRealtime()
        return withTimeoutOrNull(withinMs) {
            while (!hearsNow(hz)) delay(POLL_MS)
            SystemClock.elapsedRealtime() - began
        }
    }

    fun leave() {
        room.disconnect()
        room.release()
        events?.cancel()
        scope.cancel()
    }

    private companion object {
        const val POLL_MS = 10L
        const val HEARD_WITHIN_MS = 300L
    }
}
