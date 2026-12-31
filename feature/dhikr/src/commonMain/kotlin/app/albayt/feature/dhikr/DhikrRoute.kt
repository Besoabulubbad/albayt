package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.analytics.ScreenName
import app.albayt.core.navigation.DailyReadingKey
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LivePlanKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.navigation.ReciteKey
import app.albayt.core.navigation.SettingsAccountNewsKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.platform.NotificationPermission
import app.albayt.core.platform.rememberLocalNetworkPermission
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.realtime.Notices
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The ذِكر page with its ViewModels and navigation; [DhikrScreen] is the stateless part. The radio's card and the
 * live's part are two things over two sources, so each has its own ViewModel: the radio's is the player's, the
 * live's is the schedule's ([ScheduleViewModel]), and the card of the daily reading has the reading's
 * ([DailyViewModel]).
 */
@Composable
fun DhikrRoute(
    navigator: Navigator,
    viewModel: DhikrViewModel = koinViewModel(),
    lives: ScheduleViewModel = koinViewModel { parametersOf(ScreenName.Dhikr) },
    reading: DailyViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val live by lives.state.collectAsStateWithLifecycle()
    val daily by reading.state.collectAsStateWithLifecycle()
    // Back from the reading's page or from the Mushaf: the card reads the day again.
    LifecycleResumeEffect(reading) {
        reading.onIntent(DailyIntent.Shown)
        onPauseOrDispose { }
    }
    val notifications = rememberNotificationPermission()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DhikrEffect.Back -> navigator.back()
            DhikrEffect.OpenRadio -> navigator.goTo(RadioKey)
            DhikrEffect.OpenDaily -> {
                navigator.goTo(DailyReadingKey)
                // While a hizb is being read the card's press continues from its page (W2c): the Mushaf in the
                // reading's mode, over the reading's page, so Back from it is that page.
                daily.day?.takeIf { it.begun && it.read > 0 }?.let { day ->
                    navigator.goTo(MushafKey(page = day.page, daily = true))
                }
            }
        }
    }
    ScheduleEffects(lives, navigator, notifications)
    DhikrScreen(
        state = state,
        onIntent = viewModel::onIntent,
        live = live,
        onLive = lives::onIntent,
        mayNotify = notifications.allowed,
        daily = daily.day,
        nextDaily = daily.upcoming,
    )
}

/** «مواعيد البث» with its ViewModel and navigation; [ScheduleScreen] is the stateless part. */
@Composable
fun ScheduleRoute(
    navigator: Navigator,
    viewModel: ScheduleViewModel = koinViewModel { parametersOf(ScreenName.LiveSchedule) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    ScheduleEffects(viewModel, navigator, notifications)
    ScheduleScreen(state = state, onIntent = viewModel::onIntent, mayNotify = notifications.allowed)
}

/**
 * What the schedule's ViewModel asks of the page around it: the way back, the page of every live, and the phone's
 * own questions, about notifications and about the devices of its network, or its settings where the phone asks no
 * more. The schedule is asked again each time the page comes back on screen.
 */
@Composable
private fun ScheduleEffects(lives: ScheduleViewModel, navigator: Navigator, notifications: NotificationPermission) {
    val network = rememberLocalNetworkPermission { allowed -> lives.onIntent(ScheduleIntent.NetworkAnswered(allowed)) }
    CollectEffects(lives.effects) { effect ->
        when (effect) {
            ScheduleEffect.Back -> navigator.back()
            ScheduleEffect.OpenAll -> navigator.goTo(LiveScheduleKey)
            ScheduleEffect.AskLeave -> notifications.request(orSettings = true)
            ScheduleEffect.OpenSignIn -> navigator.goTo(SignInKey)
            ScheduleEffect.OpenNews -> navigator.goTo(SettingsAccountNewsKey)
            is ScheduleEffect.OpenPlan -> navigator.goTo(LivePlanKey(effect.live?.value))
            is ScheduleEffect.OpenLive -> navigator.goTo(LiveKey(effect.live.value))
            is ScheduleEffect.OpenRecite -> navigator.goTo(ReciteKey(effect.live.value))
            is ScheduleEffect.AskNetwork -> network.request(effect.orSettings)
        }
    }
    // Whenever the phone's answer about notifications changes, the seam reads the leave again: a phone that now
    // lets the app notify is given to the service, so that a reminder reaches it.
    val notices = koinInject<Notices>()
    val allowed = notifications.allowed
    LaunchedEffect(notices, allowed) { notices.leaveAnswered() }
    LifecycleResumeEffect(lives) {
        lives.onIntent(ScheduleIntent.Shown)
        onPauseOrDispose { }
    }
    // The page is left for another: the line over it, with what it offered to try again, does not wait there.
    DisposableEffect(lives) { onDispose { lives.onIntent(ScheduleIntent.SaidRead) } }
}

/**
 * «بث جديد» (S1) with its ViewModel and navigation; [LivePlanScreen] is the stateless part. With [live], the page of
 * a live the person set.
 */
@Composable
fun LivePlanRoute(
    navigator: Navigator,
    live: String? = null,
    viewModel: LivePlanViewModel = koinViewModel { parametersOf(live.orEmpty()) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LivePlanEffect.Back -> navigator.back()
            // The check takes the form's place: Back from it is ذِكر, where the live now stands on his line.
            is LivePlanEffect.OpenRecite ->
                navigator.goToReplacing(ReciteKey(effect.live.value)) { it is LivePlanKey }
        }
    }
    LivePlanScreen(state = state, onIntent = viewModel::onIntent)
}

/**
 * «إذاعة القرآن» with its ViewModel and navigation; [RadioScreen] is the stateless part. With [settingsOpen] the page
 * arrives with «إعدادات الإذاعة» open over it, as الإعدادات opens it: once, when the page is first shown, and not
 * again when the person comes back to it from the Mushaf.
 */
@Composable
fun RadioRoute(
    navigator: Navigator,
    settingsOpen: Boolean = false,
    viewModel: RadioViewModel = koinViewModel { parametersOf(settingsOpen) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RadioEffect.Back -> navigator.back()
            // The Mushaf opens at the ayah on air, over this page: Back from it returns here.
            is RadioEffect.OpenMushaf -> navigator.goTo(MushafKey(verseKey = effect.verseKey))
        }
    }
    RadioScreen(state = state, onIntent = viewModel::onIntent)
}
