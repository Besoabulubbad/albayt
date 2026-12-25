package app.albayt.feature.dhikr

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.RadioSettingsKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * ذِكر's destinations: the page itself, which the main page's row «ذِكر» opens, and the radio's own page (R1), which
 * the radio's card and its dock open. The row «الإذاعة» of الإعدادات opens that same page with the sheet of its
 * settings (R3) already open over it.
 */
fun EntryProviderScope<NavKey>.dhikrEntries(navigator: Navigator) {
    entry<DhikrKey> { DhikrRoute(navigator) }
    entry<RadioKey> { RadioRoute(navigator) }
    entry<RadioSettingsKey> { RadioRoute(navigator, settingsOpen = true) }
}

/** Koin module: [DhikrViewModel] and [RadioViewModel]. */
val dhikrModule: Module = module {
    viewModelOf(::DhikrViewModel)
    // Given whether the page arrives with its settings open: the row «الإذاعة» of الإعدادات opens it so.
    viewModel { (settingsOpen: Boolean) -> RadioViewModel(get(), get(), settingsOpen) }
}
