package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.ShareSheet
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** One collection with its ViewModel and navigation; [CollectionScreen] is the stateless part. */
@Composable
fun CollectionRoute(id: String, navigator: Navigator) {
    val viewModel: CollectionViewModel = koinViewModel { parametersOf(id) }
    val motion = koinInject<MotionSettings>()
    val share = koinInject<ShareSheet>()
    val labels = studyLabels()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            CollectionEffect.Back -> navigator.back()
            is CollectionEffect.Navigate -> navigator.goTo(effect.key)
            is CollectionEffect.Export -> share.shareText(studyText(effect.study, effect.findings, labels))
        }
    }
    CollectionScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
