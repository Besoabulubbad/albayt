package app.albayt.feature.study

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.StudyAyahKey
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One ayah studied, with its ViewModel and navigation; [AyahStudyScreen] is the stateless part. */
@Composable
fun AyahStudyRoute(key: StudyAyahKey, navigator: Navigator) {
    val viewModel: AyahStudyViewModel = koinViewModel { parametersOf(key) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AyahStudyEffect.Back -> navigator.back()
            is AyahStudyEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    AyahStudyScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
