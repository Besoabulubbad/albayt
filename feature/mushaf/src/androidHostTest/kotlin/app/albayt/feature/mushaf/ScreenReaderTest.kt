package app.albayt.feature.mushaf

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.AnnotatedString
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.QuranWord
import app.albayt.core.model.ReaderPage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What a screen reader is given for a page of the reader (docs/testing/quran.md), read from the semantics tree over
 * the real Mushaf: each ayah is one stop that says its name and then its words from the verse data, the stops follow
 * the page's order, no code of a page font is ever among them, and no word is given twice. A stop acts as its ayah:
 * activating it reaches the reader as a tap on the ayah, which selects it (`MushafViewModelTest`). With QPC_WOFF_DIR
 * set the pages are drawn with their own fonts, whose words are codes; without it, with Digital Khatt.
 *
 * The pages: 1 and 2 are in the frame; 3 is a plain page; 106 opens a surah in its middle (a band, then the basmala);
 * 187 opens the one surah without a basmala; 254 and 451 hold the two words whose codes and letters do not pair one to
 * one; 300 is a page of long ayahs; 585 holds the most ayahs; 604 holds three surahs of short ayahs that share lines.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // the frame of pages 1 and 2 is drawn into a real bitmap
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenReaderTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var mushaf: RealPages
    private var state by mutableStateOf<MushafUiState?>(null)
    private val intents = mutableListOf<MushafIntent>()
    private val format = AppFormatter(AppLanguage.Arabic)

    @Before
    fun open() {
        compose.setContent {
            val context = LocalContext.current.applicationContext
            if (!::mushaf.isInitialized) mushaf = RealPages(context)
            // A page is a reader of its own, as if opened there.
            AppTheme { state?.let { shown -> key(shown.opening) { MushafScreen(shown, { intents += it }) } } }
        }
        compose.waitForIdle()
    }

    @Test
    fun every_ayah_is_one_stop_that_says_its_name_then_its_words_in_the_page_s_order() {
        PAGES.forEach { number ->
            val page = show(number)
            assertEquals(expected(page), stops().map { it.description() }, "page $number, as read out")
            assertTrue(stops().none { it.boundsInRoot.isEmpty }, "page $number: every stop is where its words are")
        }
    }

    /** All 604 pages, not a sample (docs/testing/README.md, rule 3): what the tests around it check, page by page. */
    @Test
    fun the_whole_mushaf_is_read_out_ayah_by_ayah_with_no_code_and_no_word_twice() {
        var quarters = 0
        var prostrations = 0
        val wrong = (1..MushafPage.COUNT).mapNotNull { number ->
            val page = show(number)
            val said = stops().mapNotNull { it.description() }
            quarters += said.count { "، بداية ربع حزب، " in it }
            prostrations += said.count { it.endsWith("، موضع سجدة") }
            val words = words(page).flatMap { listOf(it.text, it.glyph) }.filter { it.isNotEmpty() }.toSet()
            val held = every().flatMap { it.strings() }
            listOfNotNull(
                "its stops are not its ayahs".takeIf { expected(page) != stops().map { it.description() } },
                "a stop is nowhere".takeIf { stops().any { it.boundsInRoot.isEmpty } },
                "a code is given".takeIf { held.any { text -> text.any { it.isFontCode() } } },
                "a word is given by itself".takeIf { held.any { it in words } },
            ).takeIf { it.isNotEmpty() }?.let { "page $number: $it" }
        }
        assertEquals(emptyList(), wrong)
        // Each is said where the print draws its sign, and nowhere else.
        assertEquals(199, quarters, "ayahs said to begin a quarter of a hizb")
        assertEquals(15, prostrations, "ayahs said to be the place of a prostration")
        assertTrue(every().flatMap { it.strings() }.none { PASSED_OVER.containsMatchIn(it) }, "no sign is read out")
    }

    /** The design's answers, round 4, point 7: said when the reader comes to the ayah, never by itself. */
    @Test
    fun the_recited_ayah_says_so_before_its_name_and_a_verse_a_jump_landed_on_does_not() {
        val page = show(604)
        val keys = ayahs(page)
        fun said() = stops().mapNotNull { it.description() }
        assertTrue(said().none { it.startsWith(RECITED_NOW) }, "nothing is recited at first")

        state = state?.copy(playback = PlaybackState(PlayScope.FromHere(keys[1]), keys[1], playing = true))
        compose.waitForIdle()
        assertEquals(listOf("$RECITED_NOW ، ${spoken(keys[1])}"), said().filter { it.startsWith(RECITED_NOW) })
        // The recitation moves: the words move with it, and nothing announces itself over the recitation.
        state = state?.copy(playback = PlaybackState(PlayScope.FromHere(keys[1]), keys[2], playing = true))
        compose.waitForIdle()
        assertEquals(listOf("$RECITED_NOW ، ${spoken(keys[2])}"), said().filter { it.startsWith(RECITED_NOW) })
        assertTrue(stops().none { SemanticsProperties.LiveRegion in it.config }, "no stop speaks by itself")

        // With no sound, the verse a jump landed on is lit, and it is not said to be recited.
        state = state?.copy(playback = PlaybackState(), highlight = keys[3])
        compose.waitForIdle()
        assertEquals(keys[3], state?.lit)
        assertTrue(said().none { it.startsWith(RECITED_NOW) }, "a lit verse that is not heard")
        assertTrue(spoken(keys[3]) in said())
    }

    @Test
    fun a_screen_reader_is_never_given_a_code_of_a_page_font() {
        PAGES.forEach { number ->
            val page = show(number)
            assertTrue(codes(page).all { it.isFontCode() }, "page $number: its codes are told from letters")
            val held = every().flatMap { it.strings() }.flatMap { text -> text.filter { it.isFontCode() }.toList() }
            assertEquals(emptyList(), held.map(::codeName), "page $number: codes given to a screen reader")
        }
    }

    @Test
    fun no_word_of_a_page_is_given_twice() {
        PAGES.forEach { number ->
            val page = show(number)
            val words = words(page).flatMap { listOf(it.text, it.glyph) }.filter { it.isNotEmpty() }.toSet()
            val alone = every().flatMap { it.strings() }.filter { it in words }
            assertEquals(0, alone.size, "page $number: ${alone.size} words are also given one by one")
            // As often as the page holds it: the basmala is on a page once for each surah that opens there.
            val spoken = given().mapNotNull { it.description() }
            val stops = expected(page)
            stops.forEachIndexed { index, stop ->
                val times = stops.count { it == stop }
                assertEquals(times, spoken.count { it == stop }, "page $number: its stop ${index + 1} is said once")
            }
        }
    }

    @Test
    fun activating_an_ayah_is_a_tap_on_it_and_a_long_press_on_it_a_long_press() {
        listOf(3, 106, 604).forEach { number ->
            val page = show(number)
            ayahs(page).forEach { key ->
                intents.clear()
                compose.onNode(hasContentDescription(spoken(key))).performSemanticsAction(SemanticsActions.OnClick)
                compose.onNode(hasContentDescription(spoken(key))).performSemanticsAction(SemanticsActions.OnLongClick)
                compose.waitForIdle()
                val tapped = intents.filterIsInstance<MushafIntent.TapWord>().single()
                val pressed = intents.filterIsInstance<MushafIntent.LongPressWord>().single()
                assertEquals(key, wordAt(page, tapped.line, tapped.word).ayah, "$key activated")
                assertEquals(key, wordAt(page, pressed.line, pressed.word).ayah, "$key long-pressed")
                assertEquals(number, tapped.page)
            }
        }
    }

    @Test
    fun the_selected_ayahs_and_only_they_are_said_to_be_selected() {
        val page = show(604)
        val keys = ayahs(page)
        assertTrue(stops().none { it.isSelected() }, "nothing is selected at first")
        state = state?.copy(selection = AyahSpan(keys[2], keys[4]))
        compose.waitForIdle()
        assertEquals(keys.subList(2, 5).map(::spoken), stops().filter { it.isSelected() }.map { it.description() })
        state = state?.copy(selection = null)
        compose.waitForIdle()
        assertTrue(stops().none { it.isSelected() }, "the selection was cleared")
    }

    @Test
    fun a_touch_on_a_word_is_still_a_tap_on_its_ayah_and_a_long_touch_a_long_press() {
        listOf(3, 604).forEach { number ->
            val page = show(number)
            // An ayah that sits on one line: its stop is exactly its words, so a touch just inside it is on a word.
            val key = ayahs(page).first { key -> lines(page).count { line -> line.words.any { it.ayah == key } } == 1 }
            val area = stops().single { it.description() == spoken(key) }.boundsInRoot
            val word = Offset(area.right - INSIDE, area.center.y)
            intents.clear()
            compose.onAllNodes(isRoot())[0].performTouchInput { click(word) }
            compose.onAllNodes(isRoot())[0].performTouchInput { longClick(word) }
            compose.waitForIdle()
            val tapped = intents.filterIsInstance<MushafIntent.TapWord>().single()
            val pressed = intents.filterIsInstance<MushafIntent.LongPressWord>().single()
            assertEquals(key, wordAt(page, tapped.line, tapped.word).ayah, "page $number: $key touched")
            assertEquals(key, wordAt(page, pressed.line, pressed.word).ayah, "page $number: $key touched for long")
        }
    }

    private fun show(number: Int): ReaderPage {
        state = mushaf.open(number)
        compose.waitForIdle()
        return mushaf.page(number)
    }

    /** What a screen reader is given: the tree as accessibility services get it, in every window. */
    private fun given(): List<SemanticsNode> = tree(unmerged = false)

    /** Every node there is, also those a parent speaks for or has cleared: nothing reads more than this. */
    private fun every(): List<SemanticsNode> = tree(unmerged = true)

    private fun tree(unmerged: Boolean): List<SemanticsNode> =
        compose.onAllNodes(isRoot(), unmerged).fetchSemanticsNodes().flatMap { it.withDescendants() }

    private fun SemanticsNode.withDescendants(): List<SemanticsNode> =
        listOf(this) + children.flatMap { it.withDescendants() }

    /** The page's stops, in the order a screen reader moves through them. */
    private fun stops(): List<SemanticsNode> =
        given().filter { SemanticsProperties.TraversalIndex in it.config }
            .sortedBy { it.config[SemanticsProperties.TraversalIndex] }

    private fun SemanticsNode.description(): String? =
        config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")

    private fun SemanticsNode.isSelected(): Boolean = config.getOrNull(SemanticsProperties.Selected) == true

    /** Every text the node holds, whatever property holds it. */
    private fun SemanticsNode.strings(): List<String> = config.flatMap { (_, value) -> strings(value) }

    private fun strings(value: Any?): List<String> = when (value) {
        is String -> listOf(value)
        is AnnotatedString -> listOf(value.text)
        is Iterable<*> -> value.flatMap(::strings)
        else -> emptyList()
    }

    /** What the page is read out as, from the verse data: line by line, a band, a basmala, or the ayahs that start. */
    private fun expected(page: ReaderPage): List<String> = page.page.lines.flatMap { line ->
        when (line) {
            is MushafLine.SurahTitle -> listOf(band(line.surah))
            is MushafLine.Basmala -> listOf(letters(mushaf.ayah(AyahKey(1, 1))))
            is MushafLine.Words -> line.words.filter { it.position == 1 }.map { spoken(it.ayah) }
        }
    }

    /**
     * «البقرة ، الآية ٢٥٥» and then the ayah's words in order, without its end mark, whose number the name says.
     * Between the two, «بداية ربع حزب» where the print opens the ayah with a quarter's sign; after the words, «موضع
     * سجدة» where it closes the ayah with a prostration's (the design's answers, round 4, point 7).
     */
    private fun spoken(key: AyahKey): String {
        val ayah = mushaf.ayah(key)
        val words = ayah.words.filterNot { it.isAyahEnd }
        return listOfNotNull(
            "${surah(key.surah)} ، الآية ${format.digits(key.ayah)}",
            "بداية ربع حزب".takeIf { words.first().text.startsWith(QUARTER_SIGN) },
            letters(ayah),
            "موضع سجدة".takeIf { words.last().text.endsWith(SAJDA_SIGN) },
        ).joinToString("، ")
    }

    /** The words' own letters, less what guides a reciter's voice and the eye: the pause marks and the two signs. */
    private fun letters(ayah: Ayah): String =
        ayah.words.filterNot { it.isAyahEnd }.joinToString(" ") { it.text.replace(PASSED_OVER, "") }

    /** «سورة المائدة ، ١٢٠ آية ، ترتيبها في المصحف ٥»: its start is enough to know the band. */
    private fun band(surah: Int): String =
        given().mapNotNull { it.description() }.single { it.startsWith("سورة ${surah(surah)} ،") }

    private fun surah(number: Int): String = mushaf.surahs.single { it.number == number }.name

    private fun lines(page: ReaderPage): List<MushafLine.Words> = page.page.lines.filterIsInstance<MushafLine.Words>()

    private fun words(page: ReaderPage): List<QuranWord> = lines(page).flatMap { it.words } + page.basmala

    private fun ayahs(page: ReaderPage): List<AyahKey> = lines(page).flatMap { it.words }.map { it.ayah }.distinct()

    private fun wordAt(page: ReaderPage, line: Int, word: Int): QuranWord =
        (page.page.lines[line] as MushafLine.Words).words[word]

    /** The codes the page's own font draws its words with, and page 1's for the basmala. */
    private fun codes(page: ReaderPage): Set<Char> = words(page).flatMap { it.glyph.toList() }.toSet()

    private fun codeName(code: Char): String = "U+" + code.code.toString(HEX).uppercase()

    private companion object {
        val PAGES = listOf(1, 2, 3, 106, 187, 254, 300, 451, 585, 604)

        /** How far inside its stop a touch lands, in pixels. */
        const val INSIDE = 6f
        const val HEX = 16

        /**
         * A page font reaches its words through codes of the Arabic presentation forms (U+FB51 on, ADR 0013), the
         * surah-name font through private-use ones (U+E000 on). The Quran's own letters are in neither block.
         */
        const val RECITED_NOW = "تُتلى الآن"
        const val QUARTER_SIGN = "\u06DE"
        const val SAJDA_SIGN = "\u06E9"

        /** A pause mark, one of the two signs, or the small seen that no letter follows. */
        val PASSED_OVER = Regex("[\u06D6-\u06DB\u06DE\u06E9]|\u06DC(?!.*\\p{L})")

        fun Char.isFontCode(): Boolean = this in '\uE000'..'\uF8FF' || this in '\uFB50'..'\uFDFF'
    }
}
