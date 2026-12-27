package app.albayt.core.voice

import app.albayt.core.realtime.loudnessOf
import livekit.org.webrtc.AudioTrackSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * How loud one sound was since it was last asked ([take]): it is handed the sound's samples as they pass, ten
 * milliseconds at a time, keeps their squares' sum and nothing of the sound itself, and changes nothing of it.
 */
internal class LoudnessMeter : AudioTrackSink {
    private var squares = 0.0
    private var samples = 0
    private var last = 0f
    private var missed = 0

    @Suppress("LongParameterList") // the library's own
    override fun onData(
        audioData: ByteBuffer,
        bitsPerSample: Int,
        sampleRate: Int,
        numberOfChannels: Int,
        numberOfFrames: Int,
        absoluteCaptureTimestampMs: Long,
    ) {
        // The library gives whole samples of sixteen bits; anything else is a sound this cannot measure.
        if (bitsPerSample != Short.SIZE_BITS) return
        // A view of its own: whoever else is handed the same samples finds them where they were.
        val sound = audioData.duplicate().order(ByteOrder.nativeOrder()).apply { rewind() }.asShortBuffer()
        var sum = 0.0
        val count = sound.remaining()
        repeat(count) {
            val sample = sound.get() / FULL
            sum += sample * sample
        }
        synchronized(this) {
            squares += sum
            samples += count
        }
    }

    /**
     * How loud it was since the last time this was asked, from 0 to 1. A phone hands its sound over in lumps, so a
     * time with none is not silence yet: it is as loud as it was, for [LUMP] times at most, and then nothing comes.
     */
    fun take(): Float = synchronized(this) {
        when {
            samples > 0 -> {
                last = loudnessOf(sqrt(squares / samples))
                missed = 0
            }
            ++missed > LUMP -> last = 0f
        }
        squares = 0.0
        samples = 0
        last
    }

    private companion object {
        const val FULL = 32_768.0
        const val LUMP = 3
    }
}
