package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonRemindersKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.PageMeta
import app.albayt.core.navigation.SettingsMoonKey
import app.albayt.core.platform.LocationPermission
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.rememberLocationPermissionRequester
import app.albayt.core.ui.CollectEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Duration.Companion.minutes

/** The Moon page, tonight, and the pages its doors open. */
fun EntryProviderScope<NavKey>.moonEntries(navigator: Navigator) {
    // Tonight's page reaches the top of the screen, so that its moon is whole while the page fades in or out.
    entry<MoonKey>(metadata = PageMeta.nightReachingTop) { MoonRoute(navigator) }
    entry<MoonMonthKey>(metadata = PageMeta.night) { MoonMonthRoute(navigator) }
    entry<MoonCrescentKey>(metadata = PageMeta.night) { MoonCrescentRoute(navigator) }
    entry<MoonMomentsKey>(metadata = PageMeta.night) { MoonMomentsRoute(navigator) }
    entry<MoonSunKey>(metadata = PageMeta.night) { MoonSunRoute(navigator) }
    entry<MoonWhyKey>(metadata = PageMeta.night) { MoonWhyRoute(navigator) }
    entry<MoonNowKey>(metadata = PageMeta.night) { MoonNowRoute(navigator) }
    entry<MoonRemindersKey>(metadata = PageMeta.nightReachingTop) { MoonRoute(navigator, reminders = true) }
}

/** The Moon page with its ViewModel and navigation; [MoonScreen] is the stateless part. */
@Composable
fun MoonRoute(navigator: Navigator, reminders: Boolean = false, viewModel: MoonViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val remind = rememberReminderLeave()
    val reducedMotion = koinInject<MotionSettings>().reduceMotion
    // Opened from the Moon's page of settings: the sheet of the reminders is open over the page, once.
    LaunchedEffect(reminders) { if (reminders) viewModel.onIntent(MoonIntent.OpenReminders) }
    val leave = rememberLocationPermissionRequester { answer ->
        // "Not asked" is no answer: the phone says it when nothing was decided.
        if (answer != LocationPermission.NotAsked) {
            viewModel.onIntent(MoonIntent.LocationAnswered(answer == LocationPermission.Granted))
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonEffect.Back -> navigator.back()
            is MoonEffect.Open -> navigator.goTo(effect.key)
            MoonEffect.AskLocation -> leave.request()
        }
    }
    // Everything is read when the page comes on screen. The moon moves, so what is said of this moment is read
    // again every minute for as long as the page stays.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(MoonIntent.Shown)
        val watch = scope.launch {
            while (true) {
                delay(AGAIN)
                viewModel.onIntent(MoonIntent.Tick)
            }
        }
        onPauseOrDispose { watch.cancel() }
    }
    MoonScreen(
        state = state,
        onIntent = { intent ->
            // Turning a reminder on asks for leave to notify first, where the app does not have it.
            if (intent is MoonIntent.Remind && intent.on) {
                remind.turnOn { viewModel.onIntent(intent) }
            } else {
                viewModel.onIntent(intent)
            }
        },
        reducedMotion = reducedMotion,
        leave = remind.leave,
    )
    ReminderLeaveSheet(remind, reducedMotion)
}

/** The month night by night with its ViewModel and navigation; [MoonMonthScreen] is the stateless part. */
@Composable
fun MoonMonthRoute(navigator: Navigator, viewModel: MoonMonthViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonMonthEffect.Back -> navigator.back()
            MoonMonthEffect.OpenSettings -> navigator.goTo(SettingsMoonKey)
        }
    }
    MoonMonthScreen(state, viewModel::onIntent)
}

/** The next crescent with its ViewModel and navigation; [MoonCrescentScreen] is the stateless part. */
@Composable
fun MoonCrescentRoute(navigator: Navigator, viewModel: MoonCrescentViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    val remind = rememberReminderLeave()
    MoonCrescentScreen(state, { intent ->
        if (intent is MoonCrescentIntent.Remind && intent.on) {
            remind.turnOn { viewModel.onIntent(intent) }
        } else {
            viewModel.onIntent(intent)
        }
    })
    ReminderLeaveSheet(remind, koinInject<MotionSettings>().reduceMotion)
}

/** The notable moments with their ViewModel and navigation; [MoonMomentsScreen] is the stateless part. */
@Composable
fun MoonMomentsRoute(navigator: Navigator, viewModel: MoonMomentsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    val remind = rememberReminderLeave()
    MoonMomentsScreen(state, { intent ->
        if (intent is MoonMomentsIntent.Bell && intent.on) {
            remind.turnOn { viewModel.onIntent(intent) }
        } else {
            viewModel.onIntent(intent)
        }
    })
    ReminderLeaveSheet(remind, koinInject<MotionSettings>().reduceMotion)
}

/** The moon with the sun, with its ViewModel and navigation; [MoonSunScreen] is the stateless part. */
@Composable
fun MoonSunRoute(navigator: Navigator, viewModel: MoonSunViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonSunScreen(state, viewModel::onIntent)
}

/** Why the moon changes, with its ViewModel and navigation; [MoonWhyScreen] is the stateless part. */
@Composable
fun MoonWhyRoute(navigator: Navigator, viewModel: MoonWhyViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonWhyScreen(state, viewModel::onIntent)
}

/** Where the moon is now, with its ViewModel and navigation; [MoonNowScreen] is the stateless part. */
@Composable
fun MoonNowRoute(navigator: Navigator, viewModel: MoonNowViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    // The moon moves: its place is read again every minute for as long as the page stays.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        val watch = scope.launch {
            while (true) {
                delay(AGAIN)
                viewModel.onIntent(MoonNowIntent.Tick)
            }
        }
        onPauseOrDispose { watch.cancel() }
    }
    MoonNowScreen(state, viewModel::onIntent)
}

/**
 * Keeps the phone's alarms in step with the moon's reminders for as long as the app is on screen
 * ([MoonReminderSync]). The app's shell holds it, so the reminders are worked out again each time the app opens,
 * whether or not a moon page is.
 */
@Composable
fun MoonReminderKeeper() {
    val sync = koinInject<MoonReminderSync>()
    LaunchedEffect(sync) { sync.keep() }
}

/** How long what the page says of this moment stands before it is read again. */
private val AGAIN = 1.minutes

/** Koin module: the moon pages' ViewModels. */
val moonModule: Module = module {
    viewModelOf(::MoonViewModel)
    viewModelOf(::MoonMonthViewModel)
    viewModelOf(::MoonCrescentViewModel)
    viewModelOf(::MoonMomentsViewModel)
    viewModelOf(::MoonSunViewModel)
    viewModelOf(::MoonWhyViewModel)
    viewModelOf(::MoonNowViewModel)
    factoryOf(::MoonReminding)
    singleOf(::MoonReminderSync)
}
