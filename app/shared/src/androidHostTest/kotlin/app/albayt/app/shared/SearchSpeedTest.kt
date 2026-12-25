package app.albayt.app.shared

import android.content.Context
import android.os.Looper
import app.albayt.core.common.AppResult
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.PrepareQuran
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.font.PageFontStore
import app.albayt.feature.quran.SearchViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.TimeSource

/**
 * How long a search takes to have its first page of results ready to draw (docs/testing/search.md, "Speed"): from a
 * settled query handed to the search's ViewModel until its first twenty results are in its state, in the form they
 * are to be drawn in, with the fonts that form needs. The real ViewModel over the real Quran, on this machine's JVM.
 * It does not time the drawing, and it is not the phone's bar: a phone is measured by the benchmark.
 *
 * It guards against a change that quietly makes the search slower: in the form the app starts with, the printed
 * shape (ADR 0050), each query may take at most twice what it took on 24 December 2026. The fastest of many runs is
 * read, since a run is slowed by whatever else the machine is doing and never made faster. The other forms are
 * timed beside it and printed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SearchSpeedTest {

    private val koin get() = GlobalContext.get()

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
        runBlocking { koin.get<PrepareQuran>()() }
    }

    @After
    fun close() = stopKoin()

    /** The printed shape on a phone whose page fonts have not arrived: Digital Khatt stands in, and nothing waits. */
    @Test
    fun the_first_page_of_results_is_no_more_than_twice_as_slow_as_it_was() {
        val store = koin.get<PageFontStore>()
        store.present().forEach(store::delete)
        warmUp()
        val slow = Measured.entries.mapNotNull { query ->
            val fastest = fastest(query.text)
            println("SEARCH SPEED, printed, fonts not here, «${query.text}»: $fastest, of ${query.then} when measured")
            "«${query.text}» took $fastest, over twice ${query.then}".takeIf { fastest > query.then * 2 }
        }
        // The bar is this machine's: the numbers were measured on a Mac with Apple's chip. Elsewhere they are printed.
        if (onTheMachineMeasured()) assertTrue(slow.isEmpty(), slow.joinToString("; "))
    }

    /**
     * The printed shape with the pages' own fonts on the device, as most people have it: each result waits for its
     * page's font to be made ready (on Android, a file of its own beside the kept one). Timed when QPC_WOFF_DIR
     * names a folder of the fonts, which are never in the repository (ADR 0013).
     */
    @Test
    fun the_printed_shape_with_the_pages_own_fonts_is_timed() {
        val fonts = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("QPC_WOFF_DIR names no folder of page fonts", fonts != null)
        Measured.entries.forEach { keepFontsOf(it.text, checkNotNull(fonts)) }
        timed("printed, fonts here")
    }

    @Test
    fun text_with_its_marks_is_timed() {
        runBlocking { koin.get<AppSettings>().setTextForm(TextForm.Marked) }
        timed("text with marks")
    }

    @Test
    fun text_without_its_marks_is_timed() {
        runBlocking { koin.get<AppSettings>().setTextForm(TextForm.Bare) }
        timed("text without marks")
    }

    private fun timed(form: String) {
        warmUp()
        Measured.entries.forEach { println("SEARCH SPEED, $form, «${it.text}»: ${fastest(it.text)}") }
    }

    /** Keeps, as a downloaded font is kept, the font of every page the first results of [query] are printed on. */
    private fun keepFontsOf(query: String, fonts: File) = runBlocking {
        val found = (koin.get<QuranSearch>().smart(query, typing = false, everyCount = false) as AppResult.Success)
        val reader = koin.get<QuranReader>()
        val store = koin.get<PageFontStore>()
        found.value.ayahs.take(SearchViewModel.PAGE)
            .map { (reader.ayah(it.key) as AppResult.Success).value.page }.distinct()
            .filterNot(store::has)
            .forEach { page -> store.save(page, File(fonts, "p$page.woff").readBytes()) }
    }

    /** Every query many times before any is timed, so that none is timed while the machine still learns the code. */
    private fun warmUp() = repeat(WARM_UP) { Measured.entries.forEach { firstPage(it.text) } }

    private fun fastest(query: String): Duration = List(RUNS) { firstPage(query) }.min()

    /** A new search screen opened on [query], as from a recent search: until its first page is in its state. */
    private fun firstPage(query: String): Duration {
        val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))
        val looper = shadowOf(Looper.getMainLooper())
        val started = TimeSource.Monotonic.markNow()
        val model = koin.get<SearchViewModel> { parametersOf(query, SearchDoor.Index, words) }
        // The search runs on real threads and comes back to the main one, which the test turns by hand.
        while (true) {
            looper.idle()
            val state = model.state.value
            val wanted = minOf(state.hits.size, SearchViewModel.PAGE)
            val answered = state.answer != null && !state.searching
            if (answered && wanted > 0 && state.shown.size == wanted) break
        }
        return started.elapsedNow()
    }

    private fun onTheMachineMeasured(): Boolean =
        System.getProperty("os.name").orEmpty().startsWith("Mac") && System.getProperty("os.arch") == "aarch64"

    /**
     * The three queries, and the fastest each was on 24 December 2026 on a Mac with Apple's chip, inside the whole
     * check, where this test runs beside every other one. Alone it takes about half.
     */
    private enum class Measured(val text: String, val then: Duration) {
        Rare("أبابيل", 450.microseconds),
        Common("الله", 3500.microseconds),
        Phrase("رب العالمين", 2500.microseconds),
    }

    private companion object {
        const val WARM_UP = 150
        const val RUNS = 81
    }
}
