package app.albayt.feature.home

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.domain.GetReadingWeek
import app.albayt.core.domain.GetTilawaToday
import app.albayt.core.navigation.DiyaaKey
import app.albayt.core.navigation.DoorsKey
import app.albayt.core.navigation.HizbKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.MushafSearchKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val getMoon: GetMoonToday,
    private val getTilawa: GetTilawaToday,
    private val getWeek: GetReadingWeek,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState()) {

    private var tilawaJob: Job? = null

    init {
        viewModelScope.launch { loadMoon() }
        followTilawa()
        viewModelScope.launch { getWeek().collect { week -> setState { copy(week = week) } } }
    }

    override fun handle(intent: HomeIntent) = when (intent) {
        HomeIntent.OpenSearch -> sendEffect(HomeEffect.OpenElsewhere(listOf(MushafSearchKey())))
        HomeIntent.OpenMoon -> sendEffect(HomeEffect.Navigate(MoonKey))
        HomeIntent.OpenTilawa -> openTilawa()
        HomeIntent.OpenStudy -> sendEffect(HomeEffect.Navigate(DoorsKey))
        HomeIntent.OpenDiyaa -> sendEffect(HomeEffect.Navigate(DiyaaKey))
        HomeIntent.Retry -> followTilawa()
    }

    /** The moon row needs no place: phase, lit part, age and nights to المحاق are the same everywhere. */
    private suspend fun loadMoon() {
        val moon = withContext(dispatchers.default) { getMoon(null) }
        setState { copy(moon = moon) }
    }

    private fun followTilawa() {
        tilawaJob?.cancel()
        tilawaJob = viewModelScope.launch {
            getTilawa().collect { result ->
                val tilawa = when (result) {
                    is AppResult.Success -> ScreenState.Content(result.value)
                    is AppResult.Failure -> ScreenState.fromError(result.error)
                }
                setState { copy(tilawa = tilawa) }
            }
        }
    }

    /** The Hizb reading where it was left; after the last ayah, the next hizb. */
    private fun openTilawa() {
        val tilawa = (currentState.tilawa as? ScreenState.Content)?.data ?: return
        val hizb = if (tilawa.finished) tilawa.hizb % HIZBS + 1 else tilawa.hizb
        sendEffect(HomeEffect.Navigate(HizbKey(hizb)))
    }

    private companion object {
        const val HIZBS = 60
    }
}
