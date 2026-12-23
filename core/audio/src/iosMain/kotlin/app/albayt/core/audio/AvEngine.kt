package app.albayt.core.audio

import app.albayt.core.audio.download.IosRecitationScheduler
import app.albayt.core.audio.download.IosRecitationStorage
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationStorage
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
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
import platform.AVFoundation.audioTimePitchAlgorithm
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.playImmediatelyAtRate
import platform.AVFoundation.rate
import platform.AVFoundation.seekToTime
import platform.AVFoundation.status
import platform.AVFoundation.timeControlStatus
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.kCMTimeZero
import platform.Foundation.NSURL

/**
 * Plays with AVPlayer under the playback audio session (iOS is built, not distributed: ADR 0010; lock-screen controls
 * come with distribution).
 */
@OptIn(ExperimentalForeignApi::class)
internal class AvEngine : AudioEngine {

    private var player: AVPlayer? = null
    private var speed = 1f

    override suspend fun load(url: String, title: String) {
        AVAudioSession.sharedInstance().run {
            setCategory(AVAudioSessionCategoryPlayback, error = null)
            setActive(true, error = null)
        }
        val address = checkNotNull(NSURL.URLWithString(url)) { "Not a URL: $url" }
        val item = AVPlayerItem(uRL = address)
        // The best voice iOS has at other speeds, as Android's VoiceStretcher (ADR 0035).
        item.audioTimePitchAlgorithm = AVAudioTimePitchAlgorithmSpectral
        player = AVPlayer(playerItem = item)
        // Seeks sent before the item is ready are not reliable: wait until it can play.
        var waited = 0L
        while (waited < OPEN_MAX_MS && item.status != AVPlayerItemStatusReadyToPlay) {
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
        val current = player ?: return EnginePosition(0, playing = false, ended = false)
        val ms = (CMTimeGetSeconds(current.currentTime()) * MILLIS).toLong()
        val total = current.currentItem?.let { CMTimeGetSeconds(it.duration) * MILLIS }
        val ended = total != null && !total.isNaN() && ms >= total.toLong()
        // AVPlayer's own word for "playing is wished and the data is not here yet".
        val waiting = current.timeControlStatus == AVPlayerTimeControlStatusWaitingToPlayAtSpecifiedRate
        return EnginePosition(ms, playing = current.rate > 0f, ended = ended, waiting = waiting)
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

internal actual val audioEngineModule: Module = module {
    single<AudioEngine> { AvEngine() }
    single<RecitationStorage> { IosRecitationStorage() }
    single<RecitationDownloadScheduler> { IosRecitationScheduler(get()) }
}
