package app.albayt.core.audio

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.work.WorkerFactory
import app.albayt.core.audio.download.AndroidRecitationScheduler
import app.albayt.core.audio.download.AndroidRecitationStorage
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationStorage
import app.albayt.core.audio.download.RecitationWorkerFactory
import app.albayt.core.localization.inAppLanguage
import app.albayt.core.model.Reciter
import app.albayt.core.model.SoundFailure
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
 *
 * **What it says of itself** ([position]), in Media3's own words (`Player`, 1.11):
 *
 * | | `playWhenReady` | state | `isPlaying` | what is said |
 * |---|---|---|---|---|
 * | sound is heard | true | ready | true | playing, sounding |
 * | fetching, to play | true | buffering | false | playing, waiting |
 * | paused, by the person or by Media3 | false | any | false | not playing |
 * | silenced for a time (a call) | true | ready | false | playing, not sounding |
 * | gave up on the file | true | idle, with `playerError` | false | playing, failed, and why ([whyOf]) |
 *
 * - `isPlaying` is true only when the state is ready, the wish is to play and playback is not suppressed. A call, or
 *   another app that takes the sound for a time, suppresses it and leaves `playWhenReady` true: Media3 plays on by
 *   itself when the sound is given back. An app that takes the sound for good makes Media3 set `playWhenReady`
 *   false, which is a pause; so does a headset pulled out ([PlaybackService]).
 * - An error leaves the player idle with the wish kept; `playerError` can be read until a file is prepared again.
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

    override suspend fun load(url: String, title: String, reciter: Reciter) = onMain {
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(context.inAppLanguage().getString(reciter.nameRes))
                    .build(),
            )
            .build()
        val player = controller()
        // A play pressed outside the app while the player was empty left the wish to play behind it. It was not this
        // file's: the file starts when it is asked to, at the place it is brought to first.
        if (player.mediaItemCount == 0) player.pause()
        player.setMediaItem(item)
        player.prepare()
        player.awaitOpen()
    }

    override suspend fun play() = onMain { controller().play() }

    override suspend fun pause() = onMain { controller().pause() }

    override suspend fun seekTo(ms: Long) = onMain { controller().seekTo(ms) }

    override suspend fun setSpeed(speed: Float) = onMain { controller().setPlaybackSpeed(speed) }

    override suspend fun position(): EnginePosition = onMain { controller().enginePosition() }

    override suspend fun stop() = onMain { controller?.empty() ?: Unit }

    private suspend fun <T> onMain(block: suspend () -> T): T = withContext(Dispatchers.Main) { block() }
}

/**
 * Waits until this player's file is open: ready, and one that can be moved in. A seek sent while the file is still
 * opening is lost (the files begin with a large cover image), and the player would take the file's start for the
 * recitation's place.
 *
 * - **While Media3 says it is fetching the file** (buffering) it is waited for, however long that takes. The wait
 *   once ended after twenty seconds whatever the player said: on a very slow connection the file was still on its
 *   way, the seek that followed was lost, and the page went to the surah's first ayah (found on an emulator with
 *   its connection slowed, 31 December 2026). Whoever waits is shown that the sound is being fetched, and anything
 *   they press ends the wait.
 * - **Once Media3 has given up on the file** it is not waited for: the player is told it failed at its next look.
 * - **In any other state** nothing says the file is on its way, and the wait is [OPEN_MAX_MS] at most, as it was: a
 *   file that is ready and cannot be moved in is played as it is.
 */
internal suspend fun Player.awaitOpen() {
    fun open() = playbackState == Player.STATE_READY && isCurrentMediaItemSeekable
    var notFetching = 0L
    while (notFetching < OPEN_MAX_MS && !open() && playerError == null) {
        delay(OPEN_POLL_MS)
        if (playbackState != Player.STATE_BUFFERING) notFetching += OPEN_POLL_MS
    }
}

private const val OPEN_MAX_MS = 20_000L
private const val OPEN_POLL_MS = 50L

/** What a Media3 player says of itself, in the app's words: the table on [Media3Engine]. */
internal fun Player.enginePosition() = EnginePosition(
    ms = currentPosition,
    // The wish to play: true while buffering after a seek, so the controls do not flicker to "paused". Media3 keeps
    // it through a call's silence and after an error, so it is never what is counted as listening.
    playing = playWhenReady,
    // Media3's own word that its place is moving on: ready, wished, and not suppressed by the phone.
    sounding = isPlaying,
    ended = playbackState == Player.STATE_ENDED,
    // Media3's own word for "playing is wished and the data is not here yet".
    waiting = playWhenReady && playbackState == Player.STATE_BUFFERING,
    // An error leaves Media3 idle, with the error to be read until a file is prepared again.
    failed = playerError != null,
    why = playerError?.let(::whyOf),
)

/**
 * Why Media3 gave up, from its own code for it (`PlaybackException.errorCode`, 1.11), in the app's words. Null for a
 * code that says nothing the person could be told: the player then says that it does not know.
 *
 * - A connection that could not be made, or that timed out: the connection. Whether it was ever there is the
 *   player's to know, not Media3's.
 * - A host that answered with an error: the service. Its answer's number does not cross from the playback service to
 *   the app, so it is not given.
 * - A file that is not there, that cannot be read as sound, or that the phone cannot decode: the file.
 */
internal fun whyOf(error: PlaybackException): SoundFailure? = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    -> SoundFailure.ConnectionLost
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> SoundFailure.Service()
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> SoundFailure.File
    else -> null
}

/**
 * Stops and holds nothing any more. Media3's `stop` alone keeps the file it had, and a headset's button, or any
 * "play" from outside the app, prepares it and plays it on: a recitation nobody follows, over the live or the radio
 * that took its place (seen on the emulator with a live, 27 December 2026). An empty player has nothing to play.
 */
internal fun Player.empty() {
    stop()
    clearMediaItems()
}

internal actual val audioEngineModule: Module = module {
    single<AudioEngine> { Media3Engine(get()) }
    single<RecitationStorage> { AndroidRecitationStorage(get()) }
    single<RecitationDownloadScheduler> { AndroidRecitationScheduler(get(), get()) }
    single { RecitationWorkerFactory(get(), get()) } bind WorkerFactory::class
}

/** The reciter's name, as the lock screen and the notification say it. */
private val Reciter.nameRes: Int
    get() = when (this) {
        Reciter.AliJaber -> R.string.reciter_ali_jaber
        Reciter.MuhammadAyyub -> R.string.reciter_muhammad_ayyub
        Reciter.MahmoudHusary -> R.string.reciter_mahmoud_husary
        Reciter.SaadGhamdi -> R.string.reciter_saad_ghamdi
    }
