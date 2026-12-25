package app.albayt.app.shared

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.astronomy.astronomyModule
import app.albayt.core.audio.audioModule
import app.albayt.core.common.AppClock
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.LoggedProblems
import app.albayt.core.common.Problems
import app.albayt.core.common.SystemAppClock
import app.albayt.core.data.UsageStore
import app.albayt.core.data.dataModule
import app.albayt.core.database.databaseModule
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.domainModule
import app.albayt.core.firebase.firebaseModule
import app.albayt.core.platform.EarlyVersions
import app.albayt.core.platform.platformModule
import app.albayt.core.quran.quranModule
import app.albayt.feature.account.accountModule
import app.albayt.feature.dhikr.dhikrModule
import app.albayt.feature.home.homeModule
import app.albayt.feature.moon.moonModule
import app.albayt.feature.mushaf.mushafModule
import app.albayt.feature.quran.quranHubModule
import app.albayt.feature.shelf.shelfModule
import kotlinx.coroutines.flow.first
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * What every layer shares: the clock, the dispatchers, analytics (which go where `firebaseModule` says), and
 * the switch «النسخ المبكرة» as the app's own update reads it (ADR 0043).
 */
val appModule: Module = module {
    single<AppClock> { SystemAppClock() }
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    // Counting is on until the person turns it off (ADR 0039); what they chose is read before anything is counted.
    single {
        val turnedOff = get<UsageStore>().turnedOff()
        Analytics(get(), if (turnedOff) AnalyticsConsent.Denied else AnalyticsConsent.Unknown)
    }
    single { ScreenViews(get()) }
    single<EarlyVersions> {
        val settings = get<AppSettings>()
        EarlyVersions { settings.earlyVersions.first() }
    }
}

/** Every Koin module the app starts with. Features join with their first screen; a test verifies the whole graph. */
val appModules: List<Module> = listOf(
    appModule,
    platformModule,
    firebaseModule,
    quranModule,
    audioModule,
    astronomyModule,
    databaseModule,
    dataModule,
    domainModule,
    homeModule,
    moonModule,
    accountModule,
    quranHubModule,
    mushafModule,
    shelfModule,
    dhikrModule,
)

/**
 * Starts the app once per process: from `AlbaytApplication` on Android (which adds `androidContext`) and from
 * `MainViewController` on iOS. It spreads the net, then starts Koin. A test starts Koin by itself and spreads no
 * net, so in a test an exception that nothing caught still fails the test.
 */
fun initKoin(extra: List<Module> = emptyList(), platform: KoinAppDeclaration = {}): KoinApplication {
    // The net is spread before anything of the app runs (docs/specs/errors.md, version 1): from here on, what
    // nothing caught is written down in the phone's log, by its kind alone, and its owner says that it failed.
    Problems.spread(LoggedProblems())
    return startKoin {
        platform()
        // The build's own modules come last, so they take the place of what the shared ones give by default.
        modules(appModules + extra)
    }
}
