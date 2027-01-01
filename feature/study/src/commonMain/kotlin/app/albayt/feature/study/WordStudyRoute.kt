package app.albayt.feature.study

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One word studied, with its ViewModel and navigation; [WordStudyScreen] is the stateless part. */
@Composable
fun WordStudyRoute(word: String, navigator: Navigator) {
    val viewModel: WordStudyViewModel = koinViewModel { parametersOf(word) }
    val motion = koinInject<MotionSettings>()
    val list = rememberLazyListState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            WordStudyEffect.Back -> navigator.back()
            is WordStudyEffect.Navigate -> navigator.goTo(effect.key)
            is WordStudyEffect.GoTo -> list.scrollToItem(effect.index)
        }
    }
    WordStudyScreen(state = state, onIntent = viewModel::onIntent, list = list, reducedMotion = motion.reduceMotion)
}
