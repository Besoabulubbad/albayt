package app.albayt.feature.study

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.domain.PlaceWords
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.StudyFoundKey
import app.albayt.core.navigation.StudySearchKey
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import app.albayt.core.ui.wordsOfAPlace
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Where the advanced search starts (Q7a), with its ViewModel and navigation. */
@Composable
internal fun SearchStartRoute(navigator: Navigator) {
    val viewModel: SearchStartViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SearchStartEffect.Back -> navigator.back()
            is SearchStartEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    SearchStartScreen(state, viewModel::onIntent)
}

/**
 * The conditions (Q7), with their ViewModel and navigation. The search as it stands is kept with the page, so that one
 * half built is there again after the app was put away and its memory taken.
 */
@Composable
internal fun ConditionsRoute(search: String?, navigator: Navigator) {
    var standing by rememberSaveable { mutableStateOf(search) }
    val opened = remember { standing }
    val words = wordsOfAPlace(::PlaceWords)
    val viewModel: ConditionsViewModel = koinViewModel { parametersOf(opened, words) }
    val motion = koinInject<MotionSettings>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.search) { standing = state.search.code }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ConditionsEffect.Back -> navigator.back()
            is ConditionsEffect.Navigate -> navigator.goTo(effect.key)
            // The simple search this page was opened from, if it was, gives its place to the one with the word of now.
            is ConditionsEffect.Simple -> navigator.goToReplacing(MushafSearchKey(effect.word)) {
                it is StudySearchKey || it is MushafSearchKey
            }
        }
    }
    val begins = remember { state.search.first.isBlank }
    ConditionsScreen(state, viewModel::onIntent, reducedMotion = motion.reduceMotion, writes = begins)
}

/** What the search found (Q7c), with its ViewModel and navigation. */
@Composable
internal fun FoundRoute(search: String, navigator: Navigator) {
    val viewModel: FoundViewModel = koinViewModel { parametersOf(StudyFoundKey(search)) }
    val motion = koinInject<MotionSettings>()
    val list = rememberLazyListState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FoundEffect.Back -> navigator.back()
            is FoundEffect.Navigate -> navigator.goTo(effect.key)
            is FoundEffect.Replace ->
                // The conditions come back in the place of both; another result takes the place of this one alone.
                navigator.goToReplacing(effect.key) {
                    it is StudyFoundKey || (effect.key is StudySearchKey && it is StudySearchKey)
                }
            FoundEffect.ToTop -> list.scrollToItem(0)
        }
    }
    FoundScreen(state, viewModel::onIntent, list = list, reducedMotion = motion.reduceMotion)
}
