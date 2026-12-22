package app.qurancommunity.feature.quranhub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.qurancommunity.core.domain.PlaceWords
import app.qurancommunity.core.navigation.Navigator
import app.qurancommunity.core.platform.MotionSettings
import app.qurancommunity.core.ui.CollectEffects
import app.qurancommunity.feature.quranhub.resources.Res
import app.qurancommunity.feature.quranhub.resources.search_words_hizb
import app.qurancommunity.feature.quranhub.resources.search_words_juz
import app.qurancommunity.feature.quranhub.resources.search_words_page
import app.qurancommunity.feature.quranhub.resources.search_words_surah
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Search with its ViewModel and navigation; [SearchScreen] is the stateless part. */
@Composable
fun SearchRoute(query: String?, navigator: Navigator) {
    val words = PlaceWords(
        page = wordsOf(stringResource(Res.string.search_words_page)),
        juz = wordsOf(stringResource(Res.string.search_words_juz)),
        hizb = wordsOf(stringResource(Res.string.search_words_hizb)),
        surah = wordsOf(stringResource(Res.string.search_words_surah)),
    )
    val viewModel: SearchViewModel = koinViewModel { parametersOf(query, words) }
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

private fun wordsOf(text: String): Set<String> = text.split(' ').filter { it.isNotBlank() }.toSet()
