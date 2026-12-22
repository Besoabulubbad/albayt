package app.qurancommunity.core.quran.font

import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.SurahNameFont
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onSubscription

/** The font each Mushaf page is drawn with, switching from the fallback to the exact page as soon as it arrives. */
interface PageFontProvider {
    /**
     * [PageFont.Exact] if the page's font is on the device; otherwise [PageFont.Fallback] first, then
     * [PageFont.Exact] the moment the page is saved. Asking for a page moves it to the front of the download.
     */
    fun font(page: Int): Flow<PageFont>
}

/** The surah-name calligraphy font: null until it is on the device, then the font, the moment it is saved. */
interface SurahNameFontProvider {
    fun font(): Flow<SurahNameFont?>
}

/** [ready] returns the platform's ready-to-draw font when it is stored, or null. */
internal class StoreSurahNameFontProvider(
    private val store: PageFontStore,
    private val ready: suspend () -> SurahNameFont?,
) : SurahNameFontProvider {
    override fun font(): Flow<SurahNameFont?> = flow {
        val now = ready()
        emit(now)
        if (now == null) {
            store.surahNamesSaved.first { it }
            ready()?.let { emit(it) }
        }
    }
}

/** [exact] returns the platform's ready-to-draw font for a stored page, or null when it is not on the device. */
internal class StorePageFontProvider(
    private val store: PageFontStore,
    private val downloader: PageFontDownloader,
    private val exact: suspend (page: Int) -> PageFont.Exact?,
) : PageFontProvider {

    override fun font(page: Int): Flow<PageFont> = flow {
        PageFontStore.requirePage(page)
        downloader.focusOn(page)
        val ready = exact(page)
        if (ready != null) {
            emit(ready)
        } else {
            emit(PageFont.Fallback)
            // Subscribe first, then check again, so a page saved in between is not missed.
            store.saved
                .onSubscription { if (store.has(page)) emit(page) }
                .filter { it == page }
                .first()
            exact(page)?.let { emit(it) }
        }
    }
}
