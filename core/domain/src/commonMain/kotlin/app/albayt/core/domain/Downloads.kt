package app.albayt.core.domain

import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationFiles
import app.albayt.core.model.RecitationDownloads
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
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

    /** The person asked for the Mushaf's pages now. */
    suspend fun downloadPages()

    /** The person asked for [surahs]' recitation; [all] when the ask was «نزّل كل القرآن». */
    suspend fun download(surahs: List<Int>, all: Boolean = false)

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

internal class DeviceDownloads(
    private val downloader: RecitationDownloader,
    private val scheduler: RecitationDownloadScheduler,
    override val fonts: MushafFonts,
    private val player: RecitationPlayer,
    private val asks: DownloadAsks,
) : Downloads {
    // Read from the device first: «nothing is here» is never said before it is known.
    override val recitation: Flow<RecitationDownloads> = flow {
        downloader.load()
        emitAll(downloader.downloads)
    }
    override val network: Flow<MobileData> = fonts.network

    override suspend fun begin() {
        fonts.begin()
        val kept = downloader.load()
        // What was asked for and has ended since the app was last started is counted now, not when it happened.
        asks.settle(kept, pagesHere = fonts.progress.first().complete)
        if (kept.queue.isNotEmpty()) run()
        if (downloader.refresh()) run()
    }

    override suspend fun downloadPages() {
        asks.asked(emptyList(), pages = true)
        fonts.begin()
    }

    override suspend fun download(surahs: List<Int>, all: Boolean) {
        asks.asked(surahs, all = all)
        val now = downloader.ask(surahs)
        // A run under way comes to the new ones by itself.
        if (now.queue.isNotEmpty() && !now.running) run()
    }

    override suspend fun cancel(surahs: List<Int>) {
        asks.stopped(surahs, present = downloader.downloads.value.present.keys)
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
