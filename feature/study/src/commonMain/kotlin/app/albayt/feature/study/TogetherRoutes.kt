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
import app.albayt.core.navigation.Navigator
import app.albayt.core.navigation.StudyBesideKey
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** «الكل» of a list of «الجوار» (C3), with its ViewModel and navigation. */
@Composable
internal fun BesideRoute(key: StudyBesideKey, navigator: Navigator) {
    val viewModel: BesideViewModel = koinViewModel { parametersOf(key) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            BesideEffect.Back -> navigator.back()
            is BesideEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    BesideScreen(state, viewModel::onIntent)
}

/** «الآيات المتشابهة» (Q1c), with its ViewModel and navigation. */
@Composable
internal fun AlikeRoute(navigator: Navigator) {
    val viewModel: AlikeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AlikeEffect.Back -> navigator.back()
            is AlikeEffect.Navigate -> navigator.goTo(effect.key)
        }
    }
    AlikeScreen(state, viewModel::onIntent)
}

/**
 * «قارن كلمتين» (Q7e), with its ViewModel and navigation. The two words are kept with the page, as the conditions of a
 * search are ([ConditionsRoute]).
 */
@Composable
internal fun CompareRoute(search: String?, navigator: Navigator) {
    var standing by rememberSaveable { mutableStateOf(search) }
    val opened = remember { standing }
    val viewModel: CompareViewModel = koinViewModel { parametersOf(opened) }
    val motion = koinInject<MotionSettings>()
    val list = rememberLazyListState()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.search) { standing = state.search.code }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            CompareEffect.Back -> navigator.back()
            is CompareEffect.Navigate -> navigator.goTo(effect.key)
            // Only a list that was scrolled into goes back to its top: the words over it do not leave the sight.
            CompareEffect.ToList -> if (list.firstVisibleItemIndex > OVER_THE_LIST) list.scrollToItem(OVER_THE_LIST)
        }
    }
    val begins = remember { state.first.isBlank }
    CompareScreen(state, viewModel::onIntent, list = list, reducedMotion = motion.reduceMotion, writes = begins)
}
