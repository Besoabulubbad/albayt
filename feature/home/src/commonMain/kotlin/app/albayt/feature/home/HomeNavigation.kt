package app.albayt.feature.home

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.HomeKey
import app.albayt.core.navigation.Navigator
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The main page. [line] is the one line under its head, when something wants the place (design v10 U1, H1e, H1f):
 * the app's shell owns which, since the update, a role and the word about usage data come from different parts.
 */
fun EntryProviderScope<NavKey>.homeEntries(navigator: Navigator, line: @Composable () -> Unit = {}) {
    entry<HomeKey> { HomeRoute(navigator, line) }
}

/** Koin module: [HomeViewModel]. */
val homeModule: Module = module {
    viewModelOf(::HomeViewModel)
}
