package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.DailyHizbsKey
import app.albayt.core.navigation.DailyTimesKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.rememberClockPicker
import app.albayt.core.platform.rememberExactAlarmLeave
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * «تلاوة اليوم» with its ViewModel and navigation; [DailyScreen] is the stateless part. [DailyTimesRoute] is the
 * same for «أوقات التلاوة», on a ViewModel of its own over the same kept reading.
 *
 * - The filled button opens the Mushaf at the place in the reading's mode.
 * - The phone's own questions and pages are opened here: the question about notifications (after the app's own
 *   sheet), the clock a time is chosen on, and the page where the alarm's sound is chosen.
 * - The day is read again each time the page comes back on screen.
 */
@Composable
fun DailyRoute(navigator: Navigator, viewModel: DailyViewModel = koinViewModel()) {
    DailyPage(navigator, viewModel, DailyIntent.Returned) { state, leaves ->
        DailyScreen(state, viewModel::onIntent, leaves = leaves)
    }
}

/** «أوقات التلاوة» with its ViewModel and navigation; [DailyTimesScreen] is the stateless part. */
@Composable
fun DailyTimesRoute(navigator: Navigator, viewModel: DailyViewModel = koinViewModel()) {
    DailyPage(navigator, viewModel, DailyIntent.Shown) { state, leaves ->
        DailyTimesScreen(state, viewModel::onIntent, leaves = leaves)
    }
}

/** «ابدأ من حزب آخر» with its ViewModel and navigation; [DailyHizbsScreen] is the stateless part. */
@Composable
fun DailyHizbsRoute(navigator: Navigator, viewModel: DailyViewModel = koinViewModel()) {
    DailyPage(navigator, viewModel, DailyIntent.Hizb.Shown) { state, _ ->
        DailyHizbsScreen(state, viewModel::onIntent)
    }
}

@Composable
private fun DailyPage(
    navigator: Navigator,
    viewModel: DailyViewModel,
    onShown: DailyIntent,
    page: @Composable (DailyUiState, DailyLeaves) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    val exact = rememberExactAlarmLeave()
    val alarms = koinInject<Alarms>()
    val clock = rememberClockPicker { minute -> viewModel.onIntent(DailyIntent.Time.At(minute)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DailyEffect.Back -> navigator.back()
            DailyEffect.OpenCity -> navigator.goTo(MoonKey)
            DailyEffect.OpenTimes -> navigator.goTo(DailyTimesKey)
            DailyEffect.OpenHizbs -> navigator.goTo(DailyHizbsKey)
            is DailyEffect.Read -> navigator.goTo(MushafKey(page = effect.page, daily = true))
            DailyEffect.AskToNotify -> notifications.request(orSettings = true)
            // A phone with no clock of its own: the time is the person's from here, and the sheet steps it.
            is DailyEffect.PickTime -> clock?.open?.invoke(effect.minute)
                ?: viewModel.onIntent(DailyIntent.Time.At(effect.minute))
            DailyEffect.ChooseSound -> alarms.chooseSound()
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(onShown)
        onPauseOrDispose { }
    }
    page(
        state,
        DailyLeaves(
            notifications = notifications.allowed,
            exact = exact.given,
            alarms = alarms.supported,
            clock = clock != null,
            allowExact = exact.open,
        ),
    )
}
