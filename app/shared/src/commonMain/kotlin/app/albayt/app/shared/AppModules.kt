package app.albayt.app.shared

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsSink
import app.albayt.core.analytics.NoAnalyticsSink
import app.albayt.core.astronomy.astronomyModule
import app.albayt.core.audio.audioModule
import app.albayt.core.common.AppClock
import app.albayt.core.common.DefaultDispatcherProvider
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.SystemAppClock
import app.albayt.core.data.dataModule
import app.albayt.core.database.databaseModule
import app.albayt.core.domain.AppSettings
import app.albayt.core.domain.domainModule
import app.albayt.core.platform.EarlyVersions
import app.albayt.core.platform.platformModule
import app.albayt.core.quran.quranModule
import app.albayt.feature.account.accountModule
import app.albayt.feature.home.homeModule
import app.albayt.feature.moon.moonModule
import app.albayt.feature.mushaf.mushafModule
import app.albayt.feature.quranhub.quranHubModule
import kotlinx.coroutines.flow.first
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

/**
 * What every layer shares: the clock, the dispatchers, analytics (nothing is sent until Firebase, ADR 0008), and
 * the switch «النسخ المبكرة» as the app's own update reads it (ADR 0043).
 */
val appModule: Module = module {
    single<AppClock> { SystemAppClock() }
    single<DispatcherProvider> { DefaultDispatcherProvider() }
    single<AnalyticsSink> { NoAnalyticsSink }
    single { Analytics(get()) }
    single<EarlyVersions> {
        val settings = get<AppSettings>()
        EarlyVersions { settings.earlyVersions.first() }
    }
}

/** Every Koin module the app starts with. Features join with their first screen; a test verifies the whole graph. */
val appModules: List<Module> = listOf(
    appModule,
    platformModule,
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
)

/**
 * Starts Koin once per process: from `AlbaytApplication` on Android (which adds `androidContext`) and from
 * `MainViewController` on iOS.
 */
fun initKoin(extra: List<Module> = emptyList(), platform: KoinAppDeclaration = {}): KoinApplication = startKoin {
    platform()
    // The build's own modules come last, so they take the place of what the shared ones give by default.
    modules(appModules + extra)
}
