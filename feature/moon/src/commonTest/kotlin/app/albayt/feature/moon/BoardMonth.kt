package app.albayt.feature.moon

import app.albayt.core.domain.CrescentAhead
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.domain.MoonDoors
import app.albayt.core.domain.MoonMonth
import app.albayt.core.domain.MoonNight
import app.albayt.core.domain.NightName
import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.HijriMonth
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.MonthNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Planet
import app.albayt.core.model.SolarEclipseKind
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The board's month, its next crescent and its notable moments (design v10 H5, H6, H10), as `core:astronomy` gives
 * them for Amman on the evening of 23 December 2026: رجب's thirty nights, the crescent of شعبان on Friday 8 January
 * 2027, and the moments of the twelve months after. The pictures can be read against the board's.
 */
internal object BoardMonth {

    /** One night as the engine gave it: its sunset, its moon then, and the moon's rise and set in its dark hours. */
    private class Night(
        val began: String,
        val lit: Double,
        val angle: Double,
        val phase: MoonPhaseName,
        val rise: String?,
        val set: String?,
    )

    private val engine = listOf(
        Night("2026-12-09T14:32:02Z", 0.004, 6.0, MoonPhaseName.New, "2026-12-09T04:50:48Z", "2026-12-09T14:38:14Z"),
        Night("2026-12-10T14:32:13Z", 0.023, 17.0, MoonPhaseName.New, "2026-12-10T05:41:51Z", "2026-12-10T15:31:39Z"),
        Night(
            "2026-12-11T14:32:25Z",
            0.059,
            28.0,
            MoonPhaseName.WaxingCrescent,
            "2026-12-11T06:27:17Z",
            "2026-12-11T16:27:55Z",
        ),
        Night(
            "2026-12-12T14:32:39Z",
            0.110,
            39.0,
            MoonPhaseName.WaxingCrescent,
            "2026-12-12T07:06:59Z",
            "2026-12-12T17:25:19Z",
        ),
        Night(
            "2026-12-13T14:32:55Z",
            0.176,
            49.0,
            MoonPhaseName.WaxingCrescent,
            "2026-12-13T07:41:40Z",
            "2026-12-13T18:22:37Z",
        ),
        Night(
            "2026-12-14T14:33:13Z",
            0.254,
            60.0,
            MoonPhaseName.WaxingCrescent,
            "2026-12-14T08:12:27Z",
            "2026-12-14T19:19:19Z",
        ),
        Night(
            "2026-12-15T14:33:32Z",
            0.342,
            71.0,
            MoonPhaseName.FirstQuarter,
            "2026-12-15T08:40:35Z",
            "2026-12-15T20:15:42Z",
        ),
        Night(
            "2026-12-16T14:33:53Z",
            0.438,
            83.0,
            MoonPhaseName.FirstQuarter,
            "2026-12-16T09:07:21Z",
            "2026-12-16T21:12:31Z",
        ),
        Night(
            "2026-12-17T14:34:16Z",
            0.539,
            94.0,
            MoonPhaseName.FirstQuarter,
            "2026-12-17T09:34:03Z",
            "2026-12-17T22:10:56Z",
        ),
        Night(
            "2026-12-18T14:34:40Z",
            0.642,
            106.0,
            MoonPhaseName.FirstQuarter,
            "2026-12-18T10:02:04Z",
            "2026-12-18T23:12:13Z",
        ),
        Night(
            "2026-12-19T14:35:05Z",
            0.742,
            119.0,
            MoonPhaseName.WaxingGibbous,
            "2026-12-19T10:33:04Z",
            "2026-12-20T00:17:31Z",
        ),
        Night(
            "2026-12-20T14:35:33Z",
            0.833,
            132.0,
            MoonPhaseName.WaxingGibbous,
            "2026-12-20T11:09:03Z",
            "2026-12-21T01:27:13Z",
        ),
        Night(
            "2026-12-21T14:36:01Z",
            0.910,
            145.0,
            MoonPhaseName.WaxingGibbous,
            "2026-12-21T11:52:25Z",
            "2026-12-22T02:40:01Z",
        ),
        Night("2026-12-22T14:36:31Z", 0.966, 159.0, MoonPhaseName.Full, "2026-12-22T12:45:28Z", "2026-12-23T03:52:14Z"),
        Night("2026-12-23T14:37:03Z", 0.995, 174.0, MoonPhaseName.Full, "2026-12-23T13:49:06Z", "2026-12-24T04:58:50Z"),
        Night("2026-12-24T14:37:36Z", 0.995, 188.0, MoonPhaseName.Full, "2026-12-24T15:01:12Z", "2026-12-25T05:56:11Z"),
        Night("2026-12-25T14:38:10Z", 0.963, 202.0, MoonPhaseName.Full, "2026-12-25T16:16:54Z", "2026-12-26T06:43:46Z"),
        Night(
            "2026-12-26T14:38:46Z",
            0.905,
            216.0,
            MoonPhaseName.WaningGibbous,
            "2026-12-26T17:31:19Z",
            "2026-12-27T07:23:19Z",
        ),
        Night(
            "2026-12-27T14:39:23Z",
            0.825,
            230.0,
            MoonPhaseName.WaningGibbous,
            "2026-12-27T18:41:52Z",
            "2026-12-28T07:57:12Z",
        ),
        Night(
            "2026-12-28T14:40:01Z",
            0.729,
            243.0,
            MoonPhaseName.WaningGibbous,
            "2026-12-28T19:48:10Z",
            "2026-12-29T08:27:38Z",
        ),
        Night(
            "2026-12-29T14:40:40Z",
            0.626,
            256.0,
            MoonPhaseName.LastQuarter,
            "2026-12-29T20:51:08Z",
            "2026-12-30T08:56:26Z",
        ),
        Night(
            "2026-12-30T14:41:21Z",
            0.520,
            268.0,
            MoonPhaseName.LastQuarter,
            "2026-12-30T21:52:00Z",
            "2026-12-31T09:25:11Z",
        ),
        Night(
            "2026-12-31T14:42:02Z",
            0.417,
            280.0,
            MoonPhaseName.LastQuarter,
            "2026-12-31T22:51:54Z",
            "2027-01-01T09:55:20Z",
        ),
        Night(
            "2027-01-01T14:42:45Z",
            0.320,
            291.0,
            MoonPhaseName.LastQuarter,
            "2027-01-01T23:51:33Z",
            "2027-01-02T10:28:11Z",
        ),
        Night(
            "2027-01-02T14:43:29Z",
            0.232,
            303.0,
            MoonPhaseName.WaningCrescent,
            "2027-01-03T00:51:01Z",
            "2027-01-03T11:05:02Z",
        ),
        Night(
            "2027-01-03T14:44:14Z",
            0.156,
            314.0,
            MoonPhaseName.WaningCrescent,
            "2027-01-04T01:49:35Z",
            "2027-01-04T11:46:50Z",
        ),
        Night(
            "2027-01-04T14:45:00Z",
            0.093,
            325.0,
            MoonPhaseName.WaningCrescent,
            "2027-01-05T02:45:53Z",
            "2027-01-05T12:34:00Z",
        ),
        Night(
            "2027-01-05T14:45:47Z",
            0.046,
            336.0,
            MoonPhaseName.WaningCrescent,
            "2027-01-06T03:38:13Z",
            "2027-01-06T13:26:05Z",
        ),
        Night("2027-01-06T14:46:35Z", 0.015, 347.0, MoonPhaseName.New, "2027-01-07T04:25:20Z", "2027-01-07T14:21:42Z"),
        Night("2027-01-07T14:47:23Z", 0.001, 357.0, MoonPhaseName.New, null, null),
    )

    private val names = mapOf(
        1 to NightName.Crescent,
        8 to NightName.FirstQuarter,
        15 to NightName.Full,
        22 to NightName.LastQuarter,
        30 to NightName.Dark,
    )

    val nights: List<MoonNight> = engine.mapIndexed { index, night ->
        val began = Instant.parse(night.began)
        MoonNight(
            night = MonthNight(index + 1, began, night.lit, night.phase, night.angle),
            name = names[index + 1],
            moon = NightMoon(
                began = began,
                darkEnds = began + 13.hours,
                rise = night.rise?.let { HorizonEvent(Instant.parse(it), 57.0) },
                set = night.set?.let { HorizonEvent(Instant.parse(it), 302.0) },
                seen = night.rise != null || night.set != null,
            ),
        )
    }

    /** رجب, seen on its fifteenth night. */
    val rajab = MoonMonth(
        city = BoardEvening.amman,
        zone = BoardEvening.zone,
        asOf = BoardEvening.at,
        name = HijriMonth.Rajab,
        nights = nights,
        tonight = 15,
        earlier = Instant.parse("2026-12-09T02:32:02Z"),
        later = Instant.parse("2027-01-09T02:48:12Z"),
    )

    /** What is seen of the moon on one evening: its lag behind the sun, its height, and its place beside the sunset. */
    private class Seen(val lag: Double, val altitude: Double, val beside: Double)

    private fun evening(sunset: String, moonset: String, seen: Seen) = CrescentEvening(
        sunset = HorizonEvent(Instant.parse(sunset), 244.1),
        moonset = HorizonEvent(Instant.parse(moonset), 249.0),
        lagMinutes = seen.lag,
        altitude = seen.altitude,
        azimuthFromSunset = seen.beside,
        litFraction = 0.0056,
        ageHours = 18.4,
        tilt = 134.0,
    )

    /** The crescent of شعبان: low and thin on its first evening, plain on the evening after. */
    val shaban = CrescentAhead(
        city = BoardEvening.amman,
        zone = BoardEvening.zone,
        asOf = BoardEvening.at,
        month = HijriMonth.Shaban,
        nightsAway = 16,
        before = evening(
            "2027-01-07T14:47:23Z",
            "2027-01-07T14:21:42Z",
            Seen(-25.68, altitude = -4.77, beside = -1.58),
        ),
        first = evening("2027-01-08T14:48:12Z", "2027-01-08T15:19:06Z", Seen(30.90, altitude = 4.84, beside = -5.67)),
        after = evening("2027-01-09T14:49:02Z", "2027-01-09T16:16:44Z", Seen(87.70, altitude = 14.90, beside = -9.74)),
    )

    private val fullMoon = Instant.parse("2026-12-24T01:28:45Z")
    private val sunEclipse = Instant.parse("2027-08-02T10:01:50Z")
    private val moonEclipse = Instant.parse("2028-01-12T04:13:00Z")

    /** The moments of the board, and the ones the board leaves out for room. */
    val moments = MomentsAhead(
        city = BoardEvening.amman,
        zone = BoardEvening.zone,
        asOf = BoardEvening.at,
        tonight = BoardEvening.night.began..Instant.parse("2026-12-24T14:37:36Z"),
        moments = listOf(
            NotableMoment.FullMoonDistance(fullMoon, 356_728.9, closest = true),
            NotableMoment.WinterFullMoon(fullMoon),
            NotableMoment.MoonNearPlanet(Instant.parse("2026-12-27T18:49:23Z"), Planet.Jupiter, 2.85),
            NotableMoment.FullMoonDistance(Instant.parse("2027-01-22T12:17:50Z"), 357_634.8, closest = true),
            NotableMoment.MoonNearPlanet(Instant.parse("2027-01-23T22:21:31Z"), Planet.Jupiter, 1.62),
            NotableMoment.MoonNearPlanet(Instant.parse("2027-03-06T03:26:40Z"), Planet.Mercury, 2.18),
            NotableMoment.MoonNearPlanet(Instant.parse("2027-04-04T02:36:57Z"), Planet.Venus, 2.12),
            NotableMoment.FullMoonDistance(Instant.parse("2027-07-18T15:45:36Z"), 405_968.4, closest = false),
            NotableMoment.SolarEclipse(
                at = sunEclipse,
                kind = SolarEclipseKind.Partial,
                obscuration = 0.783,
                begins = Instant.parse("2027-08-02T08:42:01Z"),
                ends = Instant.parse("2027-08-02T11:18:25Z"),
                centralBegins = null,
                centralEnds = null,
            ),
            NotableMoment.HarvestFullMoon(Instant.parse("2027-09-15T23:04:09Z")),
            NotableMoment.WinterFullMoon(Instant.parse("2027-12-13T16:09:18Z")),
            NotableMoment.LunarEclipse(
                at = moonEclipse,
                total = false,
                partialBegins = Instant.parse("2028-01-12T03:43:10Z"),
                partialEnds = Instant.parse("2028-01-12T04:42:50Z"),
                totalBegins = null,
                totalEnds = null,
                moonAtBegin = 10.9,
                moonAtPeak = 5.6,
                moonAtEnd = 0.6,
            ),
        ),
    )

    val doors = MoonDoors(BoardEvening.amman.id, rajab, shaban, moments, rise = BoardSky.week[2])
}
