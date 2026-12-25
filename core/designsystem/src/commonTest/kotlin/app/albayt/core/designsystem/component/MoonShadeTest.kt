package app.albayt.core.designsystem.component

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The moon's shading, against numbers worked out by hand from its rule (`Moon.kt`; docs/specs/screens.md, "The
 * Moon page"). For a point of the disc, x to the right and z towards the eye, each a share of the radius:
 *
 * - the sun is at (sin a, 0, −cos a), where lit = (1 − cos a) / 2: towards the eye by 2 × lit − 1, and sideways by
 *   what is left, to the right while the moon waxes;
 * - light = x × sideways + z × towards the eye, and the share of light is the smooth step of it from −0.02 to 0.22;
 * - the lit colour is `moonLit` (241, 233, 210) × (1 − 0.372 × sea), the unlit one `moonDark` (43, 42, 39) ×
 *   (1.55 − 0.45 × sea), where sea = 1 − albedo; the colour is the two mixed by the share of light.
 */
class MoonShadeTest {

    @Test
    fun the_middle_of_a_full_moon_is_in_full_light() {
        val full = MoonSun(lit = 1f, waxing = true)
        assertEquals(1f, full.towardsEye)
        assertEquals(0f, full.towardsRight)
        // light = 0 × 0 + 1 × 1 = 1
        assertEquals(1f, full.share(x = 0f, z = 1f))
        // On a highland (sea 0) the lit colour is `moonLit` itself.
        assertEquals(rgb(241, 233, 210), moonColour(albedo = 1f, share = 1f))
    }

    @Test
    fun a_point_on_the_far_side_of_a_half_moon_is_in_shadow() {
        val half = MoonSun(lit = 0.5f, waxing = true)
        assertEquals(0f, half.towardsEye)
        assertEquals(1f, half.towardsRight)
        // light = −0.5 × 1 + z × 0 = −0.5, under −0.02
        assertEquals(0f, half.share(x = -0.5f, z = sqrt(0.75f)))
        // `moonDark` × 1.55 = 66.65, 65.1, 60.45
        assertEquals(rgb(67, 65, 60), moonColour(albedo = 1f, share = 0f))
    }

    @Test
    fun the_edge_between_light_and_shadow_is_a_soft_band() {
        val half = MoonSun(lit = 0.5f, waxing = true)
        // On a half moon light = x. The band runs from x = −0.02 to x = 0.22.
        assertEquals(0f, half.share(x = -0.02f, z = 1f))
        assertEquals(1f, half.share(x = 0.22f, z = 0.9f))
        // x = 0.1 is half way through it: t = 0.5, and 0.5² × (3 − 2 × 0.5) = 0.5
        assertEquals(0.5f, half.share(x = 0.1f, z = 0.9f), HAIR)
        // x = 0.04 is a quarter through: 0.25² × (3 − 0.5) = 0.15625
        assertEquals(0.15625f, half.share(x = 0.04f, z = 0.9f), HAIR)
        // Half lit, on a highland: (66.65 + 241) / 2 = 153.8, (65.1 + 233) / 2 = 149.05, (60.45 + 210) / 2 = 135.2
        assertEquals(rgb(154, 149, 135), moonColour(albedo = 1f, share = 0.5f))
        // And it only grows towards the light.
        val across = (-10..30).map { half.share(x = it / 100f, z = 0.9f) }
        assertTrue(across.zipWithNext().all { (before, after) -> after >= before })
    }

    @Test
    fun a_sea_is_darker_than_a_highland_in_the_light_and_in_shadow() {
        // In the light a sea is `moonLit` × (1 − 0.372) = 151.3, 146.3, 131.9
        assertEquals(rgb(151, 146, 132), moonColour(albedo = 0f, share = 1f))
        // In shadow it is `moonDark` × (1.55 − 0.45) = 47.3, 46.2, 42.9: still not the highland's 67, 65, 60
        assertEquals(rgb(47, 46, 43), moonColour(albedo = 0f, share = 0f))
        // Half way between sea and highland, in the light: `moonLit` × (1 − 0.186) = 196.2, 189.7, 170.9
        assertEquals(rgb(196, 190, 171), moonColour(albedo = 0.5f, share = 1f))
    }

    @Test
    fun a_dark_moon_is_all_unlit_and_its_surface_is_still_there() {
        val dark = moonPixels(SIDE, MoonSun(lit = 0f, waxing = true), seaOnTheLeft)
        val whole = dark.indices.filter { dark[it].alpha == FULL }
        assertTrue(whole.size > SIDE * SIDE / 2, "most of the picture is the disc")
        whole.forEach { at ->
            val onTheLeft = at % SIDE < SIDE / 2
            assertEquals(if (onTheLeft) rgb(47, 46, 43) else rgb(67, 65, 60), dark[at], "pixel $at")
        }
    }

    @Test
    fun waxing_and_waning_mirror_the_light_and_leave_the_surface_where_it_is() {
        val waxing = moonPixels(SIDE, MoonSun(lit = 0.5f, waxing = true), seaOnTheLeft)
        val waning = moonPixels(SIDE, MoonSun(lit = 0.5f, waxing = false), seaOnTheLeft)
        // Waxing, the right half is lit: there the ground is highland. The left is a sea in shadow.
        assertEquals(rgb(241, 233, 210), waxing[MIDDLE_ROW * SIDE + RIGHT])
        assertEquals(rgb(47, 46, 43), waxing[MIDDLE_ROW * SIDE + LEFT])
        // Waning, the light is on the left, on the same sea; the highland on the right is in shadow.
        assertEquals(rgb(151, 146, 132), waning[MIDDLE_ROW * SIDE + LEFT])
        assertEquals(rgb(67, 65, 60), waning[MIDDLE_ROW * SIDE + RIGHT])
        // On an even ground the two are each other's mirror image, pixel for pixel.
        val grows = moonPixels(SIDE, MoonSun(lit = 0.3f, waxing = true), albedo = null)
        val shrinks = moonPixels(SIDE, MoonSun(lit = 0.3f, waxing = false), albedo = null)
        for (row in 0 until SIDE) {
            for (column in 0 until SIDE) {
                assertEquals(grows[row * SIDE + column], shrinks[row * SIDE + SIDE - 1 - column])
            }
        }
    }

    @Test
    fun from_the_southern_half_of_the_world_the_whole_picture_is_turned_round() {
        val sun = MoonSun(lit = 0.5f, waxing = true)
        val north = moonPixels(SIDE, sun, seaOnTheLeft)
        val south = moonPixels(SIDE, sun, seaOnTheLeft, southernSky = true)
        assertEquals(north.reversed(), south.toList(), "half a turn, surface and light together")
        // The lit highland that was on the right is on the left, and the sea in shadow on the right.
        assertEquals(rgb(241, 233, 210), south[(SIDE - 1 - MIDDLE_ROW) * SIDE + LEFT])
        assertEquals(rgb(47, 46, 43), south[(SIDE - 1 - MIDDLE_ROW) * SIDE + RIGHT])
    }

    @Test
    fun the_discs_edge_is_one_soft_pixel_and_nothing_is_drawn_outside_it() {
        val full = moonPixels(SIDE, MoonSun(lit = 1f, waxing = true), albedo = null)
        assertEquals(0, full[0], "a corner is clear")
        // The first pixel of the middle row: x = −0.99, y = 0.01, so it is 0.4975 of a pixel inside: 127 of 255.
        assertEquals(127, full[MIDDLE_ROW * SIDE].alpha)
        // The second is a pixel and a half inside, and whole.
        assertEquals(FULL, full[MIDDLE_ROW * SIDE + 1].alpha)
    }

    @Test
    fun before_the_surface_is_read_the_ground_is_its_mean() {
        val full = moonPixels(SIDE, MoonSun(lit = 1f, waxing = true), albedo = null)
        // `moonLit` × (1 − 0.372 × 0.52) = 194.4, 187.9, 169.4
        assertEquals(rgb(194, 188, 169), full[MIDDLE_ROW * SIDE + SIDE / 2])
    }

    /**
     * The owner's complaint, as a guard (25 December 2026: "I see the moon started changing but not on main page"):
     * the head's moon was live, but with a hard edge the unlit part of a 97% moon is a sliver of 278 pixels, 3
     * across at its widest, on a moon of 108 (36 dp at 3 pixels a dp), which nobody sees. With the soft edge 562
     * of the disc's 8820 whole pixels differ from the full moon's by 16 or more of 255, 372 of them by 64 or
     * more, and the band is 6 whole pixels across on the middle row, 2 dp.
     */
    @Test
    fun at_97_percent_the_heads_moon_differs_visibly_from_a_full_one() {
        val full = moonPixels(HEAD, MoonSun(lit = 1f, waxing = true), albedo = null)
        val past = moonPixels(HEAD, MoonSun(lit = 0.97f, waxing = false), albedo = null)
        val whole = full.indices.filter { full[it].alpha == FULL }
        val apart = whole.associateWith { apart(full[it], past[it]) }
        assertTrue(apart.values.count { it >= SEEN } >= 500, "${apart.values.count { it >= SEEN }} pixels differ")
        assertTrue(apart.values.count { it >= PLAIN } >= 330, "${apart.values.count { it >= PLAIN }} differ plainly")
        assertTrue(apart.values.max() >= 120, "the largest difference is ${apart.values.max()}")
        val middleRow = (HEAD / 2 * HEAD until HEAD / 2 * HEAD + HEAD).count { (apart[it] ?: 0) >= SEEN }
        assertTrue(middleRow >= 6, "the band is $middleRow pixels across")
        // On the smallest screens the app has (2 pixels a dp) it is still there: 220 pixels, 6 across.
        val small = moonPixels(72, MoonSun(lit = 1f, waxing = true), albedo = null)
        val smallPast = moonPixels(72, MoonSun(lit = 0.97f, waxing = false), albedo = null)
        val smallApart = small.indices.count { small[it].alpha == FULL && apart(small[it], smallPast[it]) >= SEEN }
        assertTrue(smallApart >= 190, "$smallApart pixels differ at 72")
    }

    @Test
    fun a_surface_of_any_size_reads_ground_and_never_the_black_around_the_disc() {
        val given = 512
        val middle = given / 2f
        // A disc of one grey on black, its last pixel towards the edge half mixed with the black, as the file's is.
        val disc = ByteArray(given * given) { at ->
            val x = at % given + 0.5f - middle
            val y = at / given + 0.5f - middle
            val from = sqrt(x * x + y * y)
            when {
                from < middle - 1 -> GREY.toByte()
                from < middle -> (GREY / 2).toByte()
                else -> 0
            }
        }
        val surface = MoonSurface(given, disc)
        listOf(27, 90, 108, given, 600).forEach { side ->
            val ground = surface.at(side)
            assertEquals(side * side, ground.size)
            assertTrue(ground.all { (it.toInt() and FULL) == GREY }, "at $side every pixel is the disc's grey")
        }
        assertTrue(surface.roughly(27).all { (it.toInt() and FULL) == GREY })
        assertEquals(GREY / 255f, surface.mean(), HAIR)
    }

    @Test
    fun a_surface_made_smaller_is_the_mean_of_what_each_pixel_covers() {
        // Stripes of black and white one pixel wide, halved: every new pixel covers one of each.
        val stripes = ByteArray(64 * 64) { if (it % 2 == 0) 0 else FULL.toByte() }
        val halved = MoonSurface(64, stripes).at(32)
        // The middle, away from the edge that is filled from inside: (0 + 255) / 2 = 127.5
        val middle = (8 until 24).flatMap { row -> (8 until 24).map { halved[row * 32 + it].toInt() and FULL } }
        assertTrue(middle.all { it == 127 || it == 128 }, "$middle")
    }

    @Test
    fun a_picture_is_named_by_its_size_its_lit_part_to_a_thousandth_and_its_side_of_the_world() {
        assertEquals(MoonKey(108, 997, waxing = true, southernSky = false), MoonKey.of(108, 0.9974f, true, false))
        assertEquals(MoonKey.of(108, 0.9974f, true, false), MoonKey.of(108, 0.9966f, true, false), "one picture")
        // A full and a dark moon are one picture whether they grow or shrink.
        assertEquals(MoonKey.of(108, 1f, waxing = true, southernSky = false), MoonKey.of(108, 0.9996f, false, false))
        assertEquals(MoonKey.of(108, 0f, waxing = true, southernSky = false), MoonKey.of(108, 0.0004f, false, false))
        // Its stand-in is a quarter the side, and 48 at most.
        assertEquals(27, MoonKey.of(108, 0.5f, true, false).small().side)
        assertEquals(48, MoonKey.of(450, 0.5f, true, false).small().side)
        assertEquals(22, MoonKey.of(90, 0.5f, true, false).small().side)
    }

    private val Int.alpha: Int get() = this ushr 24

    private fun rgb(red: Int, green: Int, blue: Int): Int = (FULL shl 24) or (red shl 16) or (green shl 8) or blue

    /** The largest difference between two colours' parts. */
    private fun apart(first: Int, second: Int): Int =
        listOf(16, 8, 0).maxOf { abs(((first ushr it) and FULL) - ((second ushr it) and FULL)) }

    private companion object {
        const val SIDE = 100
        const val MIDDLE_ROW = 50

        /** x = −0.61 and x = 0.61 on the middle row: well inside each half. */
        const val LEFT = 19
        const val RIGHT = 80

        /** The head's moon: 36 dp at 3 pixels a dp. */
        const val HEAD = 108
        const val FULL = 255
        const val GREY = 200
        const val HAIR = 0.0001f

        /** A difference of this many of 255 is seen; of [PLAIN], plainly. */
        const val SEEN = 16
        const val PLAIN = 64

        /** A ground that is sea on its left half and highland on its right. */
        val seaOnTheLeft = ByteArray(SIDE * SIDE) { if (it % SIDE < SIDE / 2) 0 else FULL.toByte() }
    }
}
