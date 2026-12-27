package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.rememberLocalNetworkPermission
import app.albayt.core.platform.rememberMicrophonePermission
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The reciter's page of the live with the id [live], with its ViewModel, the phone's leaves and navigation;
 * [ReciteScreen] is the stateless part.
 *
 * - **Back on air asks** (S7) and never ends or leaves by accident; anywhere else it is the way back.
 * - **The microphone's leave is asked for by a press,** with its reason on the screen. A "no" is remembered while
 *   the page stands, and the same press then opens the phone's settings.
 * - **The screen stays lit while he is on air** and this page is in front: he reads from it.
 */
@Composable
fun ReciteRoute(
    navigator: Navigator,
    live: String,
    viewModel: ReciteViewModel = koinViewModel(key = "recite-$live") { parametersOf(live) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ReciteEffect.Back -> navigator.back()
        }
    }
    var refused by rememberSaveable { mutableStateOf(false) }
    val heardAgain = { allowed: Boolean -> if (allowed) viewModel.onIntent(ReciteIntent.TryToBeHeard) }
    val microphone = rememberMicrophonePermission { allowed ->
        refused = !allowed
        heardAgain(allowed)
    }
    val network = rememberLocalNetworkPermission(heardAgain)
    val onAir = state.live != null
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = onAir && state.sheet == null && state.mushaf.pressed == null,
        onBackCompleted = { viewModel.onIntent(ReciteIntent.Back) },
    )
    if (onAir) KeepScreenLit(koinInject<ScreenAwake>())
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(ReciteIntent.InFront)
        onPauseOrDispose { }
    }
    ReciteScreen(
        state = state,
        microphone = when {
            microphone.allowed -> MicrophoneLeave.Allowed
            refused -> MicrophoneLeave.Refused
            else -> MicrophoneLeave.NotAsked
        },
        phone = remember(microphone, network) {
            PhoneAsks(
                microphone = { microphone.request(orSettings = refused) },
                localNetwork = { network.request(orSettings = true) },
            )
        },
        onIntent = viewModel::onIntent,
    )
}

/** Holds the phone's screen on while this page is the one in front, and lets it go the moment it is not. */
@Composable
internal fun KeepScreenLit(awake: ScreenAwake) {
    LifecycleResumeEffect(awake) {
        awake.keep(true)
        onPauseOrDispose { awake.keep(false) }
    }
}
