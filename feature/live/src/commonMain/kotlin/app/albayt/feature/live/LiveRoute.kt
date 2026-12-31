package app.albayt.feature.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import app.albayt.core.domain.PlaceWords
import app.albayt.core.domain.SoundState
import app.albayt.core.navigation.LiveKey
import app.albayt.core.navigation.LiveScheduleKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.SignInKey
import app.albayt.core.platform.PhonePermission
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.platform.rememberLocalNetworkPermission
import app.albayt.core.platform.rememberMicrophonePermission
import app.albayt.core.platform.rememberNotificationPermission
import app.albayt.core.platform.rememberScreenIsMadeAgain
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.wordsOfAPlace
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The listener's page of the live with the id [live], with its ViewModel and navigation; [LiveScreen] is the
 * stateless part. The live goes on beside the app when the page is closed, by its arrow or by the phone's own way back,
 * which both ask a person on the stage first.
 *
 * Three of the phone's questions are asked from here: devices on its network, after the sheet that says why;
 * notifications, once, when the live is first heard, for the notice that stands while it is heard with the screen
 * off; and the microphone, for a person who was let onto the stage and after their own sheet (X2). The live is heard
 * whatever is answered to the last two.
 *
 * **The screen stays lit while there is a recitation to follow,** and while this person's microphone is open
 * ([LiveUiState.isFollowed]), and this page is in front, as the reader's and the reciter's do. The phone's own button
 * turns it off all the same, and the sound goes on.
 *
 * **The page tells its ViewModel when it is no longer in front,** which closes an open microphone. A phone turned on
 * its side is not left by its person: Android makes the screen again, and the microphone stays.
 */
@Composable
fun LiveRoute(
    navigator: Navigator,
    live: String,
    viewModel: LiveViewModel = pageOf(live),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val network = rememberLocalNetworkPermission { allowed -> viewModel.onIntent(LiveIntent.NetworkAnswered(allowed)) }
    val microphone = rememberMicrophone { viewModel.onIntent(LiveIntent.MicrophoneIs(it)) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            LiveEffect.Back -> navigator.back()
            // The page of every live takes this page's place: Back from it returns to ذِكر, not to a live that is over.
            LiveEffect.OpenSchedule -> navigator.goToReplacing(LiveScheduleKey) { it is LiveKey }
            is LiveEffect.AskNetwork -> network.request(effect.orSettings)
            is LiveEffect.AskMicrophone -> microphone.request(effect.orSettings)
            LiveEffect.SignIn -> navigator.goTo(SignInKey)
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        // An open sheet has its own way back.
        isBackEnabled = state.sitsHere && !state.isCovered,
        onBackCompleted = { viewModel.onIntent(LiveIntent.Back) },
    )
    val isMadeAgain = rememberScreenIsMadeAgain()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(LiveIntent.Shown)
        onPauseOrDispose { if (!isMadeAgain()) viewModel.onIntent(LiveIntent.Hidden) }
    }
    AskToNotify(heard = state.sound is SoundState.On)
    // Followed with the eye, or spoken into: the screen does not dim under a person who touches nothing.
    if (state.isFollowed) KeepScreenLit(koinInject<ScreenAwake>())
    // Collected while the page is on screen and no longer, and read by what draws it: a voice composes nothing here.
    val heard = viewModel.heard.collectAsStateWithLifecycle(VoicesHeard())
    LiveScreen(state = state, onIntent = viewModel::onIntent, heard = heard)
}

/** The page of [live], given the app's words for a place: a moderator names an ayah by them as the search does. */
@Composable
private fun pageOf(live: String): LiveViewModel {
    val words = wordsOfAPlace(::PlaceWords)
    return koinViewModel(key = live) { parametersOf(live, words) }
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

/**
 * The leave to use the phone's microphone: [onLeave] is told how it stands, now and whenever it changes. What the
 * person last answered is remembered while the page stands, since only after a "no" does the phone say whether it would
 * ask once more.
 */
@Composable
private fun rememberMicrophone(onLeave: (MicrophoneLeave) -> Unit): PhonePermission {
    var answered by rememberSaveable { mutableStateOf(MicrophoneLeave.NotAsked) }
    val held = remember { Held() }
    val permission = rememberMicrophonePermission { allowed ->
        answered = when {
            allowed -> MicrophoneLeave.Allowed
            held.permission?.asksAgain == true -> MicrophoneLeave.RefusedOnce
            else -> MicrophoneLeave.RefusedForGood
        }
    }
    SideEffect { held.permission = permission }
    val leave = when {
        permission.allowed -> MicrophoneLeave.Allowed
        answered == MicrophoneLeave.Allowed -> MicrophoneLeave.NotAsked
        else -> answered
    }
    LaunchedEffect(leave) { onLeave(leave) }
    return permission
}

/** The leave itself, for the answer that is told before it is handed back. It draws nothing. */
private class Held {
    var permission: PhonePermission? = null
}
