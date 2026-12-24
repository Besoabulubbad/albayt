package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.platform.GeoPoint
import app.albayt.core.platform.LocationPermission
import app.albayt.core.testing.FakeLocationProvider
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The Moon page over its real use cases, a fixed sky and a short city list. */
class MoonViewModelTest {

    private var now = BoardEvening.at

    private val clock = object : AppClock {
        override val timeZone: TimeZone = BoardEvening.zone
        override fun now(): Instant = now
    }

    /** The board's evening: the moon rose at 4:49, climbs a degree every five minutes, and sets in the morning. */
    private val sky = object : SkyRepository {
        var asked = 0

        override fun moon(at: Instant) = MoonState(at, 175.3, MoonPhaseName.Full, 0.9974, 356_980.0)

        override fun nextNewMoon(after: Instant): Instant = error("unused")

        override fun lunarNight(place: Place, at: Instant): LunarNight? = BoardEvening.night

        override fun moonPosition(place: Place, at: Instant): SkyPosition {
            asked++
            return SkyPosition(at, azimuth = 87.0, altitude = 55.2 + (at - BoardEvening.at).inWholeMinutes / 5.0)
        }

        override fun moonPath(place: Place, at: Instant): SkyPath = SkyPath(
            rise = BoardEvening.rise,
            set = BoardEvening.set,
            highest = BoardEvening.highest,
            riseAngle = 58.0,
            points = listOf(SkyPosition(at, 87.0, 55.2)),
        )
    }

    private val jordan = BoardEvening.jordan
    private val amman = BoardEvening.amman
    private val irbid = city(248946, "إربد", jordan, Place(32.556, 35.850), "Asia/Amman")
    private val jerash = city(248923, "جرش", jordan, Place(32.281, 35.899), "Asia/Amman")
    private val arabia = Country("SA", "المملكة العربية السعودية", "Saudi Arabia")
    private val mecca = city(104515, "مكة المكرمة", arabia, Place(21.427, 39.826), "Asia/Riyadh")

    private val prefs = Prefs()
    private val cities = Cities(amman, mecca, irbid, jerash)
    private val choice = CityChoice(prefs, cities, clock)
    private val location = FakeLocationProvider()

    private fun viewModel(dispatchers: TestDispatcherProvider) =
        MoonViewModel(GetMoonTonight(sky, clock), choice, location, dispatchers)

    // ---- Tonight

    @Test
    fun nothing_is_shown_before_the_moon_is_computed() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        assertEquals(MoonUiState(), moon.state.value)
        testScheduler.advanceUntilIdle()
        assertNotNull(moon.state.value.moon)
    }

    @Test
    fun without_a_city_the_moon_is_shown_with_nothing_that_needs_a_place() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        val tonight = assertNotNull(moon.state.value.moon)
        assertEquals(MoonPhaseName.Full, tonight.phase)
        assertEquals(0.9974, tonight.litFraction)
        assertEquals(356_980.0, tonight.distanceKm)
        assertNull(tonight.sky)
        assertEquals(0, sky.asked, "the sky is not asked about a place nobody chose")
    }

    @Test
    fun with_the_kept_city_the_page_has_the_night_the_place_now_and_the_three_times() = runAppTest { dispatchers ->
        choice.choose(amman)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        val over = assertNotNull(moon.state.value.moon?.sky)
        assertEquals(amman, over.city)
        assertEquals(BoardEvening.zone, over.zone)
        assertEquals(15, over.night?.number)
        assertTrue(over.up)
        assertEquals(55.2, over.now.altitude)
        assertEquals(BoardEvening.rise, over.rise)
        assertEquals(BoardEvening.highest, over.highest)
        assertEquals(BoardEvening.set, over.set)
    }

    @Test
    fun the_moon_is_read_again_while_the_page_stays_on_screen() = runAppTest { dispatchers ->
        choice.choose(amman)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        now += 1.hours
        moon.onIntent(MoonIntent.Shown)
        testScheduler.advanceUntilIdle()
        assertEquals(67.2, moon.state.value.moon?.sky?.now?.altitude, "an hour on, the moon stands higher")
    }

    @Test
    fun back_leaves_the_page() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.effects.test {
            moon.onIntent(MoonIntent.Back)
            assertEquals(MoonEffect.Back, awaitItem())
        }
    }

    // ---- The city sheet

    @Test
    fun the_sheet_opens_with_the_cities_of_the_phones_own_time_zone() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.cities)
        moon.onIntent(MoonIntent.OpenCities)
        assertEquals(CitySheet(searching = true), moon.state.value.cities, "open at once, its list on the way")
        testScheduler.advanceUntilIdle()
        assertEquals(CitySheet(cities = listOf(amman, irbid, jerash), searching = false), moon.state.value.cities)
    }

    @Test
    fun typing_searches_the_whole_list_and_clearing_brings_back_what_was_offered() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.onIntent(MoonIntent.Search("مكة"))
        assertEquals("مكة", moon.state.value.cities?.query, "what is typed shows at once")
        assertTrue(moon.state.value.cities?.searching == true)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(mecca), moon.state.value.cities?.cities)
        assertFalse(moon.state.value.cities?.searching == true)
        moon.onIntent(MoonIntent.Search(""))
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(amman, irbid, jerash), moon.state.value.cities?.cities)
    }

    @Test
    fun only_the_answer_to_what_is_still_typed_is_shown() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        // Two letters typed one after the other, before the first search has answered.
        moon.onIntent(MoonIntent.Search("ج"))
        moon.onIntent(MoonIntent.Search("جر"))
        testScheduler.advanceUntilIdle()
        assertEquals(CitySheet("جر", listOf(jerash), searching = false), moon.state.value.cities)
    }

    @Test
    fun a_search_that_finds_nothing_ends_with_an_empty_list() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        moon.onIntent(MoonIntent.Search("قققق"))
        testScheduler.advanceUntilIdle()
        assertEquals(CitySheet("قققق", emptyList(), searching = false), moon.state.value.cities)
    }

    @Test
    fun choosing_a_city_keeps_it_closes_the_sheet_and_shows_its_sky() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.onIntent(MoonIntent.Choose(irbid))
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.cities)
        assertEquals(irbid, moon.state.value.moon?.sky?.city)
        assertEquals(mapOf("moon.city" to "248946"), prefs.kept(), "the city's number is all that is kept")
        // Another city can be chosen later.
        moon.onIntent(MoonIntent.OpenCities)
        moon.onIntent(MoonIntent.Choose(mecca))
        testScheduler.advanceUntilIdle()
        assertEquals(mecca, moon.state.value.moon?.sky?.city)
    }

    @Test
    fun closing_the_sheet_chooses_nothing() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        moon.onIntent(MoonIntent.Search("مكة"))
        moon.onIntent(MoonIntent.CloseCities)
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.cities, "a search that answers after the sheet closed does not bring it back")
        assertNull(moon.state.value.moon?.sky)
        assertTrue(prefs.kept().isEmpty())
        // Typing with no sheet open is nothing.
        moon.onIntent(MoonIntent.Search("مكة"))
        assertNull(moon.state.value.cities)
    }

    // ---- The approximate location

    @Test
    fun with_leave_already_given_the_nearest_city_is_chosen_and_the_place_is_not_kept() = runAppTest { dispatchers ->
        location.fix = GeoPoint(32.28, 35.90) // near Jerash
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.effects.test {
            moon.onIntent(MoonIntent.UseLocation)
            assertTrue(moon.state.value.cities?.locating == true, "a ring turns while the phone finds its place")
            testScheduler.advanceUntilIdle()
            expectNoEvents() // the phone is not asked again
        }
        assertNull(moon.state.value.cities)
        assertEquals(jerash, moon.state.value.moon?.sky?.city)
        assertEquals(mapOf("moon.city" to "248923"), prefs.kept())
    }

    @Test
    fun without_leave_the_phone_is_asked_and_a_yes_finds_the_city() = runAppTest { dispatchers ->
        location.permissionState = LocationPermission.NotAsked
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.effects.test {
            moon.onIntent(MoonIntent.UseLocation)
            assertEquals(MoonEffect.AskLocation, awaitItem())
        }
        assertFalse(moon.state.value.cities?.locating == true, "nothing is found before the answer")
        location.permissionState = LocationPermission.Granted
        moon.onIntent(MoonIntent.LocationAnswered(allowed = true))
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.cities)
        assertEquals(jerash, moon.state.value.moon?.sky?.city)
    }

    @Test
    fun a_no_says_so_on_the_row_and_the_list_stays() = runAppTest { dispatchers ->
        location.permissionState = LocationPermission.NotAsked
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.onIntent(MoonIntent.UseLocation)
        moon.onIntent(MoonIntent.LocationAnswered(allowed = false))
        testScheduler.advanceUntilIdle()
        val sheet = assertNotNull(moon.state.value.cities)
        assertTrue(sheet.noLocation)
        assertFalse(sheet.locating)
        assertEquals(listOf(amman, irbid, jerash), sheet.cities)
        assertTrue(prefs.kept().isEmpty())
        // A city can still be chosen by hand.
        moon.onIntent(MoonIntent.Choose(amman))
        testScheduler.advanceUntilIdle()
        assertEquals(amman, moon.state.value.moon?.sky?.city)
    }

    @Test
    fun a_place_the_phone_cannot_find_says_so_too_and_can_be_tried_again() = runAppTest { dispatchers ->
        // Leave was given, but the phone has no place to give (its location is turned off).
        location.permissionState = LocationPermission.NotAsked
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.onIntent(MoonIntent.LocationAnswered(allowed = true))
        testScheduler.advanceUntilIdle()
        assertTrue(moon.state.value.cities?.noLocation == true)
        assertFalse(moon.state.value.cities?.locating == true)
        location.permissionState = LocationPermission.Granted
        moon.onIntent(MoonIntent.UseLocation)
        assertFalse(moon.state.value.cities?.noLocation == true, "trying again takes the words back")
        testScheduler.advanceUntilIdle()
        assertEquals(jerash, moon.state.value.moon?.sky?.city)
    }

    // ---- Fakes

    /** The list in the order given, which stands for largest first. */
    private class Cities(private vararg val all: City) : CityRepository {
        override suspend fun search(query: String, limit: Int): List<City> = all.filter { query in it.name }.take(limit)

        override suspend fun largest(timeZone: String?, limit: Int): List<City> =
            all.filter { it.timeZone == timeZone }.ifEmpty { all.toList() }.take(limit)

        override suspend fun nearest(latitude: Double, longitude: Double): City = all.minBy {
            val north = it.place.latitude - latitude
            val east = it.place.longitude - longitude
            north * north + east * east
        }

        override suspend fun byId(id: Long): City? = all.firstOrNull { it.id == id }
    }

    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow(emptyMap<String, String>())
        fun kept(): Map<String, String> = values.value
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }
}
