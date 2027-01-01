package app.albayt.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How a moon leans and how its light lies around it ([MoonTurn], [haloPixels]), by hand-worked cases. */
class MoonTurnTest {

    @Test
    fun an_upright_moon_lit_from_its_side_is_neither_turned_nor_leaning() {
        val growing = MoonTurn(north = 0f, light = 90f)
        assertEquals(0f, growing.frame(waxing = true))
        assertEquals(0, growing.lean(waxing = true))
        val shrinking = MoonTurn(north = 0f, light = 270f)
        assertEquals(0f, shrinking.frame(waxing = false))
        assertEquals(0, shrinking.lean(waxing = false))
        assertEquals(0, null.lean(waxing = true), "with nothing said of its lean it stands upright")
    }

    @Test
    fun the_picture_is_turned_by_the_light_and_the_surface_in_it_by_what_is_left() {
        // The morning of 1 January 2027 over Amman: the north at 9.5°, the light from 280.5°.
        val turn = MoonTurn(north = 9.471f, light = 280.538f)
        assertEquals(10.538f, turn.frame(waxing = false), absoluteTolerance = 0.001f)
        assertEquals(359, turn.lean(waxing = false), "a degree back")
        // The same sky half a turn round, as from the other half of the world: another turn, and the same picture.
        val south = MoonTurn(north = 189.471f, light = 100.538f)
        assertEquals(turn.lean(waxing = false), south.lean(waxing = false))
    }

    @Test
    fun a_surface_that_leans_a_quarter_has_its_north_on_the_right() {
        // White in the upper half of the surface, black in the lower.
        val northIsWhite = ByteArray(SIDE * SIDE) { if (it / SIDE < SIDE / 2) -1 else 0 }
        val leaning = moonPixels(SIDE, MoonSun(lit = 1f, waxing = true), northIsWhite, lean = 90)
        fun green(x: Int, y: Int) = (leaning[y * SIDE + x] ushr 8) and 0xFF
        assertTrue(green(SIDE * 3 / 4, SIDE / 2) > green(SIDE / 4, SIDE / 2) + 50)
        val upright = moonPixels(SIDE, MoonSun(lit = 1f, waxing = true), northIsWhite)
        assertContentEquals(upright, moonPixels(SIDE, MoonSun(lit = 1f, waxing = true), northIsWhite, lean = 0))
    }

    private fun halo(lit: Float, waxing: Boolean = true) = haloPixels(HALO, MoonSun(lit, waxing))

    private fun IntArray.alpha(x: Int, y: Int) = this[y * HALO + x] ushr 24

    @Test
    fun a_new_moon_has_no_light_and_a_full_one_the_same_all_round() {
        assertTrue(halo(0f).all { it ushr 24 == 0 })
        val full = halo(1f)
        val beside = HALO / 2 - (HALO / 2 / (1 + HALO_REACH)).toInt() - 1
        val (left, right) = full.alpha(beside, HALO / 2) to full.alpha(HALO - 1 - beside, HALO / 2)
        assertTrue(left > 70, "$left")
        assertTrue(kotlin.math.abs(left - right) <= 1, "$left and $right")
        assertEquals(0, full.alpha(0, 0), "the corner is beyond its reach")
    }

    @Test
    fun the_light_has_no_step_past_the_end_of_the_lit_edge() {
        // Just over a half moon's upper end, from the lit side to the dark one: it only ever falls, a little at a time.
        val half = halo(0.5f)
        val row = HALO / 2 - (HALO / 2 / (1 + HALO_REACH)).toInt() - 2
        val across = (HALO / 2 - 12..HALO / 2 + 12).map { half.alpha(it, row) }.reversed()
        across.zipWithNext().forEach { (from, to) -> assertTrue(kotlin.math.abs(from - to) <= 8, "$across") }
        assertTrue(across.first() > across.last() + 10, "stronger over the lit side: $across")
    }

    private companion object {
        const val SIDE = 40
        const val HALO = 96
    }
}
