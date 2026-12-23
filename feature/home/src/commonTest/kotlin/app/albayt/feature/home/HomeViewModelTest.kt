package app.albayt.feature.home

import app.albayt.core.common.AppClock
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.GetMoonToday
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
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

        override fun lunarNight(place: Place, at: Instant) = LunarNight(23, at, at, at)
    }

    private fun viewModel(dispatchers: TestDispatcherProvider) = HomeViewModel(GetMoonToday(sky, clock), dispatchers)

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
            home.onIntent(HomeIntent.OpenClosed)
            assertTrue(home.state.value.soon)
            home.onIntent(HomeIntent.SoonShown)
            assertFalse(home.state.value.soon)
            expectNoEvents()
        }
    }

    private companion object {
        const val MONTH = 29
        const val HALF_MONTH = 14.5
    }
}
