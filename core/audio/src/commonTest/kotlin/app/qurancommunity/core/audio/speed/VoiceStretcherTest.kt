package app.qurancommunity.core.audio.speed

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The recitation at other speeds: the right length, in time with its ayahs, and a voice that does not tremble. */
class VoiceStretcherTest {

    private val speeds = listOf(0.75f, 1.25f, 1.5f)

    @Test
    fun it_is_as_long_as_the_speed_says_for_any_length() {
        speeds.forEach { speed ->
            listOf(0, 1, 100, 5_000, 48_000, 123_457).forEach { frames ->
                val out = stretch(voice(frames), speed)
                assertEquals(frames / speed.toDouble(), out.size / 2.0, 1.0, "$frames at $speed")
            }
        }
    }

    @Test
    fun a_held_note_stays_a_held_note() {
        // A sung vowel, at pitches a join can fit exactly: any that does not shows as sound that is not of the note.
        speeds.forEach { speed ->
            listOf(80.0, 100.0, 150.0, 200.0, 240.0, 300.0).forEach { pitch ->
                val out = left(stretch(voice(RATE * 3, pitch), speed))
                val foreign = foreignSound(out.copyOfRange(RATE / 2, RATE / 2 + RATE), pitch)
                assertTrue(foreign < CLEAN_DB, "$pitch Hz at $speed: $foreign dB of other sound")
            }
        }
    }

    @Test
    fun every_moment_is_heard_when_it_should_be() {
        // A tap every half second: each is where the speed puts it, to within the reach of a join.
        speeds.forEach { speed ->
            val taps = (1..19).map { it * RATE / 2 }
            val sound = ShortArray(RATE * 10 * 2)
            for (at in taps) for (i in 0 until 48) sound[(at + i) * 2] = (20_000 * exp(-i / 12.0)).toInt().toShort()
            val out = left(stretch(sound, speed))
            taps.forEach { at ->
                val due = (at / speed).roundToInt()
                val around = maxOf(0, due - RATE / 10)..minOf(out.lastIndex, due + RATE / 10)
                val heard = around.maxBy { abs(out[it].toInt()) }
                val late = abs(heard - due) * 1000 / RATE
                assertTrue(late <= 25, "the tap at ${at / RATE.toDouble()} s is $late ms off at $speed")
            }
        }
    }

    @Test
    fun the_pieces_it_arrives_in_make_no_difference() {
        val sound = voice(RATE * 2)
        speeds.forEach { speed ->
            val whole = stretch(sound, speed)
            assertContentEquals(whole, stretch(sound, speed, chunk = 1_152 * 2))
            assertContentEquals(whole, stretch(sound, speed, chunk = 14))
        }
    }

    @Test
    fun silence_stays_silent_and_nothing_gets_louder() {
        speeds.forEach { speed ->
            assertTrue(stretch(ShortArray(RATE * 2), speed).all { it == 0.toShort() })
            val loud = ShortArray(RATE * 2) { if (Random(it).nextBoolean()) Short.MAX_VALUE else Short.MIN_VALUE }
            assertTrue(stretch(loud, speed).all { it in Short.MIN_VALUE..Short.MAX_VALUE })
            val soft = voice(RATE * 2)
            assertTrue(stretch(soft, speed).maxOf { abs(it.toInt()) } <= soft.maxOf { abs(it.toInt()) })
        }
    }

    @Test
    fun the_two_channels_are_not_mixed() {
        val sound = voice(RATE).also { s -> for (i in 1 until s.size step 2) s[i] = 0 }
        val out = stretch(sound, 1.25f)
        assertTrue((1 until out.size step 2).all { out[it] == 0.toShort() })
        assertTrue(left(out).any { it != 0.toShort() })
    }

    private fun stretch(sound: ShortArray, speed: Float, chunk: Int = sound.size): ShortArray {
        val stretcher = VoiceStretcher(RATE, channels = 2, speed)
        val out = mutableListOf<ShortArray>()
        fun drain() {
            while (stretcher.available > 0) {
                val piece = ShortArray(minOf(stretcher.available, 999 * 2))
                stretcher.read(piece, piece.size)
                out += piece
            }
        }
        var at = 0
        while (at < sound.size) {
            val piece = sound.copyOfRange(at, minOf(at + chunk, sound.size))
            stretcher.write(piece, piece.size)
            drain()
            at += piece.size
        }
        stretcher.finish()
        drain()
        return out.flatMap { it.asList() }.toShortArray()
    }

    private fun left(sound: ShortArray) = ShortArray(sound.size / 2) { sound[it * 2] }

    /** A sung vowel at [pitch], the same in both channels. */
    private fun voice(frames: Int, pitch: Double = 146.0) = ShortArray(frames * 2) { s ->
        val t = (s / 2) / RATE.toDouble()
        val sum = (1..OVERTONES).sumOf { h -> loudness(h * pitch) * sin(2 * PI * h * pitch * t + h) }
        (sum * 5_000).roundToInt().toShort()
    }

    private fun loudness(hz: Double) = exp(-((hz - 650) / 250) * ((hz - 650) / 250)) + 0.05

    /** What of [sound] is not of the note, against the note itself. */
    private fun foreignSound(sound: ShortArray, pitch: Double): Double {
        val rest = DoubleArray(sound.size) { sound[it].toDouble() }
        val whole = rest.sumOf { it * it }
        for (h in 1..OVERTONES) {
            val w = 2 * PI * h * pitch / RATE
            // A full second and whole pitches: the overtones do not touch each other.
            val a = rest.indices.sumOf { rest[it] * cos(w * it) } * 2 / rest.size
            val b = rest.indices.sumOf { rest[it] * sin(w * it) } * 2 / rest.size
            for (i in rest.indices) rest[i] -= a * cos(w * i) + b * sin(w * i)
        }
        return 10 * log10(rest.sumOf { it * it } / whole + 1e-12)
    }

    private companion object {
        const val RATE = 48_000
        const val OVERTONES = 12
        const val CLEAN_DB = -40.0
    }
}
