package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.PreferencesRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MonthNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.NextEclipses
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.Planet
import app.albayt.core.model.Road
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.SolarEclipseKind
import app.albayt.core.model.UpSpan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The moon's reminders (design v10 H4c): what is kept of the person's choices, and what is planned from them. */
class MoonRemindersTest {

    // The board's evening: Amman, Wednesday 23 December 2026, 9:41, the fifteenth night of رجب.
    private val now = Instant.parse("2026-12-23T18:41:00Z")
    private val zone = TimeZone.of("Asia/Amman")
    private val clock = object : AppClock {
        override val timeZone: TimeZone = zone
        override fun now(): Instant = now
    }
    private val amman = City(
        250441,
        "عمّان",
        "Amman",
        true,
        Country("JO", "الأردن", "Jordan"),
        null,
        Place(31.955, 35.945),
        "Asia/Amman",
    )

    // ---- What is kept

    @Test
    fun nothing_is_on_until_the_person_turns_it_on() = runTest {
        assertEquals(MoonReminderChoices(), MoonReminderSettings(Prefs()).choices.first())
    }

    @Test
    fun the_kinds_turned_on_are_kept_each_on_its_own() = runTest {
        val prefs = Prefs()
        val settings = MoonReminderSettings(prefs)
        settings.set(MoonReminderKind.Crescent, on = true)
        settings.set(MoonReminderKind.Eclipses, on = true)
        settings.set(MoonReminderKind.Eclipses, on = true)
        assertEquals(setOf(MoonReminderKind.Crescent, MoonReminderKind.Eclipses), settings.choices.first().kinds)
        settings.set(MoonReminderKind.Crescent, on = false)
        // Another start of the app reads them from the device.
        assertEquals(setOf(MoonReminderKind.Eclipses), MoonReminderSettings(prefs).choices.first().kinds)
    }

    @Test
    fun a_chosen_moment_is_kept_with_its_words_and_can_be_dropped() = runTest {
        val prefs = Prefs()
        val settings = MoonReminderSettings(prefs)
        val jupiter = ChosenMoment(
            "MoonNearPlanet@1",
            now + 4.days,
            "القمر قرب المشتري",
            "الأحد ٢٧ ديسمبر ، ٩:٤٩ م ، بينهما ٢٫٩°",
        )
        val harvest = ChosenMoment("HarvestFullMoon@2", now + 266.days, "بدر الحصاد", "الخميس ١٦ سبتمبر ٢٠٢٧")
        settings.choose(harvest)
        settings.choose(jupiter)
        assertEquals(listOf(jupiter, harvest), MoonReminderSettings(prefs).choices.first().moments, "nearest first")

        // Pressed again for the same moment, the newer words stand, once.
        val again = jupiter.copy(text = "الأحد ٢٧ ديسمبر ، ٩:٤٩ م")
        settings.choose(again)
        assertEquals(listOf(again, harvest), settings.choices.first().moments)

        settings.drop(jupiter.key)
        assertEquals(listOf(harvest), settings.choices.first().moments)
        settings.drop("not there")
        assertEquals(listOf(harvest), settings.choices.first().moments)
    }

    @Test
    fun moments_whose_reminder_has_passed_are_forgotten() = runTest {
        val settings = MoonReminderSettings(Prefs())
        val passed = ChosenMoment("a", now - 1.minutes, "القمر قرب الزهرة", "")
        val ahead = ChosenMoment("b", now + 1.days, "القمر قرب المشتري", "")
        settings.choose(passed)
        settings.choose(ahead)
        settings.prune(now)
        assertEquals(listOf(ahead), settings.choices.first().moments)
    }

    // ---- What is planned

    private val firstSunset = Instant.parse("2026-12-09T14:32:00Z")
    private val conjunction = Instant.parse("2026-12-09T00:52:31Z")

    /** Months of thirty nights, each night a day after the one before; the moon is full in the fifteenth. */
    private fun month(index: Int): LunarMonth {
        val starts = firstSunset + (index * 30).days
        return LunarMonth(
            conjunction = conjunction + (index * 30).days,
            nextConjunction = starts + 29.days + 6.hours,
            nights = (1..30).map { MonthNight(it, starts + (it - 1).days, 0.5, MoonPhaseName.Full, 180.0) },
            ends = starts + 30.days,
            firstQuarter = starts + 7.days,
            fullMoon = starts + 14.days + 11.hours,
            lastQuarter = starts + 21.days,
        )
    }

    private fun evening(sunset: Instant) = CrescentEvening(
        sunset = HorizonEvent(sunset, 244.0),
        moonset = HorizonEvent(sunset + 31.minutes, 249.0),
        lagMinutes = 31.0,
        altitude = 4.8,
        azimuthFromSunset = -5.7,
        litFraction = 0.006,
        ageHours = 18.0,
        tilt = 20.0,
    )

    @Test
    fun with_nothing_turned_on_nothing_is_planned() {
        val plan = PlanMoonReminders(Calendar(), Stars(), clock)(amman, emptySet())
        assertEquals(emptyList(), plan.reminders)
        assertEquals(amman, plan.city)
        assertEquals(zone, plan.zone)
    }

    @Test
    fun the_first_night_of_each_month_is_planned_for_its_sunset_a_year_ahead() {
        val plan = PlanMoonReminders(Calendar(), Stars(), clock)(amman, setOf(MoonReminderKind.Crescent))
        assertEquals(12, plan.reminders.size)
        val first = assertIs<MoonReminder.CrescentNight>(plan.reminders.first())
        // The next month begins thirty nights after this one did.
        assertEquals(firstSunset + 30.days, first.at)
        assertEquals(first.at, first.evening.sunset.time, "said at the sunset of that evening")
        assertEquals(31.0, first.evening.lagMinutes)
        assertEquals(HijriMonth.of(conjunction + 30.days), first.month)
        assertEquals((1..12).map { firstSunset + (it * 30).days }, plan.reminders.map { it.at })
    }

    @Test
    fun a_calendar_that_does_not_move_on_is_not_repeated() {
        val stuck = Calendar(stuck = true)
        val plan = PlanMoonReminders(stuck, Stars(), clock)(amman, setOf(MoonReminderKind.Crescent))
        assertEquals(1, plan.reminders.size)
    }

    @Test
    fun the_full_moons_night_is_planned_for_its_sunset_with_that_nights_moonrise() {
        val plan = PlanMoonReminders(Calendar(), Stars(), clock)(amman, setOf(MoonReminderKind.FullMoon))
        // Tonight is this month's night of the full moon, and its sunset has passed: the first planned is next month's.
        val first = assertIs<MoonReminder.FullMoonNight>(plan.reminders.first())
        val began = firstSunset + 30.days + 14.days
        assertEquals(began, first.at, "the sunset that begins the night the moon is full in")
        assertEquals(began + 11.hours, first.fullMoon)
        assertEquals(HorizonEvent(began - 48.minutes, 57.0), first.rise, "that night's own moonrise")
        assertEquals(12, plan.reminders.size)
        assertEquals((1..12).map { firstSunset + (it * 30 + 14).days }, plan.reminders.map { it.at })
    }

    @Test
    fun an_eclipse_seen_from_the_city_is_planned_an_hour_before_it_begins() {
        val solar = NotableMoment.SolarEclipse(
            at = Instant.parse("2027-08-02T10:01:50Z"),
            kind = SolarEclipseKind.Partial,
            obscuration = 0.78,
            begins = Instant.parse("2027-08-02T08:42:01Z"),
            ends = Instant.parse("2027-08-02T11:18:00Z"),
            centralBegins = null,
            centralEnds = null,
        )
        // More than a year ahead: it is not in the year's list, and is planned all the same.
        val lunar = NotableMoment.LunarEclipse(
            at = Instant.parse("2028-01-12T04:13:00Z"),
            total = false,
            partialBegins = Instant.parse("2028-01-12T03:43:00Z"),
            partialEnds = Instant.parse("2028-01-12T04:42:00Z"),
            totalBegins = null,
            totalEnds = null,
            moonAtBegin = 5.0,
            moonAtPeak = 1.0,
            moonAtEnd = -2.0,
        )
        val jupiter = NotableMoment.MoonNearPlanet(now + 4.days, Planet.Jupiter, 2.9)
        val calendar = Calendar(moments = listOf(jupiter, solar), eclipses = NextEclipses(lunar, solar))
        val plan = PlanMoonReminders(calendar, Stars(), clock)(amman, setOf(MoonReminderKind.Eclipses))
        assertEquals(
            listOf(
                MoonReminder.Eclipse(solar.begins - 1.hours, solar),
                MoonReminder.Eclipse(lunar.partialBegins - 1.hours, lunar),
            ),
            plan.reminders,
            "each eclipse once, nearest first, and nothing that is not an eclipse",
        )
        assertEquals(now to now + 365.days, calendar.momentsAsked)
    }

    @Test
    fun the_three_kinds_together_are_in_time_order() {
        val plan = PlanMoonReminders(Calendar(), Stars(), clock)(amman, MoonReminderKind.entries.toSet())
        assertEquals(24, plan.reminders.size)
        assertEquals(plan.reminders.sortedBy { it.at }, plan.reminders)
        assertIs<MoonReminder.CrescentNight>(plan.reminders.first())
    }

    @Test
    fun where_no_month_can_be_counted_nothing_is_planned() {
        val polar = Calendar(countable = false)
        val plan = PlanMoonReminders(polar, Stars(), clock)(amman, MoonReminderKind.entries.toSet())
        assertEquals(emptyList(), plan.reminders)
    }

    @Test
    fun the_plan_says_which_count_it_was_made_by() {
        val fromFull = object : MoonCalendarRepository by Calendar() {
            override fun monthCount() = MonthCount.FullMoon
        }
        assertEquals(MonthCount.FullMoon, PlanMoonReminders(fromFull, Stars(), clock)(amman, emptySet()).count)
        assertEquals(MonthCount.Crescent, PlanMoonReminders(Calendar(), Stars(), clock)(amman, emptySet()).count)
    }

    // ---- A chosen moment's time

    @Test
    fun a_moment_is_said_at_the_sunset_that_begins_its_night_and_an_eclipse_an_hour_before_it() {
        val began = Instant.parse("2026-12-27T14:39:00Z")
        val sky = Sky(LunarNight(19, began, firstSunset, conjunction))
        val jupiter = NotableMoment.MoonNearPlanet(Instant.parse("2026-12-27T18:49:00Z"), Planet.Jupiter, 2.9)
        assertEquals(began, MomentReminderTime(sky)(amman, jupiter))
        assertEquals(jupiter.at, sky.asked)

        val solar = NotableMoment.SolarEclipse(
            at = Instant.parse("2027-08-02T10:01:50Z"),
            kind = SolarEclipseKind.Partial,
            obscuration = 0.78,
            begins = Instant.parse("2027-08-02T08:42:01Z"),
            ends = Instant.parse("2027-08-02T11:18:00Z"),
            centralBegins = null,
            centralEnds = null,
        )
        assertEquals(solar.begins - 1.hours, MomentReminderTime(sky)(amman, solar))
        // Where nights cannot be counted, an hour before the moment itself.
        assertEquals(jupiter.at - 1.hours, MomentReminderTime(Sky(null))(amman, jupiter))
    }

    // ---- The fixed calendar

    private inner class Calendar(
        private val countable: Boolean = true,
        private val stuck: Boolean = false,
        private val moments: List<NotableMoment> = emptyList(),
        private val eclipses: NextEclipses = NextEclipses(null, null),
    ) : MoonCalendarRepository {
        var momentsAsked: Pair<Instant, Instant>? = null

        private fun indexAt(at: Instant): Int = ((at - firstSunset) / 30.days).let {
            if (it < 0) it.toInt() - 1 else it.toInt()
        }

        override fun lunarMonth(place: Place, at: Instant): LunarMonth? = if (countable) month(indexAt(at)) else null

        override fun nightMoon(place: Place, began: Instant): NightMoon = error("unused")

        /** The first evening of the month after the one [after] falls in. */
        override fun nextCrescent(place: Place, after: Instant): NextCrescent? {
            if (!countable) return null
            val index = if (stuck) 1 else indexAt(after) + 1
            val sunset = firstSunset + (index * 30).days
            return NextCrescent(
                conjunction + (index * 30).days,
                evening(sunset - 1.days),
                evening(sunset),
                evening(sunset + 1.days),
            )
        }

        override fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> {
            momentsAsked = from to to
            return moments
        }

        override fun nextEclipses(place: Place, after: Instant): NextEclipses = eclipses
    }

    private inner class Stars : SunAndStarsRepository {
        override fun sunPath(place: Place, at: Instant): SkyPath = error("unused")
        override fun summerSunPath(place: Place, at: Instant): SkyPath = error("unused")
        override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> = error("unused")
        override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> = error("unused")

        /** The night [at] falls in and its neighbours, each with a moonrise 48 minutes before its sunset. */
        override fun nightRises(place: Place, at: Instant): List<NightRise> {
            val month = month(((at - firstSunset) / 30.days).toInt())
            val night = month.nightAt(at) ?: return emptyList()
            return listOf(-1, 0, 1).map { offset ->
                val began = night.began + offset.days
                NightRise(
                    night = LunarNight(
                        night.number + offset,
                        began + 3.minutes,
                        month.nights.first().began,
                        month.conjunction,
                    ),
                    rise = HorizonEvent(began - 48.minutes, 57.0),
                    delayMinutes = 64.0,
                    afterSunsetMinutes = -48.0,
                )
            }
        }

        override fun nextHarvestFullMoon(place: Place, after: Instant): Instant = error("unused")
        override fun road(place: Place, at: Instant): Road = error("unused")
    }

    private class Sky(private val night: LunarNight?) : SkyRepository {
        var asked: Instant? = null

        override fun moon(at: Instant): MoonState = error("unused")
        override fun nextNewMoon(after: Instant): Instant = error("unused")

        override fun lunarNight(place: Place, at: Instant): LunarNight? {
            asked = at
            return night
        }

        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")
        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = 10.0, light = 100.0)
        override fun moonPath(place: Place, at: Instant): SkyPath = error("unused")
    }

    private class Prefs : PreferencesRepository {
        private val kept = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = kept.map { it[key] }

        override suspend fun put(key: String, value: String) {
            kept.value += key to value
        }

        override suspend fun remove(key: String) {
            kept.value -= key
        }
    }
}
