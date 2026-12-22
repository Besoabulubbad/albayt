package app.qurancommunity.core.domain

import app.qurancommunity.core.audio.RecitationPlayer
import app.qurancommunity.core.audio.download.RecitationDownloadScheduler
import app.qurancommunity.core.audio.download.RecitationDownloader
import app.qurancommunity.core.audio.download.RecitationFiles
import app.qurancommunity.core.data.PreferencesRepository
import app.qurancommunity.core.model.RecitationDownloads
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * What can be kept on the device (design v9 P3, ADR 0034): the recitation, surah by surah as the reader asks, and the
 * Mushaf's pages, which come by themselves. One choice of networks covers both.
 */
interface Downloads {
    val recitation: Flow<RecitationDownloads>

    /** The Mushaf's pages: their fonts, which the reader draws with. */
    val fonts: MushafFonts

    val network: Flow<MobileData>

    /** At the app's start: the downloads under way go on, and the recitation's records are checked once a week. */
    suspend fun begin()

    suspend fun downloadPages()

    suspend fun download(surahs: List<Int>)

    /** Takes [surahs] out of the queue; what came of the one in progress is deleted. */
    suspend fun cancel(surahs: List<Int>)

    /** Deletes [surah]'s recitation from the device; if it is playing, it stops. */
    suspend fun delete(surah: Int)

    /** Allows mobile data, or Wi-Fi alone; a download under way goes on under the answer. */
    suspend fun allowMobileData(allow: Boolean)

    companion object {
        /** The whole recitation's size, and one surah's. */
        val RECITATION_BYTES: Long get() = RecitationFiles.TOTAL_BYTES

        fun bytes(surah: Int): Long = RecitationFiles.bytes(surah)
    }
}

/**
 * The card in القرآن that says the recitation can be kept on the device (owner, 2026-12-22): only while nothing of it
 * is here or asked for, and never again once it is closed. «التنزيلات» is always reached from the page's title.
 */
class DownloadsInvitation(downloads: Downloads, private val preferences: PreferencesRepository) {

    val shown: Flow<Boolean> = combine(downloads.recitation, preferences.observe(KEY)) { recitation, closed ->
        closed == null && recitation.present.isEmpty() && recitation.queue.isEmpty()
    }.distinctUntilChanged()

    suspend fun close() = preferences.put(KEY, CLOSED)

    private companion object {
        const val KEY = "downloads.invitation"
        const val CLOSED = "closed"
    }
}

internal class DeviceDownloads(
    private val downloader: RecitationDownloader,
    private val scheduler: RecitationDownloadScheduler,
    override val fonts: MushafFonts,
    private val player: RecitationPlayer,
) : Downloads {
    // Read from the device first: «nothing is here» is never said before it is known.
    override val recitation: Flow<RecitationDownloads> = flow {
        downloader.load()
        emitAll(downloader.downloads)
    }
    override val network: Flow<MobileData> = fonts.network

    override suspend fun begin() {
        fonts.begin()
        if (downloader.load().queue.isNotEmpty()) run()
        if (downloader.refresh()) run()
    }

    override suspend fun downloadPages() = fonts.begin()

    override suspend fun download(surahs: List<Int>) {
        val now = downloader.ask(surahs)
        // A run under way comes to the new ones by itself.
        if (now.queue.isNotEmpty() && !now.running) run()
    }

    override suspend fun cancel(surahs: List<Int>) {
        downloader.cancel(surahs)
        val now = downloader.downloads.value
        if (now.queue.isEmpty() && !now.running) scheduler.stop()
    }

    override suspend fun delete(surah: Int) {
        if (player.state.value.current?.surah == surah) player.stop()
        downloader.delete(surah)
    }

    override suspend fun allowMobileData(allow: Boolean) {
        fonts.answer(allow)
        if (downloader.downloads.value.queue.isNotEmpty()) run()
    }

    private suspend fun run() = scheduler.start(allowMobileData = fonts.mobileData() == MobileData.Allowed)
}
