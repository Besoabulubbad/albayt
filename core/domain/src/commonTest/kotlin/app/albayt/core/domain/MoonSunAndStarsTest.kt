package app.albayt.core.domain

import app.albayt.core.common.AppClock
import app.albayt.core.data.MoonCalendarRepository
import app.albayt.core.data.SkyRepository
import app.albayt.core.data.SunAndStarsRepository
import app.albayt.core.model.City
import app.albayt.core.model.Country
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.MoonStand
import app.albayt.core.model.MoonState
import app.albayt.core.model.NearStar
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.NextEclipses
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.Road
import app.albayt.core.model.RoadPosition
import app.albayt.core.model.RoadStar
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.StarGroup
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The moon read against the sun and the stars (design v10 H8, H9), over a fixed sky. */
class MoonSunAndStarsTest {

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
    private val conjunction = Instant.parse("2026-12-09T00:52:31Z")
    private val sunset = Instant.parse("2026-12-23T14:37:03Z")
    private val sunrise = Instant.parse("2026-12-24T04:33:51Z")
    private val tonight = LunarNight(15, sunset, sunset - 14.days, conjunction)
    private val harvest = Instant.parse("2027-09-15T23:04:09Z")

    /** A night [number] of the month, a day after the one before, with its moonrise against its sunset. */
    private fun rise(number: Int, delay: Double?, afterSunset: Double?): NightRise {
        // The week computes each sunset again: a little off the night's own, as two computations are.
        val began = sunset + (number - 15).days + 4.seconds
        return NightRise(
            night = LunarNight(number, began, sunset - 14.days, conjunction),
            rise = afterSunset?.let { HorizonEvent(began + it.minutes, 57.0) },
            delayMinutes = delay,
            afterSunsetMinutes = afterSunset,
        )
    }

    private val week = listOf(
        rise(13, 43.0, -144.5),
        rise(14, 53.0, -100.6),
        rise(15, 64.0, -47.9),
        rise(16, 72.0, 23.6),
        rise(17, 76.0, 99.3),
        rise(18, 74.0, 172.8),
        rise(19, 71.0, 243.0),
    )
    private val autumnWeek = listOf(
        rise(14, 27.0, -53.0),
        rise(15, 26.0, -25.6),
        rise(16, 26.3, 2.2),
        rise(17, 28.0, 31.3),
        rise(18, 30.0, 63.0),
        rise(19, 35.0, 98.8),
        rise(20, 40.0, 140.0),
    )

    // ---- A week of moonrises

    @Test
    fun a_week_says_its_least_delay_and_the_night_nearest_sunset() {
        val autumn = RiseWeek(autumnWeek, tonight = 16)
        assertEquals(26.0, autumn.leastDelay)
        assertEquals(16, autumn.nearestSunset?.night?.number)
        assertEquals(2.2, autumn.nearestSunset?.afterSunsetMinutes)
    }

    @Test
    fun the_nights_near_sunset_are_the_longest_run_within_forty_minutes() {
        // 25.6 before, 2.2 after and 31.3 after are near; 53 before and 63 after are not.
        assertEquals(3, RiseWeek(autumnWeek, tonight = 16).nightsNearSunset)
        // This week only the night of 23.6 minutes is near.
        assertEquals(1, RiseWeek(week, tonight = 15).nightsNearSunset)
        // A night with no moonrise breaks a run.
        val broken = listOf(rise(1, 30.0, 10.0), rise(2, null, null), rise(3, 30.0, 12.0), rise(4, 30.0, 39.9))
        assertEquals(2, RiseWeek(broken, tonight = 1).nightsNearSunset)
        // Forty minutes is still near; a hair more is not.
        assertEquals(1, RiseWeek(listOf(rise(1, 30.0, -40.0), rise(2, 30.0, 40.1)), tonight = 1).nightsNearSunset)
    }

    @Test
    fun a_week_with_no_moonrise_says_nothing() {
        val none = RiseWeek(listOf(rise(1, null, null), rise(2, null, null)), tonight = 1)
        assertNull(none.leastDelay)
        assertNull(none.nearestSunset)
        assertEquals(0, none.nightsNearSunset)
        assertNull(RiseWeek(emptyList(), tonight = 1).leastDelay)
    }

    // ---- The moon with the sun

    @Test
    fun tonight_is_found_in_the_week_though_its_sunset_was_computed_twice() {
        val sun = assertNotNull(GetMoonWithSun(Stars(), Sky(), Calendar(), clock)(amman))
        assertEquals(15, sun.night.number)
        assertEquals(-47.9, sun.tonight?.afterSunsetMinutes)
        assertEquals(23.6, sun.tomorrow?.afterSunsetMinutes, "tomorrow is the night after tonight")
        assertEquals(RiseWeek(week, tonight = 15), sun.week)
        assertEquals(now, sun.asOf)
        assertEquals(zone, sun.zone)
    }

    @Test
    fun the_day_runs_from_the_noon_before_the_night_to_the_noon_after() {
        val stars = Stars()
        val sun = assertNotNull(GetMoonWithSun(stars, Sky(), Calendar(), clock)(amman))
        // Noon in Amman on the 23rd, three hours ahead of the world's clock.
        assertEquals(Instant.parse("2026-12-23T09:00:00Z"), sun.day.from)
        assertEquals(Instant.parse("2026-12-24T09:00:00Z"), sun.day.until)
        assertEquals(sun.day.from to sun.day.until, stars.sunAsked)
        assertEquals(sun.day.from to sun.day.until, stars.moonAsked)
        assertEquals(2, sun.day.sunUp.size, "the afternoon before the night and the morning after it")
        assertEquals(1, sun.day.moonUp.size)
    }

    @Test
    fun the_moons_path_is_this_nights_also_on_the_day_after_it() {
        // The afternoon after the night: the night is still the fifteenth, and its moon has set.
        val afternoon = object : AppClock {
            override val timeZone: TimeZone = zone
            override fun now(): Instant = Instant.parse("2026-12-24T11:11:00Z")
        }
        val sky = Sky()
        val sun = assertNotNull(GetMoonWithSun(Stars(), sky, Calendar(), afternoon)(amman))
        assertEquals(15, sun.night.number)
        assertEquals(sunset, sky.pathAsked, "the passage the moon is on as the night begins, not the next one")
    }

    @Test
    fun the_moon_stays_all_night_only_if_it_is_up_from_sunset_to_sunrise() {
        fun allNight(rise: Instant?, set: Instant?, seen: Boolean = true): Boolean {
            val dark = NightMoon(
                began = sunset,
                darkEnds = sunrise,
                rise = rise?.let { HorizonEvent(it, 57.0) },
                set = set?.let { HorizonEvent(it, 302.0) },
                seen = seen,
            )
            return assertNotNull(GetMoonWithSun(Stars(), Sky(), Calendar(dark), clock)(amman)).allNight
        }
        assertTrue(allNight(rise = sunset - 48.minutes, set = sunrise + 25.minutes), "the board's evening")
        assertTrue(allNight(rise = null, set = null), "up before the night and after it")
        assertFalse(allNight(rise = sunset + 24.minutes, set = sunrise + 2.hours), "it rises after sunset")
        assertFalse(allNight(rise = sunset - 3.hours, set = sunrise - 1.hours), "it sets before sunrise")
        assertFalse(allNight(rise = null, set = null, seen = false), "it is not up at all")
    }

    @Test
    fun the_autumn_week_is_asked_around_the_evening_of_its_full_moon() {
        val stars = Stars()
        val sun = assertNotNull(GetMoonWithSun(stars, Sky(), Calendar(), clock)(amman))
        assertEquals(harvest, sun.autumnFullMoon)
        // The full moon is at 2:04 on 16 September in Amman: its evening is 11 at night of that date.
        assertEquals(Instant.parse("2027-09-16T20:00:00Z"), stars.weeksAsked.last())
        val autumn = assertNotNull(sun.autumnWeek)
        assertEquals(autumnWeek, autumn.nights)
        assertEquals(16, autumn.tonight, "the week is drawn around its third night")
    }

    @Test
    fun the_winter_full_moon_is_said_only_on_its_night() {
        val winter = listOf<NotableMoment>(NotableMoment.WinterFullMoon(sunset + 11.hours))
        val calendar = Calendar(moments = winter)
        val sun = assertNotNull(GetMoonWithSun(Stars(), Sky(), calendar, clock)(amman))
        assertTrue(sun.winterFullMoon)
        assertEquals(sunset to sunset + 1.days, calendar.momentsAsked, "asked for the night now and no more")
        assertFalse(assertNotNull(GetMoonWithSun(Stars(), Sky(), Calendar(), clock)(amman)).winterFullMoon)
    }

    @Test
    fun where_nights_cannot_be_counted_there_is_nothing_to_read() {
        assertNull(GetMoonWithSun(Stars(), Sky(night = null), Calendar(), clock)(amman))
        assertNull(GetMoonWithSun(Stars(), Sky(night = null), Calendar(), clock).riseTonight(amman))
    }

    @Test
    fun the_door_asks_only_for_tonights_rise() {
        val stars = Stars()
        val calendar = Calendar()
        val rise = GetMoonWithSun(stars, Sky(), calendar, clock).riseTonight(amman)
        assertEquals(-47.9, rise?.afterSunsetMinutes)
        assertEquals(listOf(now), stars.weeksAsked, "one week, and neither the paths nor the autumn")
        assertNull(stars.sunAsked)
        assertNull(calendar.momentsAsked)
    }

    @Test
    fun a_week_that_does_not_hold_tonight_has_no_rise_for_it() {
        val stars = Stars(rises = week.filterNot { it.night.number == 15 })
        val sun = assertNotNull(GetMoonWithSun(stars, Sky(), Calendar(), clock)(amman))
        assertNull(sun.tonight)
        assertNull(sun.tomorrow)
    }

    // ---- Why it changes

    @Test
    fun the_road_has_the_angle_the_phase_and_tonights_delay() {
        val road = GetMoonRoad(Stars(), Sky(), clock)(amman)
        assertEquals(175.95, road.phaseAngle)
        assertEquals(MoonPhaseName.Full, road.phase)
        assertEquals(15, road.night?.number)
        assertEquals(64.0, road.delayMinutes)
        assertEquals(StarGroup.Taurus, road.road.moon.stretch)
        assertEquals(now, road.asOf)
    }

    @Test
    fun the_road_is_drawn_also_where_nights_cannot_be_counted() {
        val road = GetMoonRoad(Stars(), Sky(night = null), clock)(amman)
        assertNull(road.night)
        assertNull(road.delayMinutes)
        assertEquals(RoadStar.Elnath, road.road.nearestStar.star)
    }

    // ---- The fixed sky

    private val theRoad = Road(
        stretches = emptyList(),
        stars = emptyList(),
        sun = RoadPosition(271.94, 0.0, StarGroup.Sagittarius, StarGroup.Sagittarius),
        moon = RoadPosition(87.9, 4.13, StarGroup.Taurus, StarGroup.Taurus),
        nearestStar = NearStar(RoadStar.Elnath, 5.67),
    )
    private val noPath = SkyPath(null, null, null, null, emptyList())

    private inner class Stars(private val rises: List<NightRise> = week) : SunAndStarsRepository {
        var sunAsked: Pair<Instant, Instant>? = null
        var moonAsked: Pair<Instant, Instant>? = null
        val weeksAsked = mutableListOf<Instant>()

        override fun sunPath(place: Place, at: Instant): SkyPath = noPath
        override fun summerSunPath(place: Place, at: Instant): SkyPath = noPath

        override fun sunUp(place: Place, from: Instant, until: Instant): List<UpSpan> {
            sunAsked = from to until
            return listOf(UpSpan(from, sunset, null, null), UpSpan(sunrise, until, null, null))
        }

        override fun moonUp(place: Place, from: Instant, until: Instant): List<UpSpan> {
            moonAsked = from to until
            return listOf(UpSpan(sunset - 48.minutes, sunrise + 25.minutes, null, null))
        }

        /** This week for the moment now; the autumn week for any moment of the autumn after. */
        override fun nightRises(place: Place, at: Instant): List<NightRise> {
            weeksAsked += at
            return if (at > now + 100.days) autumnWeek else rises
        }

        override fun nextHarvestFullMoon(place: Place, after: Instant): Instant = harvest
        override fun road(place: Place, at: Instant): Road = theRoad
    }

    private inner class Sky(private val night: LunarNight? = tonight) : SkyRepository {
        var pathAsked: Instant? = null

        override fun moon(at: Instant): MoonState = MoonState(at, 175.95, MoonPhaseName.Full, 0.9974, 356_980.0)
        override fun nextNewMoon(after: Instant): Instant = error("unused")
        override fun lunarNight(place: Place, at: Instant): LunarNight? = night
        override fun moonPosition(place: Place, at: Instant): SkyPosition = error("unused")
        override fun moonStand(place: Place?, at: Instant) =
            MoonStand(north = 10.0, light = 100.0)
        override fun moonPath(place: Place, at: Instant): SkyPath {
            pathAsked = at
            return noPath
        }
    }

    private inner class Calendar(
        private val dark: NightMoon = NightMoon(sunset, sunrise, null, null, seen = true),
        private val moments: List<NotableMoment> = emptyList(),
    ) : MoonCalendarRepository {
        var momentsAsked: Pair<Instant, Instant>? = null

        override fun lunarMonth(place: Place, at: Instant): LunarMonth? = error("unused")
        override fun nightMoon(place: Place, began: Instant): NightMoon = dark
        override fun nextCrescent(place: Place, after: Instant): NextCrescent? = error("unused")

        override fun moments(place: Place, from: Instant, to: Instant, zone: TimeZone): List<NotableMoment> {
            momentsAsked = from to to
            return moments
        }

        override fun nextEclipses(place: Place, after: Instant): NextEclipses = error("unused")
    }
}
