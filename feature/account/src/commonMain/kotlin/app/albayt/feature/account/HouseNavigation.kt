package app.albayt.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.albayt.core.navigation.Navigator
import app.albayt.core.platform.MotionSettings
import app.albayt.core.ui.CollectEffects
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.parameter.parametersOf

// The pages of «إدارة البيت» (design v10 O2 to O8) and of the requests to recite it answers, each with its ViewModel
// and navigation. The stateless screens are in their own files.

/** «إدارة البيت» with its ViewModel and navigation; [HouseScreen] is the stateless part. */
@Composable
fun HouseRoute(navigator: Navigator, viewModel: HouseViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            HouseEffect.Back -> navigator.back()
            is HouseEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from one of its rows.
    LaunchedEffect(viewModel) { viewModel.onIntent(HouseIntent.Shown) }
    HouseScreen(state, viewModel::onIntent)
}

/** The accounts with their ViewModel and navigation; [AccountsScreen] is the stateless part. */
@Composable
fun AccountsRoute(navigator: Navigator, viewModel: AccountsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AccountsEffect.Back -> navigator.back()
            is AccountsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from a person's page.
    LaunchedEffect(viewModel) { viewModel.onIntent(AccountsIntent.Shown) }
    AccountsScreen(state, viewModel::onIntent)
}

/** «حساب», the page of the account whose number is [number]; [PersonScreen] is the stateless part. */
@Composable
fun PersonRoute(
    navigator: Navigator,
    number: String,
    viewModel: PersonViewModel = koinViewModel { parametersOf(number) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PersonEffect.Back -> navigator.back()
        }
    }
    PersonScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «سجل التغييرات» with its ViewModel and navigation; [RecordScreen] is the stateless part. */
@Composable
fun RecordRoute(navigator: Navigator, viewModel: RecordViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RecordEffect.Back -> navigator.back()
        }
    }
    RecordScreen(state, viewModel::onIntent)
}

/** «ما هو مفتوح» with its ViewModel and navigation; [PartsScreen] is the stateless part. */
@Composable
fun PartsRoute(navigator: Navigator, viewModel: PartsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PartsEffect.Back -> navigator.back()
            is PartsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from the people of a part.
    LaunchedEffect(viewModel) { viewModel.onIntent(PartsIntent.Shown) }
    PartsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** The people the part with the id [part] is open for; [ChosenScreen] is the stateless part. */
@Composable
fun ChosenRoute(
    navigator: Navigator,
    part: String,
    viewModel: ChosenViewModel = koinViewModel { parametersOf(part) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ChosenEffect.Back -> navigator.back()
            is ChosenEffect.Open -> navigator.goTo(effect.key)
        }
    }
    LaunchedEffect(viewModel) { viewModel.onIntent(ChosenIntent.Shown) }
    ChosenScreen(state, viewModel::onIntent)
}

/** «مواضيع الأسئلة» with its ViewModel and navigation; [SubjectsScreen] is the stateless part. */
@Composable
fun SubjectsRoute(navigator: Navigator, viewModel: SubjectsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SubjectsEffect.Back -> navigator.back()
        }
    }
    LaunchedEffect(viewModel) { viewModel.onIntent(SubjectsIntent.Shown) }
    SubjectsScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «الإذاعة والإعلان» with its ViewModel and navigation; [AirScreen] is the stateless part. */
@Composable
fun AirRoute(navigator: Navigator, viewModel: AirViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            AirEffect.Back -> navigator.back()
        }
    }
    LaunchedEffect(viewModel) { viewModel.onIntent(AirIntent.Shown) }
    AirScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}

/** «طلبات التلاوة» with its ViewModel and navigation; [RequestsScreen] is the stateless part. */
@Composable
fun RequestsRoute(navigator: Navigator, viewModel: RequestsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RequestsEffect.Back -> navigator.back()
            is RequestsEffect.Open -> navigator.goTo(effect.key)
        }
    }
    // Each time the page comes to the front, also on the way back from a request.
    LaunchedEffect(viewModel) { viewModel.onIntent(RequestsIntent.Shown) }
    RequestsScreen(state, viewModel::onIntent)
}

/** One request, for one who answers it; [RequestAnswerScreen] is the stateless part. */
@Composable
fun RequestAnswerRoute(
    navigator: Navigator,
    person: String,
    viewModel: RequestAnswerViewModel = koinViewModel { parametersOf(person) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RequestAnswerEffect.Back -> navigator.back()
        }
    }
    LaunchedEffect(viewModel) { viewModel.onIntent(RequestAnswerIntent.Shown) }
    RequestAnswerScreen(state, viewModel::onIntent, reducedMotion = koinInject<MotionSettings>().reduceMotion)
}
