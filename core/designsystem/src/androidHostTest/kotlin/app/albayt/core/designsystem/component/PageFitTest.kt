package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * How a printed page fits its lines (docs/testing/quran.md, "The page check"): no line is wider than its page when it
 * is drawn, and the letters never follow the text size. The words here are no verse's; the whole Mushaf is laid out by
 * the page check in `app:shared`. The page is read through its probe, as that check reads it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the words are measured by Android's own text engine
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PageFitTest {

    @get:Rule
    val compose = createComposeRule()

    /** A word as the page placed it: its style, the pixels it was given, and the pixels its line has. */
    private class Placed(val drawn: String, val style: TextStyle, val width: Int, val line: Int)

    private val placed = HashMap<Pair<Int, Int>, Placed>()
    private val probe = PageProbe { line, word, drawn, style, at: LayoutCoordinates ->
        placed[line to word] = Placed(drawn, style, at.size.width, at.parentLayoutCoordinates!!.size.width)
    }
    private var measurer: TextMeasurer? = null
    private var shown by mutableStateOf<Shown?>(null)

    private class Shown(val lines: List<PrintedLine>, val textScale: Float, val room: Dp, val pageFont: Boolean)

    private var turn = 0

    /** «first» to «fourth», over and over: a line of [count] words. */
    private fun line(count: Int, centered: Boolean = false) = PrintedLine.Words(
        List(count) { PrintedWord(listOf("أول", "ثان", "ثالث", "رابع")[it % 4], spoken = null) },
        centered = centered,
    )

    /** Lays [lines] out in a room [room] wide at [textScale], and returns each word's letter size in pixels. */
    private fun layOut(
        lines: List<PrintedLine>,
        textScale: Float = 1f,
        room: Dp = ROOM,
        pageFont: Boolean = false,
    ): List<Float> {
        if (shown == null) {
            compose.setContent {
                val now = shown ?: return@setContent
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, now.textScale),
                    LocalPageProbe provides probe,
                ) {
                    // Every layout starts from nothing, so every word is placed anew.
                    key(turn) {
                        AppTheme {
                            measurer = rememberTextMeasurer()
                            Box(Modifier.size(width = now.room, height = TALL)) {
                                // With a font of its own a page is fitted as a printed page is; any font stands in.
                                PrintedPage(
                                    now.lines,
                                    pageFont = FontFamily.Serif.takeIf { now.pageFont },
                                    printedLineWidth = PRINTED_EMS.takeIf { now.pageFont },
                                )
                            }
                        }
                    }
                }
            }
        }
        placed.clear()
        turn++
        shown = Shown(lines, textScale, room, pageFont)
        compose.waitForIdle()
        val density = Density(compose.density.density, textScale)
        return placed.values.map { with(density) { it.style.fontSize.toPx() } }
    }

    /** Every word has the pixels it takes, and every line's words together are no wider than the line. */
    private fun assertEveryLineFits(lines: List<PrintedLine>, gap: Int) {
        val words = lines.sumOf { (it as PrintedLine.Words).words.size }
        assertEquals(words, placed.size, "every word was placed")
        placed.forEach { (at, word) ->
            val own = measurer!!.measure(word.drawn, word.style).size.width
            assertEquals(own, word.width, "word ${at.second} of line ${at.first} has the pixels it takes")
        }
        placed.entries.groupBy { it.key.first }.forEach { (line, itsWords) ->
            val taken = itsWords.sumOf { it.value.width } + gap * (itsWords.size - 1)
            val room = itsWords.first().value.line
            assertTrue(taken <= room, "line $line takes $taken px of $room")
        }
    }

    @Test
    fun the_letters_are_the_same_at_every_text_size() {
        val lines = listOf(line(9), line(11), line(7, centered = true))
        for (pageFont in listOf(false, true)) {
            val normal = layOut(lines, textScale = 1f, pageFont = pageFont).toSet()
            assertEquals(1, normal.size, "one size on the page: $normal")
            for (scale in listOf(1.3f, 2f)) {
                assertEquals(normal, layOut(lines, scale, pageFont = pageFont).toSet(), "at ${scale * 100} % text")
                assertEveryLineFits(lines, gap = 0)
            }
        }
    }

    @Test
    fun a_centred_line_fits_with_the_space_between_its_words() {
        // The widest line is a centred one: its words are drawn a fixed space apart, which does not shrink with them.
        val lines = listOf(line(8), line(14, centered = true), line(6))
        for (scale in listOf(1f, 1.3f, 2f)) {
            for (room in listOf(ROOM, NARROW)) {
                layOut(lines, scale, room)
                val centred = placed.filterKeys { it.first == 1 }
                val taken = centred.values.sumOf { it.width } + GAP * (centred.size - 1)
                assertTrue(taken <= centred.values.first().line, "the centred line takes $taken px of its line")
                assertEveryLineFits(lines, gap = 0)
            }
        }
    }

    @Test
    fun a_line_wider_than_the_printed_one_fits_at_the_size_it_is_drawn_in() {
        // More words than the printed line's width in ems holds at the full size: the letters must give way.
        val lines = listOf(line(9), line(LONG), line(10))
        for (room in listOf(ROOM, NARROW, ROOM + 1.dp, ROOM + 2.dp)) {
            val letters = layOut(lines, room = room, pageFont = true).toSet()
            assertEquals(1, letters.size, "one size on the page: $letters")
            val full = with(compose.density) { room.toPx() } / PRINTED_EMS
            assertTrue(letters.single() < full, "smaller than the full size, $full px")
            assertEveryLineFits(lines, gap = 0)
        }
    }

    private companion object {
        val ROOM = 358.dp
        val NARROW = 288.dp
        val TALL = 700.dp
        const val PRINTED_EMS = 14.7f
        const val LONG = 16

        /** The space between a centred line's words: 4 dp of 3 pixels. */
        const val GAP = 12
    }
}
