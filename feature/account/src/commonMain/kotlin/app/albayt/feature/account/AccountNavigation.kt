package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PictureKey
import app.albayt.core.navigation.RecitingRequestKey
import app.albayt.core.navigation.RulesKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SettingsAppearanceKey
import app.albayt.core.navigation.SettingsKey
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.navigation.SettingsTextFormKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.navigation.SourcesKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.VoiceLibrary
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
    // «إدارة البيت» (O2 to O5): reached from the row on top of الإعدادات, which only an owner and a «مشرف أول» have.
    entry<HouseKey> { HouseRoute(navigator) }
    entry<HouseAccountsKey> { AccountsRoute(navigator) }
    entry<HousePersonKey> { key -> PersonRoute(navigator, key.number) }
    entry<HouseRecordKey> { RecordRoute(navigator) }
    // The request to become a reciter (ADR 0054): a member's own, and its answering by those who give the role.
    entry<RecitingRequestKey> { RecitingRequestRoute(navigator) }
    entry<HouseRequestsKey> { RequestsRoute(navigator) }
    entry<HouseRequestKey> { key -> RequestAnswerRoute(navigator, key.person) }
    entry<SettingsAppearanceKey> { AppearanceSettingsRoute(navigator) }
    entry<SettingsTextFormKey> { TextFormSettingsRoute(navigator) }
    entry<SettingsMoonKey> { MoonSettingsRoute(navigator) }
    entry<SettingsAccountNewsKey> { AccountNewsRoute(navigator) }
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
    // A build that holds the voice library names it; every other build says nothing of it.
    entry<SourcesKey> {
        SourcesScreen(onBack = { navigator.back() }, voiceLibrary = koinInject<VoiceLibrary>().held)
    }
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

/** «إدارة البيت» with its ViewModel and navigation; [HouseScreen] is the stateless part. */
@Composable
fun HouseRoute(navigator: Navigator, viewModel: HouseViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            HouseEffect.Back -> navigator.back()
            is HouseEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from one of its rows.
    LaunchedEffect(viewModel) { viewModel.onIntent(HouseIntent.Shown) }
    HouseScreen(state, viewModel::onIntent)
}

/** The accounts with their ViewModel and navigation; [AccountsScreen] is the stateless part. */
@Composable
fun AccountsRoute(navigator: Navigator, viewModel: AccountsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AccountsEffect.Back -> navigator.back()
            is AccountsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from a person's page.
    LaunchedEffect(viewModel) { viewModel.onIntent(AccountsIntent.Shown) }
    AccountsScreen(state, viewModel::onIntent)
}

/** «حساب», the page of the account whose number is [number]; [PersonScreen] is the stateless part. */
@Composable
fun PersonRoute(
    navigator: Navigator,
    number: String,
    viewModel: PersonViewModel = koinViewModel { parametersOf(number) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PersonEffect.Back -> navigator.back()
        }
    }
    PersonScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «سجل التغييرات» with its ViewModel and navigation; [RecordScreen] is the stateless part. */
@Composable
fun RecordRoute(navigator: Navigator, viewModel: RecordViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RecordEffect.Back -> navigator.back()
        }
    }
    RecordScreen(state, viewModel::onIntent)
}

/** «طلبك أن تتلو» with its ViewModel and navigation; [RecitingRequestScreen] is the stateless part. */
@Composable
fun RecitingRequestRoute(navigator: Navigator, viewModel: RecitingRequestViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reducedMotion = koinInject<MotionSettings>().reduceMotion
    val leave = rememberNoticeLeave()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RecitingRequestEffect.Back -> navigator.back()
            // An answer will come to what was sent: the phone's leave to say so is asked for, once.
            RecitingRequestEffect.Sent -> leave.sent()
        }
    }
    // Each time the page comes to the front, whether or not this phone is told of an answer or a message.
    LaunchedEffect(viewModel) { viewModel.onIntent(RecitingRequestIntent.Shown) }
    RecitingRequestScreen(state, viewModel::onIntent, reducedMotion = reducedMotion)
    NoticeLeaveSheet(leave.asking, leave::allow, leave::later, reducedMotion)
}

/** «طلبات التلاوة» with its ViewModel and navigation; [RequestsScreen] is the stateless part. */
@Composable
fun RequestsRoute(navigator: Navigator, viewModel: RequestsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RequestsEffect.Back -> navigator.back()
            is RequestsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from a request.
    LaunchedEffect(viewModel) { viewModel.onIntent(RequestsIntent.Shown) }
    RequestsScreen(state, viewModel::onIntent)
}

/** One request, for one who answers it; [RequestAnswerScreen] is the stateless part. */
@Composable
fun RequestAnswerRoute(
    navigator: Navigator,
    person: String,
    viewModel: RequestAnswerViewModel = koinViewModel { parametersOf(person) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RequestAnswerEffect.Back -> navigator.back()
        }
    }
    LaunchedEffect(viewModel) { viewModel.onIntent(RequestAnswerIntent.Shown) }
    RequestAnswerScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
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

/**
 * «أخبار حسابك» with its ViewModel and navigation; [AccountNewsScreen] is the stateless part. «اسمح» asks the phone
 * for its leave to notify, or opens its settings where the phone asks no more; the answer is then read by the seam.
 */
@Composable
fun AccountNewsRoute(navigator: Navigator, viewModel: AccountNewsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AccountNewsEffect.Back -> navigator.back()
            AccountNewsEffect.AskLeave -> notifications.request(orSettings = true)
        }
    }
    // The phone's answer, and the way back from its settings: the leave is read again.
    val allowed = notifications.allowed
    LaunchedEffect(viewModel, allowed) { viewModel.onIntent(AccountNewsIntent.LeaveAnswered) }
    AccountNewsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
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

/**
 * Koin module: the ViewModels of حسابي, of «صورتك», of «إدارة البيت» and its pages, of الإعدادات, of its pages and of
 * «ما نحفظه عنك».
 */
val accountModule: Module = module {
    // حسابي takes whether the sheet «الدخول» is open over it as it opens (its key says so).
    viewModel { (signIn: Boolean) -> AccountViewModel(signIn, get(), get(), get(), get()) }
    viewModelOf(::PictureViewModel)
    viewModelOf(::HouseViewModel)
    viewModelOf(::AccountsViewModel)
    // A person's page takes the number of the account it is opened for (its key holds it).
    viewModel { (number: String) -> PersonViewModel(number, get(), get()) }
    viewModelOf(::RecordViewModel)
    viewModelOf(::RecitingRequestViewModel)
    viewModelOf(::RequestsViewModel)
    // One request takes whose it is (its key holds it).
    viewModel { (person: String) -> RequestAnswerViewModel(person, get(), get(), get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::AppearanceSettingsViewModel)
    viewModelOf(::TextFormSettingsViewModel)
    viewModelOf(::MoonSettingsViewModel)
    viewModelOf(::AccountNewsViewModel)
    viewModelOf(::WhatWeKeepViewModel)
}
