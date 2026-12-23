package app.albayt.core.quran.font

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Configuration
import androidx.work.ListenableWorker.Result
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import app.albayt.core.common.Connections
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FontDownloadWorkerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val woff = TestFonts.woff(TestFonts.tables(listOf(0xFC41)))
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    private fun worker(fetcher: FontFetcher, attempt: Int = 0): FontDownloadWorker {
        return TestListenableWorkerBuilder<FontDownloadWorker>(context)
            .setWorkerFactory(FontWorkerFactory(PageFontDownloader(testStore(), fetcher)))
            .setRunAttemptCount(attempt)
            .build()
    }

    @Test
    fun a_complete_run_succeeds() = runBlocking {
        assertEquals(Result.success(), worker(FakeFontFetcher(woff)).doWork())
    }

    @Test
    fun a_lost_connection_asks_to_run_again() = runBlocking {
        val offline = FakeFontFetcher(woff, override = { _, _ -> FetchResult.NoConnection })
        assertEquals(Result.retry(), worker(offline).doWork())
    }

    @Test
    fun pages_that_keep_failing_are_retried_a_few_times_then_left() = runBlocking {
        val missing = FakeFontFetcher(woff, override = { page, _ -> if (page == 9) FetchResult.Failed(404) else null })
        assertEquals(Result.retry(), worker(missing, attempt = 1).doWork())
        assertEquals(Result.success(), worker(missing, attempt = 5).doWork())
    }

    @Test
    fun on_wifi_only_a_connection_that_spends_mobile_data_is_left_for_later() = runBlocking {
        val fetcher = FakeFontFetcher(woff)
        val wifiOnly = TestListenableWorkerBuilder<FontDownloadWorker>(context)
            .setWorkerFactory(FontWorkerFactory(PageFontDownloader(testStore(), fetcher)))
            .setInputData(workDataOf(FontDownloadWorker.WIFI_ONLY to true))
            .build()
        // The test phone is on mobile data.
        shadowOf(connectivity).setActiveNetworkInfo(connectivity.getNetworkInfo(ConnectivityManager.TYPE_MOBILE))
        shadowOf(connectivity.getNetworkCapabilities(connectivity.activeNetwork))
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        assertEquals(Result.retry(), wifiOnly.doWork())
        assertEquals(emptyList(), fetcher.asked, "nothing was fetched")
    }

    @Test
    fun the_job_waits_for_wifi_unless_mobile_data_is_allowed() {
        val config = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        val scheduler = WorkManagerFontScheduler(context)
        val work = WorkManager.getInstance(context)
        fun all() = runBlocking { work.getWorkInfosForUniqueWorkFlow(WorkManagerFontScheduler.WORK_NAME).first() }
        fun active() = all().filter { !it.state.isFinished }

        scheduler.start(allowMobileData = false)
        // «Wi-Fi فقط» is asked of the system as Wi-Fi or a cable, also behind a VPN (Connections). On this Android
        // that request is the whole question; before Android 9 WorkManager asks for "unmetered" in its place.
        assertEquals(Connections.wifi(), active().single().constraints.requiredNetworkRequest)
        assertEquals(NetworkType.NOT_REQUIRED, active().single().constraints.requiredNetworkType)
        assertEquals(true, active().single().constraints.requiresStorageNotLow())

        scheduler.start(allowMobileData = true) // replaces the job: still one
        assertEquals(NetworkType.CONNECTED, active().single().constraints.requiredNetworkType)
        assertEquals(null, active().single().constraints.requiredNetworkRequest)

        scheduler.stop()
        assertEquals(emptyList(), active())
        assertEquals(
            WorkInfo.State.CANCELLED,
            all().last().state,
        )
    }
}
