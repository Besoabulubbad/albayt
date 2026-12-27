package app.albayt.core.voice

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How loud a sound is, measured on its samples as the voice library hands them over, ten milliseconds at a time
 * (docs/specs/realtime.md, "How loud each voice is").
 */
class LoudnessMeterTest {

    private val meter = LoudnessMeter()

    /** Ten milliseconds of a tone at 48 kHz, as loud as [peak] of the loudest there is. */
    private fun tone(peak: Double, channels: Int = 1): ByteBuffer {
        val sound = ByteBuffer.allocateDirect(FRAMES * channels * 2).order(ByteOrder.nativeOrder())
        repeat(FRAMES) { frame ->
            val sample = (peak * Short.MAX_VALUE * sin(2 * PI * 440 * frame / 48_000)).toInt().toShort()
            repeat(channels) { sound.putShort(sample) }
        }
        sound.rewind()
        return sound
    }

    private fun hand(sound: ByteBuffer, channels: Int = 1, bits: Int = 16) =
        meter.onData(sound, bits, 48_000, channels, FRAMES, 0)

    @Test
    fun a_tone_is_as_loud_as_its_level_in_decibels_whatever_its_channels() {
        repeat(4) { hand(tone(peak = sqrt(2.0) * 0.1)) }
        // A tenth of the loudest is 20 decibels down: three quarters of the way from 50 down to 10 down.
        assertEquals(0.75f, meter.take(), 0.02f)
        repeat(4) { hand(tone(peak = sqrt(2.0) * 0.1, channels = 2), channels = 2) }
        assertEquals(0.75f, meter.take(), 0.02f)
    }

    @Test
    fun silence_is_nothing_and_a_time_with_no_samples_is_not_silence_at_once() {
        assertEquals(0f, meter.take(), "before any sound")
        hand(tone(peak = 0.5))
        val loud = meter.take()
        assertTrue(loud > 0.8f, "$loud")
        // The phone hands its sound over in lumps: three times with none are a lump that is late.
        repeat(3) { assertEquals(loud, meter.take()) }
        assertEquals(0f, meter.take(), "and then no sound comes")

        hand(tone(peak = 0.0))
        assertEquals(0f, meter.take())
    }

    @Test
    fun the_sound_is_left_as_it_was_and_one_that_is_not_sixteen_bits_is_not_measured() {
        val sound = tone(peak = 0.5)
        val was = sound.position() to sound.limit()
        hand(sound)
        assertEquals(was, sound.position() to sound.limit(), "whoever else is handed it finds it where it was")
        meter.take()
        repeat(5) { hand(tone(peak = 0.5), bits = 8) }
        repeat(4) { meter.take() }
        assertEquals(0f, meter.take())
    }

    private companion object {
        const val FRAMES = 480
    }
}
