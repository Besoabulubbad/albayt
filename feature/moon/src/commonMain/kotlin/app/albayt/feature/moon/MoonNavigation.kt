package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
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

/** The Moon page, tonight, and the pages its doors open. */
fun EntryProviderScope<NavKey>.moonEntries(navigator: Navigator) {
    entry<MoonKey> { MoonRoute(navigator) }
    entry<MoonMonthKey> { MoonMonthRoute(navigator) }
    entry<MoonCrescentKey> { MoonCrescentRoute(navigator) }
    entry<MoonMomentsKey> { MoonMomentsRoute(navigator) }
    entry<MoonSunKey> { MoonSunRoute(navigator) }
    entry<MoonWhyKey> { MoonWhyRoute(navigator) }
    entry<MoonNowKey> { MoonNowRoute(navigator) }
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
            is MoonEffect.Open -> navigator.goTo(effect.key)
            MoonEffect.AskLocation -> leave.request()
        }
    }
    // Everything is read when the page comes on screen. The moon moves, so what is said of this moment is read
    // again every minute for as long as the page stays.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        viewModel.onIntent(MoonIntent.Shown)
        val watch = scope.launch {
            while (true) {
                delay(AGAIN)
                viewModel.onIntent(MoonIntent.Tick)
            }
        }
        onPauseOrDispose { watch.cancel() }
    }
    MoonScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** The month night by night with its ViewModel and navigation; [MoonMonthScreen] is the stateless part. */
@Composable
fun MoonMonthRoute(navigator: Navigator, viewModel: MoonMonthViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonMonthEffect.Back -> navigator.back()
        }
    }
    MoonMonthScreen(state, viewModel::onIntent)
}

/** The next crescent with its ViewModel and navigation; [MoonCrescentScreen] is the stateless part. */
@Composable
fun MoonCrescentRoute(navigator: Navigator, viewModel: MoonCrescentViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonCrescentScreen(state, viewModel::onIntent)
}

/** The notable moments with their ViewModel and navigation; [MoonMomentsScreen] is the stateless part. */
@Composable
fun MoonMomentsRoute(navigator: Navigator, viewModel: MoonMomentsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonMomentsScreen(state, viewModel::onIntent)
}

/** The moon with the sun, with its ViewModel and navigation; [MoonSunScreen] is the stateless part. */
@Composable
fun MoonSunRoute(navigator: Navigator, viewModel: MoonSunViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonSunScreen(state, viewModel::onIntent)
}

/** Why the moon changes, with its ViewModel and navigation; [MoonWhyScreen] is the stateless part. */
@Composable
fun MoonWhyRoute(navigator: Navigator, viewModel: MoonWhyViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    MoonWhyScreen(state, viewModel::onIntent)
}

/** Where the moon is now, with its ViewModel and navigation; [MoonNowScreen] is the stateless part. */
@Composable
fun MoonNowRoute(navigator: Navigator, viewModel: MoonNowViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MoonPageEffect.Back -> navigator.back()
        }
    }
    // The moon moves: its place is read again every minute for as long as the page stays.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(viewModel) {
        val watch = scope.launch {
            while (true) {
                delay(AGAIN)
                viewModel.onIntent(MoonNowIntent.Tick)
            }
        }
        onPauseOrDispose { watch.cancel() }
    }
    MoonNowScreen(state, viewModel::onIntent)
}

/** How long what the page says of this moment stands before it is read again. */
private val AGAIN = 1.minutes

/** Koin module: the moon pages' ViewModels. */
val moonModule: Module = module {
    viewModelOf(::MoonViewModel)
    viewModelOf(::MoonMonthViewModel)
    viewModelOf(::MoonCrescentViewModel)
    viewModelOf(::MoonMomentsViewModel)
    viewModelOf(::MoonSunViewModel)
    viewModelOf(::MoonWhyViewModel)
    viewModelOf(::MoonNowViewModel)
}
