package app.albayt.core.audio

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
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
        val sources = DefaultMediaSourceFactory(this, recitationExtractors())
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

/**
 * How the recitation's files are read:
 * - **The place of an ayah is exact.** The files are constant-bitrate MP3 without a seek header (checked on علي جابر's
 *   files): without the first two, seeking to an ayah's time lands seconds off.
 * - **What a file says of itself stays in it.** The files carry a photograph and words of their own, which Media3 would
 *   hand to the phone's player as if they were ours. That player shows the surah and the reciter's name, as the app
 *   gives them, and no picture (docs/specs/screens/listening.md, "Outside the app").
 */
internal fun recitationExtractors(): DefaultExtractorsFactory = DefaultExtractorsFactory()
    .setConstantBitrateSeekingEnabled(true)
    .setConstantBitrateSeekingAlwaysEnabled(true)
    .setMp3ExtractorFlags(Mp3Extractor.FLAG_DISABLE_ID3_METADATA)
