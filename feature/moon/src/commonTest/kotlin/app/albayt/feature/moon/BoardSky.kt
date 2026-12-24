package app.albayt.feature.moon

import app.albayt.core.domain.DayLine
import app.albayt.core.domain.MoonRoad
import app.albayt.core.domain.MoonWithSun
import app.albayt.core.domain.RiseWeek
import app.albayt.core.model.Culmination
import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MoonPhaseName
import app.albayt.core.model.NearStar
import app.albayt.core.model.NightRise
import app.albayt.core.model.Road
import app.albayt.core.model.RoadPosition
import app.albayt.core.model.RoadStar
import app.albayt.core.model.RoadStretch
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.StarGroup
import app.albayt.core.model.StarOnRoad
import app.albayt.core.model.UpSpan
import kotlin.time.Instant

/**
 * The board's evening for the moon with the sun and for why it changes (design v10 H8, H9), as `core:astronomy`
 * gives it for Amman on 23 December 2026: the day's line, the three paths across the sky (a point each half hour),
 * the nightly delays of this week and of the week of the autumn full moon, and the road among the stars. The
 * pictures can be read against the board's.
 */
internal object BoardSky {

    /** A point of a path as the engine printed it. */
    private class P(val at: String, val azimuth: Double, val altitude: Double)

    val moonPath = SkyPath(
        rise = HorizonEvent(Instant.parse("2026-12-23T13:49:06.842Z"), 57.007),
        set = HorizonEvent(Instant.parse("2026-12-24T04:58:50.308Z"), 302.366),
        highest = Culmination(Instant.parse("2026-12-23T21:24:53.280Z"), 85.442),
        riseAngle = 53.52,
        points = listOf(
            P("2026-12-23T13:49:06Z", 57.0, -0.2), P("2026-12-23T14:19:06Z", 60.7, 4.5),
            P("2026-12-23T14:49:06Z", 64.0, 9.8), P("2026-12-23T15:19:06Z", 67.2, 15.4),
            P("2026-12-23T15:49:06Z", 70.3, 21.0), P("2026-12-23T16:19:06Z", 73.2, 26.8),
            P("2026-12-23T16:49:06Z", 76.0, 32.7), P("2026-12-23T17:19:06Z", 78.9, 38.7),
            P("2026-12-23T17:49:06Z", 81.7, 44.8), P("2026-12-23T18:19:06Z", 84.7, 50.9),
            P("2026-12-23T18:49:06Z", 88.0, 57.0), P("2026-12-23T19:19:06Z", 91.8, 63.2),
            P("2026-12-23T19:49:06Z", 96.7, 69.3), P("2026-12-23T20:19:06Z", 104.0, 75.4),
            P("2026-12-23T20:49:06Z", 118.8, 81.2), P("2026-12-23T21:19:06Z", 164.7, 85.3),
            P("2026-12-23T21:49:06Z", 229.7, 83.1), P("2026-12-23T22:19:06Z", 251.5, 77.7),
            P("2026-12-23T22:49:06Z", 260.6, 71.7), P("2026-12-23T23:19:06Z", 266.2, 65.5),
            P("2026-12-23T23:49:06Z", 270.3, 59.4), P("2026-12-24T00:19:06Z", 273.7, 53.2),
            P("2026-12-24T00:49:06Z", 276.8, 47.0), P("2026-12-24T01:19:06Z", 279.7, 41.0),
            P("2026-12-24T01:49:06Z", 282.5, 34.9), P("2026-12-24T02:19:06Z", 285.4, 29.0),
            P("2026-12-24T02:49:06Z", 288.2, 23.1), P("2026-12-24T03:19:06Z", 291.2, 17.3),
            P("2026-12-24T03:49:06Z", 294.3, 11.7), P("2026-12-24T04:19:06Z", 297.6, 6.3),
            P("2026-12-24T04:49:06Z", 301.2, 1.2), P("2026-12-24T04:58:50Z", 302.4, -0.2),
        ).map { SkyPosition(Instant.parse(it.at), it.azimuth, it.altitude) },
    )

    val sunPath = SkyPath(
        rise = HorizonEvent(Instant.parse("2026-12-24T04:33:51.918Z"), 117.345),
        set = HorizonEvent(Instant.parse("2026-12-24T14:37:36.168Z"), 242.665),
        highest = Culmination(Instant.parse("2026-12-24T09:35:43.287Z"), 34.655),
        riseAngle = 55.12,
        points = listOf(
            P("2026-12-24T04:33:51Z", 117.3, -0.2), P("2026-12-24T05:03:51Z", 121.4, 4.9),
            P("2026-12-24T05:33:51Z", 125.8, 10.1), P("2026-12-24T06:03:51Z", 130.7, 15.1),
            P("2026-12-24T06:33:51Z", 136.0, 19.7), P("2026-12-24T07:03:51Z", 141.9, 23.8),
            P("2026-12-24T07:33:51Z", 148.4, 27.5), P("2026-12-24T08:03:51Z", 155.5, 30.5),
            P("2026-12-24T08:33:51Z", 163.1, 32.7), P("2026-12-24T09:03:51Z", 171.2, 34.1),
            P("2026-12-24T09:33:51Z", 179.5, 34.7), P("2026-12-24T10:03:51Z", 187.8, 34.2),
            P("2026-12-24T10:33:51Z", 195.9, 32.9), P("2026-12-24T11:03:51Z", 203.6, 30.8),
            P("2026-12-24T11:33:51Z", 210.8, 27.9), P("2026-12-24T12:03:51Z", 217.3, 24.3),
            P("2026-12-24T12:33:51Z", 223.3, 20.2), P("2026-12-24T13:03:51Z", 228.7, 15.7),
            P("2026-12-24T13:33:51Z", 233.6, 10.7), P("2026-12-24T14:03:51Z", 238.1, 5.5),
            P("2026-12-24T14:33:51Z", 242.2, 0.4), P("2026-12-24T14:37:36Z", 242.7, -0.2),
        ).map { SkyPosition(Instant.parse(it.at), it.azimuth, it.altitude) },
    )

    val summerSunPath = SkyPath(
        rise = HorizonEvent(Instant.parse("2027-06-21T02:30:43.502Z"), 61.457),
        set = HorizonEvent(Instant.parse("2027-06-21T16:45:12.546Z"), 298.544),
        highest = Culmination(Instant.parse("2027-06-21T09:37:57.953Z"), 81.484),
        riseAngle = 54.43,
        points = listOf(
            P("2027-06-21T02:30:43Z", 61.5, -0.2), P("2027-06-21T03:00:43Z", 65.3, 5.0),
            P("2027-06-21T03:30:43Z", 69.0, 10.8), P("2027-06-21T04:00:43Z", 72.4, 16.8),
            P("2027-06-21T04:30:43Z", 75.8, 22.9), P("2027-06-21T05:00:43Z", 79.1, 29.1),
            P("2027-06-21T05:30:43Z", 82.4, 35.4), P("2027-06-21T06:00:43Z", 85.8, 41.7),
            P("2027-06-21T06:30:43Z", 89.6, 48.0), P("2027-06-21T07:00:43Z", 93.8, 54.4),
            P("2027-06-21T07:30:43Z", 98.8, 60.7), P("2027-06-21T08:00:43Z", 105.5, 66.9),
            P("2027-06-21T08:30:43Z", 115.6, 72.9), P("2027-06-21T09:00:43Z", 133.7, 78.2),
            P("2027-06-21T09:30:43Z", 168.9, 81.3), P("2027-06-21T10:00:43Z", 212.0, 80.1),
            P("2027-06-21T10:30:43Z", 237.1, 75.6), P("2027-06-21T11:00:43Z", 250.2, 69.9),
            P("2027-06-21T11:30:43Z", 258.2, 63.7), P("2027-06-21T12:00:43Z", 263.9, 57.4),
            P("2027-06-21T12:30:43Z", 268.5, 51.1), P("2027-06-21T13:00:43Z", 272.4, 44.7),
            P("2027-06-21T13:30:43Z", 276.0, 38.4), P("2027-06-21T14:00:43Z", 279.3, 32.1),
            P("2027-06-21T14:30:43Z", 282.6, 25.9), P("2027-06-21T15:00:43Z", 286.0, 19.7),
            P("2027-06-21T15:30:43Z", 289.3, 13.7), P("2027-06-21T16:00:43Z", 292.9, 7.8),
            P("2027-06-21T16:30:43Z", 296.6, 2.2), P("2027-06-21T16:45:12Z", 298.5, -0.2),
        ).map { SkyPosition(Instant.parse(it.at), it.azimuth, it.altitude) },
    )

    private val rajab = Instant.parse("2026-12-09T00:52:31Z")
    private val rabiAlThani = Instant.parse("2027-09-01T00:00:00Z")

    /** A night's moonrise: its number, its sunset, its rise, and the minutes after the rise before and the sunset. */
    private fun rise(night: Int, began: String, rose: String, minutes: Pair<Double, Double>, conjunction: Instant) =
        NightRise(
            night = LunarNight(night, Instant.parse(began), Instant.parse(began), conjunction),
            rise = HorizonEvent(Instant.parse(rose), 57.0),
            delayMinutes = minutes.first,
            afterSunsetMinutes = minutes.second,
        )

    /** The nights of رجب from the thirteenth to the nineteenth. */
    val week = listOf(
        rise(13, "2026-12-21T14:36:01Z", "2026-12-21T11:52:25Z", 43.37 to -163.60, rajab),
        rise(14, "2026-12-22T14:36:31Z", "2026-12-22T12:45:28Z", 53.05 to -111.05, rajab),
        rise(15, "2026-12-23T14:37:03Z", "2026-12-23T13:49:06Z", 63.64 to -47.94, rajab),
        rise(16, "2026-12-24T14:37:36Z", "2026-12-24T15:01:12Z", 72.10 to 23.61, rajab),
        rise(17, "2026-12-25T14:38:10Z", "2026-12-25T16:16:54Z", 75.70 to 98.74, rajab),
        rise(18, "2026-12-26T14:38:46Z", "2026-12-26T17:31:19Z", 74.42 to 172.56, rajab),
        rise(19, "2026-12-27T14:39:23Z", "2026-12-27T18:41:52Z", 70.54 to 242.49, rajab),
    )

    /** The week of the autumn full moon of 2027, around the evening of its date. */
    val autumnWeek = listOf(
        rise(14, "2027-09-14T15:44:02Z", "2027-09-14T14:50:50Z", 27.26 to -53.19, rabiAlThani),
        rise(15, "2027-09-15T15:42:43Z", "2027-09-15T15:17:08Z", 26.30 to -25.57, rabiAlThani),
        rise(16, "2027-09-16T15:41:23Z", "2027-09-16T15:43:35Z", 26.44 to 2.19, rabiAlThani),
        rise(17, "2027-09-17T15:40:04Z", "2027-09-17T16:11:21Z", 27.76 to 31.28, rabiAlThani),
        rise(18, "2027-09-18T15:38:44Z", "2027-09-18T16:41:43Z", 30.38 to 62.98, rabiAlThani),
        rise(19, "2027-09-19T15:37:25Z", "2027-09-19T17:16:14Z", 34.51 to 98.81, rabiAlThani),
        rise(20, "2027-09-20T15:36:05Z", "2027-09-20T17:56:31Z", 40.29 to 140.43, rabiAlThani),
    )

    private val noon = Instant.parse("2026-12-23T09:00:00Z")
    private val nextNoon = Instant.parse("2026-12-24T09:00:00Z")
    private val sunset = HorizonEvent(Instant.parse("2026-12-23T14:37:03Z"), 242.6)
    private val sunrise = HorizonEvent(Instant.parse("2026-12-24T04:33:51Z"), 117.3)

    val withSun = MoonWithSun(
        city = BoardEvening.amman,
        zone = BoardEvening.zone,
        asOf = BoardEvening.at,
        night = BoardEvening.night,
        day = DayLine(
            from = noon,
            until = nextNoon,
            sunUp = listOf(UpSpan(noon, sunset.time, null, sunset), UpSpan(sunrise.time, nextNoon, sunrise, null)),
            moonUp = listOf(UpSpan(BoardEvening.rise.time, BoardEvening.set.time, BoardEvening.rise, BoardEvening.set)),
        ),
        tonight = week[2],
        tomorrow = week[3],
        allNight = true,
        moon = moonPath,
        sun = sunPath,
        summerSun = summerSunPath,
        winterFullMoon = true,
        week = RiseWeek(week, tonight = 15),
        autumnWeek = RiseWeek(autumnWeek, tonight = 16),
        autumnFullMoon = Instant.parse("2027-09-15T23:04:09Z"),
    )

    val road = MoonRoad(
        city = BoardEvening.amman,
        asOf = BoardEvening.at,
        night = BoardEvening.night,
        phase = MoonPhaseName.Full,
        phaseAngle = 175.95,
        road = Road(
            stretches = listOf(
                RoadStretch(StarGroup.Aries, 29.07, 53.80),
                RoadStretch(StarGroup.Taurus, 53.80, 90.52),
                RoadStretch(StarGroup.Gemini, 90.52, 118.37),
                RoadStretch(StarGroup.Cancer, 118.37, 138.42),
                RoadStretch(StarGroup.Leo, 138.42, 174.23),
                RoadStretch(StarGroup.Virgo, 174.23, 218.19),
                RoadStretch(StarGroup.Libra, 218.19, 241.43),
                RoadStretch(StarGroup.Scorpius, 241.43, 248.02),
                RoadStretch(StarGroup.Ophiuchus, 248.02, 266.62),
                RoadStretch(StarGroup.Sagittarius, 266.62, 300.04),
                RoadStretch(StarGroup.Capricornus, 300.04, 327.87),
                RoadStretch(StarGroup.Aquarius, 327.87, 352.03),
                RoadStretch(StarGroup.Pisces, 352.03, 29.07),
            ),
            stars = listOf(
                StarOnRoad(RoadStar.Alcyone, 60.37, 4.05),
                StarOnRoad(RoadStar.Aldebaran, 70.17, -5.47),
                StarOnRoad(RoadStar.Elnath, 82.95, 5.39),
                StarOnRoad(RoadStar.Alhena, 99.48, -6.74),
                StarOnRoad(RoadStar.Castor, 110.62, 10.10),
                StarOnRoad(RoadStar.Pollux, 113.59, 6.69),
                StarOnRoad(RoadStar.Regulus, 150.21, 0.47),
                StarOnRoad(RoadStar.Spica, 204.22, -2.06),
                StarOnRoad(RoadStar.Antares, 250.14, -4.57),
            ),
            sun = RoadPosition(271.94, 0.0, StarGroup.Sagittarius, StarGroup.Sagittarius),
            moon = RoadPosition(87.90, 4.13, StarGroup.Taurus, StarGroup.Taurus),
            nearestStar = NearStar(RoadStar.Elnath, 5.67),
        ),
        delayMinutes = 63.64,
    )
}
