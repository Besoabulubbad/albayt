package app.albayt.feature.dhikr

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * ذِكر's destinations: the page itself, which the main page's row «ذِكر» opens, and the radio's own page (R1), which
 * the radio's card and its dock open.
 */
fun EntryProviderScope<NavKey>.dhikrEntries(navigator: Navigator) {
    entry<DhikrKey> { DhikrRoute(navigator) }
    entry<RadioKey> { RadioRoute(navigator) }
}

/** Koin module: [DhikrViewModel] and [RadioViewModel]. */
val dhikrModule: Module = module {
    viewModelOf(::DhikrViewModel)
    viewModelOf(::RadioViewModel)
}
