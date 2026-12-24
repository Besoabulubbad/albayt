package app.albayt.app.shared.pagecheck

import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import app.albayt.core.designsystem.component.PageProbe
import kotlin.math.ceil

/** A line of a page as the verse data has it: its number on the page and the words drawn on it, in order. */
internal class DrawnLine(val number: Int, val words: List<String>, val kind: Kind) {
    enum class Kind { Words, Basmala, Band }
}

/** A box on the screen, in pixels from the screen's corner. */
internal data class Box(val left: Float, val top: Float, val width: Int, val height: Int) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
}

/**
 * A word as the screen laid it out. [box] is the room its line gave it; [ownWidth] and [ownHeight] are what the text
 * engine measures for the word by itself, with nothing squeezing it; [whole] says the engine keeps all of it on its
 * one line in the room it has; [letter] is its type's size in pixels.
 */
internal class WordOnScreen(
    val text: String,
    val box: Box,
    val ownWidth: Float,
    val ownHeight: Float,
    val whole: Boolean,
    val letter: Float,
)

/** A line of words: its own [box], and the [slot] of the page's height it sits in. */
internal class LineOnScreen(val line: DrawnLine, val words: List<WordOnScreen>, val box: Box, val slot: Box)

/** A surah's band, which takes a line's slot. */
internal class BandOnScreen(val line: DrawnLine, val box: Box, val slot: Box)

/** A page as laid out: the [screen], the page's own [area] on it, and its lines from top to bottom. */
internal class PageOnScreen(
    val screen: Box,
    val area: Box,
    val lines: List<LineOnScreen>,
    val bands: List<BandOnScreen>,
) {
    /** Every slot of the page, a band's too, from top to bottom. */
    val slots: List<Box> get() = (lines.map { it.line.number to it.slot } + bands.map { it.line.number to it.slot })
        .sortedBy { it.first }.map { it.second }
}

/** What reading the screen gave: the page, or why its lines could not be found on it. */
internal sealed interface PageReading {
    class Read(val page: PageOnScreen) : PageReading
    class NotRead(val line: Int, val why: String) : PageReading
}

private class Unreadable(val line: Int, val why: String) : Exception(why)

private fun unreadable(line: Int, why: String): Nothing = throw Unreadable(line, why)

/**
 * The page check's probe (`PageProbe`): `PrintedPage` tells it of every word it places, and the laid-out page is read
 * back from what it was told. A word's line, its slot, the lines' column and the page's area are the layout's own
 * parents of the word, one above the other, so nothing here comes from the page's arithmetic.
 *
 * A page that tells nothing, or is built in another shape, is reported as not read, so a change of the page's shape
 * fails the check until this reader follows it.
 */
internal class PageReader : PageProbe {

    private class Told(val drawn: String, val style: TextStyle, val at: LayoutCoordinates)

    private val told = HashMap<Pair<Int, Int>, Told>()

    override fun placed(line: Int, word: Int, drawn: String, style: TextStyle, at: LayoutCoordinates) {
        told[line to word] = Told(drawn, style, at)
    }

    /** Before a new layout: what the last page told is forgotten. */
    fun forget() = told.clear()

    /**
     * The page of [lines] as it is on the screen under [root]. A word's own measure is taken by [measurer], the text
     * engine of the composition that drew it, from what was drawn and the style it was drawn in.
     */
    fun read(
        lines: List<DrawnLine>,
        framed: Boolean,
        root: SemanticsNode,
        measurer: TextMeasurer,
        density: Density,
    ): PageReading = try {
        val read = lines.mapIndexedNotNull { index, line ->
            if (line.kind == DrawnLine.Kind.Band) null else line.readAt(index, measurer, density)
        }
        val extra = told.keys.map { it.first }.filter { index -> lines.getOrNull(index)?.words.isNullOrEmpty() }
        if (extra.isNotEmpty()) unreadable(0, "words on the screen where the verse data has no line of words: $extra")
        if (read.map { it.row }.distinct().size != read.size) unreadable(0, "its lines are not each a line apart")
        val column = read.map { it.column }.distinct().singleOrNull() ?: unreadable(0, "its lines share no one parent")
        val area = column.parentLayoutCoordinates ?: unreadable(0, "its lines have no page around them")
        // The frame of pages 1 and 2 has the surah's name in its title: no band among their lines.
        val bands = lines.filter { it.kind == DrawnLine.Kind.Band }.takeUnless { framed }.orEmpty()
        val headings = buildList { collect(root, this) }.filter { it.isBandIn(column) }
        if (headings.size != bands.size) {
            unreadable(0, "${headings.size} surah bands among its lines, the verse data has ${bands.size}")
        }
        PageReading.Read(
            PageOnScreen(
                screen = root.layoutInfo.coordinates.box(),
                area = area.box(),
                lines = read.map { it.line },
                bands = bands.zip(headings) { line, node ->
                    val slot = node.layoutInfo.parentInfo!!.coordinates
                    BandOnScreen(line, node.layoutInfo.coordinates.box(), slot.box())
                },
            ),
        )
    } catch (e: Unreadable) {
        PageReading.NotRead(e.line, e.why)
    }

    /** A line as laid out, with its own layout and the parent its slot shares with the other lines' slots. */
    private class ReadLine(val line: LineOnScreen, val row: LayoutCoordinates, val column: LayoutCoordinates)

    /** The line the page was given at [index], which must be on the screen word for word as the verse data has it. */
    private fun DrawnLine.readAt(index: Int, measurer: TextMeasurer, density: Density): ReadLine {
        val placed = told.filterKeys { it.first == index }
        val words = words.indices.map { placed[index to it] }
        val shown = words.map { it?.drawn }
        if (placed.size != this.words.size || shown != this.words) {
            unreadable(number, "its ${this.words.size} words are not on the screen, each once and in order")
        }
        val row = words.first()?.at?.parentLayoutCoordinates
        if (row == null || words.any { it?.at?.parentLayoutCoordinates !== row }) {
            unreadable(number, "its words are not side by side in one line")
        }
        val slot = row.parentLayoutCoordinates ?: unreadable(number, "it sits in no slot")
        val column = slot.parentLayoutCoordinates ?: unreadable(number, "its slot is in no page")
        val line = LineOnScreen(this, words.map { it!!.word(measurer, density) }, row.box(), slot.box())
        return ReadLine(line, row, column)
    }

    private fun Told.word(measurer: TextMeasurer, density: Density): WordOnScreen {
        val box = at.box()
        val own = measurer.measure(drawn, style).multiParagraph
        // In less room than it takes, a word is laid out as `PrintedPage` asks: on one line, which may not hold it.
        val whole = ceil(own.maxIntrinsicWidth) <= box.width ||
            measurer.measure(drawn, style, maxLines = 1, constraints = Constraints(maxWidth = box.width))
                .let { it.lineCount == 1 && !it.multiParagraph.didExceedMaxLines }
        return WordOnScreen(
            text = drawn,
            box = box,
            ownWidth = own.maxIntrinsicWidth,
            ownHeight = own.height,
            whole = whole,
            letter = with(density) { style.fontSize.toPx() },
        )
    }
}

/** Every node under [node] in reading order. What a node hides from a screen reader is left. */
private fun collect(node: SemanticsNode, into: MutableList<SemanticsNode>) {
    into += node
    if (!node.config.isClearingSemantics) node.children.forEach { collect(it, into) }
}

/** A surah's band among the lines: a heading whose slot is one of the column's. */
private fun SemanticsNode.isBandIn(column: LayoutCoordinates): Boolean =
    config.getOrNull(SemanticsProperties.Heading) != null && layoutInfo.parentInfo?.parentInfo?.coordinates === column

private fun LayoutCoordinates.box(): Box = positionInRoot().let { Box(it.x, it.y, size.width, size.height) }
