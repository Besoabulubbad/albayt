package app.albayt.feature.study

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.StudyWalkKey
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A word's places one at a time, with the ViewModel and navigation; [WalkScreen] is the stateless part. */
@Composable
fun WalkRoute(key: StudyWalkKey, navigator: Navigator) {
    val viewModel: WalkViewModel = koinViewModel { parametersOf(key) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WalkEffect.Back -> navigator.back()
            is WalkEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    WalkScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
