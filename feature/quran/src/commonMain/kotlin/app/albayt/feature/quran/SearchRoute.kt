package app.albayt.feature.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.domain.PlaceWords
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.SearchDoor
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.wordsOfAPlace
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Search with its ViewModel and navigation; [SearchScreen] is the stateless part. [from] is the door it was opened
 * through, for the count of searches; null when the key names none.
 */
@Composable
fun SearchRoute(query: String?, navigator: Navigator, from: SearchDoor? = null) {
    val words = wordsOfAPlace(::PlaceWords)
    val viewModel: SearchViewModel = koinViewModel { parametersOf(query, from, words) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SearchEffect.Navigate -> navigator.goTo(effect.key)
            SearchEffect.Back -> navigator.back()
        }
    }
    SearchScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}
