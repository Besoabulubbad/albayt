package app.albayt.core.domain

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.model.MushafPage
import app.albayt.core.model.PageFont
import app.albayt.core.model.SurahNameFont
import app.albayt.core.quran.font.FontDownloadScheduler
import app.albayt.core.quran.font.FontSource
import app.albayt.core.quran.font.PageFontDownloader
import app.albayt.core.quran.font.PageFontProvider
import app.albayt.core.quran.font.SurahNameFontProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** The reader's one-time answer about downloading the Mushaf on mobile data (ADR 0013). */
enum class MobileData { NotAsked, Allowed, WifiOnly }

/** How far the exact page fonts are: [present] of [MushafPage.COUNT] pages on the device. */
data class FontsProgress(val present: Int, val running: Boolean) {
    val total: Int get() = MushafPage.COUNT
    val complete: Boolean get() = present >= total
}

/**
 * The exact Mushaf page fonts (ADR 0013, 0016): each page is drawn in its own QPC font once it is on the device, and in
 * Digital Khatt until then. The download runs on Wi-Fi by itself; on mobile data only if the reader allowed it once
 * (the answer is remembered). The platform scheduler (WorkManager / iOS) keeps it going and resumes it.
 */
interface MushafFonts {
    /** [page]'s font: the fallback first, then the exact font the moment it is saved; asking moves it to the front. */
    fun font(page: Int): Flow<PageFont>

    val progress: Flow<FontsProgress>

    /** The surah names in calligraphy for the bands: null until downloaded, then the font. */
    fun surahNames(): Flow<SurahNameFont?>

    suspend fun mobileData(): MobileData

    /** [mobileData], as it changes. */
    val network: Flow<MobileData>

    /** Starts (or resumes) the download with the remembered answer: on Wi-Fi only unless mobile data was allowed. */
    suspend fun begin()

    /** The reader answered the one-time question; the download restarts under the answer. */
    suspend fun answer(allow: Boolean)

    companion object {
        /** The whole Mushaf's fonts, for the size shown before downloading (ADR 0016). */
        const val TOTAL_BYTES: Long = FontSource.TOTAL_BYTES
    }
}

/**
 * The page fonts for verses drawn outside their page (a search result in «رسم المصحف», ADR 0036). [font] is the
 * page's own font when it is on the device; otherwise the fallback first, then the page's own the moment it is saved.
 * Asking leaves the download's order alone: the page the reader is on keeps the front ([MushafFonts.font]).
 */
fun interface VerseFonts {
    fun font(page: Int): Flow<PageFont>
}

internal class DownloadedVerseFonts(private val provider: PageFontProvider) : VerseFonts {
    override fun font(page: Int): Flow<PageFont> = provider.fontOutsideThePage(page)
}

internal class DownloadedMushafFonts(
    private val provider: PageFontProvider,
    private val names: SurahNameFontProvider,
    private val downloader: PageFontDownloader,
    private val scheduler: FontDownloadScheduler,
    private val preferences: PreferencesRepository,
    private val dispatchers: DispatcherProvider,
) : MushafFonts {
    override fun font(page: Int): Flow<PageFont> = provider.font(page)

    override fun surahNames(): Flow<SurahNameFont?> = names.font()

    override val progress: Flow<FontsProgress> = downloader.progress.map { FontsProgress(it.present, it.running) }

    override val network: Flow<MobileData> = preferences.observe(MOBILE_DATA).map { saved ->
        MobileData.entries.firstOrNull { it.name == saved } ?: MobileData.NotAsked
    }

    override suspend fun mobileData(): MobileData = network.first()

    override suspend fun begin() {
        // Said before the download runs, which may wait long for its network.
        withContext(dispatchers.io) { downloader.count() }
        scheduler.start(allowMobileData = mobileData() == MobileData.Allowed)
    }

    override suspend fun answer(allow: Boolean) {
        preferences.put(MOBILE_DATA, (if (allow) MobileData.Allowed else MobileData.WifiOnly).name)
        begin()
    }

    private companion object {
        const val MOBILE_DATA = "fonts.mobileData"
    }
}
