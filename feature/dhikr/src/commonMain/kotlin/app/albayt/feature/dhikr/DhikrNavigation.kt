package app.albayt.feature.dhikr

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.Navigator
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * ذِكر's destinations: the page itself. Nothing on a screen opens it yet: the main page's row stays closed until the
 * radio can play (the map of stage 4, version 7), and the app's journey tests open the key directly.
 */
fun EntryProviderScope<NavKey>.dhikrEntries(navigator: Navigator) {
    entry<DhikrKey> { DhikrRoute(navigator) }
}

/** Koin module: [DhikrViewModel]. */
val dhikrModule: Module = module {
    viewModelOf(::DhikrViewModel)
}
