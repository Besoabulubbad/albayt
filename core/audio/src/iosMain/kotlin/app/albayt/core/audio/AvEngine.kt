package app.albayt.core.audio

import app.albayt.core.audio.download.IosRecitationScheduler
import app.albayt.core.audio.download.IosRecitationStorage
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationStorage
import app.albayt.core.model.Reciter
import app.albayt.core.model.SoundFailure
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.coroutines.delay
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVAudioTimePitchAlgorithmSpectral
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerTimeControlStatusPlaying
import platform.AVFoundation.AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
import platform.AVFoundation.audioTimePitchAlgorithm
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.error
import platform.AVFoundation.pause
import platform.AVFoundation.playImmediatelyAtRate
import platform.AVFoundation.rate
import platform.AVFoundation.seekToTime
import platform.AVFoundation.status
import platform.AVFoundation.timeControlStatus
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.kCMTimeZero
import platform.Foundation.NSError
import platform.Foundation.NSURL
import platform.Foundation.NSURLErrorDomain

/**
 * Plays with AVPlayer under the playback audio session (iOS is built, not distributed: ADR 0010; lock-screen controls
 * come with distribution).
 *
 * **What it says of itself** ([position]), in AVPlayer's own words:
 *
 * | | `rate` | `timeControlStatus` | the item's `status` | what is said |
 * |---|---|---|---|---|
 * | sound is heard | above 0 | playing | ready | playing, sounding |
 * | fetching, to play | above 0 | waiting to play | ready or unknown | playing, waiting |
 * | paused, by the person | 0 | paused | ready | not playing |
 * | silenced by a call or another app | 0 | paused | ready | not playing |
 * | gave up on the file | as AVPlayer leaves it | paused | failed | failed, not sounding, and why ([whyOf]) |
 *
 * - `timeControlStatus` playing is AVPlayer's word that it "is currently playing media"; only then is sound said.
 * - AVPlayer "automatically pauses playback in response to interruption events" (Apple, "Handling audio
 *   interruptions"), so a call ends the wish here, where Media3 keeps it. The app itself does nothing when the
 *   interruption is over; if AVPlayer plays on by itself then, this says so and the player follows it, and if it
 *   does not, the recitation stands paused until the person plays on. Which of the two an iPhone does is not known
 *   here.
 * - Compiled, and not yet heard on an iPhone (ADR 0010).
 */
@OptIn(ExperimentalForeignApi::class)
internal class AvEngine : AudioEngine {

    private var player: AVPlayer? = null
    private var speed = 1f

    override suspend fun load(url: String, title: String, reciter: Reciter) {
        AVAudioSession.sharedInstance().run {
            setCategory(AVAudioSessionCategoryPlayback, error = null)
            setActive(true, error = null)
        }
        val address = checkNotNull(NSURL.URLWithString(url)) { "Not a URL: $url" }
        val item = AVPlayerItem(uRL = address)
        // The best voice iOS has at other speeds, as Android's VoiceStretcher (ADR 0035).
        item.audioTimePitchAlgorithm = AVAudioTimePitchAlgorithmSpectral
        player = AVPlayer(playerItem = item)
        // Seeks sent before the item is ready are not reliable: wait until it can play. Nor is it waited for once
        // AVPlayer has given up on it: the player is told it failed at its next look.
        var waited = 0L
        fun settled() = item.status == AVPlayerItemStatusReadyToPlay || item.status == AVPlayerItemStatusFailed
        while (waited < OPEN_MAX_MS && !settled()) {
            delay(OPEN_POLL_MS)
            waited += OPEN_POLL_MS
        }
    }

    override suspend fun play() {
        player?.playImmediatelyAtRate(speed)
    }

    override suspend fun pause() {
        player?.pause()
    }

    override suspend fun seekTo(ms: Long) {
        // Exact, not the nearest convenient frame: an ayah must start where its timing says.
        val exact = kCMTimeZero.readValue()
        player?.seekToTime(CMTimeMake(value = ms, timescale = MILLIS), toleranceBefore = exact, toleranceAfter = exact)
    }

    override suspend fun setSpeed(speed: Float) {
        this.speed = speed
        player?.let { if (it.rate > 0f) it.playImmediatelyAtRate(speed) }
    }

    override suspend fun position(): EnginePosition {
        val current = player ?: return EnginePosition(0, playing = false, sounding = false, ended = false)
        val ms = (CMTimeGetSeconds(current.currentTime()) * MILLIS).toLong()
        val total = current.currentItem?.let { CMTimeGetSeconds(it.duration) * MILLIS }
        val ended = total != null && !total.isNaN() && ms >= total.toLong()
        // AVPlayer's own word for "playing is wished and the data is not here yet".
        val waiting = current.timeControlStatus == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
        // AVPlayer gave up on the item: nothing more sounds until a file is loaded again.
        val failed = current.currentItem?.status == AVPlayerItemStatusFailed
        return EnginePosition(
            ms = ms,
            // The wish to play: the rate asked for, which AVPlayer keeps while it waits for data.
            playing = current.rate > 0f,
            // AVPlayer's own word that it is playing media now; never while it waits, is paused, or has failed.
            sounding = current.timeControlStatus == AVPlayerTimeControlStatusPlaying && !failed && !ended,
            ended = ended,
            waiting = waiting && !failed,
            failed = failed,
            why = current.currentItem?.error?.takeIf { failed }?.let(::whyOf),
        )
    }

    override suspend fun stop() {
        player?.pause()
        player = null
    }

    private companion object {
        const val MILLIS = 1000
        const val OPEN_MAX_MS = 20_000L
        const val OPEN_POLL_MS = 50L
    }
}

/**
 * Why AVPlayer gave up on an item, from the error it keeps. A failure of the connection (the URL loading system's
 * own errors) is told from the rest, of which nothing could be told the person: the player then says that it does
 * not know.
 */
private fun whyOf(error: NSError): SoundFailure? =
    if (error.domain == NSURLErrorDomain) SoundFailure.ConnectionLost else null

internal actual val audioEngineModule: Module = module {
    single<AudioEngine> { AvEngine() }
    single<RecitationStorage> { IosRecitationStorage() }
    single<RecitationDownloadScheduler> { IosRecitationScheduler(get()) }
}
