package app.albayt.app.shared

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.KeptWaitingProblems
import app.albayt.core.analytics.ReportedProblems
import app.albayt.core.astronomy.astronomyModule
import app.albayt.core.audio.audioModule
import app.albayt.core.clip.clipModule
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
import app.albayt.core.platform.UpdateNotices
import app.albayt.core.platform.platformModule
import app.albayt.core.quran.quranModule
import app.albayt.core.realtime.realtimeModule
import app.albayt.feature.account.accountModule
import app.albayt.feature.clip.clipPageModule
import app.albayt.feature.dhikr.dhikrModule
import app.albayt.feature.home.homeModule
import app.albayt.feature.live.liveModule
import app.albayt.feature.moon.moonModule
import app.albayt.feature.mushaf.mushafModule
import app.albayt.feature.quran.quranHubModule
import app.albayt.feature.shelf.shelfModule
import app.albayt.feature.study.studyModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    // Counting is on until the person turns it off (ADR 0039); what they chose is read before anything is counted,
    // from the place apart from their database first: a database that was lost never turns counting on again
    // (tracking plan, rule 1). A problem met behind the pages waits in that same place until the app is opened.
    // A person who held a role when the app last knew is not counted from this first moment either, whatever the
    // switch says and before any service has answered (tracking plan, rule 6).
    single {
        val store = get<UsageStore>()
        val switch = store.read()
        Analytics(
            sink = get(),
            initialConsent = if (switch.off) AnalyticsConsent.Denied else AnalyticsConsent.Unknown,
            waiting = KeptWaitingProblems(get()),
            switchReadApart = switch.apart,
            heldRole = store.heldRole(),
        )
    }
    single { ScreenViews(get()) }
    // «دراسة» is open unless the build says otherwise: Android's says it for each (ADR 0069).
    single { studyDoor(open = true) }
    single { EarlierToo() }
    single<EarlyVersions> {
        val settings = get<AppSettings>()
        val earlier = get<EarlierToo>()
        EarlyVersions { earlier.asked || settings.earlyVersions.first() }
    }
    // «تحديثات البيت»: told unless the person turned it off (a person who never chose is told, as before the switch).
    single<UpdateNotices> {
        val settings = get<AppSettings>()
        UpdateNotices { settings.updateNotices.map { chosen -> chosen != false } }
    }
}

/** Every Koin module the app starts with. Features join with their first screen; a test verifies the whole graph. */
val appModules: List<Module> = listOf(
    appModule,
    platformModule,
    firebaseModule,
    quranModule,
    audioModule,
    clipModule,
    clipPageModule,
    astronomyModule,
    databaseModule,
    // The seam to the service, bound to nothing: a build has no session, no schedule and no live unless it brings a
    // service of its own after these (docs/specs/realtime.md, "What is bound").
    realtimeModule,
    dataModule,
    domainModule,
    homeModule,
    moonModule,
    accountModule,
    quranHubModule,
    mushafModule,
    shelfModule,
    studyModule,
    dhikrModule,
    liveModule,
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
    val app = startKoin {
        platform()
        // The build's own modules come last, so they take the place of what the shared ones give by default.
        modules(appModules + extra)
    }
    // With the app's parts in hand, the one place is also the report (version 2): in a build that counts, an error
    // nobody expected goes to crash reporting without its words. Nothing is made here; the first failure asks.
    Problems.spread(ReportedProblems { app.koin.get<Analytics>() })
    return app
}
