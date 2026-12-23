package app.albayt.core.astronomy

import app.albayt.core.model.CompassPoint
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.Planet
import app.albayt.core.model.SolarEclipseKind
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.KM_PER_AU
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.geoMoon
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.searchRiseSet
import io.github.cosinekitty.astronomy.seasons
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The Moon page (design v8 A2) against published data: NASA's lunar eclipse catalogue 2001–2100 and local solar eclipse
 * contacts (Fred Espenak), the US Naval Observatory's full moons and moonrises, the spherical formula for the angle a
 * rising body makes with the horizon, and a brute-force scan for the moon passing near a planet. Owner's rules
 * (2026-12-02): partial and total eclipses only, seen from the place; a planet within 3°, both up in a dark sky.
 */
class MoonPageReferenceTest {

    private val sky = EngineSky()
    private val moments = EngineMoments(sky)

    private fun lines(path: String) = javaClass.classLoader!!.getResource(path)!!.readText().lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }

    private fun minutesApart(a: Instant, b: Instant) = abs((a - b).inWholeMilliseconds) / MILLIS_PER_MINUTE

    @Test
    fun lunar_eclipses_match_nasa_and_are_listed_only_where_the_moon_is_up() {
        val problems = mutableListOf<String>()
        var checked = 0
        lines("nasa/lunar-eclipses-2001-2100.txt").forEach { row ->
            val f = row.trim().split(Regex("\\s+"))
            val (hours, mins) = f[3].split(':').map(String::toInt)
            val peak = Instant.parse("${f[0]}-%02d-${f[2]}T${f[3]}:00Z".format(MONTHS.indexOf(f[1]) + 1))
            val type = f[4][0]
            val gst = f[11].toDouble() + SIDEREAL_RATE * (hours + mins / 60.0)
            val zenith = Place(f[13].toDouble(), longitude(HOUR_DEGREES * (f[12].toDouble() - gst)))
            val antipode = Place(-zenith.latitude, longitude(zenith.longitude + HALF_TURN))
            fun found(place: Place) = moments.between(place, peak - 1.days, peak + 1.days, TimeZone.UTC)
                .filterIsInstance<NotableMoment.LunarEclipse>()
            val here = found(zenith)
            if (type == 'N') {
                if (here.isNotEmpty()) problems += "${f[0]} ${f[1]} ${f[2]}: a penumbral eclipse was listed"
                return@forEach
            }
            checked++
            val eclipse = here.singleOrNull()
            if (eclipse == null) {
                problems += "${f[0]} ${f[1]} ${f[2]}: not listed where the moon is overhead"
                return@forEach
            }
            val partial = f[9].removeSuffix("m").toDouble() * 2
            if (minutesApart(eclipse.at, peak) > PEAK_MINUTES) problems += "$row: peak ${eclipse.at}"
            if (eclipse.total != (type == 'T')) problems += "$row: total=${eclipse.total}"
            val ourPartial = (eclipse.partialEnds - eclipse.partialBegins).inWholeSeconds / 60.0
            if (abs(ourPartial - partial) > DURATION_MINUTES) problems += "$row: partial $ourPartial min"
            if (type == 'T') {
                val total = f[10].removeSuffix("m").toDouble() * 2
                val ours = (eclipse.totalEnds!! - eclipse.totalBegins!!).inWholeSeconds / 60.0
                if (abs(ours - total) > DURATION_MINUTES) problems += "$row: total $ours min"
            }
            if (found(antipode).isNotEmpty()) problems += "$row: listed on the far side of the Earth"
        }
        println("NASA lunar eclipses: $checked partial or total checked, ${problems.size} problems")
        assertEquals(EXPECTED_UMBRAL_ECLIPSES, checked)
        assertTrue(problems.isEmpty(), problems.take(SHOWN).joinToString("\n"))
    }

    @Test
    fun local_solar_eclipses_match_published_contacts() {
        val problems = mutableListOf<String>()
        val rows = lines("nasa/local-solar-eclipses.txt")
        rows.forEach { row ->
            val f = row.trim().split(Regex("\\s+"))
            val place = Place(f[0].toDouble(), f[1].toDouble())
            val begins = Instant.parse(f[3])
            val peak = Instant.parse(f[7])
            val ends = Instant.parse(f[11])
            val eclipse = moments.between(place, begins - 1.days, ends + 1.days, TimeZone.UTC)
                .filterIsInstance<NotableMoment.SolarEclipse>().singleOrNull()
            if (eclipse == null) {
                problems += "$row: not listed"
                return@forEach
            }
            val kind = mapOf(
                "P" to SolarEclipseKind.Partial,
                "A" to SolarEclipseKind.Annular,
                "T" to SolarEclipseKind.Total,
            )
            if (eclipse.kind != kind.getValue(f[2])) problems += "$row: ${eclipse.kind}"
            listOf(eclipse.begins to begins, eclipse.at to peak, eclipse.ends to ends).forEach { (ours, theirs) ->
                if (minutesApart(ours, theirs) > CONTACT_MINUTES) problems += "$row: $ours vs $theirs"
            }
            if (f[5] != "-") {
                if (minutesApart(eclipse.centralBegins!!, Instant.parse(f[5])) > CONTACT_MINUTES) problems += "$row: t1"
                if (minutesApart(eclipse.centralEnds!!, Instant.parse(f[9])) > CONTACT_MINUTES) problems += "$row: t2"
            }
        }
        println("local solar eclipses: ${rows.size} checked, ${problems.size} problems")
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    /** USNO's phase file holds one year a decade (…2000, 2010, 2020, 2030…); each sample year is checked whole. */
    @Test
    fun seasonal_closest_and_farthest_full_moons_match_usno() {
        val usnoFull = lines("usno/moonphases.txt").map { it.split(' ') }.filter { it[0] == "2" }
            .map { Instant.parse(it[1]) }
        val problems = mutableListOf<String>()
        var decided = 0
        SAMPLE_YEARS.forEach { year ->
            val from = Instant.parse("$year-01-01T00:00:00Z")
            val to = Instant.parse("${year + 1}-01-01T00:00:00Z")
            val fulls = usnoFull.filter { it >= from && it < to }
            val distances = fulls.map { it to geoMoon(time(it)).length() * KM_PER_AU }
            val expectedExtremes = listOf(
                distances.minBy { it.second }.first to true,
                distances.maxBy { it.second }.first to false,
            )
            listOf(AMMAN to true, SYDNEY to false).forEach { (place, north) ->
                val found = moments.between(place, from, to, TimeZone.UTC)
                val extremes = found.filterIsInstance<NotableMoment.FullMoonDistance>().map { it.at to it.closest }
                problems += compare("$year closest/farthest", expectedExtremes, extremes)
                val s = seasons(year)

                // Decidable from one year of data only when the nearest full moon is within a week of the date:
                // any full moon of a neighbouring year is then at least three weeks away.
                fun check(name: String, date: Time, ours: List<Instant>) {
                    val nearest = fulls.minBy { abs((it - instant(date)).inWholeMinutes) }
                    if (abs((nearest - instant(date)).inWholeHours) > DECIDABLE_HOURS) return
                    decided++
                    if (ours.none { minutesApart(it, nearest) <= FULL_MOON_MINUTES }) {
                        problems += "$year $name: $ours, USNO $nearest"
                    }
                }
                val winter = found.filterIsInstance<NotableMoment.WinterFullMoon>().map { it.at }
                val harvest = found.filterIsInstance<NotableMoment.HarvestFullMoon>().map { it.at }
                check("winter", if (north) s.decemberSolstice else s.juneSolstice, winter)
                check("harvest", if (north) s.septemberEquinox else s.marchEquinox, harvest)
            }
        }
        println("full moons: ${SAMPLE_YEARS.size} years, $decided seasonal moons decidable, ${problems.size} problems")
        assertTrue(decided > 0)
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun moon_planet_meetings_match_a_brute_force_scan() {
        val from = Instant.parse("2025-01-01T00:00:00Z")
        val to = Instant.parse("2025-07-01T00:00:00Z")
        val problems = mutableListOf<String>()
        var total = 0
        listOf(AMMAN, JAKARTA, LONDON).forEach { place ->
            val ours = moments.between(place, from, to, TimeZone.UTC).filterIsInstance<NotableMoment.MoonNearPlanet>()
            val expected = scanMeetings(place, from, to)
            total += expected.size
            val oursKeys = ours.map { it.planet to it.at }.toSet()
            val expectedKeys = expected.map { it.first to it.second }.toSet()
            (expectedKeys - oursKeys).forEach { problems += "$place: missed $it" }
            (oursKeys - expectedKeys).forEach { problems += "$place: extra $it" }
            ours.forEach { m ->
                val e = expected.firstOrNull { it.first == m.planet && it.second == m.at } ?: return@forEach
                if (abs(e.third - m.separation) > SEPARATION_DEGREES) problems += "$place ${m.planet}: ${m.separation}"
            }
        }
        println("moon near a planet: $total meetings in six months at three places, ${problems.size} problems")
        assertTrue(total > 0, "the scan should find some meetings")
        assertTrue(problems.isEmpty(), problems.take(SHOWN).joinToString("\n"))
    }

    /** Every night, every planet, every 10 minutes from sunset: no shortcut; separation by the law of cosines. */
    private fun scanMeetings(place: Place, from: Instant, to: Instant): List<Triple<Planet, Instant, Double>> {
        val observer = Observer(place.latitude, place.longitude, place.elevationMeters)
        val result = mutableListOf<Triple<Planet, Instant, Double>>()
        var sunset = searchRiseSet(Body.Sun, observer, Direction.Set, time(from).addDays(-1.0), 2.0)!!
        while (sunset.ut < time(to).ut) {
            val sunrise = searchRiseSet(Body.Sun, observer, Direction.Rise, sunset, 1.0)!!
            PLANETS.forEach { (planet, body) ->
                closestInNight(observer, body, sunset, sunrise)?.takeIf { it.second <= 3.0 }
                    ?.let { result += Triple(planet, instant(it.first), it.second) }
            }
            sunset = searchRiseSet(Body.Sun, observer, Direction.Set, sunrise, 2.0)!!
        }
        return result.filter { it.second >= from && it.second < to }
    }

    private fun closestInNight(observer: Observer, body: Body, sunset: Time, sunrise: Time): Pair<Time, Double>? {
        var best: Pair<Time, Double>? = null
        var t = sunset
        while (t.ut <= sunrise.ut) {
            val visible = altitude(Body.Sun, observer, t) <= -6.0 &&
                altitude(Body.Moon, observer, t) > 0 && altitude(body, observer, t) > 0
            val sep = if (visible) cosineLawSeparation(observer, body, t) else null
            if (sep != null && (best == null || sep < best.second)) best = t to sep
            t = t.addDays(10.0 / 1440)
        }
        return best
    }

    private fun cosineLawSeparation(observer: Observer, body: Body, t: Time): Double {
        val a = equator(Body.Moon, t, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val b = equator(body, t, observer, EquatorEpoch.OfDate, Aberration.Corrected)
        val ra = Math.toRadians((a.ra - b.ra) * HOUR_DEGREES)
        val d1 = Math.toRadians(a.dec)
        val d2 = Math.toRadians(b.dec)
        return Math.toDegrees(acos((sin(d1) * sin(d2) + cos(d1) * cos(d2) * cos(ra)).coerceIn(-1.0, 1.0)))
    }

    @Test
    fun nightly_rise_delays_match_usno_moonrises() {
        val problems = mutableListOf<String>()
        listOf("-81 29", "150 -45").forEach { where -> // the places USNO gives moonrises for
            val rises = lines("usno/riseset.txt").map { it.trim().split(Regex("\\s+")) }
                .filter { it[0] == "Moon" && "${it[1]} ${it[2]}" == where && it[4] == "r" }
                .map { Instant.parse(it[3].replace("Z", ":00Z")) }.take(RISES)
            val (lon, lat) = where.split(' ').map(String::toDouble)
            val ours = sky.riseDelays(Place(lat, lon), rises.first() + 30.minutes, RISES - 2)
            ours.forEachIndexed { i, delay ->
                val expected = (rises[i + 1] - rises[i]).inWholeSeconds / 60.0 - MINUTES_PER_DAY
                if (minutesApart(delay.rise.time, rises[i + 1]) > RISE_MINUTES) problems += "$where ${delay.rise.time}"
                if (abs(delay.delayMinutes - expected) > DELAY_MINUTES) {
                    problems += "$where: delay ${delay.delayMinutes} vs $expected"
                }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun the_rise_angle_follows_the_spherical_formula() {
        val observer = Observer(AMMAN.latitude, AMMAN.longitude, 0.0)
        val problems = (0 until DATES).mapNotNull { i ->
            val path = sky.moonPath(AMMAN, Instant.parse("2025-01-01T12:00:00Z") + (i * DATE_STEP_DAYS).days)
            val rise = path.rise ?: return@mapNotNull "no rise"
            val dec = equator(Body.Moon, time(rise.time), observer, EquatorEpoch.OfDate, Aberration.Corrected).dec
            // cos θ = sin φ / cos δ: the angle between a rising body's daily circle and the horizon.
            val expected = Math.toDegrees(acos(sin(Math.toRadians(AMMAN.latitude)) / cos(Math.toRadians(dec))))
            val angle = path.riseAngle!!
            "rise ${rise.time}: $angle vs $expected".takeIf { abs(angle - expected) > ANGLE_DEGREES }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun the_path_runs_from_rise_to_set_through_the_highest_point() {
        val problems = mutableListOf<String>()
        repeat(DATES) { i ->
            val at = Instant.parse("2025-01-01T20:00:00Z") + (i * DATE_STEP_DAYS).days
            val path = sky.moonPath(AMMAN, at)
            val points = path.points
            val endsMatch = points.first().time == path.rise!!.time && points.last().time == path.set!!.time
            if (!endsMatch) problems += "$at: ends"
            if (points.zipWithNext().any { (a, b) -> b.time <= a.time }) problems += "$at: order"
            val top = points.maxOf { it.altitude }
            val highest = path.highest!!.altitude
            if (top > highest + 0.05 || top < highest - HIGHEST_DEGREES) problems += "$at: top $top vs $highest"
            val horizon = -1.0..0.5
            if (points.first().altitude !in horizon || points.last().altitude !in horizon) problems += "$at: horizon"
            val now = sky.moonPosition(AMMAN, at)
            val up = now.altitude > 0
            if (up && (at < path.rise!!.time || at > path.set!!.time)) problems += "$at: up but outside its passage"
            if (!up && path.rise!!.time < at) problems += "$at: down but the passage began earlier"
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun a_lunar_month_has_29_or_30_nights_by_the_rule() {
        val problems = mutableListOf<String>()
        var at = Instant.parse("2025-01-01T12:00:00Z")
        repeat(MONTHS_TO_CHECK) {
            val month = sky.lunarMonth(AMMAN, at)!!
            val nights = month.nights
            if (nights.size !in 29..30) problems += "${nights.first().began}: ${nights.size} nights"
            if (nights.map { it.number } != (1..nights.size).toList()) problems += "${nights.first().began}: numbering"
            nights.zipWithNext().forEach { (a, b) ->
                val hours = (b.began - a.began).inWholeMinutes / 60.0
                if (hours !in 23.5..24.5) problems += "${a.began}: next night after $hours h"
            }
            val rule = sky.lunarNight(AMMAN, nights.first().began + 1.minutes)!!
            if (rule.number != 1 || rule.began != nights.first().began) problems += "${nights.first().began}: night 1"
            val next = sky.lunarMonth(AMMAN, nights.last().began + PROBE_HOURS.hours)!!.nights.first()
            val gap = (next.began - nights.last().began).inWholeMinutes / 60.0
            if (gap !in 23.5..24.5) problems += "${nights.last().began}: next month starts after $gap h"
            if (nights.first().litFraction > 0.1 || nights.maxOf { it.litFraction } < 0.98) problems += "lit fractions"
            at = next.began + PROBE_HOURS.hours
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
    }

    @Test
    fun compass_points_cover_the_circle() {
        assertEquals(CompassPoint.N, CompassPoint.of(0.0))
        assertEquals(CompassPoint.N, CompassPoint.of(11.24))
        assertEquals(CompassPoint.NNE, CompassPoint.of(11.26))
        assertEquals(CompassPoint.ENE, CompassPoint.of(68.0))
        assertEquals(CompassPoint.S, CompassPoint.of(180.0))
        assertEquals(CompassPoint.W, CompassPoint.of(270.0))
        assertEquals(CompassPoint.N, CompassPoint.of(359.0))
        assertEquals(CompassPoint.N, CompassPoint.of(-10.0))
    }

    private fun compare(what: String, expected: List<Pair<Instant, Boolean>>, found: List<Pair<Instant, Boolean>>) =
        buildList {
            if (expected.size != found.size) add("$what: ${found.size} found, ${expected.size} expected")
            expected.forEach { (t, flag) ->
                val match = found.any { it.second == flag && minutesApart(it.first, t) <= FULL_MOON_MINUTES }
                if (!match) add("$what: $t missing")
            }
        }

    private fun nearest(fulls: List<Instant>, t: Time): Instant? =
        fulls.minBy { abs((it - instant(t)).inWholeMinutes) }.takeIf { abs((it - instant(t)).inWholeDays) <= 15 }

    private fun altitude(body: Body, observer: Observer, t: Time): Double =
        equator(body, t, observer, EquatorEpoch.OfDate, Aberration.Corrected)
            .let { horizon(t, observer, it.ra, it.dec, Refraction.Normal).altitude }

    private fun longitude(degrees: Double): Double =
        ((degrees + HALF_TURN) % FULL_TURN + FULL_TURN) % FULL_TURN - HALF_TURN

    private fun time(i: Instant) = Time.fromMillisecondsSince1970(i.toEpochMilliseconds())
    private fun instant(t: Time) = Instant.fromEpochMilliseconds(t.toMillisecondsSince1970())

    private companion object {
        val AMMAN = Place(31.95, 35.93)
        val JAKARTA = Place(-6.2, 106.85)
        val LONDON = Place(51.5, -0.13)
        val SYDNEY = Place(-33.87, 151.21)
        val PLANETS = listOf(
            Planet.Mercury to Body.Mercury,
            Planet.Venus to Body.Venus,
            Planet.Mars to Body.Mars,
            Planet.Jupiter to Body.Jupiter,
            Planet.Saturn to Body.Saturn,
        )
        val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        const val EXPECTED_UMBRAL_ECLIPSES = 143
        const val MILLIS_PER_MINUTE = 60_000.0
        const val MINUTES_PER_DAY = 1440.0
        const val SIDEREAL_RATE = 1.00273790935
        const val HOUR_DEGREES = 15.0
        const val HALF_TURN = 180.0
        const val FULL_TURN = 360.0
        const val PEAK_MINUTES = 1.5 // the catalogue gives whole minutes
        const val DURATION_MINUTES = 2.0
        const val CONTACT_MINUTES = 1.0
        const val FULL_MOON_MINUTES = 2.0
        const val SEPARATION_DEGREES = 0.001
        const val RISES = 40
        const val RISE_MINUTES = 1.5
        const val DELAY_MINUTES = 2.5 // two USNO times, each rounded to the minute
        const val DATES = 24
        const val DATE_STEP_DAYS = 15
        const val ANGLE_DEGREES = 2.0 // the moon's own motion tilts the path slightly
        const val HIGHEST_DEGREES = 0.2 // 10-minute sampling near the top
        const val MONTHS_TO_CHECK = 24
        const val SHOWN = 30
        const val PROBE_HOURS = 26
        const val DECIDABLE_HOURS = 7 * 24
        val SAMPLE_YEARS = listOf(1990, 2000, 2010, 2020, 2030, 2040, 2050)
    }
}
