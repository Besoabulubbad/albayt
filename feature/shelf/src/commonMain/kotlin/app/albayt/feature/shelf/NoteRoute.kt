package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.model.NotePlace
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * A note's page with its ViewModel and navigation; [NoteScreen] is the stateless part. When the app leaves the
 * front, what is typed is kept at once: a phone may end an app it no longer shows.
 */
@Composable
fun NoteRoute(place: NotePlace, navigator: Navigator) {
    val viewModel: NoteViewModel = koinViewModel { parametersOf(place) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            NoteEffect.Back -> navigator.back()
        }
    }
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.onIntent(NoteIntent.Left) }
    }
    NoteScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
