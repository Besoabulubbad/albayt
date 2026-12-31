package app.albayt.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Space
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.designsystem.tokens.Size as Sizes

/** The play button of a [VerseCard], with its spoken label. */
data class VersePlay(val label: String, val onClick: () -> Unit)

/**
 * A verse outside the Mushaf, as a search result draws it (the board's `.res`): a `lineSoft` outline, radius `card`.
 * [ref] in `meta` («إبراهيم ٧») with an optional [play] button, then the whole verse: [words] in order, never cut,
 * with the end [marker] from the text, and [details] under it.
 *
 * The words at [highlighted] (0-based) are marked as the design marks a match: in the light theme a band of
 * `searchHighlight` behind the words, in the dark theme no band and the words in `accentInk`.
 *
 * The caller gives the words of the text it draws and maps content word ranges onto them; this component only
 * draws. Screen readers read the reference and the verse as one block.
 */
@Composable
fun VerseCard(
    ref: String?,
    words: List<String>,
    modifier: Modifier = Modifier,
    highlighted: Set<Int> = emptySet(),
    marker: String? = null,
    play: VersePlay? = null,
    details: String? = null,
    onClick: (() -> Unit)? = null,
) = VerseCard(
    ref = ref,
    ayahs = listOf(VerseAyah(words, marker, highlighted)),
    modifier = modifier,
    details = details,
    play = play,
    onClick = onClick,
)

/**
 * One ayah in a [VerseCard]: its [words], its end [marker] (the Mushaf's own «۝٢١» from the text, drawn in the Quran
 * font as on the printed page), and the words at [highlighted] (0-based).
 */
data class VerseAyah(val words: List<String>, val marker: String?, val highlighted: Set<Int> = emptySet())

/**
 * A [VerseCard] for a passage of several ayahs («الرعد ٢١–٢٢»): every ayah in full, in order, each followed by its
 * own end marker. A quote is never shown without its full verses.
 */
@Composable
fun VerseCard(
    ref: String?,
    ayahs: List<VerseAyah>,
    modifier: Modifier = Modifier,
    details: String? = null,
    play: VersePlay? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.card)
    // In the dark theme the band is transparent and the matched words carry the accent instead.
    val banded = colors.searchHighlight.alpha > 0f
    val verse = verseText(ayahs, if (banded) colors.text else colors.accentInk)
    val spoken = spokenVerse(listOf(ref, details), ayahs.flatMap { it.words })
    val click = if (onClick != null) Modifier.tappable(shape, Role.Button, onClick) else Modifier
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(Border.hairline, colors.lineSoft, shape)
            .then(click)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(start = Space.s14, end = Space.s14, top = Space.s10, bottom = Space.s12),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
    ) {
        if (ref != null || play != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    ref.orEmpty(),
                    style = AppTheme.text.meta.copy(color = colors.textMuted),
                    modifier = Modifier.weight(1f),
                )
                if (play != null) IconButton(AppIcon.Play, play.label, play.onClick, size = Sizes.iconSmall)
            }
        }
        QuranText(
            text = verse.text,
            style = AppTheme.verse(VerseSizes.searchResult).copy(color = colors.text),
            bands = if (banded) verse.matches else emptyList(),
            band = colors.searchHighlight,
        )
        if (details != null) BasicText(details, style = AppTheme.text.meta.copy(color = colors.textMuted))
    }
}

/**
 * Quran text: always Arabic and right to left, whatever the interface language (ADR 0014), so it starts on the right
 * even inside an English, left-to-right screen. Every component that shows Quran text draws it through this.
 *
 * [bands] are ranges of the text to mark with a band of [band] behind the words, drawn from 30% to 80% of the line
 * as a marker pen would (the board's `.res .hl`), or to [bandBottom] of it.
 *
 * The [text] is the words' own letters, which a screen reader is given as they are. Words drawn with a page font's
 * codes are not text for it: they are drawn from [PrintedWord]s, as [PrintedPage] draws them.
 */
@Composable
internal fun QuranText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    bands: List<IntRange> = emptyList(),
    band: Color = Color.Transparent,
    bandBottom: Float = BAND_BOTTOM,
    onLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val marked = if (bands.isEmpty()) {
        Modifier
    } else {
        Modifier.drawBehind {
            val drawn = layout ?: return@drawBehind
            bands.forEach { range ->
                // A range that runs over a line's end is marked line by line.
                for (line in drawn.getLineForOffset(range.first)..drawn.getLineForOffset(range.last)) {
                    val from = maxOf(range.first, drawn.getLineStart(line))
                    val until = minOf(range.last + 1, drawn.getLineEnd(line, visibleEnd = true))
                    if (from >= until) continue
                    val box = drawn.getPathForRange(from, until).getBounds()
                    drawRoundRect(
                        color = band,
                        topLeft = Offset(box.left, box.top + box.height * BAND_TOP),
                        size = Size(box.width, box.height * (bandBottom - BAND_TOP)),
                        cornerRadius = CornerRadius(Radius.band.toPx()),
                    )
                }
            }
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BasicText(
            text = text,
            modifier = modifier.fillMaxWidth().then(marked),
            style = style.copy(textDirection = TextDirection.Rtl),
            onTextLayout = {
                layout = it
                onLayout?.invoke(it)
            },
        )
    }
}

/**
 * A verse as it is read out, in one block (docs/guides/copy-and-accessibility.md §4): what names it, then its
 * [words] in order, then what the print writes at its end ([after]: «موضع سجدة»), where there is such a thing.
 * The words are the verse's own letters from the verse data, whatever its font is given to draw them. Every
 * component that draws a verse says it through this, so a verse is read the same way wherever it is.
 */
internal fun spokenVerse(names: List<String?>, words: List<String>, after: String? = null): String =
    (names.filterNotNull() + words.joinToString(" ") + listOfNotNull(after)).joinToString("، ")

/** A verse's text and the ranges of it that matched, neighbours joined so a phrase is one band. */
internal class VerseText(val text: AnnotatedString, val matches: List<IntRange>)

/** The ayahs in order, each ayah closed by its own mark; matched words take [matched] as their colour. */
internal fun verseText(ayahs: List<VerseAyah>, matched: Color, space: String = WORD_SPACE): VerseText {
    val matches = mutableListOf<IntRange>()
    val text = buildAnnotatedString {
        ayahs.forEachIndexed { index, ayah ->
            if (index > 0) append(space)
            ayah.words.forEachIndexed { i, word ->
                if (i > 0) append(space)
                if (i in ayah.highlighted) {
                    val start = length
                    withStyle(SpanStyle(color = matched)) { append(word) }
                    // A word that follows a matched word joins its band, with the space between them.
                    val previous = matches.lastOrNull()
                    if (i > 0 && (i - 1) in ayah.highlighted && previous != null) {
                        matches[matches.lastIndex] = previous.first until length
                    } else {
                        matches += start until length
                    }
                } else {
                    append(word)
                }
            }
            if (ayah.marker != null) {
                append(space)
                append(ayah.marker)
            }
        }
    }
    return VerseText(text, matches)
}

/**
 * The space between the words of a verse. The Quran font's own space is drawn for a justified page and is very narrow
 * in running text, so the words would seem to touch; an en space keeps them apart as in a printed line.
 */
internal const val WORD_SPACE = " "

/** Where the marker band sits in the line's height: from 30% to 80% (the board's `.res .hl`). */
private const val BAND_TOP = 0.3f
private const val BAND_BOTTOM = 0.8f
