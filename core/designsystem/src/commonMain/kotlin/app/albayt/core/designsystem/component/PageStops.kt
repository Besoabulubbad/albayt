package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntRect
import kotlin.math.roundToInt

/**
 * One stop of a screen reader on a printed page: an ayah, whole, however many lines it crosses, or a line of words that
 * are of no ayah (the basmala). [parts] are its words on each line, and [spoken] is what is read out for it: its
 * ayah's name, then its words' own letters in order. It is [selected] when any of its words is, and [tappable] when
 * its words are.
 */
internal class PageStop(
    val ayah: PrintedAyah?,
    val parts: List<Part>,
    val spoken: String,
    val selected: Boolean,
    val tappable: Boolean,
) {
    /** The words at [words] of the page's line [line]. */
    data class Part(val line: Int, val words: IntRange)

    /** Its first word: acting on the stop acts on this word, and its place gives the stop's. */
    val line: Int get() = parts.first().line
    val word: Int get() = parts.first().words.first

    /** Its place among what a screen reader is given on the page. */
    val order: Float get() = readingOrder(line, word)
}

/**
 * The place of the word at [word] of [line] among what a screen reader is given on a page, lines from the top and
 * words in their order; without [word], the place of the line itself (a surah's band), ahead of its words.
 */
internal fun readingOrder(line: Int, word: Int = BEFORE_WORDS): Float = (line * WORDS_AT_MOST + word + 1).toFloat()

private const val BEFORE_WORDS = -1

/** More than any line holds: the fullest line of the 1405H print has sixteen words. */
private const val WORDS_AT_MOST = 100

/**
 * The stops of a page's [lines], in reading order. Words that follow one another and are of one ayah are one stop,
 * across lines; words of no ayah are one stop on their line. A band is not a stop of words: it speaks for itself.
 */
internal fun pageStops(lines: List<PrintedLine>): List<PageStop> {
    val runs = mutableListOf<Run>()
    lines.forEachIndexed { index, line ->
        val words = (line as? PrintedLine.Words)?.words ?: (line as? PrintedLine.Basmala)?.words.orEmpty()
        val selected = (line as? PrintedLine.Words)?.selected.orEmpty()
        words.forEachIndexed { i, word ->
            val run = runs.lastOrNull()?.takeIf { it.takes(index, word.ayah) }
                ?: Run(word.ayah, tappable = line is PrintedLine.Words).also { runs += it }
            run.add(index, i, word, selected = i in selected)
        }
    }
    return runs.map { it.stop() }
}

/** A stop as it is gathered, word by word. */
private class Run(val ayah: PrintedAyah?, val tappable: Boolean) {
    val parts = mutableListOf<PageStop.Part>()
    val spoken = mutableListOf<String>()
    var selected = false

    /** Whether a word of [ayah] on [line] goes on with this stop. */
    fun takes(line: Int, ayah: PrintedAyah?): Boolean =
        ayah == this.ayah && (ayah != null || line == parts.last().line)

    fun add(line: Int, index: Int, word: PrintedWord, selected: Boolean) {
        val last = parts.lastOrNull()
        if (last?.line == line) {
            parts[parts.lastIndex] = last.copy(words = last.words.first..index)
        } else {
            parts += PageStop.Part(line, index..index)
        }
        if (!word.spoken.isNullOrEmpty()) spoken += word.spoken
        if (selected) this.selected = true
    }

    fun stop() = PageStop(
        ayah = ayah,
        parts = parts,
        spoken = spokenVerse(listOf(ayah?.name, ayah?.opens), spoken, after = ayah?.closes),
        selected = selected,
        tappable = tappable,
    )
}

/**
 * Where a page's lines and words were placed, in the area the lines share: each line's share of the height ([lines], by
 * the line's index) and each word's start and end along its line ([words], by line then word).
 */
internal class PlacedWords(val lines: Map<Int, LineSpan>, val words: List<Map<Int, Pair<Float, Float>>>) {

    /** The smallest area that holds all of [stop]'s words, or null until every one of them is placed. */
    fun area(stop: PageStop): IntRect? {
        val spans = stop.parts.flatMap { part -> part.words.map { words.getOrNull(part.line)?.get(it) } }
        val top = lines[stop.parts.first().line]
        val foot = lines[stop.parts.last().line]
        if (top == null || foot == null || spans.any { it == null }) return null
        return IntRect(
            left = spans.minOf { it?.first ?: 0f }.roundToInt(),
            top = top.top.roundToInt(),
            right = spans.maxOf { it?.second ?: 0f }.roundToInt(),
            bottom = (foot.top + foot.height).roundToInt(),
        )
    }
}

/**
 * A printed page as a screen reader moves through it (docs/testing/quran.md, "Screen readers"): over its lines, which
 * give it nothing themselves, one stop for each of [stops], in the area of its words. A stop says the ayah's name and
 * its words' own letters, never what a font draws them with; says that it is selected; and, activated or pressed for
 * long, does what a tap or a long press on its first word does ([taps]). The stops draw nothing and take no touch: the
 * words under them are touched as before.
 *
 * An ayah that crosses lines is one stop, so its area is the smallest that holds its words, and it shares its first and
 * last lines with its neighbours. Where two areas overlap, the stop of fewer lines is on top, so an ayah that sits
 * within a line is found under a finger and not hidden by a longer one. The order the stops are read in does not come
 * from where they are but from [PageStop.order].
 */
@Composable
internal fun PageStops(
    stops: List<PageStop>,
    placed: PlacedWords,
    taps: (line: Int) -> WordTaps,
    modifier: Modifier = Modifier,
) {
    val stacked = remember(stops) { stops.sortedByDescending { it.parts.size } }
    val places = remember(stacked, placed.lines, placed.words) {
        MeasurePolicy { measurables, constraints ->
            // Read while measuring, so a stop follows its words when they are placed, without composing again.
            val areas = stacked.map { placed.area(it) ?: IntRect.Zero }
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(Constraints.fixed(areas[index].width, areas[index].height))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeables.forEachIndexed { index, placeable -> placeable.place(areas[index].left, areas[index].top) }
            }
        }
    }
    Layout(
        content = { stacked.forEach { stop -> key(stop.order) { Stop(stop, taps(stop.line)) } } },
        modifier = modifier,
        measurePolicy = places,
    )
}

/** One stop: what is said for it, where it comes, and what activating it does. */
@Composable
private fun Stop(stop: PageStop, taps: WordTaps) {
    val haptics = LocalHapticFeedback.current
    val onTap = taps.onTap.takeIf { stop.tappable }
    val onLongPress = taps.onLongPress.takeIf { stop.tappable }
    Box(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = stop.spoken
            traversalIndex = stop.order
            // Said only of a selected ayah: every other one would be called «not selected» in turn.
            if (stop.selected) selected = true
            if (onTap != null) {
                onClick {
                    onTap(stop.word)
                    true
                }
            }
            if (onLongPress != null) {
                onLongClick {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress(stop.word)
                    true
                }
            }
        },
    )
}
