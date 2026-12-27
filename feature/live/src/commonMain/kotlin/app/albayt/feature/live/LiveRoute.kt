package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.rememberLocalNetworkPermission
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The listener's page of the live with the id [live], with its ViewModel and navigation; [LiveScreen] is the
 * stateless part. Closing the page, by its arrow or by the phone's own way back, leaves the live.
 *
 * Two of the phone's questions are asked from here: devices on its network, after the sheet that says why; and
 * notifications, once, when the live is first heard, for the notice that stands while it is heard with the screen
 * off. The live is heard whatever is answered to the second.
 *
 * **The screen stays lit while there is a recitation to follow** ([LiveUiState.isFollowed]) and this page is in
 * front, as the reader's and the reciter's do. The phone's own button turns it off all the same, and the sound goes
 * on.
 */
@Composable
fun LiveRoute(
    navigator: Navigator,
    live: String,
    viewModel: LiveViewModel = koinViewModel(key = live) { parametersOf(live) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val network = rememberLocalNetworkPermission { allowed -> viewModel.onIntent(LiveIntent.NetworkAnswered(allowed)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LiveEffect.Back -> navigator.back()
            // The page of every live takes this page's place: Back from it returns to ذِكر, not to a live that is over.
            LiveEffect.OpenSchedule -> navigator.goToReplacing(LiveScheduleKey) { it is LiveKey }
            is LiveEffect.AskNetwork -> network.request(effect.orSettings)
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(LiveIntent.Shown)
        onPauseOrDispose { }
    }
    AskToNotify(heard = state.sound is SoundState.On)
    // The verses are followed with the eye: the screen does not dim under a person who touches nothing.
    if (state.isFollowed) KeepScreenLit(koinInject<ScreenAwake>())
    // Collected while the page is on screen and no longer, and read by what draws it: a voice composes nothing here.
    val heard = viewModel.heard.collectAsStateWithLifecycle(VoicesHeard())
    LiveScreen(state = state, onIntent = viewModel::onIntent, heard = heard)
}

/** The phone's question about notifications, once for a page: when the live is first [heard], if they are off. */
@Composable
private fun AskToNotify(heard: Boolean) {
    val notifications = rememberNotificationPermission()
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(heard) {
        if (!heard || asked) return@LaunchedEffect
        asked = true
        if (!notifications.allowed) notifications.request()
    }
}
