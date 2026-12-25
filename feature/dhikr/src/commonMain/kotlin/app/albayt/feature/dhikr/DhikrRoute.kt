package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.ui.CollectEffects
import org.koin.compose.viewmodel.koinViewModel

/** The ذِكر page with its ViewModel and navigation; [DhikrScreen] is the stateless part. */
@Composable
fun DhikrRoute(navigator: Navigator, viewModel: DhikrViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DhikrEffect.Back -> navigator.back()
        }
    }
    DhikrScreen(state = state, onIntent = viewModel::onIntent)
}
