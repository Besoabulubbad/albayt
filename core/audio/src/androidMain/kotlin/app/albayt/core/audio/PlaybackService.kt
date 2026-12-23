package app.albayt.core.audio

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.albayt.core.audio.speed.RecitationRenderersFactory

/**
 * Holds the recitation's player in a media session (ADR 0024): playback continues in the background, and the system
 * shows the media notification and lock-screen controls. Speech attributes, and it pauses when headphones are pulled.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        // The recitation files are constant-bitrate MP3 without a seek header (checked on علي جابر's files): without
        // this, seeking to an ayah's time lands seconds off. With a constant bitrate the position is exact.
        val extractors = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
        val sources = DefaultMediaSourceFactory(this, extractors)
        val player = ExoPlayer.Builder(this, RecitationRenderersFactory(this), sources)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        session = MediaSession.Builder(this, player).build()
        // The media notification carries the app's mark (design v10 N1).
        notificationLook()?.let { look ->
            setMediaNotificationProvider(
                DefaultMediaNotificationProvider.Builder(this).build().apply { setSmallIcon(look.smallIcon) },
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Swiping the app away stops a paused or finished recitation; a playing one carries on. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
