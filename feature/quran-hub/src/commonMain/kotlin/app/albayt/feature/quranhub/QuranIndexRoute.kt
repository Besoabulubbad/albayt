package app.albayt.feature.quranhub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.ui.CollectEffects
import org.koin.compose.viewmodel.koinViewModel

/** القرآن's index with its ViewModel and navigation; [QuranIndexScreen] is the stateless part. */
@Composable
fun QuranIndexRoute(navigator: Navigator, viewModel: QuranIndexViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            QuranIndexEffect.Back -> navigator.back()
            is QuranIndexEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    QuranIndexScreen(state = state, onIntent = viewModel::onIntent)
}
