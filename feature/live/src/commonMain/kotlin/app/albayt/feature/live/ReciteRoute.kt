package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.rememberLocalNetworkPermission
import app.albayt.core.platform.rememberMicrophonePermission
import app.albayt.core.platform.rememberScreenIsMadeAgain
import app.albayt.core.ui.CollectEffects
import kotlinx.coroutines.flow.flowOf
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The reciter's page of the live with the id [live], with its ViewModel, the phone's leaves and navigation;
 * [ReciteScreen] is the stateless part.
 *
 * - **Back on air asks** (S7) and never ends or leaves by accident; anywhere else it is the way back.
 * - **The microphone's leave and the network's are asked for by a press,** each with its reason on the screen, in the
 *   check and before the live begins. A "no" is remembered while the page stands, and the same press then opens the
 *   phone's settings.
 * - **Three moments are felt** in the hand, one short time each: that he is heard, that nobody hears him, and that a
 *   moderator nudged him.
 * - **The screen stays lit while he is on air** and this page is in front: he reads from it.
 */
@Composable
fun ReciteRoute(
    navigator: Navigator,
    live: String,
    viewModel: ReciteViewModel = koinViewModel(key = "recite-$live") { parametersOf(live) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ReciteEffect.Back -> navigator.back()
            is ReciteEffect.Felt -> haptics.performHapticFeedback(effect.feel)
        }
    }
    // Measured only while the page is on screen, and read only where it is drawn.
    val loudness = viewModel.loudness.collectAsStateWithLifecycle(0f)
    var refused by rememberSaveable { mutableStateOf(false) }
    var networkRefused by rememberSaveable { mutableStateOf(false) }
    val heardAgain = { allowed: Boolean -> if (allowed) viewModel.onIntent(ReciteIntent.TryToBeHeard) }
    val microphone = rememberMicrophonePermission { allowed ->
        refused = !allowed
        heardAgain(allowed)
    }
    val network = rememberLocalNetworkPermission { allowed ->
        networkRefused = !allowed
        heardAgain(allowed)
    }
    // The phone's microphone is open while this is collected: only for a check that is in front, and not once he has
    // pressed «ابدأ البث», when it is the live's to open.
    val checks = microphone.allowed && (state.page as? RecitePage.Check)?.beginning == false
    val before = remember(viewModel, checks) { if (checks) viewModel.microphoneBefore else flowOf(null) }
        .collectAsStateWithLifecycle(null, minActiveState = Lifecycle.State.RESUMED)
    val heard = viewModel.heard.collectAsStateWithLifecycle(VoicesHeard())
    // Who speaks changes seldom and makes the room again; how loud they are is read where it is drawn.
    val speaking by remember { derivedStateOf { heard.value.speaking } }
    val onAir = state.live != null
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        // An open sheet has its own way back.
        isBackEnabled = onAir && state.sheet == null && !state.chatSheet && state.chat.menu == null &&
            state.mushaf.pressed == null,
        onBackCompleted = { viewModel.onIntent(ReciteIntent.Back) },
    )
    if (onAir) KeepScreenLit(koinInject<ScreenAwake>())
    val isMadeAgain = rememberScreenIsMadeAgain()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(ReciteIntent.InFront)
        onPauseOrDispose { if (!isMadeAgain()) viewModel.onIntent(ReciteIntent.Hidden) }
    }
    ReciteScreen(
        state = state,
        leaves = PhoneLeaves(leave(microphone.allowed, refused), leave(network.allowed, networkRefused)),
        phone = remember(microphone, network) {
            PhoneAsks(
                microphone = { microphone.request(orSettings = refused) },
                localNetwork = { network.request(orSettings = networkRefused) },
            )
        },
        onIntent = viewModel::onIntent,
        level = { loudness.value },
        before = { before.value },
        voices = remember(speaking) { RoomVoices(speaking) { heard.value.levels[it] ?: 0f } },
    )
}

/** How each moment that is felt in the hand feels. */
private val ReciteEffect.Felt.feel: HapticFeedbackType
    get() = when (this) {
        ReciteEffect.HeardNow -> HapticFeedbackType.Confirm
        ReciteEffect.Unheard -> HapticFeedbackType.Reject
        ReciteEffect.Nudged -> HapticFeedbackType.LongPress
    }

private fun leave(allowed: Boolean, refused: Boolean): PhoneLeave = when {
    allowed -> PhoneLeave.Allowed
    refused -> PhoneLeave.Refused
    else -> PhoneLeave.NotAsked
}

/** Holds the phone's screen on while this page is the one in front, and lets it go the moment it is not. */
@Composable
internal fun KeepScreenLit(awake: ScreenAwake) {
    LifecycleResumeEffect(awake) {
        awake.keep(true)
        onPauseOrDispose { awake.keep(false) }
    }
}
