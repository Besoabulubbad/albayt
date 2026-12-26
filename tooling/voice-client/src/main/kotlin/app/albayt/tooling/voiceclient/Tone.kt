package app.albayt.tooling.voiceclient

import android.media.AudioFormat
import io.livekit.android.audio.MixerAudioBufferCallback
import livekit.org.webrtc.AudioTrackSink
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The pitches the trial sends, each a whole number of waves in ten milliseconds, so a short block measures it. */
val PITCHES = listOf(400, 700, 1000, 1300)

private const val FULL_SCALE = 32768.0
private const val TONE_SHARE = 0.3
private const val BYTES_PER_SAMPLE = 2

/** Above this share of full scale a pitch is present. A tone sent at a third of full scale arrives far above it. */
const val LOUD = 0.02

/** How much of one pitch is in a block of sound, from 0 to 1 (Goertzel). */
fun pitchLevel(samples: ShortArray, count: Int, sampleRate: Int, hz: Int): Double {
    val c = 2 * cos(2 * PI * hz / sampleRate)
    var a = 0.0
    var b = 0.0
    for (i in 0 until count) {
        val next = samples[i] / FULL_SCALE + c * a - b
        b = a
        a = next
    }
    return sqrt(a * a + b * b - c * a * b) * 2 / count
}

/**
 * Adds a steady tone to what the microphone gives, so that what this phone sends can be told from silence and from
 * anybody else's sound on the other side. The emulator's microphone gives nothing a test can rely on.
 */
class ToneIntoMicrophone(private val hz: Int) : MixerAudioBufferCallback() {
    private var sent = 0L

    override fun onBufferRequest(
        originalBuffer: ByteBuffer,
        audioFormat: Int,
        channelCount: Int,
        sampleRate: Int,
        bytesRead: Int,
        captureTimeNs: Long,
    ): BufferResponse? {
        if (audioFormat != AudioFormat.ENCODING_PCM_16BIT) return null
        val frames = bytesRead / (BYTES_PER_SAMPLE * channelCount)
        val tone = ByteBuffer.allocateDirect(bytesRead).order(ByteOrder.nativeOrder())
        val samples = tone.asShortBuffer()
        for (i in 0 until frames) {
            val value = (sin(2 * PI * hz * (sent + i) / sampleRate) * TONE_SHARE * Short.MAX_VALUE).toInt().toShort()
            repeat(channelCount) { samples.put(value) }
        }
        sent += frames
        return BufferResponse(tone)
    }
}

/**
 * Listens to one person's sound as the phone decoded it, and keeps, for each pitch, how many blocks held it and when
 * the last one came. It is how "heard" is said of sound, and not of a connection.
 */
class Ear : AudioTrackSink {
    private val blocks = ConcurrentHashMap<Int, Int>()
    private val last = ConcurrentHashMap<Int, Long>()

    @Volatile
    var total = 0
        private set

    override fun onData(
        audioData: ByteBuffer,
        bitsPerSample: Int,
        sampleRate: Int,
        numberOfChannels: Int,
        numberOfFrames: Int,
        absoluteCaptureTimestampMs: Long,
    ) {
        val all = audioData.order(ByteOrder.nativeOrder()).asShortBuffer()
        val mono = ShortArray(numberOfFrames) { all.get(it * numberOfChannels) }
        total += 1
        val at = System.nanoTime()
        // A pitch is present when it is loud and no other is twice as loud: a tone a little off its pitch spills
        // into its neighbours, far below itself.
        val levels = PITCHES.map { pitchLevel(mono, numberOfFrames, sampleRate, it) }
        val loudest = levels.max()
        PITCHES.forEachIndexed { i, hz ->
            if (levels[i] > LOUD && levels[i] >= loudest / 2) {
                blocks.merge(hz, 1, Int::plus)
                last[hz] = at
            }
        }
    }

    /** The pitches heard so far, with the number of blocks each was in. */
    fun heard(): Map<Int, Int> = blocks.toSortedMap()

    /** Whether this pitch was in a block within the last [withinMs]. */
    fun hearsNow(hz: Int, withinMs: Long): Boolean =
        last[hz]?.let { (System.nanoTime() - it) / NANOS_IN_MILLI <= withinMs } ?: false

    private companion object {
        const val NANOS_IN_MILLI = 1_000_000
    }
}
