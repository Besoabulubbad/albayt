package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.MotionSettings
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module

/** حسابي and its pages. [update] is the shell's way to fetch and to install an update. */
fun EntryProviderScope<NavKey>.accountEntries(navigator: Navigator, update: UpdateActions) {
    entry<AccountKey> { AccountRoute(navigator, signIn = false) }
    // The same page under the sheet «الدخول» (A4), as the main page's «دخول» opens it.
    entry<SignInKey> { AccountRoute(navigator, signIn = true) }
    entry<PictureKey> { PictureRoute(navigator) }
    entry<RulesKey> { RulesScreen(onBack = { navigator.back() }) }
    entry<SettingsKey> { SettingsRoute(navigator, update) }
    entry<SettingsAppearanceKey> { AppearanceSettingsRoute(navigator) }
    entry<SettingsTextFormKey> { TextFormSettingsRoute(navigator) }
    entry<SettingsMoonKey> { MoonSettingsRoute(navigator) }
    entry<AboutKey> {
        // The rules speak of the live and of an account: a build with no service has neither, and no such row.
        val session by koinInject<Session>().state.collectAsStateWithLifecycle()
        val served = (session as? SessionState.SignedOut)?.offered?.isEmpty() != true
        AboutScreen(
            version = koinInject<AppUpdates>().running,
            onBack = { navigator.back() },
            onSources = { navigator.goTo(SourcesKey) },
            onWhatWeKeep = { navigator.goTo(WhatWeKeepKey) },
            onRules = if (served) ({ navigator.goTo(RulesKey) }) else null,
        )
    }
    entry<WhatWeKeepKey> { WhatWeKeepRoute(navigator) }
    entry<SourcesKey> { SourcesScreen(onBack = { navigator.back() }) }
}

/**
 * حسابي with its ViewModel and navigation; [AccountScreen] is the stateless part. With [signIn] the sheet «الدخول» is
 * open over it at once, in a build that has a way in.
 */
@Composable
fun AccountRoute(
    navigator: Navigator,
    signIn: Boolean,
    viewModel: AccountViewModel = koinViewModel { parametersOf(signIn) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    @Suppress("DEPRECATION") // LocalClipboard's ClipEntry differs per platform; this plain-text manager is common
    val clipboard = LocalClipboardManager.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AccountEffect.Back -> navigator.back()
            is AccountEffect.Open -> navigator.goTo(effect.key)
            is AccountEffect.Copy -> clipboard.setText(AnnotatedString(effect.text))
        }
    }
    AccountScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «صورتك» with its ViewModel and navigation; [PictureScreen] is the stateless part. */
@Composable
fun PictureRoute(navigator: Navigator, viewModel: PictureViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PictureEffect.Back -> navigator.back()
        }
    }
    PictureScreen(state, viewModel::onIntent)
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
            is SettingsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    SettingsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «المظهر» with its ViewModel and navigation; [AppearanceSettingsScreen] is the stateless part. */
@Composable
fun AppearanceSettingsRoute(navigator: Navigator, viewModel: AppearanceSettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { navigator.follow(it) }
    AppearanceSettingsScreen(state, viewModel::onIntent)
}

/**
 * «عرض الآيات وأسماء السور» with its ViewModel and navigation; [TextFormSettingsScreen] is the stateless part.
 * الإعدادات opens it, and so does the ⋮ menu of قُرآن's index.
 */
@Composable
fun TextFormSettingsRoute(navigator: Navigator, viewModel: TextFormSettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { navigator.follow(it) }
    TextFormSettingsScreen(state, viewModel::onIntent)
}

/**
 * «القمر» with its ViewModel and navigation; [MoonSettingsScreen] is the stateless part. الإعدادات opens it, and so
 * does the month's page of the Moon.
 */
@Composable
fun MoonSettingsRoute(navigator: Navigator, viewModel: MoonSettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { navigator.follow(it) }
    MoonSettingsScreen(state, viewModel::onIntent)
}

private fun Navigator.follow(effect: SettingsPageEffect) {
    when (effect) {
        SettingsPageEffect.Back -> back()
        SettingsPageEffect.OpenMoonReminders -> goTo(MoonRemindersKey)
    }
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

/** Koin module: the ViewModels of حسابي, of «صورتك», of الإعدادات, of its pages and of «ما نحفظه عنك». */
val accountModule: Module = module {
    // حسابي takes whether the sheet «الدخول» is open over it as it opens (its key says so).
    viewModel { (signIn: Boolean) -> AccountViewModel(signIn, get(), get(), get()) }
    viewModelOf(::PictureViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::AppearanceSettingsViewModel)
    viewModelOf(::TextFormSettingsViewModel)
    viewModelOf(::MoonSettingsViewModel)
    viewModelOf(::WhatWeKeepViewModel)
}
