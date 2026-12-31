package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.printedLineWidth
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The reader's interactions with real taps (docs/testing/quran.md): words report taps and long presses, the selection
 * reports where it is, and the ayah bar sits beside the selection, never over it.
 *
 * A word is found by its ayah's stop, which is all the page gives of it (see [PageReadingTest]). Here each word is an
 * ayah of its own, so its stop is exactly where the word is, and a touch in it is a touch on the word.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame is drawn into a real bitmap
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ReaderInteractionTest {

    @get:Rule
    val compose = createComposeRule()

    private val words = words(listOf("أول", "ثان", "ثالث"))

    /** Ayah [first] and those after it, one word each. */
    private fun words(drawn: List<String>, first: Int = 1) = drawn.mapIndexed { index, word ->
        PrintedWord(drawn = word, spoken = word, ayah = PrintedAyah(AyahKey(1, first + index), "آية ${first + index}"))
    }

    /** The stops of the ayahs that are the word [word], in the page's order. */
    private fun stopsOf(word: String) = compose.onAllNodes(hasContentDescription(word, substring = true))

    @Test
    fun a_tap_and_a_long_press_on_a_word_report_its_line_and_place() {
        val taps = mutableListOf<Pair<Int, Int>>()
        val presses = mutableListOf<Pair<Int, Int>>()
        compose.setContent {
            AppTheme {
                PrintedPage(
                    lines = List(2) { PrintedLine.Words(words, centered = false) },
                    onWordTap = { line, word -> taps += line to word },
                    onWordLongPress = { line, word -> presses += line to word },
                )
            }
        }
        stopsOf("ثان")[1].performClick()
        stopsOf("أول")[0].performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf(1 to 1), taps)
        assertEquals(listOf(0 to 0), presses)
    }

    @Test
    fun the_selection_reports_where_it_is_and_nothing_when_cleared() {
        var bounds: Rect? = null
        var selected by mutableStateOf(setOf(1))
        compose.setContent {
            AppTheme {
                PrintedPage(
                    lines = listOf(PrintedLine.Words(words, centered = false, selected = selected)),
                    onSelectionBounds = { bounds = it },
                )
            }
        }
        compose.waitForIdle()
        val word = stopsOf("ثان")[0].getBoundsInRoot()
        val reported = assertNotNull(bounds)
        val density = compose.density.density
        assertTrue(reported.left <= word.left.value * density + 1 && reported.right >= word.right.value * density - 1)

        selected = emptySet()
        compose.waitForIdle()
        assertNull(bounds, "nothing selected on the page")
    }

    @Test
    fun the_bar_sits_below_a_selection_near_the_top_and_above_one_lower_down_never_over_it() {
        val page = Rect(0f, 290f, 1080f, 2200f)
        val bar = IntSize(600, 150)
        val nearTop = Rect(0f, 300f, 1000f, 420f)
        val low = nearTop.copy(top = 1500f, bottom = 1620f)
        val below = ayahBarPosition(nearTop, page, gap = 24f, windowWidth = 1080, bar)
        assertTrue(below.y >= 420, "no room above: below the selection (y ${below.y})")
        val above = ayahBarPosition(low, page, gap = 24f, windowWidth = 1080, bar)
        assertTrue(above.y + bar.height <= 1500, "room above: above the selection (bottom ${above.y + bar.height})")
        val wide = ayahBarPosition(low.copy(left = 900f, right = 1080f), page, 24f, windowWidth = 1080, bar)
        assertTrue(wide.x >= 24 && wide.x + bar.width <= 1080 - 24, "kept on screen")
        val full = ayahBarPosition(page, page, 24f, windowWidth = 1080, bar)
        assertEquals(2200 - 24, full.y + bar.height, "a selection that fills the page: at the page's foot")
    }

    @Test
    fun every_page_of_an_edition_has_the_same_type_whatever_its_words() {
        val phone = PageArea(width = 1032, height = 2000)
        // Pages 208, 50 and 396 of the 1405H print: the widest line in ems (tooling/mushaf-check).
        val sizes = listOf(14.07f, 14.25f, 14.58f).map { widest -> printedSize(phone, lineWidth = 14.7f, widest) }
        assertEquals(1, sizes.toSet().size, "one size: $sizes")
        assertEquals(1032 / 14.7f, sizes.first(), "a full line fills the width")
        assertTrue(printedSize(phone, lineWidth = 14.7f, widest = 20f) * 20f <= 1032f, "a line too wide still fits")
        val short = PageArea(width = 1032, height = 900)
        assertTrue(printedSize(short, lineWidth = 14.7f, widest = 14.2f) * 15 * 1.5f <= 900f, "fifteen lines fit")
    }

    @Test
    fun the_printed_page_draws_pages_of_few_and_many_words_in_one_size() {
        val few = List(4) { "أول" }
        val many = List(10) { "ثان" } + "أول"
        compose.setContent {
            AppTheme {
                Column {
                    for (words in listOf(few, many)) {
                        PrintedPage(
                            lines = listOf(PrintedLine.Words(words(words), centered = false)),
                            modifier = Modifier.weight(1f),
                            printedLineWidth = 14.7f,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        // The page gives no word's type to read; the same word is as wide on both pages only in the same type.
        val sameWord = stopsOf("أول").fetchSemanticsNodes().map { it.boundsInRoot.width }
        assertEquals(few.size + 1, sameWord.size)
        assertEquals(1, sameWord.toSet().size, "one size: $sameWord")
    }

    @Test
    fun the_framed_first_pages_share_one_size_of_their_own() {
        fun width(page: Int) = PageFont.Exact(page, file = "p$page.ttf").printedLineWidth()!!
        assertEquals(width(1), width(2))
        assertEquals(width(3), width(604))
        assertTrue(width(1) < width(3), "their lines are shorter, inside the frame")
        assertNull(PageFont.Fallback.printedLineWidth(), "Digital Khatt has no printed width")
    }

    @Test
    fun a_framed_page_reads_its_title_out_and_reports_taps_inside_the_frame() {
        val taps = mutableListOf<Pair<Int, Int>>()
        val mark = BandMark("ترتيبها", "١")
        val title = PrintedLine.Band(surah = 1, name = "سورة الفاتحة", details = "٧ آيات", start = mark, end = mark)
        val lines = listOf(title) + List(7) { PrintedLine.Words(words, centered = true) }
        compose.setContent {
            AppTheme { PrintedPage(lines, framed = true, onWordTap = { line, word -> taps += line to word }) }
        }
        compose.onAllNodesWithContentDescription("سورة الفاتحة ، ٧ آيات").assertCountEquals(1)
        stopsOf("ثان").assertCountEquals(7)[6].performClick()
        compose.waitForIdle()
        assertEquals(listOf(7 to 1), taps, "the line is counted from the title")
        val page = compose.onRoot().getBoundsInRoot()
        val word = stopsOf("أول")[3].getBoundsInRoot()
        assertTrue(word.right < page.right * 0.9f, "the lines leave room for the frame")
    }

    @Test
    fun a_scrolled_page_fills_the_width_and_brings_the_lit_line_into_sight() {
        var lit by mutableStateOf(0)
        val page = ScrolledPage(top = 64.dp) { BasicText("آخر الصفحة") }
        compose.setContent {
            AppTheme {
                Box(Modifier.size(width = 390.dp, height = 180.dp)) {
                    PrintedPage(
                        lines = List(15) { line ->
                            val highlighted = if (line == lit) setOf(0) else emptySet()
                            PrintedLine.Words(words(listOf("كلمة$line"), line + 1), centered = true, highlighted)
                        },
                        scrolled = page,
                        printedLineWidth = 14.7f,
                    )
                }
            }
        }
        val first = stopsOf("كلمة0")[0].getBoundsInRoot()
        assertTrue(first.top >= 64.dp, "the first line starts under the bar's space")
        stopsOf("كلمة9")[0].assertIsNotDisplayed()
        lit = 9
        compose.waitForIdle()
        val line = stopsOf("كلمة9")[0].getBoundsInRoot()
        assertTrue(line.top >= 64.dp && line.bottom <= 180.dp, "the lit line is in sight, clear of the bar: $line")
        compose.onNodeWithText("آخر الصفحة").performScrollTo().assertIsDisplayed()
    }

    /** S3c: he must find the word he was nudged at, and nothing may take him from where he then reads on. */
    @Test
    fun a_nudged_word_is_brought_into_sight_under_the_line_before_it_and_nothing_moves_as_the_nudge_goes() {
        var nudged by mutableStateOf<Int?>(null)
        val page = ScrolledPage(top = 6.dp, upright = true) { BasicText("آخر الصفحة") }
        compose.setContent {
            AppTheme(reducedMotion = true) {
                Box(Modifier.size(width = 390.dp, height = 180.dp)) {
                    PrintedPage(
                        lines = List(15) { line ->
                            PrintedLine.Words(
                                words(listOf("كلمة$line"), line + 1),
                                centered = true,
                                highlighted = if (line == 0) setOf(0) else emptySet(),
                                nudged = if (line == nudged) setOf(0) else emptySet(),
                            )
                        },
                        scrolled = page,
                        printedLineWidth = 14.7f,
                    )
                }
            }
        }
        fun top(line: Int) = stopsOf("كلمة$line")[0].fetchSemanticsNode().positionInRoot.y
        val pitch = top(1) - top(0)
        val home = top(0)
        nudged = 1
        compose.waitForIdle()
        assertEquals(home, top(0), "in sight with the line before it: the page stays")

        nudged = 9
        compose.waitForIdle()
        val called = top(9)
        assertTrue(called >= pitch, "a whole line stands over it")
        assertTrue(called + pitch <= with(compose.density) { 180.dp.toPx() }, "and it is in sight whole")
        nudged = null
        compose.waitForIdle()
        assertEquals(called, top(9), "he reads on from there")
        nudged = 0
        compose.waitForIdle()
        assertEquals(home, top(0), 1f, "the page's first line has nothing over it but the page's own head")
    }

    @Test
    fun an_upright_page_is_the_same_whatever_its_room_and_its_foot_stands_at_the_bottom_of_a_taller_one() {
        var room by mutableStateOf(300.dp)
        val page = ScrolledPage(top = 6.dp, upright = true) { BasicText("آخر الصفحة") }
        compose.setContent {
            AppTheme {
                Box(Modifier.size(width = 390.dp, height = room)) {
                    PrintedPage(
                        lines = List(15) { line ->
                            PrintedLine.Words(words(listOf("كلمة$line"), line + 1), centered = true)
                        },
                        scrolled = page,
                        printedLineWidth = 14.7f,
                    )
                }
            }
        }
        fun places() = List(15) { line -> stopsOf("كلمة$line")[0].fetchSemanticsNode().positionInRoot }
        val low = places()
        for (height in listOf(420.dp, 200.dp, 780.dp)) {
            room = height
            compose.waitForIdle()
            assertEquals(low, places(), "in a room of $height")
        }
        val foot = compose.onNodeWithText("آخر الصفحة").getBoundsInRoot()
        assertEquals(780.dp, foot.bottom, "the foot stands at the bottom of its room")
    }
}
