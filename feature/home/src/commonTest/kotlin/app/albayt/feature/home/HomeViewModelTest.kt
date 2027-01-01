package app.albayt.feature.home

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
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
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.navigation.AccountKey
import app.albayt.core.navigation.DhikrKey
import app.albayt.core.navigation.MoonKey
import app.albayt.core.navigation.QuranHubKey
import app.albayt.core.navigation.SignInKey
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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

        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = if ((place?.latitude ?: 0.0) < 0) 200.0 else 20.0, light = 250.0)
        override fun moonPath(place: Place, at: Instant): SkyPath = error("unused")
    }

    private val amman = city(250441, "عمّان", Place(31.955, 35.945))
    private val sydney = city(2147714, "سيدني", Place(-33.868, 151.207))
    private val prefs = Prefs()
    private val choice = CityChoice(prefs, Cities(amman, sydney), clock)

    /** A build with no service behind it, as every published build is, unless the test gives a [session]. */
    private fun viewModel(
        dispatchers: TestDispatcherProvider,
        session: Session = NoService.session,
        schedule: Schedule = NoService.schedule,
    ) = HomeViewModel(GetMoonToday(sky, clock), choice, dispatchers, session, schedule)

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
        assertEquals(20.0, home.state.value.moon?.stand?.north)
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
        assertEquals(200.0, home.state.value.moon?.stand?.north, "the moon leans as it is seen from the city")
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

    /** The page has two places, قُرآن and ذِكر, and both are open; the head opens the Moon and حسابي. */
    @Test
    fun each_place_opens_on_top_of_the_main_page() = runAppTest { dispatchers ->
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

    // ---- The head's way to the account (H1, H1c)

    @Test
    fun a_published_build_has_the_visitors_chip_as_it_always_had_and_it_opens_the_account() =
        runAppTest { dispatchers ->
            val home = viewModel(dispatchers)
            assertEquals(HomeAccount.Visitor, home.state.value.account, "from the first frame")
            testScheduler.advanceUntilIdle()
            assertEquals(HomeAccount.Visitor, home.state.value.account)
            home.effects.test {
                home.onIntent(HomeIntent.OpenAccount)
                assertEquals(HomeEffect.Navigate(AccountKey), awaitItem())
            }
        }

    @Test
    fun a_build_with_a_way_in_says_so_and_its_chip_opens_the_sign_in() = runAppTest { dispatchers ->
        val phone = StandInHouse().phone("this-phone")
        val home = viewModel(dispatchers, phone.session)
        assertEquals(HomeAccount.MaySignIn, home.state.value.account, "from the first frame")
        home.effects.test {
            home.onIntent(HomeIntent.OpenAccount)
            assertEquals(HomeEffect.Navigate(SignInKey), awaitItem())
        }
    }

    @Test
    fun a_signed_in_person_has_their_circle_which_follows_the_account_and_opens_it() = runAppTest { dispatchers ->
        val phone = StandInHouse().phone("this-phone")
        val home = viewModel(dispatchers, phone.session)
        phone.signInAs(Cast.omar)
        testScheduler.advanceUntilIdle()
        assertEquals(HomeAccount.Person("عمر", picture = null), home.state.value.account, "a letter, with no picture")
        home.effects.test {
            home.onIntent(HomeIntent.OpenAccount)
            assertEquals(HomeEffect.Navigate(AccountKey), awaitItem())
        }
        // A picture chosen on «صورتك», and a name changed in حسابي, reach the head by themselves.
        phone.account.setPicture(PICTURE)
        phone.account.setName("عمر الفاروق")
        testScheduler.advanceUntilIdle()
        assertEquals(HomeAccount.Person("عمر الفاروق", PICTURE), home.state.value.account)
        // Signed out, the head is a visitor's again.
        phone.session.signOut()
        testScheduler.advanceUntilIdle()
        assertEquals(HomeAccount.MaySignIn, home.state.value.account)
    }

    @Test
    fun a_person_signed_in_before_the_page_was_made_has_their_circle_in_its_first_frame() =
        runAppTest { dispatchers ->
            val phone = StandInHouse().phone("this-phone")
            phone.signInAs(Cast.sara)
            val home = viewModel(dispatchers, phone.session)
            assertEquals(HomeAccount.Person("سارة", Cast.sara.picture), home.state.value.account)
        }

    @Test
    fun a_person_who_has_not_chosen_a_name_yet_has_a_circle_with_no_letter() = runAppTest { dispatchers ->
        val phone = StandInHouse().phone("this-phone").holds(Cast.newcomer)
        val home = viewModel(dispatchers, phone.session)
        phone.session.signIn(SignInProvider.Google)
        testScheduler.advanceUntilIdle()
        assertEquals(HomeAccount.Person(name = null, picture = null), home.state.value.account)
    }

    // ---- ذِكر's row while a live is on air (H1b)

    @Test
    fun a_build_with_no_service_never_says_that_a_live_is_on_air() = runAppTest { dispatchers ->
        val home = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(false, home.state.value.liveOnAir)
    }

    @Test
    fun the_row_says_a_live_is_on_air_from_its_first_moment_to_its_end_and_not_before() = runAppTest { dispatchers ->
        val house = StandInHouse()
        val phone = house.phone("this-phone")
        val home = viewModel(dispatchers, phone.session, phone.schedule)
        testScheduler.advanceUntilIdle()
        assertEquals(false, home.state.value.liveOnAir, "three lives are to come, and none is on air")

        // Ten minutes before its hour the live is about to begin: that is not on air.
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        testScheduler.advanceUntilIdle()
        assertEquals(false, home.state.value.liveOnAir)

        // The reciter begins: the page learns it by itself, without being asked to look again.
        house.script.stepTo(LiveScript.BEGINS)
        testScheduler.advanceUntilIdle()
        assertEquals(true, home.state.value.liveOnAir)

        // A break is on air still, and so is a live that waits for a reciter whose connection dropped.
        house.script.stepTo(LiveScript.BREAK)
        testScheduler.advanceUntilIdle()
        assertEquals(true, home.state.value.liveOnAir)
        house.script.stepTo(LiveScript.RECITER_DROPS)
        testScheduler.advanceUntilIdle()
        assertEquals(true, home.state.value.liveOnAir)

        // It ends, and keeps its chat: nothing is on air.
        house.script.stepTo(LiveScript.ENDS)
        testScheduler.advanceUntilIdle()
        assertEquals(false, home.state.value.liveOnAir)
    }

    @Test
    fun a_live_already_on_air_when_the_page_is_made_is_on_its_first_frame() = runAppTest { dispatchers ->
        val house = StandInHouse()
        val phone = house.phone("this-phone")
        house.script.stepTo(LiveScript.BEGINS)
        val home = viewModel(dispatchers, phone.session, phone.schedule)
        assertEquals(true, home.state.value.liveOnAir)
    }

    @Test
    fun a_schedule_that_cannot_be_known_says_nothing_is_on_air_though_one_was() = runAppTest { dispatchers ->
        val house = StandInHouse()
        val phone = house.phone("this-phone")
        val home = viewModel(dispatchers, phone.session, phone.schedule)
        house.script.stepTo(LiveScript.BEGINS)
        testScheduler.advanceUntilIdle()
        assertEquals(true, home.state.value.liveOnAir)

        // The service stops answering: what was last known is not said, since the live may be over.
        house.failWith(Cause.Service)
        testScheduler.advanceUntilIdle()
        assertEquals(false, home.state.value.liveOnAir, "the row never says «مباشر» by a guess")

        house.failWith(null)
        testScheduler.advanceUntilIdle()
        assertEquals(true, home.state.value.liveOnAir)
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

        const val PICTURE = 30

        /** The conjunction of 9 December 2026: the month after it is رجب. */
        val RAJAB_CONJUNCTION = Instant.parse("2026-12-09T00:52:00Z")
    }
}
