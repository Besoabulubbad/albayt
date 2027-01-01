package app.albayt.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.designsystem.wallpaper.Wallpaper
import app.albayt.core.navigation.AboutKey
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.BlockedKey
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.navigation.HouseKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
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
import app.albayt.core.navigation.WallpaperKey
import app.albayt.core.navigation.WallpapersKey
import app.albayt.core.navigation.WhatWeKeepKey
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.VoiceLibrary
import app.albayt.core.ui.CollectEffects
import org.koin.compose.getKoin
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
    entry<HousePartsKey> { PartsRoute(navigator) }
    entry<HouseChosenKey> { key -> ChosenRoute(navigator, key.part) }
    entry<HouseSubjectsKey> { SubjectsRoute(navigator) }
    entry<HouseAirKey> { AirRoute(navigator) }
    // The request to become a reciter (ADR 0054): a member's own, and its answering by those who give the role.
    entry<RecitingRequestKey> { RecitingRequestRoute(navigator) }
    entry<HouseRequestsKey> { RequestsRoute(navigator) }
    entry<HouseRequestKey> { key -> RequestAnswerRoute(navigator, key.person) }
    entry<SettingsAppearanceKey> { AppearanceSettingsRoute(navigator) }
    entry<SettingsTextFormKey> { TextFormSettingsRoute(navigator) }
    entry<WallpapersKey> { key -> WallpapersRoute(navigator, key.ground) }
    entry<WallpaperKey>(metadata = PageMeta.wholeScreen) { key -> WallpaperRoute(navigator, key.id) }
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
    entry<BlockedKey> { BlockedRoute(navigator) }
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

/** «الخلفيات» with its ViewModel and navigation, opened at [ground]; [WallpapersScreen] is the stateless part. */
@Composable
fun WallpapersRoute(navigator: Navigator, ground: String?) {
    val viewModel: WallpapersViewModel = koinViewModel { parametersOf(ground) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { navigator.follow(it) }
    WallpapersScreen(state, viewModel::onIntent)
}

/** One wallpaper with its ViewModel, and the app's widgets on it where the phone has them; [WallpaperScreen]. */
@Composable
fun WallpaperRoute(navigator: Navigator, id: String) {
    // A wallpaper that is no longer among them (a page kept from another version) leaves the page.
    val wallpaper = remember(id) { Wallpaper.of(id) } ?: return LaunchedEffect(id) { navigator.back() }
    val viewModel: WallpaperViewModel = koinViewModel { parametersOf(wallpaper) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val widgets = getKoin().getOrNull<WidgetsOutside>()
    CollectEffects(viewModel.effects) { navigator.follow(it) }
    WallpaperScreen(
        state,
        viewModel::onIntent,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        onIt = { place -> widgets?.On(wallpaper, place) ?: Box(place) },
    )
}

private fun Navigator.follow(effect: WallpapersEffect) = when (effect) {
    WallpapersEffect.Back -> back()
    is WallpapersEffect.Open -> goTo(effect.key)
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

/** الإعدادات with its ViewModel and navigation; [SettingsScreen] is the stateless part. */
@Composable
fun SettingsRoute(navigator: Navigator, update: UpdateActions, viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The phone's own leave to notify, read again whenever the person comes back from its question or its settings.
    val notifications = rememberNotificationPermission()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.Back -> navigator.back()
            SettingsEffect.Install -> update.install()
            SettingsEffect.Download -> update.download()
            SettingsEffect.AskNotifyLeave ->
                update.askNotifyLeave { viewModel.onIntent(SettingsIntent.AllowUpdateNotices) }
            SettingsEffect.OpenNotifySettings -> notifications.request(orSettings = true)
            is SettingsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    SettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        reducedMotion = koinInject<MotionSettings>().reduceMotion,
        phoneNotifies = notifications.allowed,
        widgets = getKoin().getOrNull<WidgetsOutside>() != null,
    )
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
    val browser = LocalUriHandler.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WhatWeKeepEffect.Back -> navigator.back()
            is WhatWeKeepEffect.OpenPage -> try {
                browser.openUri(effect.address)
            } catch (_: IllegalArgumentException) {
                // What Compose throws where no app of the phone opens a page.
                viewModel.onIntent(WhatWeKeepIntent.PageUnopened)
            }
        }
    }
    WhatWeKeepScreen(state, viewModel::onIntent)
}

/** «المحجوبون» with its ViewModel and navigation; [BlockedScreen] is the stateless part. */
@Composable
fun BlockedRoute(navigator: Navigator, viewModel: BlockedViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BlockedEffect.Back -> navigator.back()
        }
    }
    BlockedScreen(state, viewModel::onIntent)
}

/**
 * Koin module: the ViewModels of حسابي, of «صورتك», of «إدارة البيت» and its pages, of الإعدادات, of its pages and of
 * «ما نحفظه عنك» and «المحجوبون».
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
    viewModelOf(::PartsViewModel)
    // The people of a part take the part's id (its key holds it).
    viewModel { (part: String) -> ChosenViewModel(part, get(), get()) }
    viewModelOf(::SubjectsViewModel)
    viewModelOf(::AirViewModel)
    viewModelOf(::RecitingRequestViewModel)
    viewModelOf(::RequestsViewModel)
    // One request takes whose it is (its key holds it).
    viewModel { (person: String) -> RequestAnswerViewModel(person, get(), get(), get()) }
    viewModelOf(::SettingsViewModel)
    viewModelOf(::AppearanceSettingsViewModel)
    viewModelOf(::TextFormSettingsViewModel)
    viewModelOf(::MoonSettingsViewModel)
    viewModel { (ground: String?) -> WallpapersViewModel(ground, get(), get(), getOrNull()) }
    viewModel { (wallpaper: Wallpaper) -> WallpaperViewModel(wallpaper, get(), get(), getOrNull()) }
    viewModelOf(::AccountNewsViewModel)
    viewModelOf(::WhatWeKeepViewModel)
    viewModelOf(::BlockedViewModel)
}
