package app.albayt.feature.moon

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonRoad
import app.albayt.core.domain.GetMoonWithSun
import app.albayt.core.domain.GetNextCrescent
import app.albayt.core.domain.GetNotableMoments
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MoonCrescentViewModel(
    private val getCrescent: GetNextCrescent,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonCrescentUiState, MoonPageIntent, MoonPageEffect>(MoonCrescentUiState()) {

    init {
        viewModelScope.launch {
            choice.city.collectLatest { city ->
                val crescent = city?.let { withContext(dispatchers.default) { getCrescent(it) } }
                setState { copy(crescent = crescent, unavailable = crescent == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}

class MoonMomentsViewModel(
    private val getMoments: GetNotableMoments,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonMomentsUiState, MoonPageIntent, MoonPageEffect>(MoonMomentsUiState()) {

    init {
        viewModelScope.launch {
            choice.city.collectLatest { city ->
                val moments = city?.let { withContext(dispatchers.default) { getMoments(it) } }
                setState { copy(moments = moments, unavailable = moments == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}

class MoonSunViewModel(
    private val getSun: GetMoonWithSun,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonSunUiState, MoonPageIntent, MoonPageEffect>(MoonSunUiState()) {

    init {
        viewModelScope.launch {
            choice.city.collectLatest { city ->
                val sun = city?.let { withContext(dispatchers.default) { getSun(it) } }
                setState { copy(sun = sun, unavailable = sun == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}

class MoonWhyViewModel(
    private val getRoad: GetMoonRoad,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonWhyUiState, MoonPageIntent, MoonPageEffect>(MoonWhyUiState()) {

    init {
        viewModelScope.launch {
            choice.city.collectLatest { city ->
                val road = city?.let { withContext(dispatchers.default) { getRoad(it) } }
                setState { copy(road = road, unavailable = road == null) }
            }
        }
    }

    override fun handle(intent: MoonPageIntent) = when (intent) {
        MoonPageIntent.Back -> sendEffect(MoonPageEffect.Back)
    }
}
