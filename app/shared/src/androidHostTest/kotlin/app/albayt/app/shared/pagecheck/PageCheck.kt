package app.albayt.app.shared.pagecheck

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import app.albayt.app.shared.appModules
import app.albayt.core.common.AppResult
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.component.LocalPageProbe
import app.albayt.core.designsystem.component.PageProbe
import app.albayt.core.designsystem.printedLineWidth
import app.albayt.core.domain.FontsProgress
import app.albayt.core.domain.MushafFonts
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.PlayScope
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.drawnWith
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.font.Woff
import app.albayt.core.ui.ScreenState
import app.albayt.feature.mushaf.MushafScreen
import app.albayt.feature.mushaf.MushafUiState
import app.albayt.feature.mushaf.MushafViewModel
import app.albayt.feature.mushaf.ReadingLook
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

/**
 * The page check (docs/testing/quran.md, "The page check"): the real reader draws a real page of the bundled Quran,
 * the screen is laid out by Android's own text engine, and every line is read back from the laid-out screen and held
 * against the rules in [Rule]. Nothing here computes where a word should be.
 *
 * A page is read by `ReadMushaf`, as the reader's ViewModel reads it. With its printed letters, the page's font goes
 * the way a downloaded one goes: checked and kept by the font store, made ready by `MushafFonts`. Those fonts are never
 * in the repository (ADR 0013); QPC_WOFF_DIR names a folder of them.
 *
 * The page tells of its words through `PageProbe`, since it gives a screen reader none of what it draws.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text shaping and measuring; the default mode only counts characters
@Config(sdk = [PageCheck.SDK])
internal abstract class PageCheck {

    @get:Rule
    val compose = createComposeRule()

    private var shown by mutableStateOf<Shown?>(null)
    private var turn = 0
    private val reader by lazy { GlobalContext.get().get<ReadMushaf>() }
    private val probe = PageReader()
    private var measurer: TextMeasurer? = null

    /** What the run laid out, for the line it prints at its end. */
    protected val count = Count()

    /** For each look, each page's line whose text is tallest against its slot. */
    private val over = LinkedHashMap<Look, MutableList<Pair<Int, OverSlot>>>()

    @Before
    fun open() {
        startKoin { modules(appModules + module { single<Context> { RuntimeEnvironment.getApplication() } }) }
        compose.setContent {
            shown?.let { now ->
                // Every layout starts from nothing, as a page just opened.
                key(now.turn) { Laid(now, probe) { measurer = it } }
            }
        }
    }

    @After
    fun close() = stopKoin()

    /**
     * Lays [pages] out on [screen] with [letters], at the three text sizes, with no recitation and with one under way,
     * and passes when what is found is what [KnownFaults] lists for those pages, no more and no less.
     */
    protected fun check(screen: Screen, letters: Letters, pages: Iterable<Int>) {
        assertOn(screen)
        // Skipped, and reported as skipped, without the fonts: a pass would claim what was not looked at.
        assumeFonts(letters)
        val started = TimeSource.Monotonic.markNow()
        val playing = listOf(false, true)
        val found = pages.flatMap { page -> playing.flatMap { problems(page, screen, letters, it) } }
        val looks = playing.flatMap { plays -> TextScales.map { Look(screen, letters, it, plays) } }
        val verdict = Verdict.of(found, pages, looks)
        val seconds = started.elapsedNow().inWholeSeconds
        println("PAGE CHECK $screen, ${letters.named}: ${pages.count()} pages, $count, in $seconds s")
        println(Report.of(found, over, whole = pages.count() == MushafPage.COUNT))
        assertTrue(verdict.sound, verdict.toString())
    }

    protected fun assumeFonts(letters: Letters) {
        if (letters == Letters.Printed) assumeTrue("QPC_WOFF_DIR names no folder of page fonts", printedFonts != null)
    }

    /** [page] on [screen] with [letters], at each of the three text sizes: every fault found. */
    protected fun problems(page: Int, screen: Screen, letters: Letters, playing: Boolean): List<Problem> {
        val drawn = draw(page, letters, playing)
        val found = mutableListOf<Problem>()
        var normal: PageOnScreen? = null
        for (scale in TextScales) {
            val case = Case(page, Look(screen, letters, scale, playing))
            val reading = layOut(drawn, scale)
            found += problemsOf(case, reading, drawn.printed)
            val read = (reading as? PageReading.Read)?.page ?: continue
            count.add(read)
            over.getOrPut(case.look) { mutableListOf() } += page to tallestOverSlot(read)
            val atNormal = normal
            if (atNormal == null) {
                normal = read
            } else if (!sameLetters(read, atNormal)) {
                found += textSizeProblems(case, read, atNormal, inSameRoom(drawn, read, atNormal))
            }
        }
        forget(page)
        return found
    }

    /**
     * The page at 100 % in the very room it has at another text size ([page]), when that is not the room it has at
     * 100 % ([atNormal]): the bars grow with the text and leave the page less height, so the reader is laid out at
     * 100 % on a screen shorter by as much. Null when the room is the same, or cannot be made the same.
     */
    private fun inSameRoom(drawn: Drawn, page: PageOnScreen, atNormal: PageOnScreen): PageOnScreen? {
        val shorter = atNormal.area.height - page.area.height
        if (shorter <= 0 || atNormal.area.width != page.area.width) return null
        val same = (layOut(drawn, textScale = 1f, shorterBy = shorter) as? PageReading.Read)?.page
        return same?.takeIf { it.area.width == page.area.width && it.area.height == page.area.height }
    }

    protected fun layOut(drawn: Drawn, textScale: Float, shorterBy: Int = 0): PageReading =
        layOut(drawn.lines, drawn.framed, textScale, shorterBy) { MushafScreen(drawn.state, {}) }

    /**
     * Lays [content] out at [textScale], on a screen [shorterBy] pixels shorter than the test's, and reads the page's
     * [lines] back from what the page told the probe.
     */
    protected fun layOut(
        lines: List<DrawnLine>,
        framed: Boolean,
        textScale: Float,
        shorterBy: Int = 0,
        content: @Composable () -> Unit,
    ): PageReading {
        probe.forget()
        turn++
        return again(lines, framed, textScale, shorterBy, content)
    }

    /** Lays [content] out in place of what is there, in the same composition: what was laid out may stay as it is. */
    protected fun again(
        lines: List<DrawnLine>,
        framed: Boolean,
        textScale: Float,
        shorterBy: Int = 0,
        content: @Composable () -> Unit,
    ): PageReading {
        shown = Shown(turn, textScale, shorterBy, content)
        compose.waitForIdle()
        val density = Density(compose.density.density, textScale)
        val root = compose.onRoot(useUnmergedTree = true).fetchSemanticsNode()
        return probe.read(lines, framed, root, checkNotNull(measurer), density)
    }

    /** The reader's state for [page] alone, with what the verse data says is drawn on each of its lines. */
    protected fun draw(page: Int, letters: Letters, playing: Boolean = false): Drawn {
        // A basmala is drawn in page 1's font, whatever its page.
        val needed = listOf(page, MushafViewModel.BASMALA_PAGE).distinct()
        val fonts = when (letters) {
            Letters.Fallback -> needed.associateWith { PageFont.Fallback }
            Letters.Printed -> runBlocking { needed.associateWith { printedFont(it) } }
        }
        return draw(page, fonts, playing)
    }

    /** The same with the [fonts] the reader holds, as they were given to it. */
    protected fun draw(page: Int, fonts: Map<Int, PageFont>, playing: Boolean = false): Drawn = runBlocking {
        val read = (reader.page(page) as AppResult.Success<ReaderPage>).value
        val font = fonts[page] ?: PageFont.Fallback
        val basmala = fonts[MushafViewModel.BASMALA_PAGE] ?: PageFont.Fallback
        val first = read.page.lines.filterIsInstance<MushafLine.Words>().first().words.first().ayah
        Drawn(
            state = MushafUiState(
                opening = page,
                look = ReadingLook(),
                current = page,
                pages = mapOf(page to ScreenState.Content(read)),
                fonts = fonts,
                // Digital Khatt is seen while the fonts come down: the line that says so is under the page.
                fontsProgress = FontsProgress(present = 0, running = true).takeIf { font == PageFont.Fallback },
                // A recitation under way from the page's first ayah: the player bar is under the page.
                playback = if (playing) PlaybackState(PlayScope.FromHere(first), first, playing = true) else STILL,
                playingSurah = read.surah.name.takeIf { playing },
            ),
            lines = read.page.lines.map { line ->
                when (line) {
                    is MushafLine.SurahTitle -> DrawnLine(line.number, emptyList(), DrawnLine.Kind.Band)
                    is MushafLine.Basmala ->
                        DrawnLine(line.number, read.basmala.map { it.drawnWith(basmala) }, DrawnLine.Kind.Basmala)
                    is MushafLine.Words ->
                        DrawnLine(line.number, line.words.map { it.drawnWith(font) }, DrawnLine.Kind.Words)
                }
            },
            framed = page <= MushafPage.FRAMED,
            printed = font.printedLineWidth()?.let { Printed(it, widths(page), widths(MushafViewModel.BASMALA_PAGE)) },
        )
    }

    /** [page]'s font, kept and made ready as a downloaded one is. */
    protected suspend fun printedFont(page: Int): PageFont {
        val koin = GlobalContext.get()
        val store = koin.get<PageFontStore>()
        if (!store.has(page)) {
            check(store.save(page, woff(page)) is AppResult.Success) { "page $page's font is refused" }
        }
        return koin.get<MushafFonts>().font(page).first().also { check(it is PageFont.Exact) }
    }

    /** The page's kept font is not needed again: 604 of them are 52 MB in every run's folder. */
    protected fun forget(page: Int) {
        if (page != MushafViewModel.BASMALA_PAGE) GlobalContext.get().get<PageFontStore>().delete(page)
    }

    private fun widths(page: Int) = FontWidths(Woff.decode(woff(page)))

    private fun woff(page: Int): ByteArray = File(checkNotNull(printedFonts), "p$page.woff").readBytes()

    /** The test's screen is [screen]: a wrong name in `@Config` would check another screen under this one's name. */
    protected fun assertOn(screen: Screen) {
        val configuration = RuntimeEnvironment.getApplication().resources.configuration
        assertEquals(screen.width to screen.height, configuration.screenWidthDp to configuration.screenHeightDp)
    }

    /**
     * The reader's state for a page, the lines the verse data gives it, whether it is one of the two pages in the
     * frame, and its printed font's own measures.
     *
     * Public, as a page in another file draws it: whether such a class is steady is written only on a public one, and
     * a build of nothing but what changed reads it there.
     */
    class Drawn(
        val state: MushafUiState,
        val lines: List<DrawnLine>,
        val framed: Boolean,
        val printed: Printed?,
    )

    private class Shown(val turn: Int, val textScale: Float, val shorterBy: Int, val content: @Composable () -> Unit)

    /** What a run laid out. */
    protected class Count {
        var layouts = 0
            private set
        var lines = 0
            private set
        var words = 0
            private set

        fun add(page: PageOnScreen) {
            layouts++
            lines += page.lines.size + page.bands.size
            words += page.lines.sumOf { it.words.size }
        }

        override fun toString(): String = "$layouts layouts, $lines lines, $words words"
    }

    companion object {
        const val SDK = 36
        private val STILL = PlaybackState()

        /** The folder of the 1405H page fonts (`p1.woff` to `p604.woff`), or null when none is given. */
        val printedFonts: File? = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

        /**
         * What is laid out: the content at the phone's own text size, as `AppPreview` sets it for the screenshots, on a
         * screen that may be made shorter, with the page's probe, and the text engine of this composition handed back.
         */
        @Composable
        private fun Laid(shown: Shown, probe: PageProbe, onMeasurer: (TextMeasurer) -> Unit) {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, shown.textScale),
                LocalPageProbe provides probe,
            ) {
                AppTheme {
                    val measurer = rememberTextMeasurer()
                    SideEffect { onMeasurer(measurer) }
                    Box(Modifier.shorterBy(shown.shorterBy)) { shown.content() }
                }
            }
        }

        /** Gives the content [pixels] less of the height. */
        private fun Modifier.shorterBy(pixels: Int): Modifier = if (pixels == 0) {
            this
        } else {
            layout { measurable, constraints ->
                val height = constraints.maxHeight - pixels
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = height))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
        }
    }
}
