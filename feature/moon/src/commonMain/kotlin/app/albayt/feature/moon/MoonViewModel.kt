package app.albayt.feature.moon

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.model.City
import app.albayt.core.platform.LocationPermission
import app.albayt.core.platform.LocationProvider
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MoonViewModel(
    private val getMoon: GetMoonTonight,
    private val choice: CityChoice,
    private val location: LocationProvider,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonUiState, MoonIntent, MoonEffect>(MoonUiState()) {

    /** The chosen city, once the device has said whether there is one. */
    private var city: City? = null
    private var cityRead = false
    private var reading: Job? = null
    private var searching: Job? = null

    init {
        viewModelScope.launch {
            choice.city.collect { chosen ->
                city = chosen
                cityRead = true
                read()
            }
        }
    }

    override fun handle(intent: MoonIntent) {
        when (intent) {
            // Before the city is read there is nothing to read the moon for; it is read as soon as it is.
            MoonIntent.Shown -> if (cityRead) read()
            MoonIntent.Back -> sendEffect(MoonEffect.Back)
            MoonIntent.OpenCities -> {
                setState { copy(cities = CitySheet()) }
                find("")
            }
            MoonIntent.CloseCities -> close()
            is MoonIntent.Search -> if (currentState.cities != null) {
                setState { copy(cities = cities?.copy(query = intent.query, searching = true)) }
                find(intent.query)
            }
            is MoonIntent.Choose -> viewModelScope.launch {
                choice.choose(intent.city)
                close()
            }
            MoonIntent.UseLocation -> useLocation()
            is MoonIntent.LocationAnswered -> if (intent.allowed) locate() else noLocation()
        }
    }

    /** Everything is computed on the phone, off the main thread; a newer reading takes the place of an older one. */
    private fun read() {
        reading?.cancel()
        reading = viewModelScope.launch {
            val chosen = city
            val moon = withContext(dispatchers.default) { getMoon(chosen) }
            setState { copy(moon = moon) }
        }
    }

    /** The cities for [query]: what is offered before typing, or what the whole list has for it. */
    private fun find(query: String) {
        searching?.cancel()
        searching = viewModelScope.launch {
            val found = if (query.isBlank()) choice.offered() else choice.search(query)
            setState {
                // Only for what is still typed: an older answer never replaces a newer question.
                val sheet = cities?.takeIf { it.query == query } ?: return@setState this
                copy(cities = sheet.copy(cities = found, searching = false))
            }
        }
    }

    private fun close() {
        searching?.cancel()
        setState { copy(cities = null) }
    }

    private fun useLocation() {
        if (currentState.cities?.locating == true) return
        if (location.permission() == LocationPermission.Granted) locate() else sendEffect(MoonEffect.AskLocation)
    }

    /** The approximate place is used once, to find the nearest city of the list, and is not kept. */
    private fun locate() {
        if (currentState.cities == null) return
        setState { copy(cities = cities?.copy(locating = true, noLocation = false)) }
        viewModelScope.launch {
            when (val fix = location.currentApproximate()) {
                is AppResult.Success -> {
                    choice.choose(choice.nearest(fix.value.latitude, fix.value.longitude))
                    close()
                }
                is AppResult.Failure -> noLocation()
            }
        }
    }

    private fun noLocation() {
        setState { copy(cities = cities?.copy(locating = false, noLocation = true)) }
    }
}
