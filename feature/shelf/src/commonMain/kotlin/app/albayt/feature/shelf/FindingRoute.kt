package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A finding's page with its ViewModel and navigation; [FindingScreen] is the stateless part. */
@Composable
fun FindingRoute(studyId: String, id: String, navigator: Navigator) {
    val viewModel: FindingViewModel = koinViewModel { parametersOf(studyId, id) }
    val motion = koinInject<MotionSettings>()
    val labels = studyLabels()

    @Suppress("DEPRECATION") // LocalClipboard's ClipEntry differs per platform; this plain-text manager is common
    val clipboard = LocalClipboardManager.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FindingEffect.Back -> navigator.back()
            is FindingEffect.Navigate -> navigator.goTo(effect.key)
            is FindingEffect.Copy -> clipboard.setText(
                AnnotatedString(findingText(effect.words, effect.finding.ayahs.map { it.verse }, labels)),
            )
        }
    }
    LifecycleResumeEffect(viewModel) {
        onPauseOrDispose { viewModel.onIntent(FindingIntent.Left) }
    }
    FindingScreen(state = state, onIntent = viewModel::onIntent, reducedMotion = motion.reduceMotion)
}

/** «أضف آية من الدراسة» with its ViewModel and navigation; [FindingAyahsScreen] is the stateless part. */
@Composable
fun FindingAyahsRoute(studyId: String, findingId: String, navigator: Navigator) {
    val viewModel: FindingAyahsViewModel = koinViewModel { parametersOf(studyId, findingId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            FindingAyahsEffect.Back -> navigator.back()
        }
    }
    FindingAyahsScreen(state = state, onIntent = viewModel::onIntent)
}
