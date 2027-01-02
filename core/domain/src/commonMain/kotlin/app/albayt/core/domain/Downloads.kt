package app.albayt.core.domain

import app.albayt.core.audio.RecitationDownloaders
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.download.RecitationDownloadScheduler
import app.albayt.core.audio.download.RecitationFiles
import app.albayt.core.model.RecitationDownloads
import app.albayt.core.model.Reciter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest

/**
 * What can be kept on the device (design v9 P3, ADR 0034): the recitation, surah by surah as the reader asks, and the
 * Mushaf's pages, which come by themselves. One choice of networks covers both.
 */
interface Downloads {
    /** The surahs of the reciter the person chose (ADR 0076). Everything asked here of a surah is asked of theirs. */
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

    /** Another reciter: they are heard from now on, and it is their surahs that are shown and asked for. */
    suspend fun choose(reciter: Reciter)

    /** Allows mobile data, or Wi-Fi alone; a download under way goes on under the answer. */
    suspend fun allowMobileData(allow: Boolean)

    companion object {
        /** The size of [reciter]'s whole recitation, and of one surah of it. */
        fun total(reciter: Reciter): Long = RecitationFiles.total(reciter)

        fun bytes(surah: Int, reciter: Reciter): Long = RecitationFiles.bytes(surah, reciter)
    }
}

internal class DeviceDownloads(
    private val downloaders: RecitationDownloaders,
    private val scheduler: RecitationDownloadScheduler,
    override val fonts: MushafFonts,
    private val player: RecitationPlayer,
    private val asks: DownloadAsks,
    private val listening: ListeningSettings,
) : Downloads {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val recitation: Flow<RecitationDownloads> = listening.reciter.flatMapLatest(downloaders::downloads)
    override val network: Flow<MobileData> = fonts.network

    override suspend fun begin() {
        fonts.begin()
        val kept = downloaders.each.map { it.load() }
        // What was asked for and has ended since the app was last started is counted now, not when it happened.
        asks.settle(
            present = kept.flatMapTo(mutableSetOf()) { it.present.keys.asked(it.reciter) },
            failed = kept.flatMapTo(mutableSetOf()) { it.failed.asked(it.reciter) },
            pagesHere = fonts.progress.first().complete,
        )
        if (downloaders.waiting()) run()
        downloaders.each.forEach { if (it.refresh()) run() }
    }

    override suspend fun downloadPages() {
        asks.asked(emptyList(), pages = true)
        fonts.begin()
    }

    override suspend fun download(surahs: List<Int>, all: Boolean) {
        val downloader = chosen()
        asks.asked(surahs.asked(downloader.reciter), all = all)
        val now = downloader.ask(surahs)
        // A run under way comes to the new ones by itself, whoever it is fetching now.
        if (now.queue.isNotEmpty() && !downloaders.running()) run()
    }

    override suspend fun cancel(surahs: List<Int>) {
        val downloader = chosen()
        val reciter = downloader.reciter
        asks.stopped(surahs.asked(reciter), present = downloader.downloads.value.present.keys.asked(reciter).toSet())
        downloader.cancel(surahs)
        if (!downloaders.waiting() && !downloaders.running()) scheduler.stop()
    }

    override suspend fun delete(surah: Int) {
        if (player.state.value.current?.surah == surah) player.stop()
        chosen().delete(surah)
    }

    override suspend fun choose(reciter: Reciter) = listening.setReciter(reciter)

    override suspend fun allowMobileData(allow: Boolean) {
        fonts.answer(allow)
        if (downloaders.waiting()) run()
    }

    private suspend fun chosen() = downloaders.of(listening.reciter.first())

    private suspend fun run() = scheduler.start(allowMobileData = fonts.mobileData() == MobileData.Allowed)

    /** [reciter]'s surahs as the asks keep them: one number for a surah of one reciter. */
    private fun Collection<Int>.asked(reciter: Reciter) = map { it + reciter.ordinal * APART }

    private companion object {
        /** More than there are surahs, so that no two reciters' numbers meet. */
        const val APART = 1000
    }
}
