package app.qurancommunity.app.shared

import androidx.work.Configuration
import androidx.work.DelegatingWorkerFactory
import app.qurancommunity.core.audio.SurahNames
import app.qurancommunity.core.audio.download.RecitationDownloader
import app.qurancommunity.core.audio.download.RecitationWorkerFactory
import app.qurancommunity.core.quran.font.FontWorkerFactory
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/**
 * WorkManager's configuration with the app's worker factory, so workers get their dependencies through their
 * constructors. The app shell is the one place that looks things up in Koin (ADR 0011).
 */
object WorkManagerSetup : KoinComponent {
    fun configuration(): Configuration = Configuration.Builder()
        .setWorkerFactory(
            DelegatingWorkerFactory().apply {
                addFactory(get<FontWorkerFactory>())
                addFactory(get<RecitationWorkerFactory>())
            },
        )
        // The recitation's transfer is a job of its own, numbered below WorkManager's (ADR 0034).
        .setJobSchedulerJobIdRange(FIRST_JOB, LAST_JOB)
        .build()

    /** The app's one downloader, for the transfer service the system creates. */
    fun recitationDownloader(): RecitationDownloader = get()

    fun surahNames(): SurahNames = get()

    private const val FIRST_JOB = 1_000
    private const val LAST_JOB = 100_000
}
