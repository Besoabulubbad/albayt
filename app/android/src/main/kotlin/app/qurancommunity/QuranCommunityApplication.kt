package app.qurancommunity

import android.app.Application
import androidx.work.Configuration
import app.qurancommunity.app.shared.WorkManagerSetup
import app.qurancommunity.app.shared.initKoin
import app.qurancommunity.core.audio.SurahNames
import app.qurancommunity.core.audio.download.RecitationDownloader
import app.qurancommunity.core.audio.download.RecitationDownloaderOwner
import org.koin.android.ext.koin.androidContext

/**
 * Starts Koin once per process, with the application `Context` the platform adapters need, and gives WorkManager
 * the app's worker factory (WorkManager starts on demand; its automatic start-up is removed in the manifest), and the
 * recitation's transfer service its downloader.
 */
class QuranCommunityApplication : Application(), Configuration.Provider, RecitationDownloaderOwner {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@QuranCommunityApplication) }
    }

    override val workManagerConfiguration: Configuration
        get() = WorkManagerSetup.configuration()

    override val recitationDownloader: RecitationDownloader
        get() = WorkManagerSetup.recitationDownloader()

    override val surahNames: SurahNames
        get() = WorkManagerSetup.surahNames()
}
