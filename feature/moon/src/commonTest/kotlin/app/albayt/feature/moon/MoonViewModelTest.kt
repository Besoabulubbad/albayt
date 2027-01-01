package app.albayt.feature.moon

import app.albayt.core.common.AppClock
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.StarsRepository
import app.albayt.core.domain.ChosenMoment
import app.albayt.core.domain.CityChoice
import app.albayt.core.domain.GetMoonTonight
import app.albayt.core.domain.GetStarsAroundMoon
import app.albayt.core.domain.MoonReminderKind
import app.albayt.core.domain.MoonReminderSettings
import app.albayt.core.model.Country
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonState
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.SkyStar
import app.albayt.core.navigation.MoonCrescentKey
import app.albayt.core.navigation.MoonMomentsKey
import app.albayt.core.navigation.MoonMonthKey
import app.albayt.core.navigation.MoonNowKey
import app.albayt.core.navigation.MoonSunKey
import app.albayt.core.navigation.MoonWhyKey
import app.albayt.core.platform.GeoPoint
import app.albayt.core.platform.LocationAnswer
import app.albayt.core.testing.FakeLocationProvider
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** The Moon page over its real use cases, a fixed sky and a short city list. */
class MoonViewModelTest {

    private var now = BoardEvening.at
    private var night: LunarNight? = BoardEvening.night

    private val clock = object : AppClock {
        override val timeZone: TimeZone = BoardEvening.zone
        override fun now(): Instant = now
    }

    /** The board's evening: the moon rose at 4:49, climbs a degree every five minutes, and sets in the morning. */
    private val sky = object : SkyRepository {
        var asked = 0

        override fun moon(at: Instant) = MoonState(at, 175.3, MoonPhaseName.Full, 0.9974, 356_980.0)

        override fun nextNewMoon(after: Instant): Instant = error("unused")

        override fun lunarNight(place: Place, at: Instant): LunarNight? = night

        override fun moonPosition(place: Place, at: Instant): SkyPosition {
            asked++
            return SkyPosition(at, azimuth = 87.0, altitude = 55.2 + (at - BoardEvening.at).inWholeMinutes / 5.0)
        }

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

    /** One star, as far to the right as the city is north; none of it where the stars cannot be read. */
    private val around = object : StarsRepository {
        var broken = false

        override suspend fun aroundMoon(place: Place?, at: Instant): List<SkyStar> {
            check(!broken) { "no stars" }
            return listOf(SkyStar(across = place?.latitude ?: 0.0, up = 1.0, magnitude = 2.0, warmth = 0.0))
        }
    }

    private val jordan = BoardEvening.jordan
    private val amman = BoardEvening.amman
    private val irbid = city(248946, "إربد", jordan, Place(32.556, 35.850), "Asia/Amman")
    private val jerash = city(248923, "جرش", jordan, Place(32.281, 35.899), "Asia/Amman")
    private val arabia = Country("SA", "المملكة العربية السعودية", "Saudi Arabia")
    private val mecca = city(104515, "مكة المكرمة", arabia, Place(21.427, 39.826), "Asia/Riyadh")

    private val prefs = FakePrefs()
    private val cities = FakeCities(amman, mecca, irbid, jerash)
    private val choice = CityChoice(prefs, cities, clock)
    private val location = FakeLocationProvider()
    private var calendar = BoardCalendar()

    private var reminders = FakeReminders()

    private fun viewModel(dispatchers: TestDispatcherProvider) = MoonViewModel(
        GetMoonTonight(sky, clock),
        GetStarsAroundMoon(around, clock),
        doorsOver(calendar, sky, clock),
        choice,
        location,
        remindingOver(prefs, reminders),
        dispatchers,
    )

    // ---- The stars

    @Test
    fun the_stars_are_those_around_the_moon_as_the_city_sees_it() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(0.0, moon.state.value.stars.single().across)
        choice.choose(amman)
        testScheduler.advanceUntilIdle()
        assertEquals(amman.place.latitude, moon.state.value.stars.single().across)
    }

    @Test
    fun stars_that_cannot_be_read_leave_the_page_whole_without_them() = runAppTest { dispatchers ->
        around.broken = true
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(0.9974, moon.state.value.moon?.litFraction)
        assertEquals(emptyList(), moon.state.value.stars)
    }

    // ---- The reminders

    @Test
    fun the_three_reminders_are_off_until_turned_on_and_are_kept() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(RemindingState(), moon.state.value.reminding, "nothing is on, and the sheet is closed")

        moon.onIntent(MoonIntent.OpenReminders)
        assertEquals(true, moon.state.value.reminding?.open)
        moon.onIntent(MoonIntent.Remind(MoonReminderKind.Crescent, on = true))
        moon.onIntent(MoonIntent.Remind(MoonReminderKind.Eclipses, on = true))
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(MoonReminderKind.Crescent, MoonReminderKind.Eclipses), moon.state.value.reminding?.kinds)
        moon.onIntent(MoonIntent.Remind(MoonReminderKind.Crescent, on = false))
        moon.onIntent(MoonIntent.CloseReminders)
        testScheduler.advanceUntilIdle()
        assertEquals(RemindingState(setOf(MoonReminderKind.Eclipses), open = false), moon.state.value.reminding)

        // Another opening of the page finds what was turned on.
        val again = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertEquals(setOf(MoonReminderKind.Eclipses), again.state.value.reminding?.kinds)
    }

    @Test
    fun choosing_another_city_turns_the_moments_bells_off_and_keeps_the_three_kinds() = runAppTest { dispatchers ->
        choice.choose(amman)
        val settings = MoonReminderSettings(prefs)
        settings.set(MoonReminderKind.FullMoon, on = true)
        settings.choose(ChosenMoment("MoonNearPlanet@1", BoardEvening.at + 4.days, "القمر قرب المشتري", "٩:٤٩ م"))
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()

        // The same city again changes nothing.
        moon.onIntent(MoonIntent.Choose(amman))
        testScheduler.advanceUntilIdle()
        assertEquals(1, settings.choices.first().moments.size)

        // Another city: the bell's time and words were Amman's.
        moon.onIntent(MoonIntent.Choose(mecca))
        testScheduler.advanceUntilIdle()
        assertEquals(emptyList(), settings.choices.first().moments)
        assertEquals(setOf(MoonReminderKind.FullMoon), settings.choices.first().kinds)
    }

    @Test
    fun a_build_that_cannot_remind_has_no_bell() = runAppTest { dispatchers ->
        reminders = FakeReminders(supported = false)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.reminding)
        moon.onIntent(MoonIntent.OpenReminders)
        assertNull(moon.state.value.reminding)
    }

    // ---- Tonight

    @Test
    fun nothing_is_shown_before_the_moon_is_computed() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        assertEquals(MoonUiState(reminding = RemindingState()), moon.state.value)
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
    fun a_minute_on_the_page_reads_the_moon_again_and_leaves_the_doors() = runAppTest { dispatchers ->
        choice.choose(amman)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        val doors = assertNotNull(moon.state.value.doors)
        now += 1.hours
        moon.onIntent(MoonIntent.Tick)
        testScheduler.advanceUntilIdle()
        assertEquals(67.2, moon.state.value.moon?.sky?.now?.altitude)
        assertTrue(doors === moon.state.value.doors, "the doors change by the night, not by the minute")
    }

    // ---- The doors

    @Test
    fun without_a_city_there_are_no_doors() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.doors)
    }

    @Test
    fun with_a_city_the_doors_say_the_month_the_next_crescent_and_the_nearest_moment() = runAppTest { dispatchers ->
        choice.choose(amman)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        val doors = assertNotNull(moon.state.value.doors)
        assertEquals(amman.id, doors.cityId)
        assertEquals(HijriMonth.Rajab, doors.month?.name)
        assertEquals(30, doors.month?.nights?.size)
        assertEquals(HijriMonth.Shaban, doors.crescent?.month)
        assertEquals(16, doors.crescent?.nightsAway)
        // Tonight's moonrise against the sunset: 48 minutes before it.
        assertEquals(-47.94, doors.rise?.afterSunsetMinutes)
        assertTrue(doors.moments?.moments?.first() is NotableMoment.FullMoonDistance)
    }

    @Test
    fun where_the_month_cannot_be_counted_its_door_and_the_crescents_are_gone() = runAppTest { dispatchers ->
        calendar = BoardCalendar(countable = { false })
        night = null
        choice.choose(amman)
        val moon = viewModel(dispatchers)
        testScheduler.advanceUntilIdle()
        val doors = assertNotNull(moon.state.value.doors)
        assertNull(doors.month)
        assertNull(doors.crescent)
        assertNull(doors.rise)
        assertNotNull(doors.moments, "the moments need no count of nights")
    }

    @Test
    fun each_door_opens_its_page_on_top_of_this_one() = runAppTest { dispatchers ->
        val moon = viewModel(dispatchers)
        moon.effects.test {
            val pages = listOf(
                MoonDoor.WithSun to MoonSunKey,
                MoonDoor.Month to MoonMonthKey,
                MoonDoor.Crescent to MoonCrescentKey,
                MoonDoor.Why to MoonWhyKey,
                MoonDoor.Moments to MoonMomentsKey,
            )
            assertEquals(MoonDoor.entries, pages.map { it.first }, "every door, in the board's order")
            pages.forEach { (door, key) ->
                moon.onIntent(MoonIntent.Open(door))
                assertEquals(MoonEffect.Open(key), awaitItem())
            }
            // «دلّني» on the card of where the moon is now.
            moon.onIntent(MoonIntent.Guide)
            assertEquals(MoonEffect.Open(MoonNowKey), awaitItem())
        }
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
        location.answer = LocationAnswer.Here(GeoPoint(32.28, 35.90)) // near Jerash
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
        location.answer = LocationAnswer.NotAllowed
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.effects.test {
            moon.onIntent(MoonIntent.UseLocation)
            assertEquals(MoonEffect.AskLocation, awaitItem())
        }
        assertFalse(moon.state.value.cities?.locating == true, "nothing is found before the answer")
        location.answer = LocationAnswer.Here(GeoPoint(32.28, 35.90))
        moon.onIntent(MoonIntent.LocationAnswered(allowed = true))
        testScheduler.advanceUntilIdle()
        assertNull(moon.state.value.cities)
        assertEquals(jerash, moon.state.value.moon?.sky?.city)
    }

    @Test
    fun a_no_says_so_on_the_row_and_the_list_stays() = runAppTest { dispatchers ->
        location.answer = LocationAnswer.NotAllowed
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        testScheduler.advanceUntilIdle()
        moon.onIntent(MoonIntent.UseLocation)
        moon.onIntent(MoonIntent.LocationAnswered(allowed = false))
        testScheduler.advanceUntilIdle()
        val sheet = assertNotNull(moon.state.value.cities)
        assertEquals(LocationTrouble.NotAllowed, sheet.trouble)
        assertFalse(sheet.locating)
        assertEquals(listOf(amman, irbid, jerash), sheet.cities)
        assertTrue(prefs.kept().isEmpty())
        // A city can still be chosen by hand.
        moon.onIntent(MoonIntent.Choose(amman))
        testScheduler.advanceUntilIdle()
        assertEquals(amman, moon.state.value.moon?.sky?.city)
    }

    @Test
    fun each_reason_there_is_no_place_is_told_apart_and_can_be_tried_again() = runAppTest { dispatchers ->
        val reasons = mapOf(
            LocationAnswer.TurnedOff to LocationTrouble.TurnedOff,
            LocationAnswer.NoPlace to LocationTrouble.NoPlace,
            // The leave was given and taken back before the phone looked.
            LocationAnswer.NotAllowed to LocationTrouble.NotAllowed,
        )
        reasons.forEach { (answer, trouble) ->
            location.answer = answer
            val moon = viewModel(dispatchers)
            moon.onIntent(MoonIntent.OpenCities)
            testScheduler.advanceUntilIdle()
            moon.onIntent(MoonIntent.LocationAnswered(allowed = true))
            testScheduler.advanceUntilIdle()
            assertEquals(trouble, moon.state.value.cities?.trouble)
            assertFalse(moon.state.value.cities?.locating == true)
        }
        val moon = viewModel(dispatchers)
        moon.onIntent(MoonIntent.OpenCities)
        location.answer = LocationAnswer.TurnedOff
        moon.onIntent(MoonIntent.UseLocation)
        testScheduler.advanceUntilIdle()
        location.answer = LocationAnswer.Here(GeoPoint(32.28, 35.90))
        moon.onIntent(MoonIntent.UseLocation)
        assertNull(moon.state.value.cities?.trouble, "trying again takes the words back")
        testScheduler.advanceUntilIdle()
        assertEquals(jerash, moon.state.value.moon?.sky?.city)
    }
}
