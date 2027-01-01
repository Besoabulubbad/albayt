package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.platform.GeoPoint
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Where the moon is now (design v10 H7), over a fixed sky and a compass turned by hand. */
class MoonNowViewModelTest {

    private var now = BoardEvening.at

    private val clock = object : AppClock {
        override val timeZone: TimeZone = BoardEvening.zone
        override fun now(): Instant = now
    }

    /** The board's evening: the moon is in the east and climbs a degree every five minutes. */
    private val sky = object : SkyRepository {
        override fun moon(at: Instant) = MoonState(at, 175.3, MoonPhaseName.Full, 0.9974, 356_980.0)
        override fun nextNewMoon(after: Instant): Instant = error("unused")
        override fun lunarNight(place: Place, at: Instant): LunarNight? = BoardEvening.night

        override fun moonPosition(place: Place, at: Instant) =
            SkyPosition(at, azimuth = 87.0, altitude = 55.2 + (at - BoardEvening.at).inWholeMinutes / 5.0)

        override fun moonStand(place: Place?, at: Instant) =
            BoardEvening.moon.stand
        override fun moonPath(place: Place, at: Instant): SkyPath = SkyPath(
            rise = BoardEvening.rise,
            set = BoardEvening.set,
            highest = BoardEvening.highest,
            riseAngle = 58.0,
            points = listOf(SkyPosition(at, 87.0, 55.2)),
        )
    }

    private val amman = BoardEvening.amman
    private val choice = CityChoice(FakePrefs(), FakeCities(amman), clock)

    private fun viewModel(dispatchers: TestDispatcherProvider, compass: FakeCompass = FakeCompass()) =
        MoonNowViewModel(GetMoonTonight(sky, clock), choice, compass, clock, dispatchers)

    @Test
    fun the_page_says_where_the_moon_is_over_the_chosen_city() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = viewModel(dispatchers)
        assertEquals(MoonNowUiState(compass = true), page.state.value, "nothing is shown before it is computed")
        testScheduler.advanceUntilIdle()
        val state = page.state.value
        val moon = assertNotNull(state.sky)
        assertEquals(amman, moon.city)
        assertTrue(moon.up)
        assertEquals(87.0, moon.now.azimuth)
        assertEquals(55.2, moon.now.altitude)
        assertEquals(BoardEvening.at, state.asOf)
        assertFalse(state.unavailable)
    }

    @Test
    fun the_compass_is_followed_in_whole_degrees_for_the_citys_part_of_the_earth() = runAppTest { dispatchers ->
        choice.choose(amman)
        val compass = FakeCompass()
        val page = viewModel(dispatchers, compass)
        testScheduler.advanceUntilIdle()
        assertNull(page.state.value.heading, "no heading before the compass has said one")
        assertEquals(GeoPoint(31.955, 35.945), compass.near, "asked for true north at the city")

        page.state.test {
            assertNull(awaitItem().heading)
            compass.turn(59.6f)
            assertEquals(60f, awaitItem().heading)
            // A reading that rounds to the same degree changes nothing.
            compass.turn(60.3f)
            compass.turn(359.7f)
            assertEquals(0f, awaitItem().heading, "a full turn is north again")
            expectNoEvents()
        }
    }

    @Test
    fun a_phone_with_no_compass_is_not_asked_for_one() = runAppTest { dispatchers ->
        choice.choose(amman)
        val compass = FakeCompass(available = false)
        val page = viewModel(dispatchers, compass)
        testScheduler.advanceUntilIdle()
        val state = page.state.value
        assertFalse(state.compass)
        assertNull(state.heading)
        assertNotNull(state.sky, "the direction is still given, in words")
        assertEquals(0, compass.followed)
    }

    @Test
    fun each_minute_the_moons_place_is_read_again() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        now += 10.minutes
        page.onIntent(MoonNowIntent.Tick)
        testScheduler.advanceUntilIdle()
        assertEquals(57.2, page.state.value.sky?.now?.altitude)
        assertEquals(BoardEvening.at + 10.minutes, page.state.value.asOf)
    }

    @Test
    fun without_a_city_there_is_nothing_to_point_at() = runAppTest { dispatchers ->
        val compass = FakeCompass()
        val page = viewModel(dispatchers, compass)
        testScheduler.advanceUntilIdle()
        assertNull(page.state.value.sky)
        assertTrue(page.state.value.unavailable)
        assertEquals(0, compass.followed)
    }

    @Test
    fun back_leaves_the_page() = runAppTest { dispatchers ->
        val page = viewModel(dispatchers)
        page.effects.test {
            page.onIntent(MoonNowIntent.Back)
            assertEquals(MoonPageEffect.Back, awaitItem())
        }
    }
}
