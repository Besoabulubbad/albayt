package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.data.MonthCountStore
import app.albayt.core.data.SkyRepository
import app.albayt.core.domain.ChosenMoment
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonMonth
import app.albayt.core.domain.GetMoonRoad
import app.albayt.core.domain.GetMoonWithSun
import app.albayt.core.domain.GetNextCrescent
import app.albayt.core.domain.GetNotableMoments
import app.albayt.core.domain.MomentReminderTime
import app.albayt.core.domain.MonthCountChoice
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.domain.NightName
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.RoadStar
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.StarGroup
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The moon's month, its next crescent and its notable moments (design v10 H5, H6, H10) over the board's calendar. */
class MoonPagesViewModelTest {

    private val clock = object : AppClock {
        override val timeZone: TimeZone = BoardEvening.zone
        override fun now(): Instant = BoardEvening.at
    }

    private val sky = object : SkyRepository {
        override fun moon(at: Instant): MoonState = error("unused")
        override fun nextNewMoon(after: Instant): Instant = error("unused")

        /** The board's night for any moment of it; for another, the night that began at that evening's sunset. */
        override fun lunarNight(place: Place, at: Instant): LunarNight? {
            val began = nightBegan(at)
            return BoardEvening.night.let { if (began == it.began) it else it.copy(number = 1, began = began) }
        }

        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")
        override fun moonStand(place: Place?, at: Instant) =
            BoardEvening.moon.stand
        override fun moonPath(place: Place, at: Instant): SkyPath = BoardSky.moonPath
    }

    /** The test's sun sets at the same moment every evening: the sunset at or before [at]. */
    private fun nightBegan(at: Instant): Instant {
        val first = BoardEvening.night.began
        val days = floor((at - first) / 1.days).toInt()
        return first + days.days
    }

    private val amman = BoardEvening.amman
    private val prefs = FakePrefs()
    private val choice = CityChoice(prefs, FakeCities(amman), clock)
    private var reminders = FakeReminders()

    private fun crescentPage(dispatchers: TestDispatcherProvider, calendar: BoardCalendar = BoardCalendar()) =
        MoonCrescentViewModel(
            GetNextCrescent(calendar, sky, clock),
            choice,
            remindingOver(prefs, reminders),
            dispatchers,
        )

    private fun momentsPage(dispatchers: TestDispatcherProvider) = MoonMomentsViewModel(
        GetNotableMoments(BoardCalendar(), sky, clock),
        choice,
        remindingOver(prefs, reminders),
        MomentReminderTime(sky),
        dispatchers,
    )

    /** The sunset that begins the night [moment] falls in, by the test's sky. */
    private fun nightOf(moment: Instant): Instant = nightBegan(moment)

    // ---- The month

    private fun month(dispatchers: TestDispatcherProvider, calendar: BoardCalendar = BoardCalendar()) =
        MoonMonthViewModel(GetMoonMonth(calendar, clock), choice, MonthCountChoice(MonthCountStore(prefs)), dispatchers)

    @Test
    fun the_month_opens_on_tonight_with_every_night_of_it() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = month(dispatchers)
        assertEquals(MoonMonthUiState(), page.state.value, "nothing is shown before the month is computed")
        testScheduler.advanceUntilIdle()
        val shown = assertNotNull(page.state.value.month)
        assertEquals(HijriMonth.Rajab, shown.name)
        assertEquals(30, shown.nights.size)
        assertEquals(15, shown.tonight)
        assertEquals(14, page.state.value.selected, "the card opens on tonight, the fifteenth night")
        assertEquals(NightName.Full, shown.nights[page.state.value.selected].name)
        assertFalse(page.state.value.unavailable)
    }

    @Test
    fun a_tap_on_a_night_shows_that_night() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = month(dispatchers)
        testScheduler.advanceUntilIdle()
        page.onIntent(MoonMonthIntent.Select(29))
        assertEquals(29, page.state.value.selected)
        assertFalse(page.state.value.month!!.nights[29].moon.seen, "the last night's moon is never up in the dark")
        // A place outside the month is the nearest night of it.
        page.onIntent(MoonMonthIntent.Select(99))
        assertEquals(29, page.state.value.selected)
    }

    @Test
    fun the_arrows_go_to_the_month_before_and_after_and_open_on_its_first_night() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = month(dispatchers)
        testScheduler.advanceUntilIdle()
        val rajab = assertNotNull(page.state.value.month)
        page.onIntent(MoonMonthIntent.Later)
        testScheduler.advanceUntilIdle()
        val later = assertNotNull(page.state.value.month)
        assertTrue(later.nights.first().night.began > rajab.nights.last().night.began)
        assertNull(later.tonight, "no night of another month is tonight")
        assertEquals(0, page.state.value.selected)
        page.onIntent(MoonMonthIntent.Earlier)
        testScheduler.advanceUntilIdle()
        assertEquals(15, page.state.value.month?.tonight, "back in the month now, tonight is marked again")
        assertEquals(14, page.state.value.selected)
    }

    @Test
    fun the_row_of_the_count_opens_the_moons_settings_and_a_changed_count_shows_the_month_now() =
        runAppTest { dispatchers ->
            choice.choose(amman)
            val page = month(dispatchers)
            testScheduler.advanceUntilIdle()
            page.effects.test {
                page.onIntent(MoonMonthIntent.OpenSettings)
                assertEquals(MoonMonthEffect.OpenSettings, awaitItem())
            }
            // Another month is on the page when the count is changed on the page the row opened.
            page.onIntent(MoonMonthIntent.Later)
            testScheduler.advanceUntilIdle()
            assertNull(page.state.value.month?.tonight)
            MonthCountChoice(MonthCountStore(prefs)).choose(MonthCount.FullMoon)
            testScheduler.advanceUntilIdle()
            // The month is counted anew, and it is the month now, open on tonight.
            assertEquals(15, page.state.value.month?.tonight)
            assertEquals(14, page.state.value.selected)
        }

    @Test
    fun an_arrow_towards_a_month_that_cannot_be_counted_does_nothing() = runAppTest { dispatchers ->
        // Far in the north: the month after falls in days without a sunset.
        val ends = Instant.parse("2027-01-08T14:48:12Z")
        choice.choose(amman)
        val page = month(dispatchers, BoardCalendar(countable = { it < ends }))
        testScheduler.advanceUntilIdle()
        val rajab = assertNotNull(page.state.value.month)
        assertNull(rajab.later)
        page.onIntent(MoonMonthIntent.Later)
        testScheduler.advanceUntilIdle()
        assertEquals(rajab, page.state.value.month)
    }

    @Test
    fun without_a_city_or_a_count_the_month_is_unavailable() = runAppTest { dispatchers ->
        val nowhere = month(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonMonthUiState(unavailable = true), nowhere.state.value)
        choice.choose(amman)
        val polar = month(dispatchers, BoardCalendar(countable = { false }))
        testScheduler.advanceUntilIdle()
        // With a city the page knows why, and says so (round 4, point 10); without one it does not.
        assertEquals(MoonMonthUiState(unavailable = true, noNights = true), polar.state.value)
    }

    @Test
    fun back_leaves_the_month() = runAppTest { dispatchers ->
        val page = month(dispatchers)
        page.effects.test {
            page.onIntent(MoonMonthIntent.Back)
            assertEquals(MoonMonthEffect.Back, awaitItem())
        }
    }

    // ---- The next crescent

    @Test
    fun the_crescent_page_has_the_evening_to_look_and_its_neighbours() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = crescentPage(dispatchers)
        assertEquals(MoonCrescentUiState(), page.state.value)
        testScheduler.advanceUntilIdle()
        val crescent = assertNotNull(page.state.value.crescent)
        assertEquals(HijriMonth.Shaban, crescent.month)
        assertEquals(16, crescent.nightsAway)
        assertTrue(crescent.hardToSee)
        assertEquals(BoardMonth.shaban.first, crescent.first)
        page.effects.test {
            page.onIntent(MoonCrescentIntent.Back)
            assertEquals(MoonPageEffect.Back, awaitItem())
        }
    }

    @Test
    fun the_crescents_switch_is_the_reminder_of_the_first_night() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = crescentPage(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(false, page.state.value.remind, "off until turned on")
        page.onIntent(MoonCrescentIntent.Remind(on = true))
        testScheduler.advanceUntilIdle()
        assertEquals(true, page.state.value.remind)
        // It is the same reminder as «ليلة الهلال» on the sheet «نبّهني».
        assertEquals(setOf(MoonReminderKind.Crescent), MoonReminderSettings(prefs).choices.first().kinds)
        page.onIntent(MoonCrescentIntent.Remind(on = false))
        testScheduler.advanceUntilIdle()
        assertEquals(false, page.state.value.remind)
    }

    @Test
    fun a_build_that_cannot_remind_draws_no_switch_and_no_bells() = runAppTest { dispatchers ->
        choice.choose(amman)
        reminders = FakeReminders(supported = false)
        val crescent = crescentPage(dispatchers)
        val moments = momentsPage(dispatchers)
        testScheduler.advanceUntilIdle()
        assertNull(crescent.state.value.remind)
        assertEquals(emptyMap(), moments.state.value.bells)
    }

    @Test
    fun where_the_first_night_cannot_be_found_the_crescent_page_is_unavailable() = runAppTest { dispatchers ->
        choice.choose(amman)
        val calendar = BoardCalendar(countable = { false })
        val page = crescentPage(dispatchers, calendar)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonCrescentUiState(unavailable = true, noNights = true, remind = false), page.state.value)
    }

    // ---- Notable moments

    @Test
    fun the_moments_page_lists_what_is_ahead_for_the_city() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = momentsPage(dispatchers)
        assertEquals(MoonMomentsUiState(), page.state.value)
        testScheduler.advanceUntilIdle()
        val ahead = assertNotNull(page.state.value.moments)
        assertEquals(BoardMonth.moments.moments, ahead.moments, "the eclipse beyond twelve months is listed once")
        assertEquals(amman, ahead.city)
        page.effects.test {
            page.onIntent(MoonMomentsIntent.Back)
            assertEquals(MoonPageEffect.Back, awaitItem())
        }
    }

    @Test
    fun a_moment_has_a_bell_while_its_reminder_is_still_ahead() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = momentsPage(dispatchers)
        testScheduler.advanceUntilIdle()
        val rows = momentRows(BoardMonth.moments.moments)
        val bells = page.state.value.bells
        // Tonight's full moon is said at tonight's sunset, which has passed: it has no bell.
        assertFalse(rows.first().key in bells, "the winter full moon of the night that has begun")
        assertEquals(rows.drop(1).map { it.key }.toSet(), bells.keys, "every later row has one")
        // An eclipse is said an hour before it begins; anything else at the sunset that begins its night.
        val solar = rows.first { it.moments.first() is NotableMoment.SolarEclipse }
        val eclipse = solar.moments.first() as NotableMoment.SolarEclipse
        assertEquals(eclipse.begins - 1.hours, bells[solar.key])
        val jupiter = rows.first { it.moments.first() is NotableMoment.MoonNearPlanet }
        assertEquals(nightOf(jupiter.at), bells[jupiter.key])
    }

    @Test
    fun a_bell_turned_on_keeps_the_rows_words_for_its_moment() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = momentsPage(dispatchers)
        testScheduler.advanceUntilIdle()
        val jupiter = momentRows(
            BoardMonth.moments.moments,
        ).first { it.moments.first() is NotableMoment.MoonNearPlanet }
        assertEquals(emptySet(), page.state.value.rung)

        page.onIntent(MoonMomentsIntent.Bell(jupiter.key, on = true, "القمر قرب المشتري", "الأحد ٢٧ ديسمبر ، ٩:٤٩ م"))
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(jupiter.key), page.state.value.rung)
        val kept = MoonReminderSettings(prefs).choices.first().moments.single()
        assertEquals(
            ChosenMoment(jupiter.key, nightOf(jupiter.at), "القمر قرب المشتري", "الأحد ٢٧ ديسمبر ، ٩:٤٩ م"),
            kept,
        )

        page.onIntent(MoonMomentsIntent.Bell(jupiter.key, on = false, "", ""))
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), page.state.value.rung)
        assertEquals(emptyList(), MoonReminderSettings(prefs).choices.first().moments)
        // A bell of a row that has none does nothing.
        page.onIntent(MoonMomentsIntent.Bell("nothing", on = true, "", ""))
        testScheduler.advanceUntilIdle()
        assertEquals(emptySet(), page.state.value.rung)
    }

    @Test
    fun without_a_city_the_moments_page_is_unavailable() = runAppTest { dispatchers ->
        val page = momentsPage(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonMomentsUiState(unavailable = true), page.state.value)
    }

    // ---- The moon with the sun, and why it changes

    @Test
    fun the_page_of_the_moon_with_the_sun_has_tonights_rise_the_paths_and_both_weeks() = runAppTest { dispatchers ->
        choice.choose(amman)
        val page = MoonSunViewModel(GetMoonWithSun(BoardStars(), sky, BoardCalendar(), clock), choice, dispatchers)
        assertEquals(MoonSunUiState(), page.state.value)
        testScheduler.advanceUntilIdle()
        val sun = assertNotNull(page.state.value.sun)
        assertEquals(15, sun.night.number)
        assertEquals(-47.94, sun.tonight?.afterSunsetMinutes, "the moon rose 48 minutes before sunset")
        assertEquals(23.61, sun.tomorrow?.afterSunsetMinutes, "and tomorrow rises 24 minutes after it")
        assertTrue(sun.allNight)
        assertTrue(sun.winterFullMoon)
        assertEquals(listOf(13, 14, 15, 16, 17, 18, 19), sun.week.nights.map { it.night.number })
        assertEquals(15, sun.week.tonight)
        val autumn = assertNotNull(sun.autumnWeek)
        assertEquals(listOf(14, 15, 16, 17, 18, 19, 20), autumn.nights.map { it.night.number })
        assertEquals(26.3, autumn.leastDelay)
        assertEquals(16, autumn.nearestSunset?.night?.number)
        assertEquals(3, autumn.nightsNearSunset, "three nights in a row within forty minutes of sunset")
        page.effects.test {
            page.onIntent(MoonPageIntent.Back)
            assertEquals(MoonPageEffect.Back, awaitItem())
        }
    }

    @Test
    fun where_nights_cannot_be_counted_the_moon_with_the_sun_is_unavailable() = runAppTest { dispatchers ->
        choice.choose(amman)
        val polar = object : SkyRepository by sky {
            override fun lunarNight(place: Place, at: Instant): LunarNight? = null
        }
        val getSun = GetMoonWithSun(BoardStars(countable = false), polar, BoardCalendar(), clock)
        val page = MoonSunViewModel(getSun, choice, dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonSunUiState(unavailable = true, noNights = true), page.state.value)
    }

    @Test
    fun the_page_of_why_it_changes_has_the_angle_the_road_and_tonights_delay() = runAppTest { dispatchers ->
        choice.choose(amman)
        val moon = object : SkyRepository by sky {
            override fun moon(at: Instant) = MoonState(at, 175.95, MoonPhaseName.Full, 0.9974, 356_980.0)
        }
        val page = MoonWhyViewModel(GetMoonRoad(BoardStars(), moon, clock), choice, dispatchers)
        assertEquals(MoonWhyUiState(), page.state.value)
        testScheduler.advanceUntilIdle()
        val road = assertNotNull(page.state.value.road)
        assertEquals(175.95, road.phaseAngle)
        assertEquals(MoonPhaseName.Full, road.phase)
        assertEquals(StarGroup.Taurus, road.road.moon.stretch)
        assertEquals(RoadStar.Elnath, road.road.nearestStar.star)
        assertEquals(63.64, road.delayMinutes, "tonight the moon rises an hour and four minutes later")
    }

    @Test
    fun without_a_city_the_two_pages_are_unavailable() = runAppTest { dispatchers ->
        val sunPage = MoonSunViewModel(GetMoonWithSun(BoardStars(), sky, BoardCalendar(), clock), choice, dispatchers)
        val whyPage = MoonWhyViewModel(GetMoonRoad(BoardStars(), sky, clock), choice, dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(MoonSunUiState(unavailable = true), sunPage.state.value)
        assertEquals(MoonWhyUiState(unavailable = true), whyPage.state.value)
    }

    // ---- The rows of the moments

    @Test
    fun the_names_of_one_full_moon_are_one_row_with_the_seasons_name_first() {
        val rows = momentRows(BoardMonth.moments.moments)
        val first = rows.first()
        assertEquals(2, first.moments.size)
        assertTrue(first.moments[0] is NotableMoment.WinterFullMoon, "«بدر الشتاء» is said before «أقرب بدر»")
        assertTrue(first.moments[1] is NotableMoment.FullMoonDistance)
        // Every other moment is a row of its own, in time order.
        assertEquals(BoardMonth.moments.moments.size - 1, rows.size)
        assertEquals(rows.map { it.at }.sorted(), rows.map { it.at })
        assertTrue(rows.drop(1).all { it.moments.size == 1 })
    }

    @Test
    fun a_moment_in_the_night_now_is_tonight_and_no_other_is() {
        val ahead = BoardMonth.moments
        val rows = momentRows(ahead.moments)
        assertTrue(ahead.isTonight(rows[0]), "the full moon of 4:28 in the morning falls in tonight")
        assertFalse(ahead.isTonight(rows[1]))
        assertFalse(ahead.copy(tonight = null).isTonight(rows[0]), "where nights cannot be counted nothing is tonight")
    }
}
