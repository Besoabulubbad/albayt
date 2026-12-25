package app.albayt.core.quran.font

import app.albayt.core.model.PageFont
import app.albayt.core.model.SurahNameFont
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

    /**
     * The same font for a verse drawn outside its page (a search result, ADR 0036), and the download's order is left
     * as it is: a list of results on twenty pages must not take the front from the page the reader is on.
     */
    fun fontOutsideThePage(page: Int): Flow<PageFont>
}

/** The surah-name calligraphy font: null until it is on the device, then the font, the moment it is saved. */
interface SurahNameFontProvider {
    fun font(): Flow<SurahNameFont?>
}

/**
 * [ready] returns the platform's ready-to-draw font when it is stored, or null.
 *
 * The font is kept once it has been read: whoever asks after that is given it at once, with no wait for the file, so
 * a screen that opens later (the index, a page of the reader) draws its first frame with the names in their own
 * shape instead of drawing them twice.
 */
internal class StoreSurahNameFontProvider(
    private val store: PageFontStore,
    private val ready: suspend () -> SurahNameFont?,
) : SurahNameFontProvider {
    private var known: SurahNameFont? = null

    override fun font(): Flow<SurahNameFont?> = flow {
        val now = known ?: read()
        emit(now)
        if (now == null) {
            store.surahNamesSaved.first { it }
            read()?.let { emit(it) }
        }
    }

    private suspend fun read(): SurahNameFont? = ready()?.also { known = it }
}

/** [exact] returns the platform's ready-to-draw font for a stored page, or null when it is not on the device. */
internal class StorePageFontProvider(
    private val store: PageFontStore,
    private val downloader: PageFontDownloader,
    private val exact: suspend (page: Int) -> PageFont.Exact?,
) : PageFontProvider {

    override fun font(page: Int): Flow<PageFont> = font(page, toFront = true)

    override fun fontOutsideThePage(page: Int): Flow<PageFont> = font(page, toFront = false)

    private fun font(page: Int, toFront: Boolean): Flow<PageFont> = flow {
        PageFontStore.requirePage(page)
        if (toFront) downloader.focusOn(page)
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
