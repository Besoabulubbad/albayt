package app.albayt.core.astronomy

import app.albayt.core.astronomy.Reference.Worst
import app.albayt.core.model.Place
import app.albayt.core.model.RoadStar
import app.albayt.core.model.StarGroup
import io.github.cosinekitty.astronomy.ConstellationInfo
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.constellation
import io.github.cosinekitty.astronomy.rotationEctEqj
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * «طريقه بين النجوم» (design v10, H9) against JPL Horizons and the Yale Bright Star Catalogue.
 *
 * The strip of H9 is 312 points wide for the whole circle, so a place along the road needs about a tenth of a degree
 * to land on its point; the angle between the sun and the moon and the angle to the nearest star are shown in whole
 * degrees. A star group is a name, so it must be the right one; it can differ from Horizons' only while a body is on
 * a border.
 */
class StarRoadReferenceTest {

    private val sky = EngineSky()

    private class Star(val name: RoadStar, val place: Pair<Double, Double>, val drift: Pair<Double, Double>) {
        /** Right ascension and declination, in degrees, [years] after 2000. */
        fun at(years: Double): Pair<Double, Double> = Pair(
            place.first + drift.first * years / ARCSECONDS / cos(Math.toRadians(place.second)),
            place.second + drift.second * years / ARCSECONDS,
        )
    }

    /** The catalogue's own lines, read by its printed layout (its bytes count from 1); in the order of [RoadStar]. */
    private val stars: List<Star> = Reference.lines("yale/road-stars.txt").mapIndexed { index, line ->
        fun number(from: Int, to: Int) = line.substring(from - 1, to).trim().toDouble()
        val hours = number(76, 77) + number(78, 79) / 60 + number(80, 83) / ARCSECONDS
        val degrees = number(85, 86) + number(87, 88) / 60 + number(89, 90) / ARCSECONDS
        val sign = if (line[83] == '-') -1 else 1
        Star(RoadStar.entries[index], hours * 15 to sign * degrees, number(149, 154) to number(155, 160))
    }

    private fun yearsSince2000(at: Instant) =
        (at - Instant.parse("2000-01-01T12:00:00Z")).inWholeSeconds / SECONDS_PER_YEAR

    private val abbreviations =
        listOf("Ari", "Tau", "Gem", "Cnc", "Leo", "Vir", "Lib", "Sco", "Oph", "Sgr", "Cap", "Aqr", "Psc")

    private fun group(abbreviation: String): StarGroup? =
        abbreviations.indexOf(abbreviation).takeIf { it >= 0 }?.let { StarGroup.entries[it] }

    /** The thirteen borders as Horizons' sun crosses them in 2027: the group entered, when, and the longitude there. */
    private val borders: List<Triple<StarGroup, Instant, Double>> = Reference.rows("horizons/sun-borders.txt").map {
        Triple(checkNotNull(group(it[3])), Reference.instant(it[4]), (it[2].toDouble() + it[5].toDouble()) / 2)
    }.sortedBy { it.third }

    /**
     * The stretch of the road a longitude is in at [at], from Horizons' borders alone, each carried from the day the
     * sun crossed it by the precession of the equinoxes (50.29 seconds of arc a year). Null within 0.02° of a border.
     */
    private fun expectedStretch(longitude: Double, at: Instant): StarGroup? {
        val moved = borders.map { (group, crossed, border) ->
            group to border + PRECESSION * (at - crossed).inWholeDays / DAYS_PER_YEAR
        }
        if (moved.any { abs(Reference.angleBetween(longitude, it.second)) < 2 * NUDGE }) return null
        return (moved.lastOrNull { it.second <= longitude } ?: moved.last()).first
    }

    /** A place along the road (as Horizons gives it, on the ecliptic of the day) among the stars of 1875. */
    private fun among1875(longitude: Double, latitude: Double, at: Instant): ConstellationInfo {
        val time = Time.fromMillisecondsSince1970(at.toEpochMilliseconds())
        val l = Math.toRadians(longitude)
        val b = Math.toRadians(latitude)
        val among = rotationEctEqj(time).rotate(Vector(cos(b) * cos(l), cos(b) * sin(l), sin(b), time)).toEquatorial()
        return constellation(among.ra, among.dec)
    }

    /**
     * Whether a place is within a hundredth of a degree of a border of the star groups. There the two services may
     * name different groups, and neither is wrong: the moon can run along a border for hours.
     */
    private fun onBorder(longitude: Double, latitude: Double, at: Instant): Boolean {
        val here = among1875(longitude, latitude, at).symbol
        return listOf(-NUDGE to 0.0, NUDGE to 0.0, 0.0 to -NUDGE, 0.0 to NUDGE)
            .any { (east, north) -> among1875(longitude + east, latitude + north, at).symbol != here }
    }

    /**
     * One corner of the sky the two sources name differently: right ascension 16h16m to 16h22.5m, declination −19°15′
     * to −18°15′, in the coordinates of 1875 the borders are drawn in. The published table of the borders (Roman 1987,
     * "Identification of a constellation from a position", CDS catalogue VI/42, line "16.2667 16.3750 -19.2500 Sco")
     * gives it to the Scorpion, and the engine follows that table; Horizons gives it to Ophiuchus.
     */
    private fun inDisputedCorner(longitude: Double, latitude: Double, at: Instant): Boolean =
        among1875(longitude, latitude, at).let { it.ra1875 in 16.2667..16.375 && it.dec1875 in -19.25..-18.25 }

    /** How our group for a body compares with Horizons' at one moment. */
    private enum class Verdict { Same, OnBorder, Disputed, Wrong }

    private fun verdict(ours: StarGroup?, theirs: String, longitude: Double, latitude: Double, at: Instant): Verdict {
        val scorpionOrOphiuchus = ours == StarGroup.Scorpius && theirs == "Oph"
        return when {
            ours == group(theirs) -> Verdict.Same
            onBorder(longitude, latitude, at) -> Verdict.OnBorder
            scorpionOrOphiuchus && inDisputedCorner(longitude, latitude, at) -> Verdict.Disputed
            else -> Verdict.Wrong
        }
    }

    @Test
    fun the_sun_and_the_moon_are_where_horizons_puts_them_along_the_road() {
        val sun = Worst()
        val moon = Worst()
        val verdicts = Reference.geocentric.flatMap { theirs ->
            val road = sky.road(theirs.time)
            sun.take(abs(Reference.angleBetween(road.sun.longitude, theirs.sunLongitude)))
            moon.take(
                abs(Reference.angleBetween(road.moon.longitude, theirs.moon.longitude)),
                abs(road.moon.latitude - theirs.moon.latitude),
            )
            assertEquals(road.sun.stretch, road.sun.group, "the sun is on the road")
            listOf(
                verdict(road.sun.group, theirs.sunGroup, theirs.sunLongitude, 0.0, theirs.time),
                verdict(road.moon.group, theirs.moon.group, theirs.moon.longitude, theirs.moon.latitude, theirs.time),
            )
        }
        val counts = verdicts.groupingBy { it }.eachCount()
        println(
            "road: ${Reference.geocentric.size} moments over thirteen months; " +
                "worst sun ${"%.4f".format(sun.value)}°, moon ${"%.4f".format(moon.value)}°; groups $counts",
        )
        assertTrue(sun.value <= ALONG_DEGREES && moon.value <= ALONG_DEGREES, "sun $sun, moon $moon")
        assertEquals(null, counts[Verdict.Wrong], "wrong groups")
        assertTrue((counts[Verdict.OnBorder] ?: 0) < 10, "on a border: $counts")
    }

    @Test
    fun the_moons_star_group_holds_for_a_whole_turn_of_its_nodes() {
        val wrongStretch = mutableListOf<String>()
        val outside = sortedMapOf<String, Int>()
        val place = Worst()
        var neighbour = 0
        val rows = Reference.rows("horizons/moon-star-groups.txt")
        val verdicts = rows.map { row ->
            val at = Reference.instant(row[0])
            val longitude = row[2].toDouble()
            val latitude = row[3].toDouble()
            val moon = sky.road(at).moon
            place.take(abs(Reference.angleBetween(moon.longitude, longitude)), abs(moon.latitude - latitude))
            val stretch = expectedStretch(longitude, at)
            if (stretch != null && moon.stretch != stretch) wrongStretch += "$at: ${moon.stretch}, expected $stretch"
            val theirs = group(row[1])
            if (theirs == null) outside[row[1]] = (outside[row[1]] ?: 0) + 1
            if (theirs != null && stretch != null && theirs != stretch) neighbour++
            verdict(moon.group, row[1], longitude, latitude, at)
        }
        val counts = verdicts.groupingBy { it }.eachCount()
        println(
            "moon's star group: ${rows.size} days from 2020 to 2039; in none of the thirteen on " +
                "${outside.values.sum()} $outside; in a neighbour of its stretch on $neighbour; " +
                "worst place ${"%.4f".format(place.value)}°; against Horizons $counts",
        )
        assertTrue(outside.values.sum() > 200, "days outside the thirteen: $outside")
        assertTrue(place.value <= ALONG_DEGREES, "worst place: $place")
        assertTrue(wrongStretch.isEmpty(), wrongStretch.take(SHOWN).joinToString("\n"))
        assertEquals(null, counts[Verdict.Wrong], "wrong groups")
        assertTrue((counts[Verdict.OnBorder] ?: 0) < 60 && (counts[Verdict.Disputed] ?: 0) <= 3, "$counts")
    }

    @Test
    fun the_thirteen_stretches_begin_where_horizons_sun_changes_group() {
        val worst = Worst()
        borders.forEach { (entered, crossed, longitude) ->
            val stretches = sky.road(crossed).stretches
            assertEquals(StarGroup.entries, stretches.map { it.group })
            val stretch = stretches.first { it.group == entered }
            worst.take(abs(Reference.angleBetween(stretch.from, longitude)))
            // Each stretch ends where the next begins, all the way round.
            assertEquals(stretch.to, stretches[(stretches.indexOf(stretch) + 1) % stretches.size].from)
        }
        println("road's borders: 13 against Horizons' sun in 2027; worst ${"%.4f".format(worst.value)}°")
        assertTrue(worst.value <= BORDER_DEGREES, "worst border: $worst")
    }

    /**
     * A star's place along the road, worked out a second way from the catalogue: its place among the stars of 2000
     * turned onto the ecliptic of 2000 (obliquity 23.4392911°), then carried to the ecliptic of the day by Meeus's
     * precession formulas (Astronomical Algorithms, chapter 21, 21.5 to 21.7). That is the mean ecliptic; ours is the
     * true one, which nods by up to 0.005°.
     */
    @Test
    fun the_nine_stars_sit_on_the_road_where_the_catalogue_puts_them() {
        val worst = Worst()
        val dates = listOf("2000-01-01T12:00:00Z", "2026-12-23T18:41:00Z", "2040-06-01T00:00:00Z").map(Instant::parse)
        dates.forEach { at ->
            val ours = sky.road(at).stars
            assertEquals(RoadStar.entries, ours.map { it.star })
            stars.zip(ours).forEach { (star, mine) ->
                val (longitude, latitude) = eclipticOfDate(star, yearsSince2000(at))
                worst.take(abs(Reference.angleBetween(mine.longitude, longitude)), abs(mine.latitude - latitude))
            }
        }
        println("road's stars: nine at three dates; worst ${"%.4f".format(worst.value)}°")
        assertTrue(worst.value <= STAR_DEGREES, "worst star: $worst")
    }

    private fun eclipticOfDate(star: Star, years: Double): Pair<Double, Double> {
        val (ra, dec) = star.at(years).let { Math.toRadians(it.first) to Math.toRadians(it.second) }
        val obliquity = Math.toRadians(23.4392911)
        val beta0 = asin(sin(dec) * cos(obliquity) - cos(dec) * sin(obliquity) * sin(ra))
        val lambda0 = atan2(sin(ra) * cos(obliquity) + tan(dec) * sin(obliquity), cos(ra))
        val t = years / 100
        val eta = Math.toRadians((47.0029 * t - 0.03302 * t * t + 0.000060 * t * t * t) / ARCSECONDS)
        val pi = Math.toRadians(174.876384 - (869.8089 * t - 0.03536 * t * t) / ARCSECONDS)
        val p = Math.toRadians((5029.0966 * t + 1.11113 * t * t - 0.000006 * t * t * t) / ARCSECONDS)
        val a = cos(eta) * cos(beta0) * sin(pi - lambda0) - sin(eta) * sin(beta0)
        val b = cos(beta0) * cos(pi - lambda0)
        val c = cos(eta) * sin(beta0) + sin(eta) * cos(beta0) * sin(pi - lambda0)
        val lambda = Math.toDegrees(p + pi - atan2(a, b))
        return (lambda % Reference.TURN + Reference.TURN) % Reference.TURN to Math.toDegrees(asin(c))
    }

    /** The stars by their distance from a place among the stars: the haversine formula on the catalogue's places. */
    private fun nearest(rightAscension: Double, declination: Double, years: Double): List<Pair<RoadStar, Double>> =
        stars.map { star ->
            val (ra, dec) = star.at(years)
            star.name to Reference.separation(rightAscension, declination, ra, dec)
        }.sortedBy { it.second }

    /** One moment the moon's place among the stars is known from Horizons, from the earth's centre or from a place. */
    private class Sighting(val at: Instant, val place: Place?, val rightAscension: Double, val declination: Double)

    @Test
    fun the_bright_star_nearest_the_moon_and_the_angle_to_it_match_horizons() {
        val worst = Worst()
        val fromCentre = Reference.geocentric
            .map { Sighting(it.time, null, it.moon.rightAscension, it.moon.declination) }
        val fromPlaces = Reference.rows("horizons/moon-among-stars.txt").map {
            Sighting(Reference.instant(it[1]), Reference.SITES.getValue(it[0]), it[2].toDouble(), it[3].toDouble())
        }
        val sightings = fromCentre + fromPlaces
        val wrong = sightings.mapNotNull { sighting ->
            val expected = nearest(sighting.rightAscension, sighting.declination, yearsSince2000(sighting.at))
            val ours = sky.road(sighting.at, sighting.place).nearestStar
            // Two stars the same distance away, to a twentieth of a degree: either is the nearest.
            val tie = expected[1].second - expected[0].second <= TIE_DEGREES
            if (ours.star != expected[0].first && !tie) return@mapNotNull "${sighting.at}: ${ours.star}"
            worst.take(abs(ours.separation - expected.first { it.first == ours.star }.second))
            null
        }
        println(
            "nearest star: ${sightings.size} moments, from the earth's centre and from three places; " +
                "worst angle ${"%.4f".format(worst.value)}°; ${wrong.size} wrong stars",
        )
        assertTrue(sightings.size > 4500, "moments checked: ${sightings.size}")
        assertTrue(wrong.isEmpty(), wrong.take(SHOWN).joinToString("\n"))
        assertTrue(worst.value <= STAR_DEGREES, "worst angle: $worst")
    }

    @Test
    fun the_moon_itself_matches_horizons() {
        val lit = Worst()
        val phase = Worst()
        val distance = Worst()
        Reference.geocentric.forEach { theirs ->
            val moon = sky.moon(theirs.time)
            lit.take(abs(moon.litFraction * 100 - theirs.moon.litPercent))
            phase.take(abs(Reference.angleBetween(moon.phaseAngle, theirs.elongation)))
            distance.take(abs(moon.distanceKm - theirs.moon.distanceKm))
        }
        println(
            "moon: ${Reference.geocentric.size} moments; worst lit part ${"%.4f".format(lit.value)} of a percent, " +
                "angle from the sun ${"%.4f".format(phase.value)}°, distance ${"%.1f".format(distance.value)} km",
        )
        assertTrue(lit.value <= LIT_PERCENT, "lit: $lit")
        assertTrue(phase.value <= ALONG_DEGREES, "phase: $phase")
        assertTrue(distance.value <= DISTANCE_KM, "distance: $distance")
    }

    /** Meeus, Astronomical Algorithms, example 48.a: on 12 April 1992 at 0h TD the lit part of the disk is 0.6786. */
    @Test
    fun the_lit_part_matches_meeus_worked_example() {
        val lit = sky.moon(Instant.parse("1992-04-11T23:59:01Z")).litFraction // 0h TD is 59 seconds earlier in UT
        assertTrue(abs(lit - 0.6786) <= 0.0002, "lit fraction $lit")
    }

    private companion object {
        const val ARCSECONDS = 3600.0
        const val DAYS_PER_YEAR = 365.25
        const val SECONDS_PER_YEAR = DAYS_PER_YEAR * 86_400
        const val PRECESSION = 50.29 / ARCSECONDS
        const val NUDGE = 0.01
        const val TIE_DEGREES = 0.05
        const val SHOWN = 12

        // Measured on 24 December 2026: along the road the sun 0.0004° and the moon 0.0033°; a border 0.006°; a
        // star's place 0.0044° (the nod of the true ecliptic) and the angle to it 0.007°; the lit part 0.006 of a
        // percent; the moon's distance 53 km (the engine's moon is a shortened theory: the last two digits of a
        // distance shown to the kilometre are not exact).
        const val ALONG_DEGREES = 0.01
        const val BORDER_DEGREES = 0.01
        const val STAR_DEGREES = 0.01
        const val LIT_PERCENT = 0.02
        const val DISTANCE_KM = 60.0
    }
}
