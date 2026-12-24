package app.albayt.feature.mushaf

import android.content.Context
import app.albayt.core.common.AppResult
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.ReadingRepository
import app.albayt.core.domain.ReadMushaf
import app.albayt.core.domain.ReaderPage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.HizbPosition
import app.albayt.core.model.MushafPosition
import app.albayt.core.model.PageFont
import app.albayt.core.model.Surah
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.font.AndroidPageFontCache
import app.albayt.core.quran.font.PageFontStore
import app.albayt.core.quran.quranModule
import app.albayt.core.ui.ScreenState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/**
 * The real Mushaf for the reader's tests: its pages as the reader is given them, and its verses, from the bundled
 * data. With QPC_WOFF_DIR naming a folder of the 1405H page fonts (they are never in the repository, ADR 0013), a page
 * is drawn with its own font, as on a device that holds it; without it, with Digital Khatt.
 */
internal class RealPages(context: Context) {

    private val koin = koinApplication {
        modules(
            quranModule,
            module {
                single<Context> { context }
                single<DispatcherProvider> { DefaultDispatcherProvider() }
            },
        )
    }.koin

    private val quran = koin.get<QuranReader>()
    private val reader = ReadMushaf(quran, NoReading)
    private val fonts = System.getenv("QPC_WOFF_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    /** Whether the pages are drawn with their own fonts. */
    val printed: Boolean get() = fonts != null

    val surahs: List<Surah> = runBlocking { assertIs<AppResult.Success<List<Surah>>>(quran.surahs()).value }

    fun page(number: Int): ReaderPage =
        runBlocking { assertIs<AppResult.Success<ReaderPage>>(reader.page(number)).value }

    /** The verse itself, from the verse data. */
    fun ayah(key: AyahKey): Ayah = runBlocking { assertIs<AppResult.Success<Ayah>>(quran.ayah(key)).value }

    /** The reader with [number] open, drawn with its own font and page 1's (the basmala's) when they are given. */
    fun open(number: Int): MushafUiState = MushafUiState(
        opening = number,
        current = number,
        pages = mapOf(number to ScreenState.Content(page(number))),
        fonts = listOf(number, MushafViewModel.BASMALA_PAGE).mapNotNull { drawn -> font(drawn)?.let { drawn to it } }
            .toMap(),
    )

    /**
     * The page's own font as the device would hold it: checked against the page's codes, kept, and made a TTF. Asked
     * for each time the page is drawn, as the app does, since only the latest TTFs are kept.
     */
    private fun font(page: Int): PageFont? {
        val folder = fonts ?: return null
        val store = koin.get<PageFontStore>()
        if (!store.has(page)) {
            val saved = runBlocking { store.save(page, File(folder, "p$page.woff").readBytes()) }
            assertIs<AppResult.Success<Unit>>(saved, "page $page: its font is the page's own")
        }
        val ttf = assertNotNull(koin.get<AndroidPageFontCache>().ttf(page), "page $page has its font")
        return PageFont.Exact(page, file = ttf.path)
    }

    /** The reader's place is not kept in these tests. */
    private object NoReading : ReadingRepository {
        override fun mushafPosition(): Flow<MushafPosition?> = emptyFlow()
        override fun hizbPosition(): Flow<HizbPosition?> = emptyFlow()
        override suspend fun saveMushafPosition(position: MushafPosition) = Unit
        override suspend fun saveHizbPosition(position: HizbPosition) = Unit
        override fun recentPages(): Flow<List<Int>> = emptyFlow()
        override suspend fun pageOpened(page: Int) = Unit
    }
}
