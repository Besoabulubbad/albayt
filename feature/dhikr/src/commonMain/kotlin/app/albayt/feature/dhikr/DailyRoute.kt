package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.Alarms
import app.albayt.core.platform.rememberExactAlarmLeave
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * «تلاوة اليوم» with its ViewModel and navigation; [DailyScreen] is the stateless part.
 *
 * - The filled button opens the Mushaf at the place in the reading's mode. At the person's first «ابدأ» the phone
 *   is asked once whether the app may notify, since from then the recitations call.
 * - The day is read again each time the page comes back on screen.
 */
@Composable
fun DailyRoute(navigator: Navigator, viewModel: DailyViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = rememberNotificationPermission()
    val exact = rememberExactAlarmLeave()
    val alarms = koinInject<Alarms>()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DailyEffect.Back -> navigator.back()
            DailyEffect.OpenCity -> navigator.goTo(MoonKey)
            is DailyEffect.Read -> {
                if (effect.first && !notifications.allowed) notifications.request(orSettings = false)
                navigator.goTo(MushafKey(page = effect.page, daily = true))
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(DailyIntent.Shown)
        onPauseOrDispose { }
    }
    DailyScreen(
        state = state,
        onIntent = viewModel::onIntent,
        leaves = DailyLeaves(
            notifications = notifications.allowed,
            exact = exact.given,
            alarms = alarms.supported,
            allowNotifications = { notifications.request(orSettings = true) },
            allowExact = exact.open,
        ),
    )
}
