package app.albayt.core.audio

import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationStore
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.SurahRecitation
import kotlinx.coroutines.withContext

/** Where a recitation comes from: one surah's file and its ayahs' timings (ADR 0007). */
interface RecitationSource {
    suspend fun surah(surah: Int): AppResult<SurahRecitation>

    /** [surah]'s file kept on the phone did not play: from now on it is had from elsewhere, where there is another. */
    suspend fun damaged(surah: Int) = Unit

    /**
     * [surah]'s sound did not come from where it was last said to be: from now on it is had from another place that
     * holds it. False when there is none.
     */
    suspend fun elsewhere(surah: Int): Boolean = false
}

/** The source's own words for a surah: the answer to keep with a downloaded file, read by `parse` when it is played. */
internal interface RecitationRecords {
    suspend fun record(surah: Int): AppResult<String>

    /** Another place that holds [surah]'s file, the same byte for byte; null when there is none. */
    fun another(surah: Int): String? = null
}

/**
 * A downloaded surah is played from the device, with or without a connection; the others from [remote].
 *
 * A file kept on the phone whose record no longer reads (its ayahs' timings) is not left to spend the person's data
 * without a word: the record is asked for again, kept, and the file plays from the phone as before. One whose sound
 * does not play is said to be damaged ([RecitationDownloader.damaged]) and is had from [remote].
 */
internal class DeviceFirstRecitationSource(
    private val store: RecitationStore,
    private val remote: RecitationSource,
    private val records: RecitationRecords,
    private val downloader: RecitationDownloader,
    private val dispatchers: DispatcherProvider,
) : RecitationSource {
    override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
        val kept = withContext(dispatchers.io) { store.recitation(surah) }
        if (kept != null) return AppResult.Success(kept)
        if (!withContext(dispatchers.io) { store.lacksRecord(surah) }) return remote.surah(surah)
        return when (val answer = records.record(surah)) {
            is AppResult.Failure -> answer
            is AppResult.Success -> {
                val mended = withContext(dispatchers.io) {
                    store.saveRecord(surah, answer.value)
                    store.recitation(surah)
                }
                if (mended != null) AppResult.Success(mended) else remote.surah(surah)
            }
        }
    }

    override suspend fun damaged(surah: Int) = downloader.damaged(surah)

    override suspend fun elsewhere(surah: Int): Boolean = remote.elsewhere(surah)
}
