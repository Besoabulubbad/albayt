package app.albayt.feature.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * قُرآن's index with its ViewModel and navigation; [QuranIndexScreen] is the stateless part. [shelf] is the list of
 * «المرجعيات», the third tab, which the app's shell hands in ([IndexShelf]). [opensAt] is the tab it opens at.
 */
@Composable
fun QuranIndexRoute(
    navigator: Navigator,
    shelf: @Composable () -> IndexShelf,
    opensAt: IndexTab = IndexTab.Surahs,
    viewModel: QuranIndexViewModel = koinViewModel { parametersOf(opensAt) },
) {
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            QuranIndexEffect.Back -> navigator.back()
            is QuranIndexEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    QuranIndexScreen(
        state = state,
        onIntent = viewModel::onIntent,
        reducedMotion = motion.reduceMotion,
        shelf = shelf,
    )
}
