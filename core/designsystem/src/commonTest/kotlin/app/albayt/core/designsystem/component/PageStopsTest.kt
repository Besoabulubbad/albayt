package app.albayt.core.designsystem.component

import androidx.compose.ui.unit.IntRect
import app.albayt.core.model.AyahKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What a screen reader is given for a printed page, as rules (docs/testing/quran.md): which words make a stop, what is
 * said for it, where it comes, and the area it takes. The words here are no verse's: «كلمة ١», «كلمة ٢» and so on, each
 * drawn with a code as a page font's words are.
 */
class PageStopsTest {

    private val first = PrintedAyah(AyahKey(2, 1), "الأولى")
    private val second = PrintedAyah(AyahKey(2, 2), "الثانية")

    /** Word [number] of [ayah], drawn with a code; an end mark is drawn and says nothing. */
    private fun word(number: Int, ayah: PrintedAyah?, mark: Boolean = false) =
        PrintedWord(drawn = ('\uFB51' + number).toString(), spoken = "كلمة $number".takeUnless { mark }, ayah = ayah)

    private fun line(vararg words: PrintedWord, selected: Set<Int> = emptySet()) =
        PrintedLine.Words(words.toList(), centered = false, selected = selected)

    private val band = PrintedLine.Band(2, "سورة", "تفاصيل", BandMark("ترتيبها", "٢"), BandMark("آياتها", "٣"))

    @Test
    fun an_ayah_that_crosses_lines_is_one_stop_named_then_read_in_its_words_own_letters() {
        val stops = pageStops(
            listOf(
                line(word(1, first), word(2, first), word(3, first, mark = true), word(4, second)),
                line(word(5, second), word(6, second)),
                line(word(7, second), word(8, second, mark = true)),
            ),
        )
        assertEquals(listOf("الأولى، كلمة 1 كلمة 2", "الثانية، كلمة 4 كلمة 5 كلمة 6 كلمة 7"), stops.map { it.spoken })
        assertEquals(listOf(PageStop.Part(0, 0..2)), stops[0].parts)
        assertEquals(listOf(PageStop.Part(0, 3..3), PageStop.Part(1, 0..1), PageStop.Part(2, 0..1)), stops[1].parts)
        assertEquals(listOf(first, second), stops.map { it.ayah })
        assertTrue(stops.none { stop -> stop.spoken.any { it in '\uE000'..'\uF8FF' || it in '\uFB50'..'\uFDFF' } })
    }

    @Test
    fun acting_on_a_stop_acts_on_its_first_word_and_the_stops_follow_the_page() {
        val lines = listOf(
            band,
            PrintedLine.Basmala(listOf(word(1, null), word(2, null))),
            line(word(3, first), word(4, first, mark = true), word(5, second)),
            line(word(6, second), word(7, second, mark = true)),
        )
        val stops = pageStops(lines)
        assertEquals(listOf(1 to 0, 2 to 0, 2 to 2), stops.map { it.line to it.word })
        val order = listOf(readingOrder(0)) + stops.map { it.order }
        assertEquals(order.sorted(), order, "the band, the basmala, then the ayahs")
        assertEquals(order.size, order.toSet().size, "no two share a place")
    }

    @Test
    fun the_basmala_s_words_are_one_stop_on_their_line_with_no_name_and_nothing_to_act_on() {
        val basmala = PrintedLine.Basmala(listOf(word(1, null), word(2, null)))
        val stops = pageStops(listOf(basmala, line(word(3, first)), band, basmala))
        assertEquals(listOf("كلمة 1 كلمة 2", "الأولى، كلمة 3", "كلمة 1 كلمة 2"), stops.map { it.spoken })
        assertEquals(listOf(false, true, false), stops.map { it.tappable })
        assertNull(stops.first().ayah)
    }

    @Test
    fun a_stop_is_selected_when_a_word_of_it_is_on_any_line() {
        val stops = pageStops(
            listOf(
                line(word(1, first), word(2, first, mark = true), word(3, second)),
                line(word(4, second), word(5, second, mark = true), selected = setOf(0, 1)),
            ),
        )
        assertEquals(listOf(false, true), stops.map { it.selected })
    }

    @Test
    fun the_same_ayah_met_again_after_another_is_another_stop() {
        val stops = pageStops(listOf(line(word(1, first), word(2, second), word(3, first))))
        assertEquals(listOf("الأولى، كلمة 1", "الثانية، كلمة 2", "الأولى، كلمة 3"), stops.map { it.spoken })
        assertEquals(3, stops.map { it.order }.toSet().size)
    }

    @Test
    fun a_stop_takes_the_smallest_area_that_holds_its_words_once_they_are_all_placed() {
        val stops = pageStops(
            listOf(
                line(word(1, first), word(2, first, mark = true), word(3, second)),
                line(word(4, second), word(5, second, mark = true)),
            ),
        )
        // Right to left: the first word of a line is at its right end.
        val top = mapOf(0 to (200f to 300f), 1 to (120f to 200f), 2 to (0f to 100f))
        val foot = mapOf(0 to (150f to 300f), 1 to (100f to 150f))
        val slots = mapOf(0 to LineSpan(top = 0f, height = 40f), 1 to LineSpan(top = 40f, height = 40f))
        val placed = PlacedWords(slots, listOf(top, foot))
        assertEquals(IntRect(left = 120, top = 0, right = 300, bottom = 40), placed.area(stops[0]))
        assertEquals(IntRect(left = 0, top = 0, right = 300, bottom = 80), placed.area(stops[1]))
        assertNull(PlacedWords(slots, listOf(top, foot - 1)).area(stops[1]), "a word is not placed yet")
        assertNull(PlacedWords(slots - 1, listOf(top, foot)).area(stops[1]), "a line is not placed yet")
    }

    @Test
    fun a_verse_is_read_as_what_names_it_then_its_words() {
        assertEquals("مرجع، تفاصيل، أول ثان", spokenVerse(listOf("مرجع", "تفاصيل"), listOf("أول", "ثان")))
        assertEquals("تفاصيل، أول ثان", spokenVerse(listOf(null, "تفاصيل"), listOf("أول", "ثان")))
        assertEquals("أول ثان", spokenVerse(listOf(null), listOf("أول", "ثان")))
        assertEquals("مرجع، أول ثان، خاتمة", spokenVerse(listOf("مرجع"), listOf("أول", "ثان"), after = "خاتمة"))
    }

    @Test
    fun a_stop_says_its_name_what_opens_the_ayah_its_words_and_what_closes_it_in_that_order() {
        val ayah = PrintedAyah(AyahKey(2, 26), "اسم", opens = "فاتحة", closes = "خاتمة")
        val plain = PrintedAyah(AyahKey(2, 27), "اسم آخر")
        val stops = pageStops(
            listOf(line(word(1, ayah), word(2, ayah, mark = true), word(3, plain), word(4, plain, mark = true))),
        )
        assertEquals(listOf("اسم، فاتحة، كلمة 1، خاتمة", "اسم آخر، كلمة 3"), stops.map { it.spoken })
    }
}
