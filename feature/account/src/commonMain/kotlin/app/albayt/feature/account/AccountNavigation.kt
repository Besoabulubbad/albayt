package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** حسابي and its pages. [update] is the shell's way to fetch and to install an update. */
fun EntryProviderScope<NavKey>.accountEntries(navigator: Navigator, update: UpdateActions) {
    entry<AccountKey> {
        AccountScreen(
            onBack = { navigator.back() },
            onSettings = { navigator.goTo(SettingsKey) },
            onAbout = { navigator.goTo(AboutKey) },
        )
    }
    entry<SettingsKey> { SettingsRoute(navigator, update) }
    entry<AboutKey> {
        AboutScreen(
            version = koinInject<AppUpdates>().running,
            onBack = { navigator.back() },
            onSources = { navigator.goTo(SourcesKey) },
            onWhatWeKeep = { navigator.goTo(WhatWeKeepKey) },
        )
    }
    entry<WhatWeKeepKey> { WhatWeKeepRoute(navigator) }
    entry<SourcesKey> { SourcesScreen(onBack = { navigator.back() }) }
}

/** الإعدادات with its ViewModel and navigation; [SettingsScreen] is the stateless part. */
@Composable
fun SettingsRoute(navigator: Navigator, update: UpdateActions, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.Back -> navigator.back()
            SettingsEffect.Install -> update.install()
            SettingsEffect.Download -> update.download()
            SettingsEffect.OpenMoonReminders -> navigator.goTo(MoonRemindersKey)
            SettingsEffect.OpenWhatWeKeep -> navigator.goTo(WhatWeKeepKey)
        }
    }
    SettingsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «ما نحفظه عنك» with its ViewModel and navigation; [WhatWeKeepScreen] is the stateless part. */
@Composable
fun WhatWeKeepRoute(navigator: Navigator, viewModel: WhatWeKeepViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WhatWeKeepEffect.Back -> navigator.back()
        }
    }
    WhatWeKeepScreen(state, viewModel::onIntent)
}

/** Koin module: [SettingsViewModel] and [WhatWeKeepViewModel]. */
val accountModule: Module = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::WhatWeKeepViewModel)
}
