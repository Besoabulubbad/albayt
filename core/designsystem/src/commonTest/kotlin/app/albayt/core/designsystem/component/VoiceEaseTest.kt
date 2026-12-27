package app.albayt.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How an eye is shown a voice, step by step and by numbers ([VoiceEase]), and the beat every piece steps on. */
class VoiceEaseTest {

    @Test
    fun it_rises_with_a_voice_at_once_and_falls_after_it_slowly() {
        val ease = VoiceEase()
        val up = List(4) { ease.next(1f) }
        assertTrue(up[0] >= 0.5f, "half of the way in the first step: $up")
        assertTrue(up[2] >= 0.9f, "nine tenths of it in three steps, 120 ms: $up")

        val down = List(60) { ease.next(0f) }
        assertTrue(down[5] >= 0.4f, "a breath of a quarter of a second leaves it up: ${down[5]}")
        assertTrue(down.zipWithNext().all { (a, b) -> b <= a }, "it only goes down: $down")
        assertEquals(0f, down.last(), "and is gone in the end")
        assertTrue(ease.isAt(0f), "at rest: another step would change nothing")
    }

    @Test
    fun a_long_note_holds_although_its_loudness_trembles() {
        val ease = VoiceEase(0.8f)
        // A recitation's held note: its measure swings by a third from one step to the next.
        val drawn = List(50) { step -> ease.next(if (step % 3 == 0) 0.5f else 0.8f) }.drop(5)
        assertTrue(drawn.max() - drawn.min() <= 0.05f, "it stays within a twentieth: ${drawn.min()} to ${drawn.max()}")
    }

    @Test
    fun it_starts_where_the_voice_is_and_holds_what_is_out_of_range() {
        assertEquals(0.6f, VoiceEase(0.6f).shown)
        assertTrue(VoiceEase(0.6f).isAt(0.6f))
        assertEquals(1f, VoiceEase(7f).shown)
        assertTrue(VoiceEase(1f).isAt(7f), "louder than the loudest is the loudest")
    }

    @Test
    fun every_piece_waits_for_the_same_beat_whenever_it_began() {
        listOf(1_000L, 1_007L, 1_039L).forEach { now ->
            assertEquals(1_040L, now + untilTheBeat(now), "from $now")
        }
        assertEquals(40L, untilTheBeat(1_040L), "on a beat, the next one")
        // The dot's pulse is on every second one of them.
        assertEquals(0L, (1_039L + untilTheBeat(1_039L, 2 * VOICE_BEAT)) % (2 * VOICE_BEAT))
    }
}
