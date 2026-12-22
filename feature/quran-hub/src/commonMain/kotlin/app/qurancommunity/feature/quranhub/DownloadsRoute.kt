package app.qurancommunity.feature.quranhub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.qurancommunity.core.navigation.Navigator
import app.qurancommunity.core.platform.MotionSettings
import app.qurancommunity.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** «التنزيلات» with its ViewModel and navigation; [DownloadsScreen] is the stateless part. */
@Composable
fun DownloadsRoute(navigator: Navigator, viewModel: DownloadsViewModel = koinViewModel()) {
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DownloadsEffect.Back -> navigator.back()
        }
    }
    DownloadsScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
