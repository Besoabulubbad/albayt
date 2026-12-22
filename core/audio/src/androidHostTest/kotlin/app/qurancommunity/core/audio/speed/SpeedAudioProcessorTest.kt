package app.qurancommunity.core.audio.speed

import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The change of speed as Media3 drives it: configured, flushed, fed, drained, and changed on the way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpeedAudioProcessorTest {

    private val processor = SpeedAudioProcessor()
    private val chain = SpeedChain(processor)

    @Test
    fun at_the_normal_speed_the_sound_is_left_alone() {
        chain.applyPlaybackParameters(PlaybackParameters(1f))
        processor.configure(FORMAT)
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertFalse(processor.isActive)
        assertEquals(1_000_000, chain.getMediaDuration(1_000_000))
    }

    @Test
    fun a_faster_recitation_is_shorter_and_its_position_follows() {
        assertEquals(1.25f, chain.applyPlaybackParameters(PlaybackParameters(1.25f, 2f)).speed)
        processor.configure(FORMAT)
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertTrue(processor.isActive)
        assertEquals(FRAMES / 1.25, drained(FRAMES).toDouble(), 1.0)
        assertTrue(processor.isEnded)
        assertEquals(1_250_000, chain.getMediaDuration(1_000_000), "a second heard is 1.25 s of the recitation")
    }

    @Test
    fun the_speed_changes_in_the_middle_as_media3_changes_it() {
        chain.applyPlaybackParameters(PlaybackParameters(1.5f))
        processor.configure(FORMAT)
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val fast = drained(FRAMES)
        chain.applyPlaybackParameters(PlaybackParameters(0.75f))
        processor.flush(AudioProcessor.StreamMetadata.DEFAULT)
        assertFalse(processor.isEnded)
        val slow = drained(FRAMES)
        assertEquals(FRAMES / 1.5 + FRAMES / 0.75, (fast + slow).toDouble(), 2.0)
    }

    @Test
    fun only_the_format_it_knows_is_taken() {
        assertFailsWith<AudioProcessor.UnhandledAudioFormatException> {
            processor.configure(AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
        }
    }

    /** Feeds [frames] as the player does, a decoder's buffer at a time, and returns the frames that come out. */
    private fun drained(frames: Int): Int {
        var out = 0
        var at = 0
        while (at < frames) {
            val count = minOf(BUFFER, frames - at)
            val buffer = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
            repeat(count) { i -> repeat(2) { buffer.putShort((8_000 * sin((at + i) * 0.02)).toInt().toShort()) } }
            buffer.flip()
            processor.queueInput(buffer)
            assertFalse(buffer.hasRemaining(), "all of it is taken")
            out += processor.output.remaining() / 4
            at += count
        }
        processor.queueEndOfStream()
        while (!processor.isEnded) out += processor.output.remaining() / 4
        return out
    }

    private companion object {
        val FORMAT = AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        const val FRAMES = 200_000
        const val BUFFER = 1_152
    }
}
