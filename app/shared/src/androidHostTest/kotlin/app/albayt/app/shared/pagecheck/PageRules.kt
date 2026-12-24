package app.albayt.app.shared.pagecheck

import kotlin.math.abs
import kotlin.math.ceil

/** What a laid-out page must never show (docs/testing/quran.md, "The page check"). */
internal enum class Rule(val says: String) {
    Words("the screen does not hold the page's words, each once and in order"),
    Cut("a word does not fit on its one line"),
    Squeezed("a word is wider than its share of the line"),
    Overlap("two words of a line overlap, or are not in order from the right"),
    WiderThanPage("a line's words together are wider than the page gives the line"),
    OutsidePage("a word lies outside its line, a line outside the page, or the page outside the screen"),
    Slots("the lines do not share the page's height equally, one under the other"),
    OneSize("the page's words are not all of one size"),
    LargerThanPrinted("the letters are larger than the printed line's width allows"),
    NotItsFont("a word is not as wide as its page's font makes it"),
    FollowsTextSize("the page's letters change with the text size, in the same room"),
    ShrinksWithBars("the page's letters are smaller where the bars, grown with the text, leave the page less height"),
}

/**
 * One fault on one line: what was [measured] against what is [allowed], in pixels. [line] is the line's number on its
 * page, 0 for the page as a whole.
 */
internal data class Problem(
    val rule: Rule,
    val case: Case,
    val line: Int,
    val measured: Float,
    val allowed: Float,
    val what: String,
) {
    override fun toString(): String = "$case, line $line: ${rule.says}: $what (measured $measured, allowed $allowed)"
}

/**
 * The printed letters' own measures of a page, for the rules that only its own font answers: the printed line's width
 * in ems, the page font's widths, and those of the font its basmala lines are drawn in.
 */
internal class Printed(val lineWidth: Float, val widths: FontWidths, val basmalaWidths: FontWidths)

/** The laid-out page [reading] of [case] against every rule that one layout can answer. */
internal fun problemsOf(case: Case, reading: PageReading, printed: Printed?): List<Problem> = when (reading) {
    is PageReading.NotRead -> listOf(Problem(Rule.Words, case, reading.line, 0f, 0f, reading.why))
    is PageReading.Read -> PageRules(case, reading.page, printed).problems()
}

/**
 * The letters of the same page on the same screen at another text size. The Mushaf page never follows the text size
 * (design answers, "Sizes"): its letters follow the screen's width only. Two things can change them, and they are told
 * apart by laying the page out a third time, at 100 % in the very room it has at this text size ([inSameRoom]; null
 * when that room is the one it has at 100 %):
 * - the letters differ from those at 100 % in the same room: the page itself follows the text size;
 * - they are the same in the same room, and differ only because the bars grew and left the page less height.
 */
internal fun textSizeProblems(
    case: Case,
    page: PageOnScreen,
    atNormal: PageOnScreen,
    inSameRoom: PageOnScreen?,
): List<Problem> = page.lines.indices.mapNotNull { index ->
    val line = page.lines[index].line.number
    val now = page.lines[index].words.first().letter
    val normal = atNormal.lines[index].words.first().letter
    val room = (inSameRoom ?: atNormal).lines[index].words.first().letter
    when {
        abs(now - normal) <= SAME_SIZE -> null
        abs(now - room) > SAME_SIZE -> Problem(Rule.FollowsTextSize, case, line, now, room, "its letters' size")
        else -> Problem(Rule.ShrinksWithBars, case, line, now, normal, "its letters' size")
    }
}

/** Whether [page]'s letters, line by line, are those of [atNormal]. */
internal fun sameLetters(page: PageOnScreen, atNormal: PageOnScreen): Boolean = page.lines.indices.all { index ->
    abs(page.lines[index].words.first().letter - atNormal.lines[index].words.first().letter) <= SAME_SIZE
}

/**
 * How far a line's text, as the text engine measures its height, is taller than the line's slot: the most of any line
 * of [page], in pixels, with that line's number, text and slot. The printed fonts' own line is taller than a slot of
 * the printed page, which by itself is not something a person sees: this is printed with a run, and is no fault.
 */
internal fun tallestOverSlot(page: PageOnScreen): OverSlot = page.lines.map { line ->
    OverSlot(line.line.number, line.words.maxOf { it.ownHeight }, line.slot.height)
}.maxBy { it.over }

internal class OverSlot(val line: Int, val text: Float, val slot: Int) {
    val over: Float get() = text - slot
}

private class PageRules(private val case: Case, private val page: PageOnScreen, private val printed: Printed?) {

    private val found = mutableListOf<Problem>()

    fun problems(): List<Problem> {
        page.lines.forEach { line ->
            words(line)
            width(line)
            place(line)
            if (printed != null) font(line, printed)
        }
        page.bands.forEach { band -> inside(band.line.number, "the surah's band in its slot", band.box, band.slot) }
        slots()
        size()
        screen()
        return found
    }

    private fun fault(rule: Rule, line: Int, measured: Number, allowed: Number, what: String) {
        found += Problem(rule, case, line, measured.toFloat(), allowed.toFloat(), what)
    }

    /** Each word whole, with the room it needs. */
    private fun words(line: LineOnScreen) {
        val number = line.line.number
        line.words.forEachIndexed { index, word ->
            val name = "word ${index + 1}"
            if (!word.whole) fault(Rule.Cut, number, word.ownWidth, word.box.width, "$name is cut")
            if (ceil(word.ownWidth) > word.box.width) {
                fault(Rule.Squeezed, number, word.ownWidth, word.box.width, "$name needs more than it has")
            }
        }
    }

    /** The words together no wider than the line, in order from the right, none on another. */
    private fun width(line: LineOnScreen) {
        val number = line.line.number
        val needed = line.words.sumOf { ceil(it.ownWidth).toDouble() }
        if (needed > line.box.width) {
            fault(Rule.WiderThanPage, number, needed, line.box.width, "its ${line.words.size} words together")
        }
        line.words.zipWithNext().forEachIndexed { index, (first, second) ->
            if (second.box.right > first.box.left + HALF) {
                val what = "word ${index + 2} reaches past the start of word ${index + 1}"
                fault(Rule.Overlap, number, second.box.right, first.box.left, what)
            }
        }
    }

    /** Every word in its line, the line in its slot, the slot in the page. */
    private fun place(line: LineOnScreen) {
        val number = line.line.number
        line.words.forEachIndexed { index, word -> inside(number, "word ${index + 1} in its line", word.box, line.box) }
        inside(number, "the line in its slot", line.box, line.slot)
        inside(number, "the slot in the page", line.slot, page.area)
    }

    private fun inside(line: Int, what: String, inner: Box, outer: Box) {
        val sideways = maxOf(outer.left - inner.left, inner.right - outer.right)
        val past = maxOf(sideways, outer.top - inner.top, inner.bottom - outer.bottom)
        if (past > PIXEL) fault(Rule.OutsidePage, line, past, 0, "$what, by this many pixels")
    }

    /**
     * With its own font, a word is as wide as the font's own table says at the size it is drawn. As measured on the
     * host, the text engine's widths are whole pixels and follow the letter's size in whole pixels (a letter of 76.3
     * pixels measures as one of 76), so a word may be as narrow as its font makes it at a letter one pixel smaller,
     * and a pixel a glyph either way. A word drawn in another font, or with a glyph the font lacks, is far outside
     * that.
     */
    private fun font(line: LineOnScreen, printed: Printed) {
        val widths = if (line.line.kind == DrawnLine.Kind.Basmala) printed.basmalaWidths else printed.widths
        line.words.forEachIndexed { index, word ->
            val ems = widths.ems(word.text)
            val glyphs = word.text.length
            val fits = ems != null && word.ownWidth in ems * (word.letter - PIXEL) - glyphs..ems * word.letter + glyphs
            if (!fits) {
                val what = "word ${index + 1}, against its font's own width"
                fault(Rule.NotItsFont, line.line.number, word.ownWidth, (ems ?: 0f) * word.letter, what)
            }
        }
    }

    /** The slots are equal shares of the page's height, one under the other. */
    private fun slots() {
        val slots = page.slots
        val tallest = slots.maxOf { it.height }
        val shortest = slots.minOf { it.height }
        if (tallest - shortest > PIXEL) fault(Rule.Slots, 0, tallest, shortest, "the tallest slot against the shortest")
        slots.zipWithNext().forEachIndexed { index, (upper, lower) ->
            if (abs(lower.top - upper.bottom) > PIXEL) {
                fault(Rule.Slots, index + 2, lower.top, upper.bottom, "its slot's top against the slot above's bottom")
            }
        }
    }

    /** One size for all the words of the page's lines (a basmala has its own), and never above the printed size. */
    private fun size() {
        val lines = page.lines.filter { it.line.kind == DrawnLine.Kind.Words }
        val sizes = lines.flatMap { line -> line.words.map { it.letter } }
        val largest = sizes.max()
        val smallest = sizes.min()
        if (largest - smallest > SAME_SIZE) fault(Rule.OneSize, 0, largest, smallest, "the largest against the least")
        if (printed != null) {
            val full = lines.first().box.width / printed.lineWidth
            if (largest > full + SAME_SIZE) fault(Rule.LargerThanPrinted, 0, largest, full, "the letters' size")
        }
    }

    /** The page on the screen: between its sides always; between its top and bottom unless the page is scrolled. */
    private fun screen() {
        val area = page.area
        val screen = page.screen
        val sideways = maxOf(screen.left - area.left, area.right - screen.right)
        if (sideways > PIXEL) fault(Rule.OutsidePage, 0, sideways, 0, "the page past the screen's side, in pixels")
        val down = maxOf(screen.top - area.top, area.bottom - screen.bottom)
        if (!case.look.screen.scrolled && down > PIXEL) {
            fault(Rule.OutsidePage, 0, down, 0, "the page past the screen's top or bottom, in pixels")
        }
    }

    private companion object {
        /** Boxes are whole pixels: a share of a height or a width may round one pixel up or down. */
        const val PIXEL = 1f
        const val HALF = 0.5f
    }
}

/** Two sizes that are one size: apart by less than a hundredth of a pixel. */
private const val SAME_SIZE = 0.01f
