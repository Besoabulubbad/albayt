package app.albayt.feature.moon

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.getOrNull
import app.albayt.core.common.runCatchingApp
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonDoors
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.domain.GetStarsAroundMoon
import app.albayt.core.model.City
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.platform.LocationAnswer
import app.albayt.core.platform.LocationProvider
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

class MoonViewModel(
    private val getMoon: GetMoonTonight,
    private val getStars: GetStarsAroundMoon,
    private val getDoors: GetMoonDoors,
    private val choice: CityChoice,
    private val location: LocationProvider,
    private val reminding: MoonReminding,
    private val dispatchers: DispatcherProvider,
) : ScreenViewModel<MoonUiState, MoonIntent, MoonEffect>(
    MoonUiState(reminding = RemindingState().takeIf { reminding.supported }),
) {

    /** The chosen city, once the device has said whether there is one. */
    private var city: City? = null
    private var cityRead = false
    private var reading: Job? = null
    private var readingDoors: Job? = null
    private var searching: Job? = null

    init {
        launch {
            choice.city.collect { chosen ->
                city = chosen
                cityRead = true
                read()
                readDoors()
            }
        }
        launch { choice.gone.collect { gone -> setState { copy(cityGone = gone) } } }
        if (reminding.supported) {
            launch {
                reminding.choices.collect { choices ->
                    setState {
                        copy(
                            reminding = this.reminding?.copy(kinds = choices.kinds),
                        )
                    }
                }
            }
        }
    }

    override fun handle(intent: MoonIntent) {
        when (intent) {
            MoonIntent.Shown -> {
                read()
                readDoors()
            }
            MoonIntent.Tick -> read()
            MoonIntent.Back -> sendEffect(MoonEffect.Back)
            is MoonIntent.Open -> sendEffect(MoonEffect.Open(intent.door.key))
            MoonIntent.Guide -> sendEffect(MoonEffect.Open(MoonNowKey))
            is MoonIntent.Reminding -> remind(intent)
            MoonIntent.OpenCities -> {
                setState { copy(cities = CitySheet()) }
                find("")
            }
            MoonIntent.CloseCities -> close()
            is MoonIntent.Search -> search(intent.query)
            is MoonIntent.Choose -> write {
                choose(intent.city)
                close()
            }
            MoonIntent.UseLocation -> useLocation()
            is MoonIntent.LocationAnswered -> if (intent.allowed) locate() else noPlace(LocationTrouble.NotAllowed)
        }
    }

    /** The sheet «نبّهني»: opening it, closing it, and turning one of its three reminders on or off. */
    private fun remind(intent: MoonIntent.Reminding) {
        when (intent) {
            MoonIntent.OpenReminders -> setState { copy(reminding = reminding?.copy(open = true)) }
            MoonIntent.CloseReminders -> setState { copy(reminding = reminding?.copy(open = false)) }
            is MoonIntent.Remind -> write { reminding.set(intent.kind, intent.on) }
        }
    }

    /**
     * Everything is computed on the phone, off the main thread; a newer reading takes the place of an older one.
     * Before the city is read there is nothing to read the moon for: it is read as soon as it is.
     */
    private fun read() {
        if (!cityRead) return
        reading?.cancel()
        reading = launch {
            val chosen = city
            val moon = withContext(dispatchers.default) { getMoon(chosen) }
            setState { copy(moon = moon) }
            // After the moon, which never waits for them.
            val stars = withContext(dispatchers.default) { runCatchingApp { getStars(chosen) } }
            setState { copy(stars = stars.getOrNull().orEmpty()) }
        }
    }

    /**
     * What the doors say: the month, the next crescent and the nearest moment. They change by the night, not by the
     * minute, so they are read when the page comes on screen and when the city changes.
     */
    private fun readDoors() {
        if (!cityRead) return
        readingDoors?.cancel()
        readingDoors = launch {
            val doors = city?.let { withContext(dispatchers.default) { getDoors(it) } }
            setState { copy(doors = doors) }
        }
    }

    /** What is typed shows at once; its cities follow. Typing with no sheet open is nothing. */
    private fun search(query: String) {
        if (currentState.cities == null) return
        setState { copy(cities = cities?.copy(query = query, searching = true)) }
        find(query)
    }

    /** The cities for [query]: what is offered before typing, or what the whole list has for it. */
    private fun find(query: String) {
        searching?.cancel()
        searching = launch {
            val read = runCatchingApp { if (query.isBlank()) choice.offered() else choice.search(query) }
            val found = read.getOrNull().orEmpty()
            setState {
                // Only for what is still typed: an older answer never replaces a newer question.
                val sheet = cities?.takeIf { it.query == query } ?: return@setState this
                copy(cities = sheet.copy(cities = found, searching = false, unread = !read.isSuccess))
            }
        }
    }

    private fun close() {
        searching?.cancel()
        setState { copy(cities = null) }
    }

    private fun useLocation() {
        if (currentState.cities?.locating == true) return
        if (location.allowed()) locate() else sendEffect(MoonEffect.AskLocation)
    }

    /** The approximate place is used once, to find the nearest city of the list, and is not kept. */
    private fun locate() {
        if (currentState.cities == null) return
        setState { copy(cities = cities?.copy(locating = true, trouble = null)) }
        launch {
            when (val place = location.approximate()) {
                is LocationAnswer.Here -> {
                    // Finding the place ends with the page; keeping the city it found does not.
                    val nearest = choice.nearest(place.point.latitude, place.point.longitude)
                    write {
                        choose(nearest, byPlace = true)
                        close()
                    }
                }
                LocationAnswer.NotAllowed -> noPlace(LocationTrouble.NotAllowed)
                LocationAnswer.TurnedOff -> noPlace(LocationTrouble.TurnedOff)
                LocationAnswer.NoPlace -> noPlace(LocationTrouble.NoPlace)
            }
        }
    }

    /** Keeps [chosen] as the city. The bells of the moments were the city before's, and are turned off with it. */
    private suspend fun choose(chosen: City, byPlace: Boolean = false) {
        if (chosen.id != city?.id) reminding.cityChanged()
        choice.choose(chosen, byPlace)
    }

    private fun noPlace(trouble: LocationTrouble) {
        setState { copy(cities = cities?.copy(locating = false, trouble = trouble)) }
    }
}
