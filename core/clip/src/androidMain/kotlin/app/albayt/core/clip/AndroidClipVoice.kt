package app.albayt.core.clip

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * The clip's sound through a player of its own, which lives no longer than the page it is set up on. It is not the
 * recitation's: there is nothing to control from outside a page where a clip is being tried. It gives way to a call
 * and to another app's sound, and stops when a headset is pulled out.
 */
@OptIn(UnstableApi::class)
internal class AndroidClipVoice(private val context: Context) : ClipVoice {
    private val asked = MutableStateFlow(false)
    private var player: ExoPlayer? = null
    private var held: ClipPiece? = null

    override val playing: StateFlow<Boolean> = asked.asStateFlow()

    override fun positionMs(): Long = player?.currentPosition ?: 0

    override fun play(piece: ClipPiece, fromMs: Long) {
        val player = player ?: made().also { player = it }
        if (piece != held) {
            val clip = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(piece.startMs)
                .setEndPositionMs(piece.startMs + piece.lengthMs)
                .build()
            val item = MediaItem.Builder().setUri(Uri.fromFile(File(piece.path))).setClippingConfiguration(clip).build()
            player.setMediaItem(item)
            player.prepare()
            held = piece
        }
        player.seekTo(fromMs)
        player.play()
    }

    override fun pause() {
        player?.pause()
    }

    override fun release() {
        player?.release()
        player = null
        held = null
        asked.value = false
    }

    private fun made(): ExoPlayer {
        // The files have no table of places: a place is found by the rate, which is one from start to end.
        val extractors = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setConstantBitrateSeekingAlwaysEnabled(true)
        return ExoPlayer.Builder(context, DefaultMediaSourceFactory(context, extractors)).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    asked.value = player.playWhenReady && player.playbackState != Player.STATE_ENDED &&
                        player.playerError == null
                }
            })
        }
    }
}
