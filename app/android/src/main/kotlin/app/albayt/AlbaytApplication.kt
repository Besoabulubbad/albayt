package app.albayt

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import app.albayt.app.shared.WorkManagerSetup
import app.albayt.app.shared.initKoin
import app.albayt.app.shared.outside.HomeWidgets
import app.albayt.app.shared.outside.homeWidgetsModule
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.download.RecitationDownloader
import app.albayt.core.audio.download.RecitationDownloaderOwner
import app.albayt.core.common.NotificationLook
import app.albayt.core.common.NotificationLookOwner
import app.albayt.core.domain.StudyDoor
import app.albayt.core.firebase.keepWordsOutOfCrashReports
import app.albayt.core.localization.KeptLanguage
import app.albayt.core.localization.LanguageChoice
import app.albayt.core.localization.neverUpdated
import app.albayt.core.localization.speak
import app.albayt.core.platform.inAlarmProcess
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import android.content.res.Configuration as AndroidConfiguration

/**
 * Starts Koin once, in the app's own process, with the application `Context` the platform adapters need, and gives
 * WorkManager the app's worker factory (WorkManager starts on demand; its automatic start-up is removed in the
 * manifest), the recitation's transfer service its downloader, and every notification the brand's look. Before
 * anything else it keeps words out of crash reports (tracking plan, rule 12). The alarm's own process starts none of
 * it (ADR 0064).
 */
class AlbaytApplication :
    Application(),
    Configuration.Provider,
    RecitationDownloaderOwner,
    NotificationLookOwner {

    /** The language of the app's words, read before anything of the app begins, in the alarm's process too. */
    internal lateinit var language: LanguageChoice
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        language = KeptLanguage(base, firstUse = base::neverUpdated)
        speak(language.language.value)
    }

    /** Android gives the process the phone's language again with every change of its configuration. */
    override fun onConfigurationChanged(newConfig: AndroidConfiguration) {
        super.onConfigurationChanged(newConfig)
        speak(language.language.value)
    }

    override fun onCreate() {
        super.onCreate()
        // The alarm's own process holds the alarm and nothing else (ADR 0064). It may run before the phone's first
        // unlock after a restart, when the app's files cannot be read: nothing of the app is started in it.
        if (inAlarmProcess()) return
        keepWordsOutOfCrashReports(this)
        // A developer's build may bind the stand-in for the service after everything else; a published build
        // has nothing to add there (DeveloperBuild).
        val extra = module {
            single<LanguageChoice> { language }
            single { StudyDoor(open = resources.getBoolean(R.bool.study_open)) }
        } + homeWidgetsModule + Flavor.modules(this) + DeveloperBuild.modules(this)
        val koin = initKoin(extra) { androidContext(this@AlbaytApplication) }.koin
        Flavor.started(this, koin)
        HomeWidgets.started(this, homeWidgetParts)
    }

    override val workManagerConfiguration: Configuration
        get() = WorkManagerSetup.configuration()

    override val recitationDownloader: RecitationDownloader
        get() = WorkManagerSetup.recitationDownloader()

    override val surahNames: SurahNames
        get() = WorkManagerSetup.surahNames()

    /** The mark as the small icon, tinted by the system, and the brand's accent (design v10 N1). */
    override val notificationLook: NotificationLook
        get() = NotificationLook(R.drawable.ic_stat_bayt, getColor(R.color.notification_accent))
}
