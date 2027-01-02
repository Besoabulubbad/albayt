package app.albayt.core.designsystem.clip

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

@Composable
actual fun Film(path: String, playing: Boolean, onEnd: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val ended by rememberUpdatedState(onEnd)
    var seen by remember(path) { mutableStateOf(false) }
    val film = remember(path) { FilmPlayer(context, path, onSeen = { seen = true }, onEnd = { ended() }) }
    DisposableEffect(film) { onDispose(film::release) }
    LaunchedEffect(film, playing) { if (playing) film.play() else film.pause() }
    AndroidView(
        factory = { TextureView(it).apply { surfaceTextureListener = film } },
        // A view with no picture yet is black: what is under it is the clip's own.
        modifier = modifier.alpha(if (seen) 1f else 0f),
    )
}

/** One film in one [TextureView], with the phone's own player. It asks for the phone's sound, and gives way to it. */
private class FilmPlayer(
    context: Context,
    path: String,
    private val onSeen: () -> Unit,
    private val onEnd: () -> Unit,
) : TextureView.SurfaceTextureListener {
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sound = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(sound)
        .setOnAudioFocusChangeListener { change -> if (change < 0) end() }
        .build()
    private var ready = false
    private var wanted = false
    private var surface: Surface? = null
    private val player: MediaPlayer? = runCatching {
        MediaPlayer().apply {
            setAudioAttributes(sound)
            setDataSource(path)
            setOnPreparedListener {
                ready = true
                go()
            }
            setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) onSeen()
                false
            }
            setOnCompletionListener { end() }
            setOnErrorListener { _, _, _ ->
                end()
                true
            }
            prepareAsync()
        }
    }.getOrNull()

    fun play() {
        wanted = true
        val heard = player != null && manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (heard) go() else end()
    }

    fun pause() {
        if (!wanted) return
        wanted = false
        if (ready) player?.pause()
        manager.abandonAudioFocusRequest(focus)
    }

    /** It plays once it is wanted, is read, and has a place to be seen in. */
    private fun go() {
        if (wanted && ready && surface != null) player?.start()
    }

    private fun end() {
        pause()
        onEnd()
    }

    fun release() {
        pause()
        ready = false
        player?.release()
        surface?.release()
        surface = null
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        surface = Surface(texture).also { player?.setSurface(it) }
        go()
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        if (surface != null) player?.setSurface(null)
        surface?.release()
        surface = null
        return true
    }
}
