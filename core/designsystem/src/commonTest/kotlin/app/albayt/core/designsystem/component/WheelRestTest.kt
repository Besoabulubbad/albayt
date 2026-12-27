package app.albayt.core.designsystem.component

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Where the parts of the verse wheel stand (design v10 L3a, L3d; docs/specs/screens/live.md, "The listener's page"),
 * by numbers and with nothing drawn: at rest on one ayah as the board has it, and between two rests, where nothing
 * jumps and the ayah that comes into the band stays under the finger that brings it.
 */
class WheelRestTest {

    private val sizes = WheelSizes(height = 430, line = 32f, bandMargin = 6, bandPad = 8, besidePad = 4, mark = 20)
    private val short = WheelAyah(tall = 40, lines = 1)
    private val middle = WheelAyah(tall = 120, lines = 3)
    private val long = WheelAyah(tall = 900, lines = 18)

    @Test
    fun the_band_is_whole_and_the_ayahs_beside_it_show_two_whole_lines_in_the_middle_of_the_room() {
        val rest = WheelRest.on(sizes, at = middle, before = middle, after = middle, far = middle)
        assertEquals(120, rest.shows)
        assertEquals(0, rest.inside)
        assertEquals(136, rest.bandHeight, "8 over the ayah and 8 under it")
        val beside = listOf(rest.before, rest.after, rest.far).map { assertNotNull(it) }
        assertEquals(listOf(2, 2, 2), beside.map { it.lines })
        assertEquals(listOf(72, 72, 72), beside.map { it.height }, "two lines of 32, 4 over them and 4 under them")
        assertEquals(sizes.height, beside.first().top + (beside.last().top + beside.last().height), "in the middle")
        assertEquals(beside[0].top + beside[0].height + 6, rest.bandTop, "6 from the band")
        assertEquals(rest.bandTop + rest.bandHeight + 6, beside[1].top)
    }

    @Test
    fun an_ayah_taller_than_the_room_takes_all_of_it_and_scrolls_inside() {
        val rest = WheelRest.on(sizes, at = long, before = middle, after = middle, far = middle)
        assertEquals(430 - 12 - 16, rest.shows)
        assertEquals(900 - rest.shows, rest.inside)
        assertEquals(6, rest.bandTop)
        assertEquals(listOf(0, 0, 0), listOf(rest.before, rest.after, rest.far).map { it?.lines }, "nothing beside it")
    }

    /** What the foot leaves free is lent to an ayah that needs it, from its lower edge alone. */
    @Test
    fun an_ayah_taller_than_the_room_goes_on_into_what_is_free_under_it_and_no_other_moves_for_it() {
        fun sizes(more: Int) = WheelSizes(430, 32f, bandMargin = 6, bandPad = 8, besidePad = 4, mark = 20, more = more)
        fun on(more: Int, at: WheelAyah) = WheelRest.on(sizes(more), at, before = middle, after = middle, far = middle)
        val (none, some) = on(0, long) to on(200, long)
        assertEquals(none.bandTop, some.bandTop)
        assertEquals(none.bandHeight + 200, some.bandHeight)
        assertEquals(none.inside - 200, some.inside)
        // One that is whole within it takes what it needs and no more.
        val near = WheelAyah(tall = 450, lines = 9)
        assertEquals(0, on(200, near).inside)
        assertEquals(450 + 2 * 8, on(200, near).bandHeight)
        listOf(short, middle).forEach { ayah ->
            assertEquals(on(0, ayah).bandTop, on(200, ayah).bandTop)
            assertEquals(on(0, ayah).after?.top, on(200, ayah).after?.top)
        }
    }

    @Test
    fun an_ayah_beside_a_tall_band_shows_as_many_whole_lines_as_its_part_holds_and_a_mark_never_stands_alone() {
        // 430 - (290 + 28) = 112 is left to three: 37 or 38 each, room for no line and 8 of its edges.
        val tight = WheelRest.on(sizes, at = WheelAyah(290, 7), before = middle, after = middle, far = middle)
        assertEquals(listOf(0, 0, 0), listOf(tight.before, tight.after, tight.far).map { it?.lines })
        val one = WheelRest.on(sizes, at = WheelAyah(240, 6), before = middle, after = middle, far = middle)
        assertEquals(listOf(1, 1, 1), listOf(one.before, one.after, one.far).map { it?.lines })
        // The same part with the reciter's mark in it has no room for a line, so the mark is not there either.
        val marked = WheelRest.on(sizes, WheelAyah(240, 6), before = null, WheelAyah(120, 3, marked = true), middle)
        assertEquals(1, marked.after?.lines)
        assertEquals(20 + 32 + 8, marked.after?.height)
    }

    @Test
    fun at_the_two_ends_of_the_quran_there_is_nothing_on_one_side() {
        val first = WheelRest.on(sizes, at = short, before = null, after = short, far = short)
        assertNull(first.before)
        assertTrue(first.bandTop > 6)
        val last = WheelRest.on(sizes, at = short, before = short, after = null, far = null)
        assertNull(last.after)
        assertEquals(last.bandTop + last.bandHeight, last.end)
    }

    /** The wheel between two rests of [ayahs], as [WheelBook] reads it. */
    private fun rest(ayahs: List<WheelAyah>, at: Int, of: WheelSizes = sizes) = WheelRest.on(
        of,
        ayahs[at],
        ayahs.getOrNull(at - 1),
        ayahs.getOrNull(at + 1),
        ayahs.getOrNull(at + 2),
    )

    @Test
    fun nothing_jumps_as_one_ayah_gives_the_band_to_the_next_whatever_their_lengths() {
        val random = Random(seed = 27)
        val forms = listOf(
            sizes,
            WheelSizes(278, 32f, 6, 8, 4, 20, showsBefore = false, showsFar = false),
            WheelSizes(520, 48f, 6, 8, 4, 32, showsFar = false),
        )
        forms.forEach { form ->
            repeat(400) {
                val ayahs = List(7) {
                    // A line in the band is a quarter taller than one beside it, and holds a fifth less.
                    val lines = random.nextInt(1, 16)
                    val tall = (lines * form.line * 1.25f).toInt()
                    WheelAyah(tall, lines = (lines * 4 + 4) / 5, marked = random.nextInt(4) == 0)
                }
                val from = rest(ayahs, 2, form)
                val to = rest(ayahs, 3, form)
                val next = rest(ayahs, 4, form)
                val arrived = WheelNow(form, place = 2, from, to, over = 1f)
                val rests = WheelNow(form, place = 3, to, to, over = 0f)
                assertEquals(rests.bandTop, arrived.bandTop)
                assertEquals(rests.bandHeight, arrived.bandHeight)
                assertEquals(rests.inBand(3, scrolled = 0), arrived.inBand(3, scrolled = from.inside))
                (1..6).forEach { at ->
                    listOf(true, false).forEach { before ->
                        val then = arrived.beside(at, before)
                            ?.takeIf { it.isSeen() && (before || !it.isBehind(arrived)) }
                        val now = rests.beside(at, before)?.takeIf { it.lines > 0 }
                        assertEquals(now?.top, then?.top, "ayah $at, before the band: $before")
                        assertEquals(now?.alpha, then?.alpha)
                        if (then?.cut == null) assertEquals(now?.lines, then?.lines)
                    }
                }
                // And it leaves as it came: the first step on from a rest is where the rest is.
                val leaves = WheelNow(form, place = 3, to, next, over = 1e-6f)
                assertEquals(rests.bandTop, leaves.bandTop, 0.01f)
                assertEquals(rests.bandHeight, leaves.bandHeight, 0.01f)
            }
        }
    }

    /** Whether anything of it is drawn: a line at least, and some of it. */
    private fun BesideNow.isSeen() = alpha > 0f && lines > 0 && cut != 0f

    /** Whether this has gone behind the band, which is drawn over it; its mark, over it, is not seen any more. */
    private fun BesideNow.isBehind(now: WheelNow) =
        top >= now.bandTop - sizes.mark * 2 && top < now.bandTop + now.bandHeight

    @Test
    fun the_ayah_that_comes_into_the_band_moves_as_far_as_the_finger() {
        val ayahs = listOf(middle, short, long, middle, short, middle)
        (0..3).forEach { place ->
            val from = rest(ayahs, place)
            val to = rest(ayahs, place + 1)
            val travel = (from.shows + sizes.gap - (to.bandTop - from.bandTop)).toFloat()
            fun top(over: Float) = assertNotNull(WheelNow(sizes, place, from, to, over).inBand(place + 1, from.inside))
            val moved = top(0.1f) - top(0.9f)
            assertEquals(travel * 0.8f, moved, 0.01f, "from ayah $place to the next")
        }
    }
}
