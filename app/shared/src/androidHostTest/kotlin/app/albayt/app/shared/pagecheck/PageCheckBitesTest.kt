package app.albayt.app.shared.pagecheck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.albayt.core.designsystem.component.LocalPageProbe
import app.albayt.feature.mushaf.MushafScreen
import app.albayt.feature.mushaf.MushafUiState
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The page check is only as strict as what reads the screen and judges it. Each test here puts one known fault where
 * the check looks and asserts that it is reported: a check that cannot fail proves nothing.
 *
 * Most faults are put into a page made here, of the shape `PrintedPage` gives one (words in a line, the line in a
 * slot, the slots in a page) and telling the probe of its words as `PrintedPage` does, with words that are no verse.
 * The reader itself cannot be made to draw them: it measures before it draws. Three are put on a real page of the
 * reader: a word the screen lacks, words out of order, and a page drawn in another page's font.
 */
@Config(qualifiers = Screen.DESIGN)
internal class PageCheckBitesTest : PageCheck() {

    /** «first», «second», «third», «fourth», five times over: no verse is typed here. */
    private val words = List(WORDS) { listOf("أول", "ثان", "ثالث", "رابع")[it % 4] }
    private val lines = List(5) { DrawnLine(it + 1, words, DrawnLine.Kind.Words) }
    private val look = Look(Screen.Design, Letters.Fallback, textScale = 1f)
    private val case = Case(page = 3, look)

    @Test
    fun a_sound_page_of_the_same_make_has_no_fault() {
        assertEquals(emptyList(), made(Make()), "the made page is sound until a fault is put into it")
        assertEquals(emptyList(), made(Make(letters = { _, _ -> Letter.FollowingTextSize(FITS_AT_NORMAL) })))
    }

    @Test
    fun a_page_narrower_than_its_lines_need_is_caught() {
        val found = made(Make(line = Modifier.fillMaxWidth(NARROW)))
        assertCaught(Rule.WiderThanPage, found)
        assertCaught(Rule.Squeezed, found)
        assertCaught(Rule.Cut, found)
    }

    @Test
    fun a_word_made_longer_than_its_line_is_caught() {
        val long = lines.map { line ->
            if (line.number == 2) DrawnLine(2, words.dropLast(1) + words.last().repeat(LONG), line.kind) else line
        }
        val found = made(Make(), long)
        assertCaught(Rule.Squeezed, found)
        assertTrue(found.all { it.line == 2 }, "only the line with the long word: $found")
    }

    @Test
    fun a_text_size_that_breaks_a_line_is_caught_and_so_are_letters_that_follow_it() {
        val make = Make(letters = { _, _ -> Letter.FollowingTextSize(FITS_AT_NORMAL) })
        val normal = read(make, lines, textScale = 1f)
        val large = read(make, lines, textScale = 2f)
        val atLarge = Case(case.page, look.copy(textScale = 2f))
        assertCaught(Rule.Squeezed, problemsOf(atLarge, PageReading.Read(large), printed = null))
        // The made page has the same room at both text sizes: its letters follow the text size and nothing else.
        assertCaught(Rule.FollowsTextSize, textSizeProblems(atLarge, large, normal, inSameRoom = null))
        assertEquals(emptyList(), textSizeProblems(atLarge, normal, normal, inSameRoom = null), "the same letters")
    }

    @Test
    fun letters_that_only_the_room_made_smaller_are_told_from_letters_that_follow_the_text_size() {
        val normal = read(Make(), lines, textScale = 1f)
        val smaller = read(Make(letters = { _, _ -> Letter.Fixed(LETTER - 4f) }), lines, textScale = 1f)
        val atLarge = Case(case.page, look.copy(textScale = 2f))
        // At 100 % in the same room the letters are as small: the room made them so, not the text size.
        val room = textSizeProblems(atLarge, smaller, normal, inSameRoom = smaller)
        assertEquals(setOf(Rule.ShrinksWithBars), room.map { it.rule }.toSet())
        // At 100 % in the same room they are the larger ones: the page follows the text size.
        assertCaught(Rule.FollowsTextSize, textSizeProblems(atLarge, smaller, normal, inSameRoom = normal))
    }

    @Test
    fun text_taller_than_its_slot_is_measured() {
        val page = read(Make(slot = { Modifier.height(SHORT_SLOT.dp) }), lines, textScale = 1f)
        val most = tallestOverSlot(page)
        assertEquals(SHORT_SLOT * 3, most.slot, "the slot is 6 dp of 3 pixels")
        assertTrue(most.over > 1f, "the text is taller than its slot by ${most.over} px")
        assertTrue(tallestOverSlot(read(Make(), lines, textScale = 1f)).over <= 0f, "and not in a sound page")
    }

    @Test
    fun words_laid_on_each_other_are_caught() {
        assertCaught(Rule.Overlap, made(Make(between = Arrangement.spacedBy((-ON_EACH_OTHER).dp))))
    }

    @Test
    fun a_line_pushed_off_its_page_is_caught() {
        assertCaught(Rule.OutsidePage, made(Make(line = Modifier.fillMaxWidth().offset(x = PUSHED.dp))))
    }

    @Test
    fun slots_of_unequal_height_are_caught() {
        assertCaught(Rule.Slots, made(Make(slot = { Modifier.weight(if (it == 0) 2f else 1f) })))
    }

    @Test
    fun two_sizes_of_letters_on_one_page_are_caught() {
        val letters = { line: Int, _: Int -> Letter.Fixed(if (line == 0) LETTER + 2f else LETTER) }
        assertCaught(Rule.OneSize, made(Make(letters = letters)))
    }

    @Test
    fun a_page_of_another_make_and_a_page_that_tells_nothing_are_reported_as_not_read() {
        val inOneColumn = layOut(lines, framed = false, textScale = 1f) {
            // Every word straight in one column: no lines, no slots.
            val probe = LocalPageProbe.current
            Column {
                lines.forEachIndexed { index, line ->
                    line.words.forEachIndexed { at, word ->
                        val style = TextStyle(fontSize = FITS_AT_NORMAL.sp)
                        BasicText(word, Modifier.onPlaced { probe?.placed(index, at, word, style, it) }, style)
                    }
                }
            }
        }
        assertCaught(Rule.Words, problemsOf(case, inOneColumn, printed = null))
        val silent = layOut(lines, framed = false, textScale = 1f) { MadePage(lines, Make(), tells = false) }
        assertCaught(Rule.Words, problemsOf(case, silent, printed = null))
    }

    @Test
    fun a_word_the_screen_does_not_show_and_words_out_of_order_are_caught_on_a_real_page() {
        val drawn = draw(case.page, Letters.Fallback)
        fun found(expected: List<DrawnLine>): List<Problem> {
            val reading = layOut(expected, drawn.framed, textScale = 1f) { MushafScreen(drawn.state, {}) }
            return problemsOf(case, reading, printed = null).filter { it.rule == Rule.Words }
        }
        assertEquals(emptyList(), found(drawn.lines), "the page as the verse data has it is on the screen")
        // The screen shows the true page. What is changed is only what the check is told to expect of line 4.
        val oneMore = drawn.lines.map { line ->
            if (line.number == LINE) DrawnLine(LINE, line.words + line.words.last(), line.kind) else line
        }
        assertCaught(Rule.Words, found(oneMore))
        val oneLess = drawn.lines.map { line ->
            if (line.number == LINE) DrawnLine(LINE, line.words.dropLast(1), line.kind) else line
        }
        assertCaught(Rule.Words, found(oneLess))
        val swapped = drawn.lines.map { line ->
            if (line.number == LINE) DrawnLine(LINE, line.words.drop(2) + line.words.take(2), line.kind) else line
        }
        assertCaught(Rule.Words, found(swapped))
    }

    @Test
    fun a_page_drawn_in_another_page_s_font_is_caught() {
        assumeTrue("QPC_WOFF_DIR names no folder of page fonts", printedFonts != null)
        val printed = Case(case.page, look.copy(letters = Letters.Printed))
        val drawn = draw(printed.page, Letters.Printed)
        fun found(state: MushafUiState): List<Problem> {
            val reading = layOut(drawn.lines, framed = false, textScale = 1f) { MushafScreen(state, {}) }
            return problemsOf(printed, reading, drawn.printed).filter { it.rule == Rule.NotItsFont }
        }
        assertEquals(emptyList(), found(drawn.state), "in its own font every word is as wide as the font makes it")
        val other = draw(printed.page + 1, Letters.Printed).state.fonts.getValue(printed.page + 1)
        assertCaught(Rule.NotItsFont, found(drawn.state.copy(fonts = drawn.state.fonts + (printed.page to other))))
    }

    @Test
    fun a_fault_that_is_not_listed_fails_the_run_and_so_does_a_listed_one_that_is_gone() {
        fun problem(rule: Rule, page: Int) = Problem(rule, Case(page, look), line = 1, 2f, 1f, "planted")
        val listed = { fault: Fault, at: Look -> if (fault == Fault.TooWide && at == look) setOf(3, 4) else emptySet() }
        val playing = look.copy(playing = true)
        fun verdict(vararg found: Problem) = Verdict.of(found.toList(), pages = 1..10, listOf(look, playing), listed)

        val asListed = verdict(problem(Rule.Cut, 3), problem(Rule.Squeezed, 4))
        assertTrue(asListed.sound, "what is found is what is listed: $asListed")
        assertEquals(setOf(3, 4), asListed.still.values.single())

        val oneMore = verdict(problem(Rule.Cut, 3), problem(Rule.Squeezed, 4), problem(Rule.WiderThanPage, 5))
        assertFalse(oneMore.sound, "page 5 is not listed")
        assertEquals(listOf(5), oneMore.added.values.single().map { it.case.page })

        val whilePlaying = Problem(Rule.Cut, Case(3, playing), line = 1, 2f, 1f, "planted")
        val otherLook = verdict(problem(Rule.Cut, 3), problem(Rule.Squeezed, 4), whilePlaying)
        assertFalse(otherLook.sound, "page 3 is listed with no recitation, not with one under way")

        val oneGone = verdict(problem(Rule.Cut, 3))
        assertFalse(oneGone.sound, "page 4 is listed and no longer faulty")
        assertEquals(setOf(4), oneGone.gone.values.single())

        val anotherKind = verdict(problem(Rule.Cut, 3), problem(Rule.Squeezed, 4), problem(Rule.Overlap, 3))
        assertFalse(anotherKind.sound, "no page is known to have overlapping words")
        assertEquals(Rule.Overlap, anotherKind.unknown.single().rule)

        val elsewhere = Verdict.of(listOf(problem(Rule.Cut, 3)), pages = listOf(3), listOf(look), listed)
        assertTrue(elsewhere.sound, "a page that was not checked is not asked for: $elsewhere")
    }

    @Test
    fun the_list_of_known_faults_reads_back_what_a_run_writes() {
        val large = Look(Screen.Design, Letters.Printed, textScale = 1.3f)
        val playing = Look(Screen.Owner, Letters.Fallback, textScale = 2f, playing = true)
        val pages = (1..LAST_PAGE step 2).toSet() + setOf(2, 4)
        val written = KnownFaults.line(Fault.ShrinksWithBars, large, pages) + "\n" +
            KnownFaults.line(Fault.TooWide, playing, listOf(17))
        assertTrue(written.lines().size > 3 && written.lines().all { it.length <= LINE_OF_SOURCE }, written)
        val read = KnownFaults.read(written)
        assertEquals(setOf(Fault.ShrinksWithBars to large, Fault.TooWide to playing), read.keys)
        assertEquals(pages, read.getValue(Fault.ShrinksWithBars to large))
        assertEquals(setOf(17), read.getValue(Fault.TooWide to playing))
    }

    private fun made(make: Make, expected: List<DrawnLine> = lines): List<Problem> =
        problemsOf(case, PageReading.Read(read(make, expected, textScale = 1f)), printed = null)

    private fun read(make: Make, expected: List<DrawnLine>, textScale: Float): PageOnScreen {
        val reading = layOut(expected, framed = false, textScale) { MadePage(expected, make) }
        return (reading as PageReading.Read).page
    }

    private fun assertCaught(rule: Rule, found: List<Problem>) {
        assertTrue(found.any { it.rule == rule }, "the planted fault «${rule.says}» was not reported; got $found")
    }

    private companion object {
        /** In sp, a size at which a line fits the width at 100 % and not at 200 %. */
        const val FITS_AT_NORMAL = 10f
        const val WORDS = 20
        const val NARROW = 0.2f
        const val LONG = 60
        const val SHORT_SLOT = 6
        const val ON_EACH_OTHER = 12
        const val PUSHED = 40
        const val LINE = 4
        const val LAST_PAGE = 604
        const val LINE_OF_SOURCE = 100
    }
}

/** A letter of 30 px, at which a line of the twenty words fits the screen's width with room to spare. */
private const val LETTER = 30f

/** A letter's size: in pixels whatever the text size, as the Mushaf page's; or in sp, which follows it. */
private sealed interface Letter {
    class Fixed(val pixels: Float) : Letter
    class FollowingTextSize(val sp: Float) : Letter
}

/** How a page is made; the defaults make a sound one. */
private class Make(
    val line: Modifier = Modifier.fillMaxWidth(),
    val slot: ColumnScope.(index: Int) -> Modifier = { Modifier.weight(1f) },
    val between: Arrangement.Horizontal = Arrangement.SpaceBetween,
    val letters: (line: Int, word: Int) -> Letter = { _, _ -> Letter.Fixed(LETTER) },
)

/**
 * A page of the shape `PrintedPage` gives one: the page's area, its column of slots, a line in each, its words. Like
 * `PrintedPage`, it [tells] the probe of each word as the word is placed.
 */
@Composable
private fun MadePage(lines: List<DrawnLine>, make: Make, tells: Boolean = true) {
    val density = LocalDensity.current
    val probe = LocalPageProbe.current.takeIf { tells }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            lines.forEachIndexed { index, line ->
                Box(make.slot(this, index), contentAlignment = Alignment.Center) {
                    Row(make.line, make.between, Alignment.CenterVertically) {
                        line.words.forEachIndexed { at, word ->
                            val size = when (val letter = make.letters(index, at)) {
                                is Letter.Fixed -> with(density) { letter.pixels.toSp() }
                                is Letter.FollowingTextSize -> letter.sp.sp
                            }
                            val style = TextStyle(fontSize = size)
                            BasicText(
                                word,
                                Modifier.onPlaced { probe?.placed(index, at, word, style, it) },
                                style,
                                maxLines = 1,
                                overflow = TextOverflow.Visible,
                            )
                        }
                    }
                }
            }
        }
    }
}
