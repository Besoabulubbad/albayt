package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.albayt.core.designsystem.AppTheme

/**
 * The wavy line under the word a page's reader was nudged at (the board's `.nz`, S3c), over the page's [lines] and in
 * the area they share. It keeps clear of the ink of the word's own line and of the marks the next one has over its
 * letters ([wavyLine]), and stands where there is the least of both: at the foot of the line's share of the page, and
 * for a page in its own font ([printed]) a little under it, since those letters stand lower in it. Over a surah's band
 * it stands wholly in the line's own share, clear of the band's frame.
 *
 * [placed] is where the page put each line and word; [style] is what a line's words are drawn in. The words themselves
 * are only read: nothing of the page's text is drawn or measured in another way because of a nudge. It draws nothing
 * where nobody nudged, takes no touch, and gives a screen reader nothing.
 */
@Composable
internal fun NudgedWord(
    lines: List<PrintedLine>,
    placed: PlacedWords,
    style: (PrintedLine) -> TextStyle,
    printed: Boolean,
    modifier: Modifier = Modifier,
) {
    val at = lines.indexOfFirst { (it as? PrintedLine.Words)?.nudged?.isNotEmpty() == true }
    val word = (lines.getOrNull(at) as? PrintedLine.Words)?.nudged?.first() ?: return
    val measurer = rememberTextMeasurer()
    val color = AppTheme.page.shownRing
    Spacer(
        modifier.drawWithCache {
            val letters = PageInk(lines, placed, style, measurer, density = this)
            val span = placed.words[at][word]
            val slot = placed.lines[at]
            val beside = span?.let { letters.around(at, it) + letters.around(at + 1, it) }
            onDrawBehind {
                if (span == null || beside == null || slot == null) return@onDrawBehind
                val under = when {
                    lines.getOrNull(at + 1) is PrintedLine.Band -> slot.height - wavyRoom()
                    printed -> slot.height * UNDER_PRINTED
                    else -> slot.height
                }
                wavyLine(Offset(span.first, slot.top + under), span.second - span.first, color, beside)
            }
        },
    )
}

/** The letters of a page's lines, each where the page has them. */
private class PageInk(
    private val lines: List<PrintedLine>,
    private val placed: PlacedWords,
    private val style: (PrintedLine) -> TextStyle,
    private val measurer: TextMeasurer,
    private val density: Density,
) {
    /** The words of line [at] whose letters may reach a line drawn under [span]: those there, and those beside it. */
    fun around(at: Int, span: Pair<Float, Float>): List<Ink> {
        val slot = placed.lines[at] ?: return emptyList()
        // A letter's tail reaches out of its word's room, by less than a line is high.
        val near = span.first - slot.height..span.second + slot.height
        return lines[at].words().mapIndexedNotNull { index, word ->
            val (start, end) = placed.words[at][index] ?: return@mapIndexedNotNull null
            if (end < near.start || start > near.endInclusive) return@mapIndexedNotNull null
            // As the page has it: in the middle of its line's share and never taller than that, and with every mark
            // that reaches out of its own room.
            val layout = measurer.measure(
                word.drawn,
                style(lines[at]),
                overflow = TextOverflow.Visible,
                softWrap = false,
                maxLines = 1,
                constraints = Constraints(maxHeight = slot.height.toInt()),
                layoutDirection = LayoutDirection.Rtl,
                density = density,
            )
            Ink(layout, Offset(start, slot.top + (slot.height - layout.size.height) / 2))
        }
    }
}

/**
 * Where the line stands under a page in its own font, in shares of a line's height: measured over every word of twelve
 * pages as the owner's phone has them (28 December 2026). There 5% of it meets ink, and at the share's own foot 19%.
 */
private const val UNDER_PRINTED = 1.08f
