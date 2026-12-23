package app.albayt.core.audio

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.work.WorkerFactory
import app.albayt.core.audio.download.AndroidRecitationScheduler
import app.albayt.core.audio.download.AndroidRecitationStorage
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationStorage
import app.albayt.core.audio.download.RecitationWorkerFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Plays through a [MediaController] connected to [PlaybackService], so the recitation keeps playing with the screen
 * off or the app in the background, with media controls on the lock screen and in the notification (ADR 0024).
 * Media3 is used on the main thread.
 */
internal class Media3Engine(private val context: Context) : AudioEngine {

    private var controller: MediaController? = null

    private suspend fun controller(): MediaController = controller ?: connect().also { controller = it }

    private suspend fun connect(): MediaController = suspendCancellableCoroutine { continuation ->
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { continuation.resume(it) }
                    .onFailure { continuation.resumeWithException(it) }
            },
            ContextCompat.getMainExecutor(context),
        )
        continuation.invokeOnCancellation { future.cancel(true) }
    }

    override suspend fun load(url: String, title: String) = onMain {
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(context.getString(R.string.recitation_reciter))
                    .build(),
            )
            .build()
        val player = controller()
        player.setMediaItem(item)
        player.prepare()
        // A seek sent while the file is still opening is lost (the files begin with a large cover image): wait until
        // it is ready and seekable.
        var waited = 0L
        fun open() = player.playbackState == Player.STATE_READY && player.isCurrentMediaItemSeekable
        while (waited < OPEN_MAX_MS && !open()) {
            delay(OPEN_POLL_MS)
            waited += OPEN_POLL_MS
        }
    }

    override suspend fun play() = onMain { controller().play() }

    override suspend fun pause() = onMain { controller().pause() }

    override suspend fun seekTo(ms: Long) = onMain { controller().seekTo(ms) }

    override suspend fun setSpeed(speed: Float) = onMain { controller().setPlaybackSpeed(speed) }

    override suspend fun position(): EnginePosition = onMain {
        val player = controller()
        EnginePosition(
            ms = player.currentPosition,
            // The wish to play: true while buffering after a seek, so the controls do not flicker to "paused".
            playing = player.playWhenReady,
            ended = player.playbackState == Player.STATE_ENDED,
            // Media3's own word for "playing is wished and the data is not here yet".
            waiting = player.playWhenReady && player.playbackState == Player.STATE_BUFFERING,
        )
    }

    override suspend fun stop() = onMain { controller?.stop() ?: Unit }

    private suspend fun <T> onMain(block: suspend () -> T): T = withContext(Dispatchers.Main) { block() }

    private companion object {
        const val OPEN_MAX_MS = 20_000L
        const val OPEN_POLL_MS = 50L
    }
}

internal actual val audioEngineModule: Module = module {
    single<AudioEngine> { Media3Engine(get()) }
    single<RecitationStorage> { AndroidRecitationStorage(get()) }
    single<RecitationDownloadScheduler> { AndroidRecitationScheduler(get(), get()) }
    single { RecitationWorkerFactory(get(), get()) } bind WorkerFactory::class
}
