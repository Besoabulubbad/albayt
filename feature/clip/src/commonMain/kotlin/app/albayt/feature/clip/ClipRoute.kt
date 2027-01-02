package app.albayt.feature.clip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.albayt.core.model.ClipRun
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.ScreenAwake
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A clip of [run], with the ViewModel and navigation; [ClipScreen] is the stateless part. */
@Composable
fun ClipRoute(run: ClipRun, navigator: Navigator) {
    val viewModel: ClipViewModel = koinViewModel { parametersOf(run) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ClipEffect.Back -> navigator.back()
        }
    }
    LifecycleStartEffect(viewModel) {
        viewModel.onIntent(ClipIntent.Front(here = true))
        onStopOrDispose { viewModel.onIntent(ClipIntent.Front(here = false)) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.making != null || state.film != null,
        onBackCompleted = { viewModel.onIntent(ClipIntent.Back) },
    )
    if (state.making?.problem == null && state.making != null) KeepScreenLit()
    ClipScreen(
        state = state,
        onIntent = viewModel::onIntent,
        positionMs = viewModel::positionMs,
        reducedMotion = motion.reduceMotion,
    )
}

/** A clip is made with the app in front: the screen does not go out under it. */
@Composable
private fun KeepScreenLit() {
    val awake = koinInject<ScreenAwake>()
    LifecycleResumeEffect(awake) {
        awake.keep(true)
        onPauseOrDispose { awake.keep(false) }
    }
}
