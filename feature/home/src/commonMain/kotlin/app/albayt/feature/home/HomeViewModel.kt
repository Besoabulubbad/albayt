package app.albayt.feature.home

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val getMoon: GetMoonToday,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState()) {

    init {
        readMoon()
    }

    override fun handle(intent: HomeIntent) = when (intent) {
        HomeIntent.Shown -> readMoon()
        HomeIntent.OpenQuran -> sendEffect(HomeEffect.Navigate(QuranHubKey))
        HomeIntent.OpenMoon -> sendEffect(HomeEffect.Navigate(MoonKey))
        HomeIntent.OpenAccount -> sendEffect(HomeEffect.Navigate(AccountKey))
        HomeIntent.OpenClosed -> setState { copy(soon = true) }
        HomeIntent.SoonShown -> setState { copy(soon = false) }
    }

    /**
     * The phase and the lit part are the same everywhere, so they need no place. The night of the month does (a night
     * starts at sunset), and joins the head once a city is chosen on the Moon page.
     */
    private fun readMoon() {
        viewModelScope.launch {
            val moon = withContext(dispatchers.default) { getMoon(null) }
            setState { copy(moon = moon) }
        }
    }
}
