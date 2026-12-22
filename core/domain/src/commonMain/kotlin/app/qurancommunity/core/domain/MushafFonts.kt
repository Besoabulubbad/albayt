package app.qurancommunity.core.domain

import app.qurancommunity.core.common.DispatcherProvider
import app.qurancommunity.core.data.PreferencesRepository
import app.qurancommunity.core.model.MushafPage
import app.qurancommunity.core.model.PageFont
import app.qurancommunity.core.model.SurahNameFont
import app.qurancommunity.core.quran.font.FontDownloadScheduler
import app.qurancommunity.core.quran.font.FontSource
import app.qurancommunity.core.quran.font.PageFontDownloader
import app.qurancommunity.core.quran.font.PageFontProvider
import app.qurancommunity.core.quran.font.SurahNameFontProvider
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
