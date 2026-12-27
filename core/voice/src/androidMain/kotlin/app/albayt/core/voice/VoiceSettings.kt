package app.albayt.core.voice

import io.livekit.android.AudioOptions
import io.livekit.android.AudioType
import io.livekit.android.ConnectOptions
import io.livekit.android.LiveKitOverrides
import io.livekit.android.RoomOptions
import io.livekit.android.room.participant.AudioPresets
import io.livekit.android.room.participant.AudioTrackPublishDefaults
import io.livekit.android.room.track.LocalAudioTrackOptions
import livekit.org.webrtc.PeerConnection

/**
 * What LiveKit's library is told, and nothing else is: the settings the trials fixed (ADR 0058;
 * docs/research/voice-server.md, "The owner's hour"). Each is read by a test, so that none changes by itself.
 */
internal object VoiceSettings {

    /**
     * A person's voice is sent as music is, not as a telephone's speech: the library's highest bitrate for one
     * channel, no silence detection (a held note is not silence), and redundancy on. With the library's defaults
     * the owner's voice arrived "clear but bad quality ... it feels like old".
     */
    val sending = AudioTrackPublishDefaults(
        audioBitrate = AudioPresets.MUSIC_HIGH_QUALITY.maxBitrate,
        dtx = false,
        red = true,
    )

    /**
     * The library's own cleaning of a person's voice, all of it: echo cancelling, noise suppression, automatic
     * gain and the high-pass filter. The owner chose to ship with it and improve later; no other filter is here.
     */
    val cleaning = LocalAudioTrackOptions(
        noiseSuppression = true,
        echoCancellation = true,
        autoGainControl = true,
        highPassFilter = true,
        typingNoiseDetection = true,
    )

    fun room() = RoomOptions(audioTrackCaptureDefaults = cleaning, audioTrackPublishDefaults = sending)

    /**
     * The media's sound path, not the call's: the call's narrows and quiets the sound on many phones. And the
     * phone's microphone is held only while it is sent: the library would otherwise start it early and keep it
     * after, so a closed microphone would still be the phone's to show as in use.
     */
    fun overrides() = LiveKitOverrides(
        audioOptions = AudioOptions(
            audioOutputType = AudioType.MediaAudioType(),
            disableAudioPrewarming = true,
        ),
    )

    /**
     * How a room is entered. The phone listens to whatever the server lets through, and sends nothing by itself.
     *
     * **The phone asks nobody but the voice server for a way through.** WebRTC can ask "address servers" (STUN)
     * what the phone's address looks like from outside; LiveKit's server, left alone, names Twilio's and Google's
     * for that, and the library uses Google's when a server names none
     * (`RTCEngine.makeRTCConfig`, 2.32.0). The library takes the server's list, or Google's, whenever the app's own
     * is **empty**, so an empty list stops nothing. The app's list therefore holds one entry, the voice server
     * itself, and with a list of the app's the library reads no other. A phone reaches the voice server directly
     * and needs no such answer; whether one comes from there changes nothing.
     */
    fun entering(address: VoiceAddress) = ConnectOptions(
        autoSubscribe = true,
        rtcConfig = PeerConnection.RTCConfiguration(listOf(itself(address))),
        audio = false,
        video = false,
        // One connection to hear by and one to speak by. On a single one for both, the library's own default, an offer
        // the phone makes as it joins was sometimes never answered: it heard nobody and nobody heard it (2.32.0).
        singlePeerConnection = false,
    )

    private fun itself(address: VoiceAddress): PeerConnection.IceServer =
        PeerConnection.IceServer.builder("stun:${address.host}:${address.port}").createIceServer()
}
