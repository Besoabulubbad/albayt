package app.albayt.app.shared

import androidx.work.Configuration
import androidx.work.DelegatingWorkerFactory
import androidx.work.WorkerFactory
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.common.net
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import kotlin.coroutines.EmptyCoroutineContext

/**
 * WorkManager's configuration with the app's worker factory, so workers get their dependencies through their
 * constructors. The app shell is the one place that looks things up in Koin (ADR 0011).
 */
object WorkManagerSetup : KoinComponent {
    fun configuration(): Configuration = Configuration.Builder()
        .setWorkerFactory(
            // Every module that runs work in the background gives its factory, the updater's among them where
            // the app updates itself.
            DelegatingWorkerFactory().apply { getKoin().getAll<WorkerFactory>().forEach(::addFactory) },
        )
        // The recitation's transfer is a job of its own, numbered below WorkManager's (ADR 0034).
        .setJobSchedulerJobIdRange(FIRST_JOB, LAST_JOB)
        // On a full phone WorkManager cannot write down what it is to do, and throws where nothing catches it.
        .setInitializationExceptionHandler { net().handleException(EmptyCoroutineContext, it) }
        .setTaskExecutor(NetExecutor(Dispatchers.Default.asExecutor()))
        .build()

    /** The app's one downloader, for the transfer service the system creates. */
    fun recitationDownloader(): RecitationDownloader = get()

    fun surahNames(): SurahNames = get()

    private const val FIRST_JOB = 1_000
    private const val LAST_JOB = 100_000
}
