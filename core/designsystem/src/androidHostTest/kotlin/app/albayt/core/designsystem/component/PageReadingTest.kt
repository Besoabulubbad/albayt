package app.albayt.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.model.AyahKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What a screen reader is given by the components that draw a verse (docs/testing/quran.md), read from the semantics
 * tree: the words' own letters, each once, and never what a font draws them with. A printed page gives each ayah as
 * one stop, in the page's order; a stop does what its first word does.
 *
 * The words here are no verse's: «كلمة ١» and so on, drawn with codes of the blocks the page fonts and the surah-name
 * font use, as on a device that holds those fonts. The real pages are in `feature:mushaf`'s `ScreenReaderTest`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame is drawn into a real bitmap
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class PageReadingTest {

    @get:Rule
    val compose = createComposeRule()

    private val first = PrintedAyah(AyahKey(5, 1), "المائدة ، الآية ١")
    private val second = PrintedAyah(AyahKey(5, 2), "المائدة ، الآية ٢")
    private val third = PrintedAyah(AyahKey(5, 3), "المائدة ، الآية ٣")
    private val mark = BandMark("ترتيبها", "٥")
    private val band = PrintedLine.Band(surah = 5, name = "سورة المائدة", details = "١٢٠ آية", start = mark, end = mark)

    /**
     * A band, the basmala, then three ayahs: the first within a line, the second from that line to the third line, the
     * third within the last line. Each word is drawn with a code ([coded]) or, as Digital Khatt draws it, with its
     * letters; an ayah's last word is its end mark.
     */
    private fun page(coded: Boolean = true, selected: PrintedAyah? = null): List<PrintedLine> {
        fun word(number: Int, ayah: PrintedAyah?, end: Boolean = false): PrintedWord {
            val letters = "كلمة $number"
            val drawn = if (coded) ('\uFB51' + number).toString() else letters
            return PrintedWord(drawn, spoken = letters.takeUnless { end }, ayah = ayah)
        }
        fun line(vararg words: PrintedWord) = PrintedLine.Words(
            words.toList(),
            centered = false,
            selected = words.indices.filterTo(HashSet()) { selected != null && words[it].ayah == selected },
        )
        return listOf(
            band,
            PrintedLine.Basmala(listOf(word(1, null), word(2, null))),
            line(word(3, first), word(4, first, end = true), word(5, second)),
            line(word(6, second), word(7, second)),
            line(word(8, second, end = true), word(9, third), word(10, third, end = true)),
        )
    }

    private val read = listOf(
        "سورة المائدة ، ١٢٠ آية",
        "كلمة 1 كلمة 2",
        "المائدة ، الآية ١، كلمة 3",
        "المائدة ، الآية ٢، كلمة 5 كلمة 6 كلمة 7",
        "المائدة ، الآية ٣، كلمة 9",
    )

    @Test
    fun a_page_in_its_own_font_gives_each_ayah_s_letters_once_in_order_and_no_code() {
        compose.setContent {
            AppTheme { PrintedPage(page(), surahNames = FontFamily.Default, onWordTap = { _, _ -> }) }
        }
        compose.waitForIdle()
        assertEquals(read, stops().map { it.description() })
        assertEquals(emptyList(), codesHeld())
        assertEquals(read.sorted(), given().flatMap { it.strings() }.sorted(), "nothing else is given, nothing twice")
    }

    @Test
    fun a_page_in_digital_khatt_gives_the_same_and_no_word_by_itself() {
        compose.setContent { AppTheme { PrintedPage(page(coded = false), onWordTap = { _, _ -> }) } }
        compose.waitForIdle()
        assertEquals(read, stops().map { it.description() })
        assertEquals(read.sorted(), given().flatMap { it.strings() }.sorted(), "nothing else is given, nothing twice")
        val alone = every().flatMap { it.strings() }.filter { it.startsWith("كلمة") && it != read[1] }
        assertEquals(emptyList(), alone, "no node holds a word by itself, not even one a parent speaks for")
    }

    @Test
    fun a_framed_page_reads_its_title_first_and_gives_no_code_of_the_surah_names() {
        val lines = listOf(band) + page().drop(2)
        compose.setContent { AppTheme { PrintedPage(lines, framed = true, surahNames = FontFamily.Default) } }
        compose.waitForIdle()
        assertEquals(read.filterIndexed { index, _ -> index != 1 }, stops().map { it.description() })
        assertEquals(emptyList(), codesHeld())
    }

    @Test
    fun activating_a_stop_taps_its_ayah_s_first_word_and_a_long_press_presses_it() {
        val taps = mutableListOf<Pair<Int, Int>>()
        val presses = mutableListOf<Pair<Int, Int>>()
        compose.setContent {
            AppTheme {
                PrintedPage(
                    page(),
                    onWordTap = { line, word -> taps += line to word },
                    onWordLongPress = { line, word -> presses += line to word },
                )
            }
        }
        compose.onNode(hasContentDescription(read[3])).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNode(hasContentDescription(read[4])).performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        assertEquals(listOf(2 to 2), taps, "the second ayah starts at the third word of the third line")
        assertEquals(listOf(4 to 1), presses, "the third ayah starts at the second word of the last line")
        val basmala = stops()[1].config
        assertFalse(SemanticsActions.OnClick in basmala || SemanticsActions.OnLongClick in basmala, "nothing to select")
    }

    @Test
    fun a_page_that_takes_no_taps_offers_none() {
        compose.setContent { AppTheme { PrintedPage(page()) } }
        compose.waitForIdle()
        assertTrue(stops().none { SemanticsActions.OnClick in it.config || SemanticsActions.OnLongClick in it.config })
    }

    @Test
    fun the_selected_ayah_says_so_and_no_other_ayah_says_anything_of_it() {
        var selected by mutableStateOf<PrintedAyah?>(second)
        compose.setContent { AppTheme { PrintedPage(page(selected = selected), onWordTap = { _, _ -> }) } }
        compose.waitForIdle()
        val said = stops().map { it.config.getOrNull(SemanticsProperties.Selected) }
        assertEquals(listOf(null, null, null, true, null), said, "the band, the basmala and the three ayahs")
        selected = null
        compose.waitForIdle()
        assertTrue(stops().none { SemanticsProperties.Selected in it.config }, "nothing is selected")
    }

    @Test
    fun an_ayah_s_stop_holds_all_its_lines_and_the_ayah_within_a_line_is_on_top_of_it() {
        compose.setContent { AppTheme { PrintedPage(page(), onWordTap = { _, _ -> }) } }
        compose.waitForIdle()
        val (within, across, last) = stops().drop(2).map { it.boundsInRoot }
        assertTrue(across.top == within.top && across.bottom == last.bottom, "from its first line to its last")
        assertTrue(across.height > within.height * 2.5f, "three lines, and one")
        assertTrue(across.left <= last.left && across.right >= within.right, "as wide as its lines")
        assertFalse(within.overlaps(last), "ayahs within their lines keep to their words")
        // Later in the page's children is nearer the finger: the long ayah is under both.
        val stacked = given().filter { SemanticsProperties.TraversalIndex in it.config }.map { it.description() }
        assertTrue(stacked.indexOf(read[3]) < stacked.indexOf(read[2]), "under the ayah before it")
        assertTrue(stacked.indexOf(read[3]) < stacked.indexOf(read[4]), "under the ayah after it")
    }

    @Test
    fun a_verse_card_says_what_names_it_then_its_words_and_a_band_s_basmala_is_its_words() {
        val words = listOf("كلمة 1", "كلمة 2", "كلمة 3")
        compose.setContent {
            AppTheme {
                Column {
                    VerseCard("المائدة ٣", words, highlighted = setOf(1), marker = "۝٣", details = "الصفحة ١٠٧")
                    SurahBand("المائدة", "١٢٠ آية", basmala = words.take(2))
                }
            }
        }
        compose.waitForIdle()
        val said = given().mapNotNull { it.description() }
        assertEquals(listOf("المائدة ٣، الصفحة ١٠٧، كلمة 1 كلمة 2 كلمة 3"), said)
        assertEquals(1, every().flatMap { it.strings() }.count { it == "كلمة 1 كلمة 2" }, "the basmala, once")
        assertEquals(emptyList(), codesHeld())
    }

    /** What a screen reader is given: the tree as accessibility services get it, parents before children. */
    private fun given(): List<SemanticsNode> = tree(unmerged = false)

    /** Every node there is, also those a parent speaks for or has cleared: nothing reads more than this. */
    private fun every(): List<SemanticsNode> = tree(unmerged = true)

    private fun tree(unmerged: Boolean): List<SemanticsNode> =
        compose.onAllNodes(isRoot(), unmerged).fetchSemanticsNodes().flatMap { it.withDescendants() }

    private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
        listOf(this) + children.flatMap { it.withDescendants() }

    /** What the page gives a screen reader, in the order it moves through it. */
    private fun stops(): List<SemanticsNode> =
        given().filter { SemanticsProperties.TraversalIndex in it.config }
            .sortedBy { it.config[SemanticsProperties.TraversalIndex] }

    private fun SemanticsNode.description(): String? =
        config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")

    /** Every text the node holds, whatever property holds it. */
    private fun SemanticsNode.strings(): List<String> = config.flatMap { (_, value) -> strings(value) }

    private fun strings(value: Any?): List<String> = when (value) {
        is String -> listOf(value)
        is AnnotatedString -> listOf(value.text)
        is Iterable<*> -> value.flatMap(::strings)
        else -> emptyList()
    }

    /** The codes of the fonts' blocks held by any node at all: the page fonts' (U+FB50 on), the names' (U+E000 on). */
    private fun codesHeld(): List<String> = every().flatMap { it.strings() }
        .flatMap { text -> text.filter { it in '\uE000'..'\uF8FF' || it in '\uFB50'..'\uFDFF' }.toList() }
        .map { "U+" + it.code.toString(HEX).uppercase() }

    private companion object {
        const val HEX = 16
    }
}
