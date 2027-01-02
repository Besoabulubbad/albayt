package app.albayt.core.designsystem.clip

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import app.albayt.core.designsystem.PRINTED_LINE
import app.albayt.core.designsystem.PageLetters
import app.albayt.core.designsystem.tokens.VerseSizes
import app.albayt.core.model.Ayah
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.QuranWord
import app.albayt.core.model.drawnWith

/** A word of a clip where it stands: [box] is its room in its line, and [at] where its letters are drawn. */
internal class ClipWord(val word: QuranWord, val layout: TextLayoutResult, val box: Rect, val at: Offset)

/** What a clip shows at one time: up to five lines of a verse, or some lines of the printed page. */
internal class ClipTurn(val words: List<ClipWord>) {
    val room: Rect = words.map { it.box }.reduce { all, one ->
        Rect(
            minOf(all.left, one.left),
            minOf(all.top, one.top),
            maxOf(all.right, one.right),
            maxOf(all.bottom, one.bottom),
        )
    }
}

/**
 * Sets the words of a clip in lines and turns, in the pixels of its own shape (docs/specs/screens/clip.md, "The
 * verse"). Every word of every ayah is in one turn, once.
 *
 * [letters] are those of each page: its own, or the stand-in's while the page's font is not on the phone.
 */
internal class ClipLines(
    private val measurer: TextMeasurer,
    private val letters: Map<Int, PageLetters>,
    private val room: ClipRoom,
) {
    private class Line(val words: List<Laid>, val width: Float)

    /** A word laid out, [left] of its line's beginning, which is at the right. */
    private class Laid(val word: QuranWord, val layout: TextLayoutResult, val left: Float)

    /** The verses in lines of their own, each ayah beginning a turn. */
    fun flowing(ayahs: List<Ayah>): List<ClipTurn> = ayahs.flatMap { ayah ->
        val own = letters.getValue(ayah.page)
        val printed = own.font.isPrinted
        // The fonts of pages 1 and 2 are cut smaller, to fit their frame.
        val cut = if (printed && ayah.page <= MushafPage.FRAMED) VerseSizes.page1Scale else 1f
        val gap = room.letter * VerseSizes.wordGap * if (printed) 1 else 2
        val lines = broken(ayah.words, own, room.letter * cut, gap)
        lines.inTurns(room.lines).map { turn -> placed(turn, minOf(room.line, (room.most - room.least) / turn.size)) }
    }

    /**
     * The lines of the printed pages that hold the run's ayahs, as the print breaks and fills them. The words of the
     * ayahs beside them are left out, and their places stay empty: no verse is shown in part.
     */
    fun printed(pages: List<MushafPage>, ayahs: List<Ayah>): List<ClipTurn> {
        val run = ayahs.mapTo(mutableSetOf()) { it.key }
        return pages.flatMap { page ->
            val own = letters.getValue(page.number)
            val words = page.lines.filterIsInstance<MushafLine.Words>()
                .filter { line -> line.words.any { it.ayah in run } }
            val all = words.map { filled(it, own, page.number) }
            val line = minOf(room.verse / PRINTED_LINE * PAGE_LINE, (room.most - room.least) / room.lines)
            all.map { Line(it.words.filter { laid -> laid.word.ayah in run }, it.width) }
                .inTurns(room.lines)
                .map { placed(it, line) }
        }
    }

    private fun measured(word: QuranWord, own: PageLetters, size: Float): TextLayoutResult = measurer.measure(
        text = word.drawnWith(own.font),
        style = TextStyle(fontFamily = own.family, fontSize = TextUnit(size, TextUnitType.Sp)),
        softWrap = false,
        maxLines = 1,
        layoutDirection = LayoutDirection.Rtl,
        density = PIXELS,
    )

    /** [words] from the right, a new line where the next does not fit; an ayah's mark never begins a line. */
    private fun broken(words: List<QuranWord>, own: PageLetters, size: Float, gap: Float): List<Line> {
        val units = mutableListOf<MutableList<QuranWord>>()
        words.forEach { if (it.isAyahEnd && units.isNotEmpty()) units.last() += it else units += mutableListOf(it) }
        val lines = mutableListOf<Line>()
        var line = mutableListOf<Laid>()
        var used = 0f
        units.forEach { unit ->
            val drawn = unit.map { it to measured(it, own, size) }
            val needs = drawn.sumOf { it.second.size.width } + gap * (unit.size - 1)
            if (line.isNotEmpty() && used + gap + needs > room.verse) {
                lines += Line(line, used)
                line = mutableListOf()
                used = 0f
            }
            drawn.forEach { (word, layout) ->
                if (line.isNotEmpty()) used += gap
                used += layout.size.width
                line += Laid(word, layout, -used)
            }
        }
        return lines + Line(line, used)
    }

    /** A line of the printed page: as wide as the page, or in its middle where the print has it there. */
    private fun filled(line: MushafLine.Words, own: PageLetters, page: Int): Line {
        val cut = if (own.font.isPrinted && page <= MushafPage.FRAMED) VerseSizes.page1Scale else 1f
        val printed = room.verse / PRINTED_LINE * cut
        val natural = line.words.sumOf { measured(it, own, printed).size.width }
        // The stand-in's letters are wider than the print's on some lines: there they are made to fit.
        val size = printed * minOf(1f, room.verse * FULL / natural)
        val drawn = line.words.map { it to measured(it, own, size) }
        val left = room.verse - drawn.sumOf { it.second.size.width }
        val gap = if (line.centered || page <= MushafPage.FRAMED) {
            size * VerseSizes.wordGap
        } else {
            left / (drawn.size - 1).coerceAtLeast(1)
        }
        var used = 0f
        val words = drawn.mapIndexed { i, (word, layout) ->
            if (i > 0) used += gap
            used += layout.size.width
            Laid(word, layout, -used)
        }
        return Line(words, used)
    }

    /** As few turns as there can be, each of as many lines as the others, or one more. */
    private fun List<Line>.inTurns(most: Int): List<List<Line>> {
        if (isEmpty()) return emptyList()
        val turns = (size + most - 1) / most
        var from = 0
        return List(turns) { turn ->
            val count = size / turns + if (turn < size % turns) 1 else 0
            subList(from, from + count).also { from += count }
        }
    }

    /** The lines of one turn in the middle of the room, each in the middle of its own line. */
    private fun placed(lines: List<Line>, height: Float): ClipTurn {
        val middle = (room.least + room.most) / 2
        val top = middle - height * lines.size / 2
        return ClipTurn(
            lines.flatMapIndexed { row, line ->
                val right = room.shape.width / 2f + line.width / 2
                val above = top + row * height
                line.words.map { laid ->
                    val left = right + laid.left
                    ClipWord(
                        word = laid.word,
                        layout = laid.layout,
                        box = Rect(left, above, left + laid.layout.size.width, above + height),
                        at = Offset(left, above + height * BASELINE - laid.layout.firstBaseline),
                    )
                }
            },
        )
    }

    private companion object {
        /** Where the letters stand in a line's height, as in a verse anywhere else in the app. */
        const val BASELINE = 1.24f / 1.91f

        /** The height of the print's line, in its letters. */
        const val PAGE_LINE = 1.91f

        /** How much of a line the stand-in's letters may fill, which leaves its words apart. */
        const val FULL = 0.9f
    }
}

private val PageFont.isPrinted: Boolean get() = this is PageFont.Exact
