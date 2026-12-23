package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * حسابي and its pages. [installUpdate] is the app's own way to install an update: the shell owns it, since the first
 * time the sheet before Android's question comes first (design v10 U3).
 */
fun EntryProviderScope<NavKey>.accountEntries(navigator: Navigator, installUpdate: () -> Unit) {
    entry<AccountKey> {
        AccountScreen(
            onBack = { navigator.back() },
            onSettings = { navigator.goTo(SettingsKey) },
            onAbout = { navigator.goTo(AboutKey) },
        )
    }
    entry<SettingsKey> { SettingsRoute(navigator, installUpdate) }
    entry<AboutKey> {
        AboutScreen(
            version = koinInject<AppUpdates>().running,
            onBack = { navigator.back() },
            onSources = { navigator.goTo(SourcesKey) },
        )
    }
    entry<SourcesKey> { SourcesScreen(onBack = { navigator.back() }) }
}

/** الإعدادات with its ViewModel and navigation; [SettingsScreen] is the stateless part. */
@Composable
fun SettingsRoute(navigator: Navigator, installUpdate: () -> Unit, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.Back -> navigator.back()
            SettingsEffect.Install -> installUpdate()
        }
    }
    SettingsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** Koin module: [SettingsViewModel]. */
val accountModule: Module = module {
    viewModelOf(::SettingsViewModel)
}
