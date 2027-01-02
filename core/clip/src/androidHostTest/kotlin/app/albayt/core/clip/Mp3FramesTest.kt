package app.albayt.core.clip

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A frame of 192 kbps at 44,100 samples is 626 bytes, or 627 with its padding; of 320 kbps, 1044 or 1045. */
class Mp3FramesTest {

    @Test
    fun a_frame_s_length_is_read_from_its_head() {
        assertEquals(626, Mp3Frames.length(frame(), 0))
        assertEquals(627, Mp3Frames.length(frame(third = 0xB2), 0))
        assertEquals(1044, Mp3Frames.length(frame(third = 0xE0), 0))
        assertEquals(864, Mp3Frames.length(frame(third = 0xB8), 0), "at 32,000 samples a second")
    }

    @Test
    fun what_is_not_a_head_has_no_length() {
        assertNull(Mp3Frames.length(frame(second = 0xF3), 0), "another layer")
        assertNull(Mp3Frames.length(frame(third = 0xF0), 0), "no rate of bits has this number")
        assertNull(Mp3Frames.length(frame(third = 0x00), 0), "a free rate says no length")
        assertNull(Mp3Frames.length(frame(third = 0xBC), 0), "nor has this number of samples")
        assertNull(Mp3Frames.length(byteArrayOf(-1, -5, 0), 0), "cut short")
    }

    @Test
    fun the_first_whole_frame_is_found_after_the_end_of_the_one_that_was_cut() {
        val rest = ByteArray(200) { 7 }
        assertEquals(200, Mp3Frames.first(rest + frames(5)))
        assertEquals(0, Mp3Frames.first(frames(4)))
    }

    @Test
    fun sound_that_looks_like_a_head_is_not_taken_for_one() {
        val rest = ByteArray(300) { 7 }
        frame().copyInto(rest, 40, 0, 4)
        assertEquals(300, Mp3Frames.first(rest + frames(5)), "nothing follows it where it would end")
        assertNull(Mp3Frames.first(ByteArray(5_000) { 7 }))
        assertNull(Mp3Frames.first(ByteArray(0)))
    }
}

/** [count] frames of silence at 192 kbps, one after the other. */
internal fun frames(count: Int): ByteArray = ByteArray(
    0,
).let { none -> (1..count).fold(none) { all, _ -> all + frame() } }

private fun frame(second: Int = 0xFB, third: Int = 0xB0): ByteArray = ByteArray(626).also {
    it[0] = 0xFF.toByte()
    it[1] = second.toByte()
    it[2] = third.toByte()
    it[3] = 0x04
}
