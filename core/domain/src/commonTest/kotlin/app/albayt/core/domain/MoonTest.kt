package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.Culmination
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.testing.RecordingSink
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The Moon page's use cases (design v10 H4, H4b): the city that is kept, and tonight's moon over it. */
class MoonTest {

    private val evening = Instant.parse("2026-12-23T17:00:00Z")
    private val clock = Clock(evening, TimeZone.of("Asia/Amman"))

    private val amman = city(250441, "عمّان", 31.955, 35.945, "Asia/Amman")
    private val irbid = city(248946, "إربد", 32.556, 35.850, "Asia/Amman")
    private val sydney = city(2147714, "سيدني", -33.868, 151.207, "Australia/Sydney")

    // ---- The city

    @Test
    fun no_city_is_chosen_until_the_person_chooses_one() = runTest {
        assertNull(CityChoice(Prefs(), Cities(amman), clock).city.first())
    }

    @Test
    fun the_chosen_city_is_kept_on_the_device_and_read_back() = runTest {
        val prefs = Prefs()
        CityChoice(prefs, Cities(amman, irbid), clock).choose(irbid)
        // Only the city's number in the app's own list is kept: no position, no name.
        assertEquals(mapOf("moon.city" to "248946"), prefs.kept())
        assertEquals(irbid, CityChoice(prefs, Cities(amman, irbid), clock).city.first())
    }

    @Test
    fun a_kept_city_the_list_no_longer_has_is_no_city() = runTest {
        val prefs = Prefs()
        CityChoice(prefs, Cities(amman, irbid), clock).choose(irbid)
        val choice = CityChoice(prefs, Cities(amman), clock)
        assertNull(choice.city.first())
        assertTrue(choice.gone.first(), "and that is said, not dropped without a word")
        choice.choose(amman)
        assertFalse(choice.gone.first())
        assertFalse(CityChoice(Prefs(), Cities(amman), clock).gone.first(), "none was ever chosen")
    }

    @Test
    fun before_typing_the_cities_of_the_phones_own_time_zone_are_offered() = runTest {
        val cities = Cities(amman, sydney, irbid)
        assertEquals(listOf(amman, irbid), CityChoice(Prefs(), cities, clock).offered())
        assertEquals("Asia/Amman", cities.askedZone)
        // A phone in a time zone the list has no city in is offered the largest cities of the list.
        val elsewhere = Clock(evening, TimeZone.of("Pacific/Kiritimati"))
        assertEquals(listOf(amman, sydney, irbid), CityChoice(Prefs(), cities, elsewhere).offered())
    }

    @Test
    fun a_search_and_the_nearest_city_come_from_the_list() = runTest {
        val choice = CityChoice(Prefs(), Cities(amman, sydney, irbid), clock)
        assertEquals(listOf(sydney), choice.search("سيد"))
        assertEquals(irbid, choice.nearest(32.5, 35.9))
    }

    // ---- Tonight

    private val rise = HorizonEvent(evening - 2.hours, azimuth = 57.0)
    private val highest = Culmination(evening + 5.hours, altitude = 85.0)
    private val set = HorizonEvent(evening + 13.hours, azimuth = 302.0)
    private val night = LunarNight(15, evening - 2.hours, evening - 2.hours, Instant.parse("2026-12-09T00:52:00Z"))

    @Test
    fun without_a_city_the_moon_has_its_phase_its_lit_part_and_its_distance_and_nothing_of_a_place() {
        val moon = GetMoonTonight(Sky(SkyPath(rise, set, highest, 60.0, listOf(point(evening)))), clock)(null)
        assertEquals(MoonPhaseName.Full, moon.phase)
        assertEquals(0.997, moon.litFraction)
        assertEquals(356_979.0, moon.distanceKm)
        assertTrue(moon.waxing)
        assertNull(moon.sky, "the night, the direction and the times all need a place")
    }

    @Test
    fun over_a_city_the_moon_that_has_risen_is_up_with_its_night_its_place_and_its_three_times() {
        val sky = Sky(SkyPath(rise, set, highest, 60.0, listOf(point(evening))), night)
        val over = assertNotNull(GetMoonTonight(sky, clock)(amman).sky)
        assertEquals(amman, over.city)
        assertEquals(15, over.night?.number)
        assertEquals(HijriMonth.Rajab, over.night?.month)
        assertTrue(over.up)
        assertEquals(SkyPosition(evening, azimuth = 90.0, altitude = 55.0), over.now)
        assertEquals(listOf(rise, set), listOf(over.rise, over.set))
        assertEquals(highest, over.highest)
        assertEquals(amman.place, sky.askedPlace, "the sky is asked for the city's own place")
    }

    @Test
    fun the_moon_is_down_until_the_passage_begins_and_the_times_are_the_next_ones() {
        val next = HorizonEvent(evening + 3.hours, azimuth = 70.0)
        val sky = Sky(SkyPath(next, set, highest, 60.0, listOf(point(evening + 3.hours))), night)
        val over = assertNotNull(GetMoonTonight(sky, clock)(amman).sky)
        assertFalse(over.up)
        assertEquals(next, over.rise)
    }

    @Test
    fun a_moon_that_has_been_up_for_days_is_up_without_a_rise() {
        val sky = Sky(SkyPath(null, null, highest, null, listOf(point(evening))), night)
        val over = assertNotNull(GetMoonTonight(sky, clock)(amman).sky)
        assertTrue(over.up)
        assertNull(over.rise)
        assertNull(over.set)
    }

    @Test
    fun a_moon_that_does_not_come_up_is_down_with_no_times_and_perhaps_no_night() {
        val sky = Sky(SkyPath(null, null, null, null, emptyList()), night = null)
        val over = assertNotNull(GetMoonTonight(sky, clock)(amman).sky)
        assertFalse(over.up)
        assertNull(over.rise)
        assertNull(over.highest)
        assertNull(over.set)
        assertNull(over.night)
    }

    @Test
    fun times_are_in_the_citys_own_time_and_the_southern_sky_is_known() {
        val sky = Sky(SkyPath(rise, set, highest, 60.0, listOf(point(evening))), night)
        val moon = GetMoonTonight(sky, clock)
        assertEquals(TimeZone.of("Australia/Sydney"), moon(sydney).sky?.zone)
        assertEquals(true, moon(sydney).sky?.southernSky)
        assertEquals(false, moon(amman).sky?.southernSky)
        // A time zone the phone does not know falls back to the phone's own.
        val unknown = amman.copy(timeZone = "Nowhere/Unknown")
        assertEquals(TimeZone.of("Asia/Amman"), moon(unknown).sky?.zone)
    }

    // ---- Fakes

    private fun point(at: Instant) = SkyPosition(at, azimuth = 90.0, altitude = 55.0)

    private fun city(id: Long, name: String, latitude: Double, longitude: Double, zone: String) = City(
        id = id,
        name = name,
        latinName = name,
        hasArabicName = true,
        country = Country("XX", "بلد", "Country"),
        region = null,
        place = Place(latitude, longitude),
        timeZone = zone,
    )

    private class Clock(private val at: Instant, override val timeZone: TimeZone) : AppClock {
        override fun now(): Instant = at
    }

    private inner class Sky(private val path: SkyPath, private val night: LunarNight? = null) : SkyRepository {
        var askedPlace: Place? = null
        override fun moon(at: Instant) = MoonState(at, 174.0, MoonPhaseName.Full, 0.997, 356_979.0)
        override fun nextNewMoon(after: Instant): Instant = after
        override fun lunarNight(place: Place, at: Instant): LunarNight? = night
        override fun moonPosition(place: Place, at: Instant): SkyPosition = point(at)
        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = 10.0, light = 100.0)
        override fun moonPath(place: Place, at: Instant): SkyPath = path.also { askedPlace = place }
    }

    /** The list in the order given, which stands for largest first. */
    private class Cities(private vararg val all: City) : CityRepository {
        var askedZone: String? = null
        override suspend fun search(query: String, limit: Int) = all.filter { query in it.name }.take(limit)
        override suspend fun largest(timeZone: String?, limit: Int): List<City> {
            askedZone = timeZone
            return all.filter { it.timeZone == timeZone }.ifEmpty { all.toList() }.take(limit)
        }
        override suspend fun nearest(latitude: Double, longitude: Double): City = all.minBy {
            val north = it.place.latitude - latitude
            val east = it.place.longitude - longitude
            north * north + east * east
        }
        override suspend fun byId(id: Long): City? = all.firstOrNull { it.id == id }
    }

    @Test
    fun choosing_a_city_counts_only_how_it_was_chosen_never_which() = runTest {
        val sent = RecordingSink()
        val choice = CityChoice(Prefs(), Cities(amman, irbid), clock, Analytics(sent))
        choice.choose(irbid)
        choice.choose(amman, byPlace = true)
        assertEquals(listOf("moon_city{how=list}", "moon_city{how=approximate}"), sent.events)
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
