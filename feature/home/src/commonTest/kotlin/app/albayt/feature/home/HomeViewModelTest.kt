package app.albayt.feature.home

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.LockedPlace
import app.albayt.core.common.AppClock
import app.albayt.core.data.CityRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.testing.RecordingSink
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** The main page over the real moon use case and a fixed sky. */
class HomeViewModelTest {

    private var now = Instant.parse("2026-12-02T10:00:00Z")

    private val clock = object : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = now
    }

    /** A sky whose moon was new 22 days before the first [now], and waxes again after the next conjunction. */
    private val sky = object : SkyRepository {
        private val conjunction = Instant.parse("2026-12-02T10:00:00Z") - 22.days

        override fun moon(at: Instant): MoonState {
            val age = ((at - conjunction) / 1.days) % MONTH
            val phase = if (age < HALF_MONTH) MoonPhaseName.WaxingCrescent else MoonPhaseName.LastQuarter
            return MoonState(at, if (age < HALF_MONTH) 45.0 else 270.0, phase, 0.46, 384_000.0)
        }

        override fun nextNewMoon(after: Instant): Instant {
            var next = conjunction
            while (next <= after) next += MONTH.days
            return next
        }

        override fun lunarNight(place: Place, at: Instant) = LunarNight(23, at, at, RAJAB_CONJUNCTION)

        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")

        override fun moonPath(place: Place, at: Instant): SkyPath = error("unused")
    }

    private val amman = city(250441, "عمّان", Place(31.955, 35.945))
    private val sydney = city(2147714, "سيدني", Place(-33.868, 151.207))
    private val prefs = Prefs()
    private val choice = CityChoice(prefs, Cities(amman, sydney), clock)
    private val sent = RecordingSink()
    private val analytics = Analytics(sent)

    private fun viewModel(dispatchers: TestDispatcherProvider) =
        HomeViewModel(GetMoonToday(sky, clock), choice, dispatchers, analytics)

    @Test
    fun the_head_shows_the_moon_without_a_place_and_without_a_night() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        assertNull(home.state.value.moon, "nothing is shown as the moon before it is computed")
        testScheduler.advanceUntilIdle()
        val moon = home.state.value.moon
        assertEquals(MoonPhaseName.LastQuarter, moon?.phase)
        assertEquals(46, moon?.litPercent)
        assertEquals(false, moon?.waxing)
        assertNull(moon?.lunarNight, "a night starts at sunset, so it needs a place")
        assertNull(moon?.lunarMonth)
    }

    @Test
    fun once_a_city_is_chosen_the_head_has_the_night_and_the_months_name() = runAppTest { dispatchers ->
        choice.choose(amman)
        val home = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(23, home.state.value.moon?.lunarNight)
        assertEquals(HijriMonth.Rajab, home.state.value.moon?.lunarMonth)
        assertEquals(false, home.state.value.moon?.southernSky)
    }

    @Test
    fun a_city_chosen_while_the_page_lives_reaches_the_head_at_once() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertNull(home.state.value.moon?.lunarNight)
        // Chosen on the Moon page, which sits on top of this one.
        choice.choose(sydney)
        testScheduler.advanceUntilIdle()
        assertEquals(23, home.state.value.moon?.lunarNight)
        assertEquals(true, home.state.value.moon?.southernSky, "south of the equator the moon is drawn turned round")
    }

    @Test
    fun the_moon_is_read_again_each_time_the_page_is_shown() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonPhaseName.LastQuarter, home.state.value.moon?.phase)
        now += 10.days // past the conjunction: the moon waxes again
        home.onIntent(HomeIntent.Shown)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonPhaseName.WaxingCrescent, home.state.value.moon?.phase)
        assertEquals(true, home.state.value.moon?.waxing)
    }

    @Test
    fun each_open_place_opens_on_top_of_the_main_page() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        home.effects.test {
            home.onIntent(HomeIntent.OpenQuran)
            assertEquals(HomeEffect.Navigate(QuranHubKey), awaitItem())
            home.onIntent(HomeIntent.OpenDhikr)
            assertEquals(HomeEffect.Navigate(DhikrKey), awaitItem())
            home.onIntent(HomeIntent.OpenMoon)
            assertEquals(HomeEffect.Navigate(MoonKey), awaitItem())
            home.onIntent(HomeIntent.OpenAccount)
            assertEquals(HomeEffect.Navigate(AccountKey), awaitItem())
        }
    }

    @Test
    fun a_closed_place_says_soon_and_goes_nowhere() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        home.effects.test {
            home.onIntent(HomeIntent.OpenClosed(LockedPlace.Diyaa))
            assertTrue(home.state.value.soon)
            home.onIntent(HomeIntent.SoonShown)
            assertFalse(home.state.value.soon)
            expectNoEvents()
        }
    }

    @Test
    fun a_tap_on_a_locked_place_is_counted_by_the_places_name() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        home.onIntent(HomeIntent.OpenClosed(LockedPlace.Diyaa))
        home.onIntent(HomeIntent.OpenClosed(LockedPlace.Furqan))
        assertEquals(listOf("locked_tap{place=diyaa}", "locked_tap{place=furqan}"), sent.events)
    }

    @Test
    fun dhikr_is_open_it_says_nothing_of_soon_and_is_not_counted_as_a_locked_place() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        home.effects.test {
            home.onIntent(HomeIntent.OpenDhikr)
            assertEquals(HomeEffect.Navigate(DhikrKey), awaitItem())
        }
        assertFalse(home.state.value.soon)
        assertEquals(emptyList(), sent.events)
    }

    private fun city(id: Long, name: String, place: Place) =
        City(id, name, name, true, Country("XX", "بلد", "Country"), null, place, "Asia/Amman")

    private class Cities(private vararg val all: City) : CityRepository {
        override suspend fun search(query: String, limit: Int): List<City> = error("unused")
        override suspend fun largest(timeZone: String?, limit: Int): List<City> = error("unused")
        override suspend fun nearest(latitude: Double, longitude: Double): City = error("unused")
        override suspend fun byId(id: Long): City? = all.firstOrNull { it.id == id }
    }

    private class Prefs : PreferencesRepository {
        private val values = MutableStateFlow(emptyMap<String, String>())
        override fun observe(key: String): Flow<String?> = values.map { it[key] }
        override suspend fun put(key: String, value: String) {
            values.value += key to value
        }
        override suspend fun remove(key: String) {
            values.value -= key
        }
    }

    private companion object {
        const val MONTH = 29
        const val HALF_MONTH = 14.5

        /** The conjunction of 9 December 2026: the month after it is رجب. */
        val RAJAB_CONJUNCTION = Instant.parse("2026-12-09T00:52:00Z")
    }
}
