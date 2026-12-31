package app.albayt.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The four bars of a voice by their heights (the board's R2 and L3a), with nothing drawn. */
class OnAirBarsTest {

    /** The board's drawing, in its box of twelve. */
    private val drawn = listOf(5f, 11f, 7f, 12f)

    /** `measure.voiceBar`, in the units of that box. */
    private val loudestBar = 16f

    private fun at(loudness: Float) = drawn.map { barHeight(it, loudness, loudestBar) }

    @Test
    fun silence_is_four_dots_the_middle_of_a_voice_is_the_boards_drawing_and_the_loudest_is_sixteen() {
        assertEquals(List(4) { 3f }, at(0f), "each as tall as it is wide")
        assertEquals(drawn, at(0.5f))
        val loudest = at(1f)
        assertTrue(loudest.zip(drawn).all { (loud, middle) -> loud >= middle }, "$loudest over $drawn")
        assertEquals(loudestBar, loudest.max(), "the tallest of them is the token's (K7): $loudest")
        assertEquals(4, loudest.toSet().size, "four bars still, and not a block: $loudest")
        assertEquals(at(0f), at(-1f))
        assertEquals(at(1f), at(2f), "never taller than the loudest")
    }

    @Test
    fun a_louder_voice_is_never_a_shorter_bar() {
        val steps = (0..40).map { at(it / 40f) }
        steps.zipWithNext().forEach { (quieter, louder) ->
            quieter.zip(louder).forEach { (a, b) -> assertTrue(b >= a, "$a then $b") }
        }
    }
}
