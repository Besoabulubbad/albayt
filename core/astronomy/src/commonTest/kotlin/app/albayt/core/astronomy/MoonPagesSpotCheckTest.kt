package app.albayt.core.astronomy

import app.albayt.core.model.CompassPoint
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.Place
import app.albayt.core.model.RoadStar
import app.albayt.core.model.StarGroup
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * What design v10's Moon pages (H4 to H10) added to the engine, on Android and iOS alike: one or two values of each,
 * taken from the published tables the full suites run against on the JVM (JPL Horizons at Mecca and Tromsø, NASA's
 * eclipse catalogue, the Umm al-Qura calendar). The expected numbers are theirs, never the engine's own.
 */
class MoonPagesSpotCheckTest {

    private val sky = EngineSky()
    private val moments = EngineMoments(sky)
    private val mecca = Place(21.4225, 39.8262)
    private val tromso = Place(69.6492, 18.9553)
    private val evening = Instant.parse("2026-12-23T18:00:00Z")

    /** Horizons gives the minute an event falls in. */
    private fun near(expected: String, actual: Instant?, tolerance: Duration = 1.2.minutes) {
        assertNotNull(actual)
        val diff = (actual - Instant.parse(expected)).absoluteValue
        assertTrue(diff <= tolerance, "$actual is $diff from $expected")
    }

    private fun near(expected: Double, actual: Double?, tolerance: Double) {
        assertNotNull(actual)
        assertTrue(abs(actual - expected) <= tolerance, "$actual is not within $tolerance of $expected")
    }

    @Test
    fun a_direction_is_one_of_eight_plain_names() {
        // The board's own: «الشمال الشرقي ، ٥٧°», «الشمال الغربي ، ٣٠٢°», «في الشرق ، ٨٧°».
        assertEquals(CompassPoint.NE, CompassPoint.ofEight(57.0))
        assertEquals(CompassPoint.NW, CompassPoint.ofEight(302.0))
        assertEquals(CompassPoint.E, CompassPoint.ofEight(87.0))
        assertEquals(CompassPoint.SE, CompassPoint.ofEight(117.0))
        assertEquals(CompassPoint.SW, CompassPoint.ofEight(244.0))
        // Each name covers 45°, 22.5° either side of its direction.
        assertEquals(CompassPoint.N, CompassPoint.ofEight(22.4))
        assertEquals(CompassPoint.NE, CompassPoint.ofEight(22.6))
        assertEquals(CompassPoint.N, CompassPoint.ofEight(337.6))
        assertEquals(CompassPoint.NW, CompassPoint.ofEight(337.4))
        assertEquals(CompassPoint.N, CompassPoint.ofEight(-10.0))
        assertEquals(CompassPoint.S, CompassPoint.ofEight(540.0))
        val plain = CompassPoint.entries.filterIndexed { index, _ -> index % 2 == 0 }.toSet()
        assertEquals(8, plain.size)
        assertEquals(plain, (0 until 360).map { CompassPoint.ofEight(it.toDouble()) }.toSet())
    }

    @Test
    fun a_month_is_known_by_its_name() {
        // Umm al-Qura: 1 Shawwal 1420 was 8 January 2000, 1 Rajab 1448 is 10 December 2026, and 1 Muharram 1449 is
        // 6 June 2027.
        assertEquals(HijriMonth.Shawwal, HijriMonth.of(Instant.parse("2000-01-06T18:14:00Z")))
        assertEquals(HijriMonth.Ramadan, HijriMonth.of(Instant.parse("1999-12-07T22:32:00Z")))
        assertEquals(HijriMonth.Rajab, HijriMonth.of(Instant.parse("2026-12-09T00:52:00Z")))
        assertEquals(HijriMonth.Shaban, HijriMonth.of(Instant.parse("2027-01-07T20:24:00Z")))
        assertEquals(HijriMonth.DhuAlHijjah, HijriMonth.of(Instant.parse("2027-05-06T10:59:00Z")))
        assertEquals(HijriMonth.Muharram, HijriMonth.of(Instant.parse("2027-06-04T19:40:00Z")))
        val night = assertNotNull(sky.lunarNight(mecca, evening))
        assertEquals(15, night.number) // Horizons: on 9 December the moon set at Mecca 14 minutes after the sun
        // The month is named by its order in the year: its middle is in December, the twelfth month.
        assertEquals(HijriMonth.DhuAlHijjah, night.month)
    }

    @Test
    fun the_sun_and_the_moon_cross_meccas_sky_as_horizons_has_them() {
        val sun = sky.sunPath(mecca, Instant.parse("2026-12-23T09:00:00Z"))
        near("2026-12-23T03:55:00Z", sun.rise?.time)
        near(114.95, sun.rise?.azimuth, 0.3)
        near("2026-12-23T09:20:00Z", sun.highest?.time)
        near(45.164, sun.highest?.altitude, 0.02)
        near("2026-12-23T14:45:00Z", sun.set?.time)
        near(245.11, sun.set?.azimuth, 0.3)

        // The full moon of that night passes 6° from the point overhead, and its path crosses midnight.
        val moon = sky.moonPath(mecca, evening)
        near("2026-12-23T14:03:00Z", moon.rise?.time)
        near(60.22, moon.rise?.azimuth, 0.3)
        near("2026-12-23T21:09:00Z", moon.highest?.time)
        near(83.83, moon.highest?.altitude, 0.02)
        near("2026-12-24T04:14:00Z", moon.set?.time)
        near(299.35, moon.set?.azimuth, 0.3)
        assertEquals(moon.rise?.time, moon.points.first().time)
        assertEquals(moon.set?.time, moon.points.last().time)

        // The line of a day, from noon to noon: the sun's two ends of it, and the moon's one passage between them.
        val noon = Instant.parse("2026-12-23T09:00:00Z")
        val sunUp = sky.sunUp(mecca, noon, noon + 1.days)
        assertEquals(2, sunUp.size)
        assertEquals(noon, sunUp[0].from)
        assertNull(sunUp[0].rise)
        near("2026-12-23T14:45:00Z", sunUp[0].until)
        near("2026-12-24T03:56:00Z", sunUp[1].from)
        assertEquals(noon + 1.days, sunUp[1].until)
        assertNull(sunUp[1].set)
        val moonUp = sky.moonUp(mecca, noon, noon + 1.days).single()
        near("2026-12-23T14:03:00Z", moonUp.rise?.time)
        near("2026-12-24T04:14:00Z", moonUp.set?.time)
    }

    @Test
    fun above_the_polar_circle_the_sun_stays_up_or_down() {
        // Horizons: no sunset at Tromsø from 18 May to 26 July 2027, no sunrise from 27 November 2026 to 15 January.
        val midsummer = Instant.parse("2027-06-21T00:00:00Z")
        val up = sky.sunPath(tromso, midsummer)
        assertNull(up.rise)
        assertNull(up.set)
        assertEquals(midsummer + 1.days, up.points.last().time)
        assertTrue(up.points.all { it.altitude > 0 })
        assertNull(sky.sunUp(tromso, midsummer, midsummer + 1.days).single().set)
        assertNull(sky.lunarNight(tromso, midsummer))
        assertNull(sky.nextCrescent(tromso, midsummer))
        assertTrue(sky.nightRises(tromso, midsummer).isEmpty())

        val midwinter = Instant.parse("2026-12-23T00:00:00Z")
        assertTrue(sky.sunPath(tromso, midwinter).points.isEmpty())
        assertTrue(sky.sunUp(tromso, midwinter, midwinter + 1.days).isEmpty())
        // The first day the sun is back it only grazes the horizon: Horizons has it up from 10:35 to 11:14.
        val back = sky.sunPath(tromso, Instant.parse("2027-01-15T06:00:00Z"))
        near("2027-01-15T10:35:00Z", back.rise?.time)
        near("2027-01-15T11:14:00Z", back.set?.time)
    }

    @Test
    fun the_summer_suns_path_is_the_solstices() {
        // At the solstice the sun stands 23.437° from the equator (the obliquity of 2027), so at its highest it is
        // 90° less the gap between that and the place's latitude: north of the point overhead at Mecca.
        val summer = sky.summerSunPath(mecca, evening)
        near(90 - (23.437 - 21.4225), summer.highest?.altitude, 0.01)
        // Horizons, Mecca, 21 June 2027: the sun's centre is 0.09° under the horizon at 02:40, as its upper edge shows.
        near("2027-06-21T02:39:00Z", summer.rise?.time, 1.5.minutes)
        // In the southern half of the earth the summer solstice is December's.
        val sydney = sky.summerSunPath(Place(-33.8688, 151.2093), Instant.parse("2027-03-01T00:00:00Z"))
        near(90 - (33.8688 - 23.437), sydney.highest?.altitude, 0.01)
        assertTrue(checkNotNull(sydney.rise).time.toString().startsWith("2026-12-2"), "risen ${sydney.rise?.time}")
    }

    @Test
    fun a_night_has_its_moon_and_its_delay() {
        val night = assertNotNull(sky.lunarNight(mecca, evening))
        near("2026-12-23T14:45:00Z", night.began)
        val moon = sky.nightMoon(mecca, night.began)
        assertTrue(moon.seen)
        near("2026-12-23T14:03:00Z", moon.rise?.time)
        near("2026-12-24T04:14:00Z", moon.set?.time)
        near("2026-12-24T03:56:00Z", moon.darkEnds)

        // Horizons' moonrises at Mecca: 12:58 on the 22nd, 14:03 on the 23rd, 15:14 on the 24th; sunset 14:45, 14:46.
        val week = sky.nightRises(mecca, evening)
        assertEquals(listOf(13, 14, 15, 16, 17, 18, 19), week.map { it.night.number })
        near(65.0, week[2].delayMinutes, 2.5)
        near(-42.0, week[2].afterSunsetMinutes, 2.5)
        near(71.0, week[3].delayMinutes, 2.5)
        near(28.0, week[3].afterSunsetMinutes, 2.5)

        // The last night of that month has no moon in the dark: on 7 January it sets 20 minutes before the sun.
        val month = assertNotNull(sky.lunarMonth(mecca, evening))
        val last = sky.nightMoon(mecca, month.nights.last().began)
        assertTrue(!last.seen && last.rise == null && last.set == null)
    }

    @Test
    fun a_month_knows_its_name_its_full_moon_and_its_end() {
        val month = assertNotNull(sky.lunarMonth(mecca, evening))
        assertEquals(HijriMonth.DhuAlHijjah, month.month)
        assertEquals(30, month.nights.size)
        near("2026-12-24T01:28:00Z", month.fullMoon, 1.5.minutes) // the almanacs' full moon of December 2026
        assertEquals(15, month.nightAt(month.fullMoon)?.number)
        assertEquals(30, month.nightAt(month.nextConjunction)?.number)
        near("2027-01-08T14:55:00Z", month.ends) // Horizons' sunset at Mecca on the evening of the next crescent
        assertNull(month.nightAt(month.ends))
    }

    @Test
    fun the_next_crescent_at_mecca_is_horizons() {
        val crescent = assertNotNull(sky.nextCrescent(mecca, evening))
        // The month that crescent begins is mostly in January, the first month.
        assertEquals(HijriMonth.Muharram, crescent.month)
        // Horizons: sunset 14:54, 14:55, 14:56 on 7, 8 and 9 January 2027; moonset 14:34, 15:27, 16:20.
        near("2027-01-07T14:54:00Z", crescent.before.sunset.time)
        near(-20.0, crescent.before.lagMinutes, 2.5)
        near("2027-01-08T14:55:00Z", crescent.first.sunset.time)
        near("2027-01-08T15:27:00Z", crescent.first.moonset?.time)
        near(32.0, crescent.first.lagMinutes, 2.5)
        near(84.0, crescent.after.lagMinutes, 2.5)
        // In the minute of that sunset Horizons has the moon between 5.95° and 5.75° high, and 4.28° to 4.27° to the
        // left of the sun.
        assertTrue(crescent.first.altitude in 5.73..5.97, "height ${crescent.first.altitude}")
        assertTrue(crescent.first.azimuthFromSunset in -4.30..-4.25, "beside ${crescent.first.azimuthFromSunset}")
        near(146.9, crescent.first.tilt, 0.5)
        near(18.5, crescent.first.ageHours, 0.1)
        assertTrue(crescent.first.litFraction in 0.004..0.007, "lit ${crescent.first.litFraction}")
    }

    @Test
    fun the_road_among_the_stars_is_horizons() {
        // Horizons, 23 December 2026, 18:00 UT, from the earth's centre: the moon at 87.4653° along the road and
        // 4.1539° north of it, in Taurus; the sun at 271.9158°, in Sagittarius.
        val road = sky.road(evening)
        near(87.4653, road.moon.longitude, 0.01)
        near(4.1539, road.moon.latitude, 0.01)
        assertEquals(StarGroup.Taurus, road.moon.stretch)
        assertEquals(StarGroup.Taurus, road.moon.group)
        near(271.9158, road.sun.longitude, 0.01)
        assertEquals(StarGroup.Sagittarius, road.sun.group)
        // Horizons' sun crosses into Taurus at 53.80° and out of it at 90.53° in 2027.
        val taurus = road.stretches.single { it.group == StarGroup.Taurus }
        near(53.80, taurus.from, 0.02)
        near(90.53, taurus.to, 0.02)
        assertEquals(StarGroup.entries, road.stretches.map { it.group })
        // The Yale catalogue's Elnath, against Horizons' moon: 4.66° from the earth's centre, 5.32° from Mecca.
        assertEquals(RoadStar.Elnath, road.nearestStar.star)
        near(4.656, road.nearestStar.separation, 0.01)
        near(5.32, sky.road(evening, mecca).nearestStar.separation, 0.02)
        assertEquals(RoadStar.entries, road.stars.map { it.star })
    }

    @Test
    fun the_next_eclipses_and_the_autumn_full_moon_are_the_published_ones() {
        // NASA: the next partial or total eclipse of the moon after December 2026 is 12 January 2028, partial, greatest
        // at 04:13 UT. Horizons has the moon 3.98° high at Mecca as it begins and under the horizon by its peak.
        val next = moments.nextEclipses(mecca, evening)
        val lunar = assertNotNull(next.lunar)
        near("2028-01-12T04:13:00Z", lunar.at, 1.5.minutes)
        assertTrue(!lunar.total)
        near(3.98, lunar.moonAtBegin, 0.1)
        assertTrue(lunar.moonAtPeak < 0 && lunar.moonAtEnd < lunar.moonAtPeak)
        // NASA: the total eclipse of the sun of 2 August 2027 passes over Mecca.
        val solar = assertNotNull(next.solar)
        assertTrue(solar.at.toString().startsWith("2027-08-02"), "next eclipse of the sun ${solar.at}")
        // The almanacs' full moon of 15 September 2027, 23:03 UT, a week before the equinox.
        near("2027-09-15T23:03:00Z", moments.nextHarvestFullMoon(mecca, evening), 1.5.minutes)
        assertTrue(moments.nextHarvestFullMoon(mecca, evening + 300.days) > evening + 300.days)
    }
}
