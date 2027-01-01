package app.albayt.app.shared

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.font.LoadedFontFamily
import androidx.compose.ui.unit.toSize
import app.albayt.core.common.AppResult
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.DrawnVerse
import app.albayt.core.designsystem.component.LocalVerseProbe
import app.albayt.core.designsystem.component.VerseProbe
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.domain.StudyDoor
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.Surah
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.quran.AyahMatch
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.MushafAlignment
import app.albayt.core.quran.PlainVerse
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.QuranText
import app.albayt.core.quran.WordForms
import app.albayt.core.quran.WordsMatch
import app.albayt.core.quran.font.PageFontStore
import app.albayt.feature.quran.SearchRoute
import app.albayt.feature.study.FoundScreen
import app.albayt.feature.study.FoundViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What a result draws is what the search found (docs/testing/search.md, "Drawing"): the real search screen over the
 * real Quran, in each form a person can choose (ADR 0050). For every result on screen the words drawn are the whole
 * verse, in order, from the verse data; the words drawn as matches are exactly the ones the engine named; nothing
 * is cut or leaves the screen; and a screen reader is given the verse's own words with their marks.
 *
 * What was drawn is read from the screen as it was laid out ([VerseProbe]). What should be is worked out here from
 * the engine's own answer and the verse data, by another way than the screen's.
 *
 * With QPC_WOFF_DIR naming a folder of the 1405H page fonts, the printed shape is drawn with them, each kept and made
 * ready as a downloaded one is; without it, with Digital Khatt, as on a phone whose fonts have not arrived.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text shaping and measuring
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xxhdpi")
class SearchDrawingTest(private val form: TextForm) {

    @get:Rule
    val compose = createComposeRule()

    private val seen = mutableListOf<DrawnVerse>()
    private val probe = VerseProbe { seen += it }
    private val koin get() = GlobalContext.get()
    private val quran get() = koin.get<QuranReader>()
    private val search get() = koin.get<QuranSearch>()

    @Before
    fun open() {
        startKoin {
            modules(
                appModules + module {
                    single<Context> { RuntimeEnvironment.getApplication() }
                    // The advanced panel is the simple search's where the study is closed.
                    single { StudyDoor(open = false) }
                },
            )
        }
        runBlocking {
            koin.get<AppSettings>().setTextForm(form)
            koin.get<PrepareQuran>()()
        }
    }

    @After
    fun close() = stopKoin()

    @Test
    fun one_word() = simple("الصابرين")

    @Test
    fun a_phrase() = simple("رب العالمين")

    /** الفاتحة ١ and ٣ are the first results: page 1, whose font is cut at three quarters. */
    @Test
    fun a_word_of_the_first_page() = simple("الرحمن")

    /** البقرة ٢ is the first result: page 2. */
    @Test
    fun a_word_of_the_second_page() = simple("للمتقين")

    /** Its one result is البقرة ٢٨٢, the longest verse: 128 words and the end mark, taller than the screen. */
    @Test
    fun the_longest_verse() = simple("تداينتم")

    /** «يا أيها» is two words of the text and one of the Mushaf, and these verses hold pause marks. */
    @Test
    fun a_call_that_the_mushaf_writes_as_one_word() = simple("يا أيها الذين آمنوا")

    @Test
    fun a_root() {
        val found = runBlocking { search.manual(ManualQuery("صبر", WordsMatch.All, WordForms.Root)) }
        draw(matches = (found as AppResult.Success).value.ayahs) {
            tap("بحث متقدم")
            tap("الجذر")
            type("صبر")
            field().performImeAction()
        }
    }

    /** The advanced search of «دراسة» (Q7c): its page draws a result as the search does. */
    @Test
    fun a_root_in_the_advanced_search_of_whoever_studies() {
        val found = runBlocking { search.manual(ManualQuery("صبر", WordsMatch.All, WordForms.Root)) }
        val key = StudyFoundKey(StudySearch(SoughtWord("صبر", WordWay.Root)).code)
        val page = koin.get<FoundViewModel> { parametersOf(key) }
        draw(
            matches = (found as AppResult.Success).value.ayahs,
            page = {
                val state by page.state.collectAsState()
                FoundScreen(state, page::onIntent)
            },
        ) {}
    }

    private fun simple(text: String) {
        val found = runBlocking { search.smart(text, typing = false, everyCount = false) }
        draw(matches = (found as AppResult.Success).value.ayahs) {
            type(text)
            field().performImeAction()
        }
    }

    /** Asks for the search on its [page] by [ask], as a person does, and holds every result on screen to [matches]. */
    private fun draw(
        matches: List<AyahMatch>,
        page: @Composable () -> Unit = {
            SearchRoute(query = null, navigator = RecordingNavigator(mutableListOf()))
        },
        ask: () -> Unit,
    ) {
        assertTrue(matches.isNotEmpty(), "the engine finds it")
        val expected = runBlocking { matches.take(FIRST).map { expect(it) } }
        compose.setContent {
            CompositionLocalProvider(LocalVerseProbe provides probe) {
                AppTheme { page() }
            }
        }
        ask()
        settle()
        compose.until(WAIT) { row(expected.first().place) != null }
        settle()
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val rows = expected.mapNotNull { result -> row(result.place)?.let { result to it } }
        // The first result at least; the others as far as the list has built them.
        assertEquals(expected.first(), rows.first().first)
        rows.forEach { (result, row) -> check(result, row, screen) }
        val words = rows.sumOf { it.first.drawn.size }
        println("SEARCH DRAWING ${form.name}, $letters: ${rows.size} results, $words words")
    }

    /** One result, as the engine's answer and the verse data say it is to be drawn in [form]. */
    private data class Expected(
        val key: AyahKey,
        val place: String,
        val drawn: List<String>,
        val lit: Set<Int>,
        val spoken: String,
        val pageFont: Boolean,
    )

    private suspend fun expect(match: AyahMatch): Expected {
        val ayah = (quran.ayah(match.key) as AppResult.Success<Ayah>).value
        val surah = (quran.surahs() as AppResult.Success<List<Surah>>).value.first { it.number == match.key.surah }
        val basmala = (quran.ayah(AyahKey(1, 1)) as AppResult.Success<Ayah>).value.tanzilText.split(' ')
        val counted = QuranText.words(match.key, ayah.tanzilText, basmala)
        // The verse as the data holds it: every token, less the basmala's line before a surah's first ayah.
        val tokens = ayah.tanzilText.split(' ').let { all ->
            val leads = match.key.ayah == 1 && match.key.surah != 1 && match.key.surah != TAWBA
            if (leads) all.drop(basmala.size) else all
        }
        // Where each word the search counts stands among those tokens: the others are pause marks.
        val places = tokens.indices.filter { i -> tokens[i].any { it.isLetter() } }
        assertEquals(counted, places.map { tokens[it] }, "${match.key}: the words the search counts")
        val matched = match.matches.flatMap { it.first - 1..<it.last }.toSet()
        val place = "السورة ${digits(surah.number)} ، ${surah.name} ${digits(match.key.ayah)} ، " +
            "الصفحة ${digits(ayah.page)}"
        val spoken = tokens.joinToString(" ")
        return when (form) {
            TextForm.Bare ->
                Expected(match.key, place, counted.map(PlainVerse::withoutMarks), matched, spoken, pageFont = false)
            TextForm.Marked ->
                Expected(match.key, place, tokens, matched.map { places[it] }.toSet(), spoken, pageFont = false)
            TextForm.Printed -> {
                val font = printedFonts?.also { keep(ayah.page, it) }
                val lit = match.matches.flatMap { MushafAlignment.mushafPositions(it, counted) }.map { it - 1 }.toSet()
                val drawn = ayah.words.map { if (font != null) it.glyph else it.text }
                Expected(match.key, place, drawn, lit, spoken, pageFont = font != null)
            }
        }
    }

    /** [page]'s font, kept as a downloaded one is, so the search finds it on the device. */
    private suspend fun keep(page: Int, fonts: File) {
        val store = koin.get<PageFontStore>()
        if (store.has(page)) return
        val kept = store.save(page, File(fonts, "p$page.woff").readBytes())
        check(kept is AppResult.Success) { "page $page's font is refused" }
    }

    private fun check(expected: Expected, row: SemanticsNode, screen: Rect) {
        val name = "${expected.key} as ${form.name}"
        // The verse the row drew last, in the row's own room (the whole of it, also what is scrolled out of sight).
        val room = Rect(row.positionInRoot, row.size.toSize())
        val verse = seen.last { it.room.top >= room.top - 1 && it.room.bottom <= room.bottom + 1 }
        assertEquals(expected.drawn, verse.words.map { it.drawn }, "$name: the whole verse, word for word")
        val lit = verse.words.indices.filter { verse.words[it].lit }.toSet()
        assertEquals(expected.lit, lit, "$name: the words lit are the ones the engine named")
        assertTrue(lit.isNotEmpty(), "$name: a result has a match to show")
        // Nothing is cut, and nothing leaves its room or the screen's sides.
        assertFalse(verse.cut, "$name: cut")
        assertTrue(verse.room.left >= screen.left && verse.room.right <= screen.right, "$name: off the screen")
        verse.words.forEach { word ->
            // A pause mark that stands alone is drawn over the space it follows, and takes no room of its own.
            val takesRoom = form != TextForm.Marked || word.drawn.any { it.isLetter() }
            if (takesRoom) {
                assertTrue(
                    word.box.width > 0f && word.box.height > 0f,
                    "$name: «${word.drawn}» is not drawn",
                )
            }
            val inside = word.box.left >= verse.room.left - 1 && word.box.right <= verse.room.right + 1 &&
                word.box.top >= verse.room.top - 1 && word.box.bottom <= verse.room.bottom + 1
            assertTrue(inside, "$name: «${word.drawn}» leaves the verse's room")
        }
        if (form == TextForm.Printed) {
            assertEquals(expected.pageFont, verse.words.all { it.font is LoadedFontFamily }, "$name: its page's font")
            // The end mark stays with the last word.
            val (last, mark) = verse.words.takeLast(2)
            assertEquals(last.box.top, mark.box.top, "$name: the end mark starts a line")
        }
        // A screen reader: where it is, then the verse's own words with their marks, once; never a font's code.
        val said = row.config[SemanticsProperties.ContentDescription].single()
        assertEquals("${expected.place}، ${expected.spoken}", said, "$name: read out")
        assertEquals(listOf(expected.place), row.config[SemanticsProperties.Text].map { it.text }, "$name: its words")
    }

    /** The result's row, by the line that says where it is. */
    private fun row(place: String): SemanticsNode? =
        compose.onAllNodes(hasText(place)).fetchSemanticsNodes().firstOrNull {
            it.config.getOrNull(SemanticsProperties.ContentDescription) != null
        }

    private fun field() = compose.onNode(hasContentDescription(FIELD) and hasSetTextAction())

    private fun type(text: String) {
        field().performTextInput(text)
        settle()
    }

    private fun tap(text: String) {
        settle()
        compose.waitUntil(WAIT) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText(text)[0].performClick()
        settle()
    }

    /** The search runs on real threads: wait for it, then for the screen. */
    private fun settle() {
        repeat(SETTLE) {
            Thread.sleep(STEP)
            compose.mainClock.advanceTimeBy(STEP)
            compose.waitForIdle()
        }
    }

    private fun digits(number: Int): String = number.toString().map { '٠' + (it - '0') }.joinToString("")

    private val letters: String get() = if (printedFonts != null) "the pages' own fonts" else "Digital Khatt"

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun forms(): List<Array<Any>> = TextForm.entries.map { arrayOf<Any>(it) }

        /** The folder of the 1405H page fonts (`p1.woff` to `p604.woff`), or null when none is given. */
        private val printedFonts: File? = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

        /** How many of a search's first results are looked for on screen. */
        private const val FIRST = 6
        private const val TAWBA = 9
        private const val FIELD = "ابحث ، أو اكتب سورة وآية"
        private const val WAIT = 10_000L
        private const val SETTLE = 8
        private const val STEP = 40L
    }
}
