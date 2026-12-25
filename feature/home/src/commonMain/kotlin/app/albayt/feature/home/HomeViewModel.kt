package app.albayt.feature.home

import androidx.lifecycle.viewModelScope
import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsEvent
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.model.Place
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(
    private val getMoon: GetMoonToday,
    private val choice: CityChoice,
    private val dispatchers: DispatcherProvider,
    private val analytics: Analytics,
) : ScreenViewModel<HomeUiState, HomeIntent, HomeEffect>(HomeUiState()) {

    /** The chosen city's place, once the device has said whether there is one. */
    private var place: Place? = null
    private var placeRead = false

    init {
        // The moon is read as soon as the city is known, and again whenever another is chosen on the Moon page.
        viewModelScope.launch {
            choice.city.collect { city ->
                place = city?.place
                placeRead = true
                readMoon()
            }
        }
    }

    override fun handle(intent: HomeIntent) = when (intent) {
        HomeIntent.Shown -> if (placeRead) readMoon() else Unit
        HomeIntent.OpenQuran -> sendEffect(HomeEffect.Navigate(QuranHubKey))
        HomeIntent.OpenDhikr -> sendEffect(HomeEffect.Navigate(DhikrKey))
        HomeIntent.OpenMoon -> sendEffect(HomeEffect.Navigate(MoonKey))
        HomeIntent.OpenAccount -> sendEffect(HomeEffect.Navigate(AccountKey))
        is HomeIntent.OpenClosed -> {
            analytics.log(AnalyticsEvent.LockedTap(intent.place))
            setState { copy(soon = true) }
        }
        HomeIntent.SoonShown -> setState { copy(soon = false) }
    }

    /**
     * The phase and the lit part are the same everywhere, so they need no place. The night of the month and its name
     * do (a night starts at sunset), and join the head once a city is chosen on the Moon page.
     */
    private fun readMoon() {
        viewModelScope.launch {
            val at = place
            val moon = withContext(dispatchers.default) { getMoon(at) }
            setState { copy(moon = moon) }
        }
    }
}
