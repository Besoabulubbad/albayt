package app.albayt.core.designsystem.component

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.PRINTED_LINE
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SurahNameFont
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A line of a printed Mushaf page, as the layout gives it. */
sealed interface PrintedLine {
    /**
     * Words in order; [highlighted] holds the indices shown in `accent` (a jump's verse), [selected] those of the
     * ayah the reader tapped (on `selection`); [shown] those of the ayah a live's reciter shows to the listeners
     * (S4), outlined; [nudged] those a moderator nudged him at (S3c), with a wavy line; a [centered] line is not
     * justified.
     */
    data class Words(
        val words: List<PrintedWord>,
        val centered: Boolean,
        val highlighted: Set<Int> = emptySet(),
        val selected: Set<Int> = emptySet(),
        val shown: Set<Int> = emptySet(),
        val nudged: Set<Int> = emptySet(),
    ) : PrintedLine

    /** The basmala on its own line, centred and not numbered: its words are of no ayah, and are read out together. */
    data class Basmala(val words: List<PrintedWord>) : PrintedLine

    /**
     * A surah's start, one line tall: [surah]'s name in calligraphy (or [name], «سورة المائدة», as text until that font
     * is on the device) between two medallions, [start] («ترتيبها ٥») and [end] («آياتها ١٢٠»). [details] is read
     * out with the name («١٢٠ آية ، ترتيبها في المصحف ٥»).
     */
    data class Band(
        val surah: Int,
        val name: String,
        val details: String,
        val start: BandMark,
        val end: BandMark,
    ) : PrintedLine
}

/** A medallion of the surah band: a short [label] over its [value]. */
data class BandMark(val label: String, val value: String)

/**
 * A word of a printed page, as it is drawn and as it is read out. [drawn] is what its font is given: the word's code
 * in the page's own font, or the word itself for Digital Khatt (ADR 0013). [spoken] is the word's own letters from the
 * verse data: a screen reader is given these, and never [drawn]. An ayah's end mark has none, since its ayah's name
 * says the number. [ayah] is the ayah the word is of; the basmala's words, of no numbered ayah, have none.
 */
data class PrintedWord(val drawn: String, val spoken: String?, val ayah: PrintedAyah? = null)

/**
 * An ayah of a printed page for a screen reader: one stop, however many lines it crosses. Its [name] is said first
 * («البقرة ، الآية ٢٥٥», or «تُتلى الآن ، البقرة ، الآية ٢٥٥» while it is recited), then its words in order. [key]
 * tells it from the page's other ayahs.
 *
 * [opens] is said between the name and the words, for a sign the print writes before the ayah («بداية ربع حزب»);
 * [closes] after the words, for a sign it writes at the ayah's end («موضع سجدة»). The signs themselves are drawn
 * and not read.
 */
data class PrintedAyah(val key: AyahKey, val name: String, val opens: String? = null, val closes: String? = null)

/**
 * A printed Mushaf page (design v8 C2), right to left whatever the interface language (ADR 0014): the lines fill the
 * page from top to bottom, each full line justified edge to edge as in the printed Mushaf, centred lines centred.
 * A word is drawn as its font needs it (its code in the page's own font, or itself in Digital Khatt, ADR 0013), and a
 * screen reader is given the word's own letters, never what is drawn: each ayah is one stop, named and then read
 * whole, in the page's order ([PrintedWord], [PrintedAyah]).
 *
 * The page's own font is drawn in one size on every page, as printed: [printedLineWidth] is its full line in ems.
 * Without it (Digital Khatt), the type is the largest at which this page's lines fit.
 *
 * A [framed] page (1 and 2) has its lines in an illuminated frame, its surah's name in the frame's title.
 */
@Composable
fun PrintedPage(
    lines: List<PrintedLine>,
    modifier: Modifier = Modifier,
    framed: Boolean = false,
    /** Set where the page fills the width and is scrolled, in place of fitting the height ([ScrolledPage]). */
    scrolled: ScrolledPage? = null,
    spoken: String? = null,
    pageFont: FontFamily? = null,
    printedLineWidth: Float? = null,
    surahNames: FontFamily? = null,
    basmalaFont: FontFamily? = null,
    onWordTap: ((line: Int, word: Int) -> Unit)? = null,
    onWordLongPress: ((line: Int, word: Int) -> Unit)? = null,
    /** Where the selected words are on screen (root coordinates), or null when none are on this page. */
    onSelectionBounds: ((Rect?) -> Unit)? = null,
) {
    // Each line's selected band; their union is the selection's bounds.
    val bands = remember { mutableStateMapOf<Int, Rect>() }
    val union by remember { derivedStateOf { bands.values.reduceOrNull(::cover) } }
    LaunchedEffect(union) { onSelectionBounds?.invoke(union) }
    val taps = { index: Int ->
        WordTaps(
            onTap = onWordTap?.let { tapped -> { word: Int -> tapped(index, word) } },
            onLongPress = onWordLongPress?.let { pressed -> { word: Int -> pressed(index, word) } },
            onBand = { band -> if (band == null) bands.remove(index) else bands[index] = band },
        )
    }
    // The page never follows the text size: its words are first measured at the size a verse has at 100 %.
    val quran = AppTheme.verseOnPage(VerseSizes.searchResult).copy(color = AppTheme.page.ink)
    // The page's own font draws its words (glyph codes); the basmala and the bands stay in the bundled fonts, since a
    // page font holds only that page's word glyphs (ADR 0013).
    val base = if (pageFont != null) quran.copy(fontFamily = pageFont) else quran
    // The basmala in page 1's font is the printed basmala's calligraphy; without it, Digital Khatt.
    val basmalaBase = if (basmalaFont != null) quran.copy(fontFamily = basmalaFont) else quran
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(modifier.fillMaxSize().describedAs(spoken)) {
            val viewport = constraints.maxHeight
            val page = PageArea(
                width = constraints.maxWidth,
                height = if (scrolled == null) {
                    viewport
                } else {
                    PageShape.of(scrolled, standIn = printedLineWidth == null)
                        .height(constraints.maxWidth, lines.size, framed)
                },
            )
            val frame = remember(page, framed) {
                if (framed) FrameLayout.of(Size(page.width.toFloat(), page.height.toFloat())) else null
            }
            val fitted = remember(lines, page, frame == null, base, basmalaBase, density, printedLineWidth) {
                val type = if (frame != null) PageType.Framed else PageType.Plain
                val measure = PageMeasure(lines, measurer, base, basmalaBase, type, density)
                fit(measure, frame?.lines() ?: page, printedLineWidth, density)
            }
            val content = @Composable {
                // One group for a screen reader, so the order of its stops is the page's own and ends with the page.
                Box(
                    Modifier.fillMaxWidth().height(with(density) { page.height.toDp() })
                        .semantics { isTraversalGroup = true },
                ) {
                    PageLines(lines, frame, fitted, surahNames, spaced = printedLineWidth == null, taps)
                }
            }
            if (scrolled == null) {
                content()
            } else {
                val nudged = nudged(lines, page, frame)
                PageScroll(scrolled, viewport, focus(lines, page, frame, scrolled.toShown), nudged, content)
            }
        }
    }
}

/**
 * The place of a scrolled page that is not there yet, as [PrintedPage] will fill it: the page's head and foot where
 * they will stand, and bare paper between them. So nothing around the page moves when it comes.
 */
@Composable
fun AwaitedPage(scrolled: ScrolledPage, modifier: Modifier = Modifier, framed: Boolean = false) =
    BoxWithConstraints(modifier.fillMaxSize()) {
        val height = PageShape.of(scrolled, standIn = false).height(constraints.maxWidth, PAGE_LINES, framed)
        PageScroll(scrolled, constraints.maxHeight, focus = null) {
            Spacer(Modifier.height(with(LocalDensity.current) { height.toDp() }))
        }
    }

/**
 * The page's lines, each in an equal share of its height, as the printed page's are; around them, the [frame]; and
 * over them, drawing nothing, the page's stops for a screen reader.
 */
@Composable
private fun PageLines(
    lines: List<PrintedLine>,
    frame: FrameLayout?,
    fitted: Fitted,
    surahNames: FontFamily?,
    spaced: Boolean,
    taps: (line: Int) -> WordTaps,
) {
    if (frame != null) {
        // The frame has the surah's name in its title.
        val title = lines.indexOfFirst { it is PrintedLine.Band }
        PageFrame(frame, lines.getOrNull(title) as? PrintedLine.Band, surahNames, titleOrder = readingOrder(title))
    }
    val slot = with(LocalDensity.current) { fitted.lineHeight.toDp() }
    val area = if (frame == null) Modifier.fillMaxSize() else Modifier.placedAt(frame.onPage(frame.text))
    // Where each line is in that area, and each word along its line: a line's bands and the stops are read from them.
    val slots = remember { mutableStateMapOf<Int, LineSpan>() }
    val spans = lines.map { line -> remember(line.words()) { mutableStateMapOf<Int, Pair<Float, Float>>() } }
    val probe = LocalPageProbe.current
    Column(area) {
        lines.forEachIndexed { index, line ->
            if (frame != null && line is PrintedLine.Band) return@forEachIndexed
            Box(
                Modifier
                    .onPlaced { slots[index] = LineSpan(it.positionInParent().y, it.size.height.toFloat()) }
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val words = LineWords(taps(index), spans[index], probe?.let { told -> WordProbe(index, told) })
                PageLine(line, fitted, slot, surahNames, spaced, words, order = readingOrder(index))
            }
        }
    }
    val placed = PlacedWords(slots, spans)
    val style = { line: PrintedLine -> if (line is PrintedLine.Basmala) fitted.basmala else fitted.words }
    NudgedWord(lines, placed, style, printed = !spaced, area)
    PageStops(remember(lines) { pageStops(lines) }, placed, taps, area)
}

/** The line's words, if it is a line of words. */
internal fun PrintedLine.words(): List<PrintedWord> = when (this) {
    is PrintedLine.Words -> words
    is PrintedLine.Basmala -> words
    is PrintedLine.Band -> emptyList()
}

/**
 * What the page is brought to: the first line with lit words (the arrival verse, or the ayah being recited); or with
 * [toShown] the lines of the ayah that is shown.
 */
private fun focus(lines: List<PrintedLine>, page: PageArea, frame: FrameLayout?, toShown: Boolean): PageFocus? {
    val words = lines.map { it as? PrintedLine.Words }
    val shown = words.indices.filter { toShown && words[it]?.shown?.isNotEmpty() == true }
    val first = shown.firstOrNull() ?: words.indexOfFirst { it?.highlighted?.isNotEmpty() == true }
    if (first < 0) return null
    return PageFocus(span(first, lines.size, page, frame), lines = maxOf(shown.size, 1))
}

/** The line of the word he was nudged at. */
private fun nudged(lines: List<PrintedLine>, page: PageArea, frame: FrameLayout?): LineSpan? = lines
    .indexOfFirst { (it as? PrintedLine.Words)?.nudged?.isNotEmpty() == true }
    .takeIf { it >= 0 }?.let { span(it, lines.size, page, frame) }

/** Where line [index] of the page's [count] is. */
private fun span(index: Int, count: Int, page: PageArea, frame: FrameLayout?): LineSpan {
    if (frame == null) return (page.height.toFloat() / count).let { LineSpan(top = it * index, height = it) }
    val text = frame.onPage(frame.text)
    val height = text.height / FrameLayout.LINES
    return LineSpan(top = text.top + height * (index - 1), height)
}

/** The lines of a printed page: fifteen, but for the two in the frame. */
private const val PAGE_LINES = 15

/**
 * The shape of a page that fills its width and is scrolled ([ScrolledPage]): the height of a line, in ems of a printed
 * line of [PRINTED_LINE] across, and of the frame of pages 1 and 2, as a share of its width.
 */
private enum class PageShape(private val line: Float, private val frame: Float) {
    /** On a wide screen. */
    Wide(line = 1.6f, frame = 1.45f),

    /** Upright: as close as the printed page's own lines, a hair over where its letters are made smaller for them. */
    Upright(line = PRINTED_PITCH + 0.01f, frame = 1.45f),

    /** Upright, in Digital Khatt: taller lines for their width, so its letters are no smaller than the reader's. */
    UprightStandIn(line = 1.86f, frame = 1.47f),
    ;

    /** The height of a page of so many [lines] that fills [width]. */
    fun height(width: Int, lines: Int, framed: Boolean): Int =
        (width * if (framed) frame else line / PRINTED_LINE * lines).roundToInt()

    companion object {
        fun of(page: ScrolledPage, standIn: Boolean): PageShape = when {
            !page.upright -> Wide
            standIn -> UprightStandIn
            else -> Upright
        }
    }
}

private fun Modifier.describedAs(spoken: String?) =
    if (spoken != null) semantics { contentDescription = spoken } else this

/** One line of the page in its fitted type; [order] is a band's place among what a screen reader is given. */
@Composable
private fun PageLine(
    line: PrintedLine,
    fitted: Fitted,
    slot: Dp,
    surahNames: FontFamily?,
    spaced: Boolean,
    words: LineWords,
    order: Float,
) {
    when (line) {
        is PrintedLine.Words -> WordsLine(line, fitted.words, spaced, words)
        is PrintedLine.Basmala -> WordsLine(
            PrintedLine.Words(line.words, centered = true),
            fitted.basmala.copy(color = fitted.words.color),
            spaced,
            LineWords(WordTaps(), words.spans, words.probe),
        )
        is PrintedLine.Band -> PrintedSurahBand(line, slot, surahNames, order)
    }
}

/** The page's area in pixels. */
internal data class PageArea(val width: Int, val height: Int)

/**
 * Measures the page's lines in its two typefaces: the words' [words] and the basmala's [basmala]. Sizes are worked out
 * in pixels and given to the text in the sp that are those pixels in [density]: a size in sp is not multiplied, since
 * Android does not scale sp in proportion at large text sizes.
 */
private class PageMeasure(
    private val lines: List<PrintedLine>,
    private val measurer: TextMeasurer,
    val words: TextStyle,
    val basmala: TextStyle,
    val type: PageType,
    private val density: Density,
) {
    private fun width(words: List<PrintedWord>, style: TextStyle, gap: Float) =
        words.sumOf { measurer.measure(it.drawn, style).size.width } + gap * (words.size - 1)

    /** The widest line of words, with [gap] between words. */
    fun widest(gap: Float): Float =
        lines.filterIsInstance<PrintedLine.Words>().maxOfOrNull { width(it.words, words, gap) }?.coerceAtLeast(1f) ?: 1f

    /** The words' style with letters of [size] pixels. */
    fun sized(size: Float): TextStyle = with(density) { words.copy(fontSize = size.toSp()) }

    /**
     * How much of its room the page's fullest line of words takes with letters of [size] pixels, as the text engine
     * measures each word at that very size: over 1 when a line is wider than [width]. A centred line is drawn with
     * [gap] pixels between its words, which do not shrink with the letters; a full line has what is left over.
     */
    private fun fill(size: Float, width: Int, gap: Float): Float {
        val style = sized(size)
        return lines.filterIsInstance<PrintedLine.Words>().maxOfOrNull { line ->
            val gaps = if (line.centered) gap * (line.words.size - 1) else 0f
            width(line.words, style, gap = 0f) / (width - gaps).coerceAtLeast(1f)
        } ?: 0f
    }

    /**
     * The size in pixels, [wanted] or the nearest under it, at which every line of words fits [width] as it is drawn.
     *
     * A line that "fits by arithmetic" may not fit when drawn: a text engine may draw letters in whole pixels, so that
     * a width measured at one size says little of the width at another. So the lines are measured at the size they
     * will be drawn in. When they do not fit, the size is made smaller in proportion, which is the least; and where
     * the engine measures the same at that size too, to just under the whole pixel below.
     */
    fun fitting(wanted: Float, width: Int, gap: Float): Float {
        var size = wanted
        repeat(TRIES) {
            val fill = fill(size, width, gap)
            if (fill <= 1f) return size
            val less = size / fill
            if (fill(less, width, gap) <= 1f) return less
            size = minOf(less, ceil(size) - 1f) - HAIR
        }
        return size
    }

    /** The lines that share the page's height: in the frame, the surah's band is its title, not a line. */
    val count: Int = lines.count { type != PageType.Framed || it !is PrintedLine.Band }.coerceAtLeast(1)

    val lineHeight: Float get() = measurer.measure("ب", words).size.height.toFloat()

    /** The basmala, sized apart to its printed share of the width, whatever its font's own size. */
    fun basmala(page: PageArea, gap: Float): TextStyle {
        val line = lines.filterIsInstance<PrintedLine.Basmala>().firstOrNull() ?: return basmala
        val scale = page.width * type.basmalaShare / width(line.words, basmala, gap).coerceAtLeast(1f)
        return with(density) {
            basmala.copy(
                fontSize = (basmala.fontSize.toPx() * scale).toSp(),
                lineHeight = (basmala.lineHeight.toPx() * scale).toSp(),
            )
        }
    }

    private companion object {
        /** A page that fits at no size in this many steps is drawn at the last: each is a pixel of letter at most. */
        const val TRIES = 8

        /** Under a whole pixel by this much is a letter of the pixel below. */
        const val HAIR = 0.01f
    }
}

/** The type for [page]: the page's own font at its printed size, or Digital Khatt at the largest that fits. */
private fun fit(measure: PageMeasure, page: PageArea, printedLineWidth: Float?, density: Density): Fitted =
    if (printedLineWidth != null) {
        printed(measure, page, printedLineWidth, density)
    } else {
        // The space a centred line's words are drawn apart, as its row rounds it.
        fitted(measure, page, gap = with(density) { Space.s4.roundToPx().toFloat() }, density)
    }

/**
 * Digital Khatt: the largest type at which every line of words fits the width ([gap] between words) and all the lines
 * fit the height, for this page. That is worked out from the words measured at one size, then held to what the lines
 * measure at the size they are drawn in ([PageMeasure.fitting]).
 */
private fun fitted(measure: PageMeasure, page: PageArea, gap: Float, density: Density): Fitted = with(density) {
    val base = measure.words.fontSize.toPx()
    val height = measure.lineHeight
    val ratio = minOf(page.width / measure.widest(gap), page.height / (height * measure.count))
    val scale = measure.fitting(base * ratio, page.width, gap) / base
    Fitted(
        words = measure.sized(base * scale).copy(lineHeight = (measure.words.lineHeight.toPx() * scale).toSp()),
        basmala = measure.basmala(page, gap),
        lineHeight = height * scale,
    )
}

/**
 * The page's own font: one size on every page, at which the printed line ([lineWidth] ems) fills the width. The font's
 * words carry the printed space between them, so none is added. A page with a line wider than the printed one has
 * letters smaller by the least at which its lines, measured at that size, fit ([PageMeasure.fitting]).
 */
private fun printed(measure: PageMeasure, page: PageArea, lineWidth: Float, density: Density): Fitted =
    with(density) {
        val base = measure.words.fontSize.toPx()
        val wanted = printedSize(page, lineWidth, widest = lineWidth, measure.type.leastHeight)
        val size = measure.fitting(wanted, page.width, gap = 0f)
        // A line takes its share of the page's height at most; the marks may reach past it, as they do in print.
        val height = minOf(measure.lineHeight * size / base, page.height.toFloat() / measure.count)
        Fitted(
            words = measure.sized(size).copy(lineHeight = height.toSp()),
            basmala = measure.basmala(page, gap = 0f),
            lineHeight = height,
        )
    }

/**
 * The printed type's size in pixels on [page]: the width over the printed line's [lineWidth] ems, the same for every
 * page of an edition. Smaller only for a page whose [widest] line (in ems) is wider than that, or on a screen too short
 * for the page's [leastHeight] (in ems; the printed page's fifteen lines, whatever this page has).
 */
internal fun printedSize(
    page: PageArea,
    lineWidth: Float,
    widest: Float,
    leastHeight: Float = PageType.Plain.leastHeight,
): Float = minOf(page.width / maxOf(lineWidth, widest), page.height / leastHeight)

/** The least height of a printed line, in ems: about the printed page's own. */
private const val PRINTED_PITCH = 1.55f

/**
 * How wide the printed page is when its lines take [height]: the shape it was printed in. A page given more width than
 * this and no more height keeps the size of its letters, and draws its words apart to reach both edges.
 */
fun printedPageWidth(height: Dp): Dp = height * (PRINTED_LINE / PageType.Plain.leastHeight)

/**
 * How a page is printed: the basmala's share of the lines' width (page 1's own basmala, in the size of the page's other
 * letters), and the least height its lines take, in ems.
 */
internal enum class PageType(val basmalaShare: Float, val leastHeight: Float) {
    Plain(basmalaShare = 0.44f, leastHeight = PAGE_LINES * PRINTED_PITCH),

    /** Seven lines in the frame, in fonts cut at three quarters (their em is a third larger than their letters). */
    Framed(basmalaShare = 0.515f, leastHeight = 7 * PRINTED_PITCH * 0.75f),
}

/** The smallest rectangle covering [a] and [b]. */
private fun cover(a: Rect, b: Rect) =
    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))

/** The page's type after fitting: the words', the basmala's, and one line's height in pixels. */
private class Fitted(val words: TextStyle, val basmala: TextStyle, val lineHeight: Float)

/** What a word does when tapped or long-pressed (the reader selects its ayah, or starts or ends a range). */
internal class WordTaps(
    val onTap: ((word: Int) -> Unit)? = null,
    val onLongPress: ((word: Int) -> Unit)? = null,
    /** The line's selected band in root coordinates, or null when nothing on it is selected. */
    val onBand: (Rect?) -> Unit = {},
)

/**
 * A line's words as the page holds them: their [taps], and where each was placed along the line ([spans]). A test's
 * [probe], when there is one, is told of each word as it is placed.
 */
private class LineWords(
    val taps: WordTaps,
    val spans: SnapshotStateMap<Int, Pair<Float, Float>>,
    val probe: WordProbe? = null,
)

/** Tells a test's [probe] of a word of line [line]. */
private class WordProbe(private val line: Int, private val probe: PageProbe) {
    fun tell(word: Int, drawn: String, style: TextStyle, at: LayoutCoordinates) =
        probe.placed(line, word, drawn, style, at)
}

/**
 * A line of words in the page's ink. The [PrintedLine.Words.selected] words stand on one neutral band, from the first
 * to the last, the gaps between them included, as a selected ayah reads in the printed page; the
 * [PrintedLine.Words.highlighted] words (the ayah being recited, or the one arrived at) stand on a band of the accent
 * tint, drawn over it (the board's Q3 and Q4); the [PrintedLine.Words.shown] words (the ayah a live's listeners are
 * shown in a break) on a band of their own with a line around it (`.shw`, S4). The line under a nudged word is the
 * page's to draw ([NudgedWord]). A centred line's words are [spaced] when their font does not carry the printed space
 * itself.
 *
 * The line gives a screen reader nothing itself: what it draws may be a font's codes, and an ayah is read whole, not
 * line by line. The page's stops ([PageStops]) say its words. So the line clears what is under it, and each word holds
 * nothing of its own either: whatever reads the tree, however it reads it, finds no code and no word twice.
 */
@Composable
private fun WordsLine(line: PrintedLine.Words, style: TextStyle, spaced: Boolean, placed: LineWords) {
    val page = AppTheme.page
    val haptics = LocalHapticFeedback.current
    val taps = placed.taps
    // Each word's start and end on the line, to draw a band behind a run of words.
    val spans = placed.spans
    val band = Modifier.drawBehind {
        val corner = CornerRadius(Radius.band.toPx())
        val bands = listOf(
            line.selected to page.neutral,
            line.highlighted to page.recited,
            line.shown to page.shown,
        )
        bands.forEach { (words, color) ->
            val run = words.mapNotNull { spans[it] }
            if (run.isNotEmpty()) {
                val start = run.minOf { it.first }
                val area = Size(run.maxOf { it.second } - start, size.height)
                drawRoundRect(color, topLeft = Offset(start, 0f), size = area, cornerRadius = corner)
                if (words === line.shown) {
                    val ring = Stroke(Border.strong.toPx())
                    drawRoundRect(page.shownRing, Offset(start, 0f), area, cornerRadius = corner, style = ring)
                }
            }
        }
    }
    val reportBand = Modifier.onGloballyPositioned { coordinates ->
        val lit = line.selected.mapNotNull { spans[it] }
        taps.onBand(
            if (lit.isEmpty()) {
                null
            } else {
                val start = coordinates.localToRoot(Offset(lit.minOf { it.first }, 0f))
                val end = coordinates.localToRoot(Offset(lit.maxOf { it.second }, coordinates.size.height.toFloat()))
                Rect(minOf(start.x, end.x), start.y, maxOf(start.x, end.x), end.y)
            },
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().then(band).then(reportBand).clearAndSetSemantics { },
        horizontalArrangement = when {
            !line.centered -> Arrangement.SpaceBetween
            spaced -> Arrangement.spacedBy(Space.s4, Alignment.CenterHorizontally)
            else -> Arrangement.Center
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        line.words.forEachIndexed { index, word ->
            val tap = if (taps.onTap != null || taps.onLongPress != null) {
                Modifier.combinedClickable(
                    interactionSource = null,
                    indication = null,
                    onLongClick = taps.onLongPress?.let { pressed ->
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pressed(index)
                        }
                    },
                    onClick = { taps.onTap?.invoke(index) },
                )
            } else {
                Modifier
            }
            // Never clipped: marks, and the printed basmala's sweep, reach past the word's box and the line's slot.
            BasicText(
                word.drawn,
                style = style.copy(color = page.ink),
                maxLines = 1,
                overflow = TextOverflow.Visible,
                // Cleared first, so it takes what the text and the tap would say of themselves; the touch stays.
                modifier = Modifier
                    .clearAndSetSemantics { }
                    .onPlaced {
                        spans[index] = it.positionInParent().x to it.positionInParent().x + it.size.width
                        placed.probe?.tell(index, word.drawn, style.copy(color = page.ink), it)
                    }
                    .then(tap),
            )
        }
    }
}

/**
 * The surah band within the page (design v8 §6 SurahBand), drawn as the printed Mushaf frames a surah's start: a double
 * frame in `accent`, the name in calligraphy in a cartouche, and a medallion at each end, all in one line's [height].
 * [names] is the surah-name font; without it the name is drawn as text in the Quran font. [order] is its place among
 * what a screen reader is given on the page.
 */
@Composable
private fun PrintedSurahBand(
    band: PrintedLine.Band,
    height: Dp,
    names: FontFamily?,
    order: Float,
    modifier: Modifier = Modifier,
) {
    // The band is part of the page, so it takes the page's colours, not the app's: the frame in the page's ink over
    // the neutral band.
    val page = AppTheme.page
    val spoken = band.spoken()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics {
                heading()
                contentDescription = spoken
                traversalIndex = order
            }
            .drawBehind { drawBandFrame(page.ink, page.neutral, page.paper) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Medallion(band.start, height)
        BandName(band, height, names, Modifier.weight(1f).padding(horizontal = Space.s8))
        Medallion(band.end, height)
    }
}

/** The band as read out: «سورة المائدة ، ١٢٠ آية ، …». */
@Composable
@ReadOnlyComposable
internal fun PrintedLine.Band.spoken() = heardTogether(listOf(name, details))

/**
 * The surah's name in a space [height] tall: in calligraphy ([names]), its size [share] of the height, or as text until
 * that font is on the device.
 */
@Composable
internal fun BandName(
    band: PrintedLine.Band,
    height: Dp,
    names: FontFamily?,
    modifier: Modifier = Modifier,
    share: Float = NAME_SHARE,
) {
    if (names != null) {
        SurahName(band.surah, height, names, share, modifier)
    } else {
        val density = LocalDensity.current
        // The name shrinks to fit between the medallions (large text, narrow screens) and never wraps or cuts.
        BasicText(
            band.name,
            style = AppTheme.verse(VerseSizes.searchResult).copy(
                lineHeight = with(density) { height.toSp() },
                color = AppTheme.page.ink,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(maxFontSize = with(density) { (height * TEXT_NAME_SHARE).toSp() }),
            modifier = modifier,
        )
    }
}

/** A medallion's label over its value, fitted inside the drawn circle. */
@Composable
private fun Medallion(mark: BandMark, height: Dp) {
    val density = LocalDensity.current
    val size = with(density) { (height * MEDALLION_TEXT_SHARE).toSp() }
    val style = AppTheme.text.caption.copy(
        color = AppTheme.page.ink,
        fontSize = size,
        lineHeight = size,
        textAlign = TextAlign.Center,
    )
    Column(
        modifier = Modifier.size(height),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(mark.label, style = style, maxLines = 1)
        BasicText(mark.value, style = style, maxLines = 1)
    }
}

/**
 * The band's frame: a tinted band in a double frame, a pointed cartouche in the middle for the name, a ringed medallion
 * at each end, and a small diamond between each medallion and the cartouche.
 */
private fun DrawScope.drawBandFrame(accent: Color, tint: Color, paper: Color) {
    val outer = Border.focus.toPx()
    val thin = Border.hairline.toPx()
    val inset = Space.s4.toPx()
    val h = size.height
    val w = size.width
    val corner = CornerRadius(Radius.small.toPx())
    // The band runs from one medallion's centre to the other's, so its ends sit under the medallions.
    val end = h / 2
    drawRoundRect(tint, topLeft = Offset(end, inset), size = Size(w - 2 * end, h - 2 * inset), cornerRadius = corner)
    drawRoundRect(
        accent,
        topLeft = Offset(end, inset + outer / 2),
        size = Size(w - 2 * end, h - 2 * inset - outer),
        cornerRadius = corner,
        style = Stroke(outer),
    )
    val inner = 2 * inset
    drawRoundRect(
        accent,
        topLeft = Offset(end, inner),
        size = Size(w - 2 * end, h - 2 * inner),
        cornerRadius = corner,
        style = Stroke(thin),
    )
    // The cartouche: a long hexagon with pointed ends, on the page's paper.
    val cw = w * CARTOUCHE_SHARE
    val top = 2 * inset + thin
    val bottom = h - 2 * inset - thin
    val point = (bottom - top) / 2
    val left = (w - cw) / 2
    val cartouche = Path().apply {
        moveTo(left, h / 2)
        lineTo(left + point, top)
        lineTo(left + cw - point, top)
        lineTo(left + cw, h / 2)
        lineTo(left + cw - point, bottom)
        lineTo(left + point, bottom)
        close()
    }
    drawPath(cartouche, paper)
    drawPath(cartouche, accent, style = Stroke(thin))
    // The medallions, centred on each end of the band.
    val radius = h / 2 - thin
    listOf(h / 2, w - h / 2).forEach { x ->
        val centre = Offset(x, h / 2)
        drawCircle(paper, radius, centre)
        drawCircle(accent, radius - outer / 2, centre, style = Stroke(outer))
        drawCircle(accent, radius - inset, centre, style = Stroke(thin))
    }
    // A diamond halfway between each medallion and the cartouche.
    val d = inset
    listOf((h + left) / 2, (w - h + left + cw) / 2).forEach { x ->
        val diamond = Path().apply {
            moveTo(x, h / 2 - d)
            lineTo(x + d, h / 2)
            lineTo(x, h / 2 + d)
            lineTo(x - d, h / 2)
            close()
        }
        drawPath(diamond, accent)
    }
}

/**
 * «سورة» and the surah's name in calligraphy, one size for all 114: as tall as the cartouche takes, or smaller where
 * the longest name would not fit its width.
 */
@Composable
private fun SurahName(surah: Int, height: Dp, names: FontFamily, share: Float, modifier: Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val size = minOf(height * share, maxWidth / LONGEST_NAME)
        val style = with(LocalDensity.current) {
            TextStyle(
                fontFamily = names,
                fontSize = size.toSp(),
                lineHeight = height.toSp(),
                color = AppTheme.page.ink,
            )
        }
        // Two texts, so the space between them is ours: the font has none of its own. They are the font's codes, so
        // they hold nothing for a screen reader: the band, or the frame's title, says the surah's name.
        Row(horizontalArrangement = Arrangement.spacedBy(size * NAME_GAP)) {
            listOf(SurahNameFont.SURAH_WORD, SurahNameFont.glyph(surah)).forEach { part ->
                BasicText(
                    part,
                    modifier = Modifier.clearAndSetSemantics { },
                    style = style,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            }
        }
    }
}

/** Shares of the band's height and width, so the band scales with the page's type. */
private const val NAME_SHARE = 0.56f

/** In ems of the surah-name font: «سورة» (1.2), a space, and the longest name (2.7). */
private const val LONGEST_NAME = 4.2f
private const val NAME_GAP = 0.3f
private const val TEXT_NAME_SHARE = 0.42f
private const val MEDALLION_TEXT_SHARE = 0.2f
private const val CARTOUCHE_SHARE = 0.56f
