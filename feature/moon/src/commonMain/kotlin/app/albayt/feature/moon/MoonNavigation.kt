package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.LocationPermission
import app.albayt.core.platform.MotionSettings
import app.albayt.core.platform.rememberLocationPermissionRequester
import app.albayt.core.ui.CollectEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import kotlin.time.Duration.Companion.minutes

/** The Moon page. */
fun EntryProviderScope<NavKey>.moonEntries(navigator: Navigator) {
    entry<MoonKey> { MoonRoute(navigator) }
}

/** The Moon page with its ViewModel and navigation; [MoonScreen] is the stateless part. */
@Composable
fun MoonRoute(navigator: Navigator, viewModel: MoonViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave = rememberLocationPermissionRequester { answer ->
        // "Not asked" is no answer: the phone says it when nothing was decided.
        if (answer != LocationPermission.NotAsked) {
            viewModel.onIntent(MoonIntent.LocationAnswered(answer == LocationPermission.Granted))
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonEffect.Back -> navigator.back()
            MoonEffect.AskLocation -> leave.request()
        }
    }
    // The moon moves: it is read when the page comes on screen, and again every minute for as long as it stays.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        val watch = scope.launch {
            while (true) {
                viewModel.onIntent(MoonIntent.Shown)
                delay(AGAIN)
            }
        }
        onPauseOrDispose { watch.cancel() }
    }
    MoonScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** How long what the page says of this moment stands before it is read again. */
private val AGAIN = 1.minutes

/** Koin module: [MoonViewModel]. */
val moonModule: Module = module {
    viewModelOf(::MoonViewModel)
}
