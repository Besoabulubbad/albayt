package app.qurancommunity.core.audio.speed

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessorChain
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import java.nio.ByteBuffer

/** Media3's own renderers, with the recitation's speed changed by [VoiceStretcher] instead of Media3's Sonic. */
internal class RecitationRenderersFactory(context: Context) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink = DefaultAudioSink.Builder(context).setAudioProcessorChain(SpeedChain()).build()
}

/** What the sound passes through on its way out: only the change of speed. */
internal class SpeedChain(private val speed: SpeedAudioProcessor = SpeedAudioProcessor()) : AudioProcessorChain {

    override fun getAudioProcessors(): Array<AudioProcessor> = arrayOf(speed)

    /** The voice keeps its pitch: only the speed is taken. */
    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        speed.speed = playbackParameters.speed
        return PlaybackParameters(playbackParameters.speed)
    }

    override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean) = false

    override fun getMediaDuration(playoutDuration: Long): Long = speed.mediaDuration(playoutDuration)

    override fun getSkippedOutputFrameCount() = 0L
}

/** [VoiceStretcher] as Media3 asks for it. At the normal speed it is not active, and the sound is untouched. */
internal class SpeedAudioProcessor : BaseAudioProcessor() {

    /** Set between two stretches of sound, when nothing is in hand; the next flush takes it. */
    var speed = 1f

    private var stretcher: VoiceStretcher? = null
    private var samples = ShortArray(0)

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun isActive() = super.isActive() && speed != 1f

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        stretcher = if (isActive) {
            VoiceStretcher(inputAudioFormat.sampleRate, inputAudioFormat.channelCount, speed)
        } else {
            null
        }
    }

    override fun onReset() {
        stretcher = null
        speed = 1f
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val count = inputBuffer.remaining() / Short.SIZE_BYTES
        room(count)
        inputBuffer.asShortBuffer().get(samples, 0, count)
        inputBuffer.position(inputBuffer.limit())
        stretcher?.write(samples, count)
    }

    override fun onQueueEndOfStream() {
        stretcher?.finish()
    }

    override fun getOutput(): ByteBuffer {
        val count = stretcher?.available ?: 0
        if (count > 0) {
            room(count)
            stretcher?.read(samples, count)
            val out = replaceOutputBuffer(count * Short.SIZE_BYTES)
            out.asShortBuffer().put(samples, 0, count)
            out.limit(count * Short.SIZE_BYTES)
        }
        return super.getOutput()
    }

    override fun isEnded() = super.isEnded() && (stretcher?.available ?: 0) == 0

    /** How much of the recitation is heard in [playoutDuration]. */
    fun mediaDuration(playoutDuration: Long): Long =
        if (isActive) (playoutDuration * speed.toDouble()).toLong() else playoutDuration

    override fun getDurationAfterProcessorApplied(durationUs: Long): Long =
        if (isActive) (durationUs / speed.toDouble()).toLong() else durationUs

    private fun room(count: Int) {
        if (samples.size < count) samples = ShortArray(count)
    }
}
