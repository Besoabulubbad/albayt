package app.albayt.core.designsystem.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * A verse in its printed shape outside the Mushaf page (the board's Q6r; design answers, round 3, point 3), at the
 * size of a search result unless [share] gives another of the design's sizes (a part of the page's letter). Each
 * word is one drawing from its page's own font ([family]), taken by its place in the verse. The words flow from the
 * right and wrap, and are never justified and never cut.
 *
 * - **Between two words:** 0.14 of the letter (`verseSize.wordGap`); the fonts' own space is for a justified page.
 * - **A line:** 1.9 of the letter (`verseSize.lineHeight`).
 * - **Pages 1 and 2:** their fonts are cut at three quarters, to fit the frame (ADR 0033), so their words are drawn
 *   a third larger here (`verseSize.page1Scale`) and الفاتحة matches every other verse.
 * - **The end mark** stays with the verse's last word: no line starts with it. It takes the verse's colour.
 * - **A match** lights its whole word; matched words side by side on a line share one band.
 *
 * Without [family] (the page's font is not on the device), Digital Khatt draws the same words from their letters, at
 * the same size and by the same rules, with twice the room between two words: its letters fill their boxes, where a
 * page font's drawings carry some of the printed space.
 *
 * Two things are a live's alone (the board's `.ia`; L3a). [ink] draws the whole verse in another colour: the ayahs
 * around the one being recited are in `textMuted`. [lines] shows a part of a verse that is longer: its first lines,
 * or its last; the verse is laid out whole all the same, so a line is never broken another way for being cut. In a
 * room too low for those lines it shows as many whole lines as fit: a line is never cut through.
 *
 * Where a word may be chosen (a finding's ayah, Q9d), [onWord] is given the place of the word a finger presses.
 *
 * It draws and holds nothing for a screen reader: what is drawn may be a font's codes. Its row says the verse.
 */
@Composable
internal fun PrintedVerse(
    words: List<QuranWord>,
    lit: Set<Int>,
    page: Int,
    family: FontFamily?,
    modifier: Modifier = Modifier,
    share: Float = VerseSizes.searchResult,
    ink: Color? = null,
    lines: VerseLines? = null,
    onWord: ((Int) -> Unit)? = null,
) {
    val colors = AppTheme.colors
    // In the dark theme the band is transparent and the matched words carry the accent instead.
    val banded = colors.searchHighlight.alpha > 0f
    val look = VerseLook(
        ink = ink ?: colors.text,
        litInk = if (banded) ink ?: colors.text else colors.accentInk,
        band = colors.searchHighlight.takeIf { banded },
    )
    val base = AppTheme.verse(share)
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    var placed by remember { mutableStateOf<PlacedVerse?>(null) }
    val policy = remember(words, lit, page, family, base, density, lines) {
        val setting = VerseSetting(base, measurer, density)
        MeasurePolicy { _, constraints ->
            val room = constraints.maxHeight.takeIf { lines != null && constraints.hasBoundedHeight }
            val width = constraints.maxWidth.takeIf { constraints.hasBoundedWidth }
            val verse = setting.place(words, page, family, width, lit).shown(lines, room)
            placed = verse
            layout(verse.width, verse.height) {}
        }
    }
    val told = toldToProbe { placed }
    val press = if (onWord != null) Modifier.pressedByWord({ placed }, onWord) else Modifier
    Layout(
        modifier = modifier.fillMaxWidth().then(press).drawBehind { placed?.let { draw(it, look) } }.then(told),
        measurePolicy = policy,
    )
}

/** A press on a word of the verse as it is laid out. Beside every word it does nothing. */
@Composable
private fun Modifier.pressedByWord(placed: () -> PlacedVerse?, onWord: (Int) -> Unit): Modifier {
    val pressed by rememberUpdatedState(onWord)
    return pointerInput(Unit) { detectTapGestures { at -> placed()?.wordAt(at)?.let { pressed(it) } } }
}

/**
 * Tells the test's probe, when there is one, of the verse as it is laid out: each time it is put in its place, with
 * the place it has then. Nothing in the app.
 */
@Composable
internal fun toldToProbe(placed: () -> PlacedVerse?): Modifier {
    val probe = LocalVerseProbe.current ?: return Modifier
    return Modifier.onGloballyPositioned { where ->
        val verse = placed() ?: return@onGloballyPositioned
        val room = where.roomInRoot()
        val up = Offset(0f, verse.lifted ?: 0f)
        val seen = verse.drawn.map { i ->
            val word = verse.words[i]
            DrawnWord(word.drawn, word.font, lit = i in verse.lit, box = word.box.translate(room.topLeft - up))
        }
        // Its room is as tall as its lines, so a word is cut only if it is wider than the room.
        probe.drawn(DrawnVerse(seen, room, cut = verse.words.any { it.box.width > room.width }))
    }
}

/**
 * The part of a verse that is shown where it has more lines than [count]: its first lines, or with [fromEnd] its
 * last (the board's `.ia.nx` and `.ia.p`: the ayah after the recited one shows its first two lines, the ayah before
 * it its last two).
 */
@Immutable
internal class VerseLines(val count: Int, val fromEnd: Boolean = false) {
    override fun equals(other: Any?): Boolean = other is VerseLines && count == other.count && fromEnd == other.fromEnd
    override fun hashCode(): Int = 31 * count + fromEnd.hashCode()
}

/** The colours of a verse: its words, its matched words, and the band behind them where there is one. */
internal class VerseLook(val ink: Color, val litInk: Color = ink, val band: Color? = null)

/** What a page's own font draws this word with, its code; and without that font its letters. */
private fun QuranWord.drawnIn(family: FontFamily?): String = if (family != null) glyph else text

/**
 * How a verse is set outside its page: the letter it has at its size ([base], in the font that stands in for the
 * pages' own), what lays its words out, and the screen's density. [place] is the one place such a verse is laid
 * out, for a verse that is laid out as it is drawn and for one that is laid out ahead ([VerseWheel]).
 */
internal class VerseSetting(val base: TextStyle, private val measurer: TextMeasurer, private val density: Density) {

    /** The [words] of a verse of [page], in that page's own font ([family]) or without it, in [width]. */
    fun place(
        words: List<QuranWord>,
        page: Int,
        family: FontFamily?,
        width: Int?,
        lit: Set<Int> = emptySet(),
    ): PlacedVerse {
        val scale = if (family != null && page <= MushafPage.FRAMED) VerseSizes.page1Scale else 1f
        val style = if (family != null) base.copy(fontFamily = family, fontSize = base.fontSize * scale) else base
        val toPlace = VerseToPlace(
            drawn = words.map { it.drawnIn(family) },
            lit = lit,
            keepsMark = words.size > 1 && words.last().isAyahEnd,
            gaps = if (family != null) 1 else FALLBACK_GAPS,
        )
        return placeVerse(toPlace, measurer, style, base, width, density)
    }

    /** The height of one line, in px. */
    val line: Float = with(density) { base.fontSize.toPx() } * VerseSizes.lineHeight
}

/**
 * What is to be placed: each word as its font is given it, which are matches, whether the last is the mark, and how
 * many of the printed gap stand between two words.
 */
private class VerseToPlace(val drawn: List<String>, val lit: Set<Int>, val keepsMark: Boolean, val gaps: Int)

/** A word laid out, and where it is in the verse's own room. */
internal class PlacedWord(val layout: TextLayoutResult, val box: Rect, val topLeft: Offset) {
    /** What its font was given to draw, and that font. */
    val drawn: String get() = layout.layoutInput.text.text
    val font: FontFamily? get() = layout.layoutInput.style.fontFamily
}

/** A verse laid out: its words, the matched ones, the bands behind them, and the room it takes. */
@Suppress("LongParameterList") // the parts of one drawing
internal class PlacedVerse(
    val words: List<PlacedWord>,
    val lit: Set<Int>,
    val bands: List<Rect>,
    val width: Int,
    val height: Int,
    /** The height of one line. */
    val line: Float,
    /**
     * Where only some of its lines are in its room: how far up the verse is moved so that those lines are the ones
     * in it. Null for a verse that is drawn whole.
     */
    val lifted: Float? = null,
) {
    /**
     * The words that are drawn, by their places in the verse: all of them, or those of the lines that are shown. A
     * mark reaches out of its own line, so a line that is not shown is left out by its words: cut at the line's edge
     * instead, the top of one of its marks would stand alone under the verse.
     */
    val drawn: List<Int> = words.indices.filter { lifted == null || inRoom(words[it].box) }

    /** How many lines it has. */
    val lines: Int get() = (height / line).roundToInt()

    /**
     * The word [at] a place of the verse, as a finger means it: the one it is on, or the nearest on that line within
     * the room between two words. Null beside every word, and on the ayah's mark.
     */
    fun wordAt(at: Offset): Int? {
        val near = line * NEAR
        return words.indices
            .filter { at.y in words[it].box.top..words[it].box.bottom }
            .map { it to maxOf(words[it].box.left - at.x, at.x - words[it].box.right, 0f) }
            .filter { (_, away) -> away <= near }
            .minByOrNull { (_, away) -> away }?.first
    }

    /** Whether the line that [box] stands in is one that is shown. */
    fun inRoom(box: Rect): Boolean = lifted == null || (box.center.y - lifted) in 0f..height.toFloat()

    /**
     * The verse with only [lines] of it in its room, where it has more: the words are placed as they were. Where the
     * [room] it is given is less than those lines need, it shows as many whole lines as fit, and never a part of one.
     */
    fun shown(lines: VerseLines?, room: Int? = null): PlacedVerse {
        if (lines == null) return this
        val all = this.lines
        val fit = if (room == null) lines.count else minOf(lines.count, (room / line).toInt())
        if (all <= fit) return this
        val lifted = if (lines.fromEnd) (all - fit) * line else 0f
        return PlacedVerse(words, lit, bands, width, ceil(fit * line).toInt(), line, lifted)
    }
}

/**
 * Lays the verse out in [bounded] width: words from the right, a new line where the next word (or the
 * last word with the end mark) does not fit. A word wider than the room has a line to itself, whole.
 */
private fun placeVerse(
    verse: VerseToPlace,
    measurer: TextMeasurer,
    style: TextStyle,
    base: TextStyle,
    bounded: Int?,
    density: Density,
): PlacedVerse {
    val letter = with(density) { base.fontSize.toPx() }
    val gap = letter * VerseSizes.wordGap * verse.gaps
    val line = letter * VerseSizes.lineHeight
    val layouts = verse.drawn.map { word ->
        measurer.measure(word, style, softWrap = false, maxLines = 1, layoutDirection = LayoutDirection.Rtl)
    }
    // Where nothing bounds the width, the verse is one line.
    val oneLine = layouts.sumOf { it.size.width } + gap * (layouts.size - 1).coerceAtLeast(0)
    val width = bounded ?: ceil(oneLine).toInt()
    // What stays on one line: a word, or the last word and the end mark after it.
    val last = layouts.lastIndex
    val units = layouts.indices.filter { !(verse.keepsMark && it == last) }
        .map { if (verse.keepsMark && it == last - 1) listOf(it, last) else listOf(it) }
    val left = FloatArray(layouts.size)
    val row = IntArray(layouts.size)
    var rows = 0
    var used = 0f
    units.forEach { unit ->
        val needs = unit.sumOf { layouts[it].size.width } + gap * (unit.size - 1)
        if (used > 0f && used + gap + needs > width) {
            rows++
            used = 0f
        }
        unit.forEach { word ->
            if (used > 0f) used += gap
            used += layouts[word].size.width
            left[word] = width - used
            row[word] = rows
        }
    }
    val words = layouts.mapIndexed { i, layout ->
        val top = row[i] * line
        val box = Rect(left[i], top, left[i] + layout.size.width, top + line)
        PlacedWord(layout, box, Offset(left[i], top + line * BASELINE - layout.firstBaseline))
    }
    return PlacedVerse(
        words = words,
        lit = verse.lit,
        bands = bands(words, row, verse.lit, line),
        width = width,
        height = ceil((rows + 1) * line).toInt(),
        line = line,
    )
}

/** The bands behind the matched words: one for each run of them on a line, the gaps between them included. */
private fun bands(words: List<PlacedWord>, row: IntArray, lit: Set<Int>, line: Float): List<Rect> {
    val bands = mutableListOf<Rect>()
    var open: Int? = null
    for (i in 0..words.size) {
        val start = open
        val goesOn = i < words.size && i in lit && (start == null || row[i] == row[start])
        if (start != null && !goesOn) {
            val top = row[start] * line
            // The run reads from the right: its last word is its left end.
            val (left, right) = words[i - 1].box.left to words[start].box.right
            bands += Rect(left, top + line * BAND_TOP, right, top + line * BAND_BOTTOM)
            open = null
        }
        if (open == null && i < words.size && i in lit) open = i
    }
    return bands
}

internal fun DrawScope.draw(verse: PlacedVerse, look: VerseLook) {
    val lifted = verse.lifted ?: return drawWhole(verse, look)
    translate(top = -lifted) { drawWhole(verse, look) }
}

private fun DrawScope.drawWhole(verse: PlacedVerse, look: VerseLook) {
    if (look.band != null) {
        val corner = CornerRadius(Radius.band.toPx())
        verse.bands.filter(verse::inRoom)
            .forEach { drawRoundRect(look.band, it.topLeft, Size(it.width, it.height), corner) }
    }
    verse.drawn.forEach { i ->
        val word = verse.words[i]
        drawText(word.layout, color = if (i in verse.lit) look.litInk else look.ink, topLeft = word.topLeft)
    }
}

/**
 * The wavy line under the [word] of [verse] at that place in it (the board's `.nz`), clear of the ink of its line and
 * of the next one's marks, whose letters [measurer] lays out anew ([Ink]).
 */
internal fun DrawScope.underWord(verse: PlacedVerse, word: Int, color: Color, measurer: TextMeasurer) {
    val box = verse.words.getOrNull(word)?.box?.takeIf(verse::inRoom) ?: return
    val near = Rect(box.left - box.height, box.top, box.right + box.height, box.bottom + box.height / 2)
    val beside = verse.drawn.map { verse.words[it] }.filter { it.box.overlaps(near) }.map {
        val style = it.layout.layoutInput.style
        val direction = it.layout.layoutInput.layoutDirection
        val letters = measurer.measure(
            it.drawn,
            style,
            overflow = TextOverflow.Visible,
            softWrap = false,
            maxLines = 1,
            layoutDirection = direction,
        )
        Ink(letters, it.topLeft)
    }
    translate(top = -(verse.lifted ?: 0f)) {
        wavyLine(Offset(box.left, box.top + box.height * UNDER_WORD), box.width, color, beside)
    }
}

/**
 * Where the letters stand in a line's height. The page fonts' own line box is 1.91 of the letter, 1.24 of it above
 * the line the letters stand on (design answers, round 3, point 3).
 */
private const val BASELINE = 1.24f / 1.91f

/** How far from a word a finger still means it, as a part of a line's height. */
private const val NEAR = 0.1f

/** How many of the printed gap stand between two words that Digital Khatt draws. */
private const val FALLBACK_GAPS = 2

/** Where in a line's height the wavy line under a word stands: under the lowest marks, over the next line's highest. */
private const val UNDER_WORD = 0.93f

/** Where the band sits in the line's height: from 30% to 84% (the board's `.sr .hl`). */
private const val BAND_TOP = 0.3f
private const val BAND_BOTTOM = 0.84f
