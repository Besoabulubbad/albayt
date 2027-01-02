package app.albayt.app.shared.pagecheck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.albayt.app.shared.appModules
import app.albayt.core.common.AppResult
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.clip.ClipCaptions
import app.albayt.core.designsystem.clip.ClipChoice
import app.albayt.core.designsystem.clip.ClipStage
import app.albayt.core.designsystem.clip.ClipStudio
import app.albayt.core.designsystem.clip.ClipVerses
import app.albayt.core.designsystem.clip.rememberClipStudio
import app.albayt.core.domain.ClipContent
import app.albayt.core.domain.Clips
import app.albayt.core.domain.MushafFonts
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.ClipDesign
import app.albayt.core.model.ClipRun
import app.albayt.core.model.ClipShape
import app.albayt.core.model.PageFont
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.font.PageFontStore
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

/**
 * A clip of real ayahs as the app sets it (docs/testing/clips.md): read by the app's own [Clips], in the page's own
 * fonts where QPC_WOFF_DIR names them, and in the stand-in's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [PageCheck.SDK])
internal abstract class ClipCheck {

    @get:Rule
    val compose = createComposeRule()

    private var asked by mutableStateOf<Pair<ClipContent, Map<Int, PageFont>>?>(null)
    private var studio: ClipStudio? = null
    private val clips by lazy { GlobalContext.get().get<Clips>() }

    @Before
    fun open() {
        startKoin {
            modules(
                appModules + module { single<android.content.Context> { RuntimeEnvironment.getApplication() } },
            )
        }
        compose.setContent {
            AppTheme {
                asked?.let { (content, fonts) ->
                    key(content, fonts) { Made(content, fonts) { studio = it } }
                }
            }
        }
    }

    @After
    fun close() = stopKoin()

    protected fun content(run: ClipRun): ClipContent = runBlocking {
        when (val read = clips.content(run)) {
            is AppResult.Success -> read.value
            is AppResult.Failure -> error("$run: ${read.error}")
        }
    }

    /** The studio of [content] in [letters]. */
    protected fun studio(content: ClipContent, letters: Letters): ClipStudio {
        val fonts = content.pages.map { it.number }
            .associateWith { page -> if (letters == Letters.Printed) printed(page) else PageFont.Fallback }
        studio = null
        asked = content to fonts
        compose.waitForIdle()
        return checkNotNull(studio) { "${content.run} was not set" }
    }

    protected fun surahs(): List<Surah> = runBlocking {
        (GlobalContext.get().get<QuranReader>().surahs() as AppResult.Success).value
    }

    protected fun assumeFonts(letters: Letters) {
        val there = letters == Letters.Fallback || PageCheck.printedFonts != null
        assumeTrue("QPC_WOFF_DIR names no folder of page fonts", there)
    }

    private fun printed(page: Int): PageFont = runBlocking {
        val koin = GlobalContext.get()
        val store = koin.get<PageFontStore>()
        if (!store.has(page)) store.save(page, File(PageCheck.printedFonts, "p$page.woff").readBytes())
        koin.get<MushafFonts>().font(page).first().also { check(it is PageFont.Exact) }
    }

    /** Everything wrong with how [content] is set in [letters], in every shape and by each way of setting it. */
    protected fun problems(content: ClipContent, letters: Letters): List<String> {
        val studio = studio(content, letters)
        return SETTINGS.flatMap { (design, shape) ->
            val stage = studio.stage(ClipChoice(design, shape))
            problems(stage, content, design).map { "${content.run} $design $shape: $it" }
        }
    }

    private fun problems(stage: ClipStage, content: ClipContent, design: ClipDesign): List<String> = buildList {
        val words = stage.standing.flatten()
        // Every word of every ayah, once, in its order, and no other.
        if (words.map { it.word } != content.ayahs.flatMap { it.words }) add("its words are not the ayahs' words")
        words.filterNot { stage.verseRoom.holds(it.box) }.forEach { add("${it.word.position} stands outside the room") }
        stage.standing.forEach { turn ->
            turn.groupBy { it.box.top }.values.forEach { line ->
                line.zipWithNext().filter { (one, next) -> next.box.right > one.box.left + NEAR }.forEach { (one, _) ->
                    add("${one.word.position} stands on the word after it")
                }
                // The print itself has an ayah's mark at the head of a line; where the lines are ours, none has.
                if (design != ClipDesign.Page && line.first().word.isAyahEnd) add("a mark begins a line")
            }
        }
        val room = stage.verseRoom
        stage.around.filter { it.overlaps(room) || it.left < 0 || it.right > stage.shape.width }.forEach { add("$it") }
        if (stage.lengthMs > ClipRun.MOST_MS) add("it is longer than a clip may be")
    }

    private fun Rect.holds(one: Rect) =
        one.left >= left - NEAR && one.right <= right + NEAR && one.top >= top - NEAR && one.bottom <= bottom + NEAR

    /** Six hundred fonts are 52 MB in a run's folder. */
    protected fun forget(pages: Iterable<Int>) = pages.forEach { GlobalContext.get().get<PageFontStore>().delete(it) }

    companion object {
        /** Less than a pixel, which numbers lose on their way. */
        private const val NEAR = 0.6f

        /** The designs set a verse in three ways: in the open, inside the arch, and as the page has it. */
        private val SETTINGS = listOf(ClipDesign.Night, ClipDesign.Door, ClipDesign.Page).flatMap { design ->
            ClipShape.entries.map { design to it }
        }

        @Composable
        private fun Made(content: ClipContent, fonts: Map<Int, PageFont>, made: (ClipStudio) -> Unit) {
            val run = content.run
            val format = AppFormatter(AppLanguage.Arabic)
            val captions = ClipCaptions(
                place = format.reference(content.surah.name, run.from, run.to),
                voice = "بصوت علي جابر",
                house = "البيت",
                surah = "سورة ${content.surah.name}",
                parts = content.places.mapValues { (_, at) ->
                    "الجزء ${format.digits(at.juz)} ، الحزب ${format.digits(at.hizb)}"
                },
            )
            val studio = rememberClipStudio(ClipVerses(content.ayahs, content.pages), content.score, captions, fonts)
            SideEffect { studio?.let(made) }
        }
    }
}
