package app.albayt.feature.dhikr

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.analytics.ScreenName
import app.albayt.core.live.LiveId
import app.albayt.core.navigation.DailyHizbsKey
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import app.albayt.core.realtime.Voice
import app.albayt.core.realtime.canBeHeard
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * ذِكر's destinations: the page itself, which the main page's row «ذِكر» opens, and the radio's own page (R1), which
 * the radio's card and its dock open. The row «الإذاعة» of الإعدادات opens that same page with the sheet of its
 * settings (R3) already open over it. «الكل», in the live's part of ذِكر, opens the page of every live; «بث جديد», on
 * the line of whoever may recite, opens the page where a live is set (S1), and a live they set opens it as its own.
 * The card «تلاوة اليوم» opens the daily reading's page (ADR 0062).
 */
fun EntryProviderScope<NavKey>.dhikrEntries(navigator: Navigator) {
    entry<DhikrKey> { DhikrRoute(navigator) }
    entry<DailyReadingKey> { DailyRoute(navigator) }
    entry<DailyTimesKey> { DailyTimesRoute(navigator) }
    entry<DailyHizbsKey> { DailyHizbsRoute(navigator) }
    entry<RadioKey> { RadioRoute(navigator) }
    entry<RadioSettingsKey> { RadioRoute(navigator, settingsOpen = true) }
    entry<LiveScheduleKey> { ScheduleRoute(navigator) }
    entry<LivePlanKey> { key -> LivePlanRoute(navigator, key.live) }
}

/**
 * Koin module: [DhikrViewModel], [DailyViewModel], [RadioViewModel], [ScheduleViewModel] and [LivePlanViewModel],
 * and the keeper of the daily reading's calls ([DailyCallSync]).
 */
val dhikrModule: Module = module {
    viewModelOf(::DhikrViewModel)
    viewModelOf(::DailyViewModel)
    singleOf(::DailyCallSync)
    // Given the screen whose dead ends it counts: ذِكر, or the page of every live.
    viewModel { (screen: ScreenName) ->
        ScheduleViewModel(get(), get(), get(), get(), get(), get(), get(), screen)
    }
    // Given the live whose page it is, or none for a new one.
    viewModel { (live: String) ->
        LivePlanViewModel(
            get(),
            get(),
            get(),
            live.takeIf { it.isNotEmpty() }?.let(::LiveId),
            begins = get<Voice>().canBeHeard,
        )
    }
    // Given whether the page arrives with its settings open: the row «الإذاعة» of الإعدادات opens it so.
    viewModel { (settingsOpen: Boolean) -> RadioViewModel(get(), get(), settingsOpen) }
}
