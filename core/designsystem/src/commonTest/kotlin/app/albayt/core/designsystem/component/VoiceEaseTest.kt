package app.albayt.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How an eye is shown a voice, step by step and by numbers ([VoiceEase]), and the beat every piece steps on. */
class VoiceEaseTest {

    @Test
    fun it_is_up_with_a_voice_within_one_beat_and_down_after_it_over_the_slow_time() {
        val ease = VoiceEase()
        assertEquals(1f, ease.next(1f), "up at once (K7)")

        // `slow` is 320 ms: eight beats of 40.
        val down = List(8) { ease.next(0f) }
        assertTrue(down.first() >= 0.6f, "the first beat of a fall leaves most of it: $down")
        // The standard easing does most of its way early; what is left at the end is too small to draw.
        assertTrue(down.take(6).all { it > 0f }, "it is still there after 240 ms: $down")
        assertTrue(down.zipWithNext().all { (a, b) -> b <= a }, "it only goes down: $down")
        assertEquals(0f, down.last(), "and is gone when the slow time is over")
        assertTrue(ease.isAt(0f), "at rest: another step would change nothing")
    }

    @Test
    fun a_long_note_holds_although_its_loudness_trembles() {
        val ease = VoiceEase(0.8f)
        // A recitation's held note: its measure swings by a third from one step to the next.
        val drawn = List(50) { step -> ease.next(if (step % 3 == 0) 0.5f else 0.8f) }
        assertTrue(drawn.min() >= 0.7f, "one low beat takes a tenth of it at most: ${drawn.min()}")
        assertEquals(0.8f, drawn.max(), "and it is back with the note in the next")
    }

    @Test
    fun a_voice_that_grows_louder_ends_a_fall_and_one_that_goes_lower_still_is_followed_down() {
        val ease = VoiceEase(1f)
        ease.next(0f)
        val after = ease.next(0f)
        assertEquals(0.9f, ease.next(0.9f), "louder than what is drawn: up at once")
        assertTrue(after < 0.9f)

        // The fall begins again from where it is, for all of its time.
        val down = List(8) { step -> ease.next(if (step < 3) 0.5f else 0.2f) }
        assertTrue(down.zipWithNext().all { (a, b) -> b <= a }, "never up on the way: $down")
        assertEquals(0.2f, down.last())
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
