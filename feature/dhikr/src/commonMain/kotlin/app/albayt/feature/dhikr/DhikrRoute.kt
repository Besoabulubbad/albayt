package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.MushafKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.RadioKey
import app.albayt.core.ui.CollectEffects
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The ذِكر page with its ViewModel and navigation; [DhikrScreen] is the stateless part. */
@Composable
fun DhikrRoute(navigator: Navigator, viewModel: DhikrViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            DhikrEffect.Back -> navigator.back()
            DhikrEffect.OpenRadio -> navigator.goTo(RadioKey)
        }
    }
    DhikrScreen(state = state, onIntent = viewModel::onIntent)
}

/**
 * «إذاعة القرآن» with its ViewModel and navigation; [RadioScreen] is the stateless part. With [settingsOpen] the page
 * arrives with «إعدادات الإذاعة» open over it, as الإعدادات opens it: once, when the page is first shown, and not
 * again when the person comes back to it from the Mushaf.
 */
@Composable
fun RadioRoute(
    navigator: Navigator,
    settingsOpen: Boolean = false,
    viewModel: RadioViewModel = koinViewModel { parametersOf(settingsOpen) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RadioEffect.Back -> navigator.back()
            // The Mushaf opens at the ayah on air, over this page: Back from it returns here.
            is RadioEffect.OpenMushaf -> navigator.goTo(MushafKey(verseKey = effect.verseKey))
        }
    }
    RadioScreen(state = state, onIntent = viewModel::onIntent)
}
