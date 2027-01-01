package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MoonCalendarRepository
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
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The moon's other pages (design v10 H5, H6, H10) and the doors to them, over a fixed calendar. */
class MoonPagesTest {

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

    private val firstSunset = Instant.parse("2026-12-09T14:32:00Z")
    private val conjunction = Instant.parse("2026-12-09T00:52:31Z")

    /** Thirty nights from 9 December, each beginning a day after the one before. */
    private val rajab = LunarMonth(
        conjunction = conjunction,
        nextConjunction = firstSunset + 29.days + 6.hours,
        nights = (1..30).map { MonthNight(it, firstSunset + (it - 1).days, 0.5, MoonPhaseName.Full, 180.0) },
        ends = firstSunset + 30.days,
        firstQuarter = firstSunset + 7.days + 3.hours,
        fullMoon = firstSunset + 14.days + 11.hours,
        lastQuarter = firstSunset + 21.days + 2.hours,
    )

    // ---- The month

    @Test
    fun counted_from_the_full_moon_the_crescents_night_is_in_the_middle_and_the_full_moon_is_last() {
        // A month from the night after one full moon to the night of the next: the dark moon in night 14, the
        // crescent's evening in night 15, the full moon in night 30.
        val fromFull = rajab.copy(
            lastQuarter = firstSunset + 6.days + 3.hours,
            nextConjunction = firstSunset + 13.days + 10.hours,
            crescent = firstSunset + 14.days,
            firstQuarter = firstSunset + 21.days + 2.hours,
            fullMoon = firstSunset + 29.days + 11.hours,
        )
        val calendar = object : MoonCalendarRepository by Calendar() {
            override fun monthCount() = MonthCount.FullMoon
            override fun lunarMonth(place: Place, at: Instant) = fromFull
        }
        val month = assertNotNull(GetMoonMonth(calendar, clock)(amman))
        assertEquals(MonthCount.FullMoon, month.count)
        assertEquals(HijriMonth.Rajab, month.name, "the same name as by the app's own count")
        assertEquals(
            mapOf(
                7 to NightName.LastQuarter,
                14 to NightName.Dark,
                15 to NightName.Crescent,
                22 to NightName.FirstQuarter,
                30 to NightName.Full,
            ),
            month.nights.filter { it.name != null }.associate { it.night.number to it.name },
        )
        // The app's own count says so too, and names night 1 the crescent's.
        val own = assertNotNull(GetMoonMonth(Calendar(), clock)(amman))
        assertEquals(MonthCount.Crescent, own.count)
        assertEquals(NightName.Crescent, own.nights.first().name)
    }

    @Test
    fun the_month_has_every_night_with_five_of_them_named() {
        val month = assertNotNull(GetMoonMonth(Calendar(), clock)(amman))
        assertEquals(HijriMonth.Rajab, month.name)
        assertEquals((1..30).toList(), month.nights.map { it.night.number })
        val named = month.nights.filter { it.name != null }.associate { it.night.number to it.name }
        assertEquals(
            mapOf(
                1 to NightName.Crescent,
                8 to NightName.FirstQuarter,
                15 to NightName.Full,
                22 to NightName.LastQuarter,
                30 to NightName.Dark,
            ),
            named,
        )
        assertEquals(zone, month.zone)
    }

    @Test
    fun tonight_is_marked_only_in_the_month_now() {
        val calendar = Calendar()
        assertEquals(15, GetMoonMonth(calendar, clock)(amman)?.tonight)
        // The month after, asked for by a moment inside it: no night of it is tonight.
        val later = assertNotNull(GetMoonMonth(calendar, clock)(amman)?.later)
        assertNull(GetMoonMonth(calendar, clock)(amman, later)?.tonight)
    }

    @Test
    fun each_night_has_the_moon_of_its_own_dark_hours() {
        val month = assertNotNull(GetMoonMonth(Calendar(), clock)(amman))
        val fifteenth = month.nights[14]
        assertEquals(fifteenth.night.began, fifteenth.moon.began, "asked for by the sunset the night began at")
        assertTrue(fifteenth.moon.seen)
        assertFalse(month.nights[29].moon.seen, "on the dark moon's night the moon is never up in the dark")
    }

    @Test
    fun the_months_before_and_after_are_offered_only_where_they_can_be_counted() {
        val month = assertNotNull(GetMoonMonth(Calendar(), clock)(amman))
        assertTrue(assertNotNull(month.earlier) < rajab.nights.first().began)
        assertTrue(assertNotNull(month.later) > rajab.ends)
        // Far in the north the month after falls in days without a sunset.
        val north = assertNotNull(GetMoonMonth(Calendar(countable = { it < rajab.ends }), clock)(amman))
        assertNotNull(north.earlier)
        assertNull(north.later)
    }

    @Test
    fun where_nights_cannot_be_counted_there_is_no_month() {
        assertNull(GetMoonMonth(Calendar(countable = { false }), clock)(amman))
    }

    // ---- The next crescent

    private fun evening(sunset: Instant, lag: Double?, altitude: Double) = CrescentEvening(
        sunset = HorizonEvent(sunset, 244.1),
        moonset = lag?.let { HorizonEvent(sunset + it.minutes, 249.0) },
        lagMinutes = lag,
        altitude = altitude,
        azimuthFromSunset = -5.67,
        litFraction = 0.0056,
        ageHours = 18.4,
        tilt = 134.0,
    )

    private val crescentSunset = Instant.parse("2027-01-08T14:48:12Z")
    private val shaban = NextCrescent(
        conjunction = Instant.parse("2027-01-07T20:25:05Z"),
        before = evening(crescentSunset - 1.days, lag = -25.7, altitude = -4.8),
        first = evening(crescentSunset, lag = 30.9, altitude = 4.84),
        after = evening(crescentSunset + 1.days, lag = 87.7, altitude = 14.9),
    )

    @Test
    fun the_next_crescent_has_its_month_its_three_evenings_and_the_nights_until_it() {
        val ahead = assertNotNull(GetNextCrescent(Calendar(), Sky(), clock)(amman))
        assertEquals(HijriMonth.Shaban, ahead.month)
        // Tonight began at Wednesday's sunset; the crescent's evening is the sixteenth sunset from it.
        assertEquals(16, ahead.nightsAway)
        assertEquals(shaban.first, ahead.first)
        assertEquals(shaban.before, ahead.before)
        assertEquals(shaban.after, ahead.after)
    }

    @Test
    fun a_crescent_that_is_low_or_stays_briefly_is_hard_to_see() {
        val ahead = assertNotNull(GetNextCrescent(Calendar(), Sky(), clock)(amman))
        assertTrue(ahead.hardToSee, "4.8° at sunset is under 5°")
        assertTrue(ahead.copy(first = evening(crescentSunset, lag = 39.0, altitude = 9.0)).hardToSee, "39 minutes")
        assertFalse(ahead.copy(first = evening(crescentSunset, lag = 40.0, altitude = 5.0)).hardToSee)
        // A moon that does not set within hours of the sun stays long.
        assertFalse(ahead.copy(first = evening(crescentSunset, lag = null, altitude = 12.0)).hardToSee)
    }

    @Test
    fun where_the_first_night_cannot_be_found_there_is_no_crescent_ahead() {
        assertNull(GetNextCrescent(Calendar(crescent = null), Sky(), clock)(amman))
    }

    // ---- Notable moments

    private val winterFull = NotableMoment.WinterFullMoon(now + 7.hours)
    private val closest = NotableMoment.FullMoonDistance(now + 7.hours, 356_729.0, closest = true)
    private val jupiter = NotableMoment.MoonNearPlanet(now + 4.days, Planet.Jupiter, 2.85)
    private val sunEclipse = NotableMoment.SolarEclipse(
        now + 222.days,
        SolarEclipseKind.Partial,
        0.78,
        now + 222.days - 80.minutes,
        now + 222.days + 77.minutes,
        null,
        null,
    )
    private val moonEclipse = NotableMoment.LunarEclipse(
        now + 385.days, false, now + 385.days - 30.minutes, now + 385.days + 29.minutes, null, null, 5.9, 0.4, -4.6,
    )

    @Test
    fun the_moments_are_the_rare_ones_in_time_order_with_the_next_eclipse_of_each_kind() {
        val listed = listOf(
            NotableMoment.NewMoon(now + 15.days),
            NotableMoment.Crescent(now + 16.days, now + 15.days),
            jupiter,
            closest,
            winterFull,
            sunEclipse,
        )
        val calendar = Calendar(moments = listed, eclipses = NextEclipses(moonEclipse, sunEclipse))
        val ahead = GetNotableMoments(calendar, Sky(), clock)(amman)
        // Each month's dark moon and crescent are not listed; the eclipse of the sun is listed once; the eclipse of
        // the moon, more than twelve months away, is listed too.
        assertEquals(listOf(closest, winterFull, jupiter, sunEclipse, moonEclipse), ahead.moments)
        assertEquals(now, calendar.askedFrom)
        assertEquals(Instant.parse("2027-12-23T18:41:00Z"), calendar.askedTo, "the coming twelve months")
    }

    @Test
    fun tonight_runs_from_its_sunset_to_the_next_so_a_moment_in_it_can_be_called_tonight() {
        val ahead = GetNotableMoments(Calendar(), Sky(), clock)(amman)
        val tonight = assertNotNull(ahead.tonight)
        assertEquals(Instant.parse("2026-12-23T14:37:03Z"), tonight.start)
        assertTrue(winterFull.at in tonight)
        assertFalse(jupiter.at in tonight)
        assertNull(GetNotableMoments(Calendar(), Sky(night = null), clock)(amman).tonight)
    }

    // ---- The doors

    @Test
    fun the_doors_have_what_each_page_holds_and_none_where_it_cannot_be_computed() {
        val calendar = Calendar(moments = listOf(jupiter))
        val doors = GetMoonDoors(
            GetMoonMonth(calendar, clock),
            GetNextCrescent(calendar, Sky(), clock),
            GetNotableMoments(calendar, Sky(), clock),
            GetMoonWithSun(Stars(), Sky(), calendar, clock),
        )(amman)
        assertEquals(HijriMonth.Rajab, doors.month?.name)
        assertEquals(30, doors.month?.nights?.size)
        assertEquals(HijriMonth.Shaban, doors.crescent?.month)
        assertEquals(listOf(jupiter), doors.moments?.moments)

        val polar = Calendar(countable = { false }, crescent = null)
        val none = GetMoonDoors(
            GetMoonMonth(polar, clock),
            GetNextCrescent(polar, Sky(), clock),
            GetNotableMoments(polar, Sky(), clock),
            GetMoonWithSun(Stars(), Sky(night = null), polar, clock),
        )(amman)
        assertEquals(MoonDoors(amman.id, null, null, null), none)
    }

    // ---- Fakes

    private inner class Calendar(
        private val countable: (Instant) -> Boolean = { true },
        private val crescent: NextCrescent? = shaban,
        private val moments: List<NotableMoment> = emptyList(),
        private val eclipses: NextEclipses = NextEclipses(null, null),
    ) : MoonCalendarRepository {
        var askedFrom: Instant? = null
        var askedTo: Instant? = null

        /** رجب for any moment in it; before it and after it, the same thirty nights moved by thirty days. */
        override fun lunarMonth(place: Place, at: Instant): LunarMonth? {
            if (!countable(at)) return null
            val months = ((at - firstSunset) / 30.days).let { if (it < 0) it.toInt() - 1 else it.toInt() }
            val shift = (months * 30).days
            return rajab.copy(
                conjunction = rajab.conjunction + shift,
                nextConjunction = rajab.nextConjunction + shift,
                nights = rajab.nights.map { it.copy(began = it.began + shift) },
                ends = rajab.ends + shift,
                firstQuarter = rajab.firstQuarter + shift,
                fullMoon = rajab.fullMoon + shift,
                lastQuarter = rajab.lastQuarter + shift,
            )
        }

        override fun nightMoon(place: Place, began: Instant): NightMoon {
            val dark = began == rajab.nights.last().began
            return NightMoon(
                began = began,
                darkEnds = began + 13.hours,
                rise = if (dark) null else HorizonEvent(began - 48.minutes, 57.0),
                set = if (dark) null else HorizonEvent(began + 14.hours, 302.0),
                seen = !dark,
            )
        }

        override fun nextCrescent(place: Place, after: Instant): NextCrescent? = crescent

        override fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> {
            askedFrom = from
            askedTo = to
            return moments.sortedBy { it.at }
        }

        override fun nextEclipses(place: Place, after: Instant): NextEclipses = eclipses
    }

    /** No moonrises are known: the doors' line about tonight's rise is then absent. */
    private class Stars : SunAndStarsRepository {
        override fun sunPath(place: Place, at: Instant): SkyPath = SkyPath(null, null, null, null, emptyList())
        override fun summerSunPath(place: Place, at: Instant): SkyPath = SkyPath(null, null, null, null, emptyList())
        override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> = emptyList()
        override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> = emptyList()
        override fun nightRises(place: Place, at: Instant): List<NightRise> = emptyList()
        override fun nextHarvestFullMoon(place: Place, after: Instant): Instant = after + 200.days
        override fun road(place: Place, at: Instant): Road = error("unused")
    }

    private inner class Sky(
        private val night: LunarNight? = LunarNight(
            15,
            Instant.parse("2026-12-23T14:37:03Z"),
            firstSunset,
            conjunction,
        ),
    ) : SkyRepository {
        override fun moon(at: Instant): MoonState = error("unused")
        override fun nextNewMoon(after: Instant): Instant = error("unused")
        override fun lunarNight(place: Place, at: Instant): LunarNight? = night
        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")
        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = 10.0, light = 100.0)
        override fun moonPath(place: Place, at: Instant): SkyPath = SkyPath(null, null, null, null, emptyList())
    }
}
