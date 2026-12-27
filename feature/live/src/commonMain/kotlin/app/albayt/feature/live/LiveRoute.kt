package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.ui.CollectEffects
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The listener's page of the live with the id [live], with its ViewModel and navigation; [LiveScreen] is the
 * stateless part. Closing the page, by its arrow or by the phone's own way back, leaves the live.
 */
@Composable
fun LiveRoute(
    navigator: Navigator,
    live: String,
    viewModel: LiveViewModel = koinViewModel(key = live) { parametersOf(live) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LiveEffect.Back -> navigator.back()
            // The page of every live takes this page's place: Back from it returns to ذِكر, not to a live that is over.
            LiveEffect.OpenSchedule -> navigator.goToReplacing(LiveScheduleKey) { it is LiveKey }
        }
    }
    LiveScreen(state = state, onIntent = viewModel::onIntent)
}
