package app.albayt.feature.quran

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.designsystem.ThemeMode
import app.albayt.core.designsystem.preview.AppPreview
import app.albayt.core.designsystem.preview.PreviewVariant
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.localization.AppLanguage
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.font.AndroidPageFontCache
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.quranModule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertTrue

/**
 * The results of the board's own search («الرحمن», Q6 and Q6r) over the real Quran, in each form a person can choose,
 * for people to look at: at 360 and 412 wide, at 100% and 200% text, light and dark, as the design answers ask for
 * (point 2, "To check"). The printed shape is drawn with the pages' own fonts, which are never in the repository
 * (ADR 0013): the pictures are made only when QPC_WOFF_DIR names a folder of them, and are left in
 * `build/real-results/`, never kept as pictures to compare with.
 *
 * It checks nothing but that each picture was made. What a result draws is checked by `SearchDrawingTest`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class RealResultsPictures(private val form: TextForm, private val variant: PreviewVariant) {

    @get:Rule(order = 0)
    val device: ExternalResource = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers("w${variant.widthDp}dp-h${HEIGHT}dp-port-xxhdpi")
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun picture() {
        val fonts = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
        assumeTrue("QPC_WOFF_DIR names no folder of page fonts", fonts != null)
        val state = results(checkNotNull(fonts))
        compose.setContent { Box(Modifier.testTag(TAG)) { AppPreview(variant) { SearchScreen(state, {}) } } }
        // By its whole path: a path that starts at this module is taken for one of the kept pictures.
        val picture = File("build/real-results/Q6_${form.name.lowercase()}_${variant.id}.png").absoluteFile
        compose.onNodeWithTag(TAG).captureRoboImage(
            file = picture,
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
        )
        assertTrue(picture.isFile, "the picture was made")
    }

    /** The search's own state for «الرحمن»: the engine's answer, and the four results the board draws. */
    private fun results(fonts: File): SearchUiState = runBlocking {
        val koin = koinApplication {
            modules(
                quranModule,
                module {
                    single<Context> { RuntimeEnvironment.getApplication() }
                    single<DispatcherProvider> { DefaultDispatcherProvider() }
                },
            )
        }.koin
        val search = SearchQuranText(koin.get<QuranSearch>(), koin.get<QuranReader>(), NoHistory, koin.get())
        val words = PlaceWords(setOf("صفحة"), setOf("جزء"), setOf("حزب"), setOf("سورة"))
        val answer = (search.smart(QUERY, typing = false, words) as AppResult.Success<SearchAnswer>).value
        val drawn = answer.hits.filter { it.key in ON_THE_BOARD }
        val shown = (search.show(drawn) as AppResult.Success).value
        val store = koin.get<PageFontStore>()
        val cache = koin.get<AndroidPageFontCache>()
        val pageFonts = shown.map { it.ayah.page }.distinct().associateWith { page ->
            if (!store.has(page)) store.save(page, File(fonts, "p$page.woff").readBytes())
            PageFont.Exact(page, file = checkNotNull(cache.ttf(page)).path)
        }
        SearchUiState(
            query = QUERY,
            answer = answer,
            placeFacts = PlaceFacts(page = RAHMAN_PAGE),
            level = answer.level,
            places = answer.places,
            hits = answer.hits,
            shown = shown,
            form = form,
            fonts = pageFonts,
        )
    }

    /** The search's recent queries are not part of these pictures. */
    private object NoHistory : SearchHistoryRepository {
        override fun recent(): Flow<List<SearchQuery>> = emptyFlow()
        override suspend fun record(query: SearchQuery) = Unit
        override suspend fun remove(query: SearchQuery) = Unit
        override suspend fun clear() = Unit
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}[{1}]")
        fun pictures(): List<Array<Any>> = TextForm.entries.flatMap { form ->
            listOf(BOARD_WIDTH, WIDE).flatMap { width ->
                listOf(1f, 2f).flatMap { scale ->
                    listOf(ThemeMode.Light, ThemeMode.Dark).map { theme ->
                        arrayOf<Any>(form, PreviewVariant(AppLanguage.Arabic, theme, scale, width))
                    }
                }
            }
        }

        private const val QUERY = "الرحمن"

        /** The four results Q6 draws: الفاتحة ١ and ٣, الأنبياء ٢٦, الفرقان ٦٣. */
        private val ON_THE_BOARD = setOf(AyahKey(1, 1), AyahKey(1, 3), AyahKey(21, 26), AyahKey(25, 63))

        /** Where سورة الرحمن opens. */
        private const val RAHMAN_PAGE = 531
        private const val BOARD_WIDTH = 360
        private const val WIDE = 412
        private const val HEIGHT = 800
        private const val TAG = "real-results"
    }
}
