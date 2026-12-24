package app.albayt.feature.moon

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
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
