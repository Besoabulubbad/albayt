package app.albayt.feature.moon

import androidx.lifecycle.viewModelScope
import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.model.City
import app.albayt.core.platform.Compass
import app.albayt.core.platform.GeoPoint
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Where the moon is now. The moon's place is read for the chosen city when the page opens and each minute after;
 * the phone's compass is followed for as long as the page lives, in whole degrees, corrected to true north for
 * the city's part of the earth.
 */
class MoonNowViewModel(
    private val getTonight: GetMoonTonight,
    private val choice: CityChoice,
    private val compass: Compass,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonNowUiState, MoonNowIntent, MoonPageEffect>(MoonNowUiState(compass = compass.available)) {

    private var city: City? = null

    init {
        viewModelScope.launch {
            choice.city.collectLatest { chosen ->
                city = chosen
                read()
                if (chosen != null && compass.available) follow(chosen)
            }
        }
    }

    override fun handle(intent: MoonNowIntent) {
        when (intent) {
            MoonNowIntent.Tick -> viewModelScope.launch { read() }
            MoonNowIntent.Back -> sendEffect(MoonPageEffect.Back)
        }
    }

    private suspend fun read() {
        val chosen = city
        val now = clock.now()
        val sky = chosen?.let { withContext(dispatchers.default) { getTonight(it).sky } }
        setState { copy(sky = sky, asOf = now, unavailable = sky == null) }
    }

    private suspend fun follow(city: City) {
        compass.headings(GeoPoint(city.place.latitude, city.place.longitude))
            .map { it.roundToInt().mod(FULL_TURN) }
            .distinctUntilChanged()
            .collect { heading -> setState { copy(heading = heading.toFloat()) } }
    }

    private companion object {
        const val FULL_TURN = 360
    }
}
