package app.albayt.core.astronomy

import app.albayt.core.astronomy.Reference.Stand
import app.albayt.core.astronomy.Reference.Worst
import app.albayt.core.model.NotableMoment
import app.albayt.core.model.Place
import app.albayt.core.model.SolarEclipseKind
import kotlinx.datetime.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * What H10 needs beyond its twelve months: the next eclipse of each kind however far ahead, whether the moon is up
 * through an eclipse of it, and the next autumn full moon. Against NASA's catalogue of lunar eclipses (Espenak) and
 * JPL Horizons.
 *
 * An eclipse's times are shown to the minute. Horizons' tables here are a minute apart, so 1.5 minutes; the share of
 * the sun that is covered is shown in whole percent, so half a percent.
 */
class NextMomentsReferenceTest {

    private val sky = EngineSky()
    private val moments = EngineMoments(sky)

    private fun solarEclipses(place: Place, from: String, to: String): List<NotableMoment.SolarEclipse> =
        moments.between(place, Instant.parse(from), Instant.parse(to), TimeZone.UTC)
            .filterIsInstance<NotableMoment.SolarEclipse>()

    // ---- eclipses of the sun, from where Horizons puts the two disks ----

    /** One minute near a new moon: the sun's height, how far apart the two disks are, and their radii, in degrees. */
    private class Disks(
        val time: Instant,
        val sunAltitude: Double,
        val apart: Double,
        val radii: Pair<Double, Double>,
    ) {
        val sunRadius: Double get() = radii.first
        val moonRadius: Double get() = radii.second

        /** How far the disks overlap: above zero they touch. */
        val overlap: Double get() = sunRadius + moonRadius - apart
    }

    private class SolarExpected(
        val contacts: List<Instant>,
        val kind: SolarEclipseKind,
        val covered: Double,
        val seen: Boolean?,
    ) {
        val peak: Instant get() = contacts[1]
    }

    /** One table for each place and new moon: the minutes the two disks are within a degree and a half. */
    private val newMoons: Map<String, List<List<Disks>>> = Reference.rows("horizons/sun-and-moon-at-new-moon.txt")
        .groupBy({ it[0] }) {
            Disks(
                time = Reference.instant(it[1]),
                sunAltitude = it[3].toDouble(),
                apart = Reference.separation(it[2].toDouble(), it[3].toDouble(), it[5].toDouble(), it[6].toDouble()),
                radii = it[4].toDouble() / 2 / ARCSECONDS to it[7].toDouble() / 2 / ARCSECONDS,
            )
        }.mapValues { (_, list) -> Reference.runs(list.sortedBy { it.time }) { a, b -> b.time - a.time > 1.days } }

    /** The eclipse in one table, if the disks touch in it: its contacts, its kind and how much of the sun it covers. */
    private fun eclipseIn(table: List<Disks>): SolarExpected? {
        val closest = table.minBy { it.apart }
        val first = table.zipWithNext().firstOrNull { (a, b) -> a.overlap <= 0 && b.overlap > 0 }
        val last = table.zipWithNext().lastOrNull { (a, b) -> a.overlap > 0 && b.overlap <= 0 }
        if (closest.overlap <= 0 || first == null || last == null) return null
        fun contact(pair: Pair<Disks, Disks>): Instant {
            val (a, b) = pair
            return Reference.between(a.time, b.time, a.overlap / (a.overlap - b.overlap))
        }
        val kind = when {
            closest.apart >= abs(closest.moonRadius - closest.sunRadius) -> SolarEclipseKind.Partial
            closest.moonRadius > closest.sunRadius -> SolarEclipseKind.Total
            else -> SolarEclipseKind.Annular
        }
        // Seen if the sun is up at a contact or at the peak. With no air its centre shows from about −0.5°; within
        // half a degree of that the table cannot say.
        val heights = listOf(first.second, closest, last.first).map { it.sunAltitude - SUN_SHOWS_FROM }
        val seen = when {
            heights.any { it > UNSURE } -> true
            heights.all { it < -UNSURE } -> false
            else -> null
        }
        return SolarExpected(listOf(contact(first), closest.time, contact(last)), kind, covered(closest), seen)
    }

    /** The share of the sun's disk the moon covers: the area the two circles share, over the sun's. */
    private fun covered(d: Disks): Double {
        val s = d.sunRadius
        val m = d.moonRadius
        return when {
            d.apart >= s + m -> 0.0
            d.apart <= abs(m - s) -> if (m >= s) 1.0 else (m * m) / (s * s)
            else -> {
                val a = acos((d.apart * d.apart + s * s - m * m) / (2 * d.apart * s))
                val b = acos((d.apart * d.apart + m * m - s * s) / (2 * d.apart * m))
                (s * s * (a - sin(a) * cos(a)) + m * m * (b - sin(b) * cos(b))) / (Math.PI * s * s)
            }
        }
    }

    private fun sameEclipse(a: Instant, b: Instant) = (a - b).absoluteValue < 6.hours

    /** Holds what we list for a place to what Horizons' disks make there; returns how many were seen and not. */
    private fun hold(name: String, time: Worst, share: Worst, problems: MutableList<String>): Pair<Int, Int> {
        val place = Reference.SITES.getValue(name)
        val ours = solarEclipses(place, "2027-01-01T00:00:00Z", "2028-01-01T00:00:00Z") +
            solarEclipses(place, "2028-07-21T00:00:00Z", "2028-07-23T00:00:00Z")
        val expected = newMoons.getValue(name).mapNotNull { eclipseIn(it) }
        var seen = 0
        expected.forEach { theirs ->
            val mine = ours.firstOrNull { sameEclipse(it.at, theirs.peak) }
            when {
                theirs.seen == false && mine != null -> problems += "$name ${theirs.peak}: listed with the sun down"
                theirs.seen == true && mine == null -> problems += "$name ${theirs.peak}: not listed"
                mine != null && mine.kind != theirs.kind -> problems += "$name ${theirs.peak}: ${mine.kind}"
                mine != null -> {
                    seen++
                    val errors = listOf(mine.begins, mine.at, mine.ends).zip(theirs.contacts, Reference::minutesApart)
                    time.take(errors.max())
                    share.take(abs(mine.obscuration - theirs.covered))
                }
            }
        }
        // Nothing is listed that the disks do not make: at the other new moons they never touch.
        ours.filter { mine -> expected.none { sameEclipse(it.peak, mine.at) } }
            .forEach { problems += "$name ${it.at}: listed, but the disks do not touch" }
        // And the next one from the start of 2027 is the first of them that is seen.
        val first = expected.sortedBy { it.peak }.firstOrNull { it.seen != false }?.takeIf { it.seen == true }
        val next = moments.nextEclipses(place, Instant.parse("2027-01-01T00:00:00Z")).solar
        if (first != null && (next == null || !sameEclipse(next.at, first.peak))) {
            problems += "$name: the next eclipse of the sun is ${next?.at}, the disks say ${first.peak}"
        }
        return seen to expected.count { it.seen == false }
    }

    @Test
    fun the_eclipses_of_the_sun_of_2027_are_the_ones_horizons_disks_make() {
        val problems = mutableListOf<String>()
        val time = Worst()
        val share = Worst()
        val counts = newMoons.keys.map { hold(it, time, share, problems) }
        val seen = counts.sumOf { it.first }
        val unseen = counts.sumOf { it.second }
        println(
            "eclipses of the sun: 13 new moons at four places; $seen seen, $unseen with the sun down; " +
                "worst time $time min, covered ${"%.3f".format(share.value * 100)} of a percent",
        )
        assertTrue(seen >= 5, "eclipses seen: $seen")
        assertTrue(problems.isEmpty(), problems.joinToString("\n"))
        assertTrue(time.value <= EVENT_MINUTES, "worst time: $time")
        assertTrue(share.value <= COVERED, "worst covered: $share")
    }

    /** NASA lists two eclipses of the sun in 2028: 26 January (annular) and 22 July (total, over Sydney). */
    @Test
    fun the_next_eclipse_of_the_sun_can_be_more_than_a_year_away() {
        val sydney = Reference.SITES.getValue("SYDNEY")
        val expected = newMoons.getValue("SYDNEY").mapNotNull { eclipseIn(it) }
            .single { it.peak > Instant.parse("2028-07-01T00:00:00Z") }
        assertEquals(SolarEclipseKind.Total, expected.kind)
        val fromFebruary = assertNotNull(moments.nextEclipses(sydney, Instant.parse("2028-02-01T00:00:00Z")).solar)
        assertEquals(SolarEclipseKind.Total, fromFebruary.kind)
        assertTrue(Reference.minutesApart(fromFebruary.at, expected.peak) <= EVENT_MINUTES, "peak ${fromFebruary.at}")
        // In 2027 Horizons' disks never touch over Sydney with the sun up, so from January 2027 the next is later.
        val from2027 = assertNotNull(moments.nextEclipses(sydney, Instant.parse("2027-01-01T00:00:00Z")).solar)
        assertTrue(from2027.at > Instant.parse("2028-01-01T00:00:00Z"), "next from 2027: ${from2027.at}")
        // An eclipse still under way is the next one; once it has ended, it is not.
        assertEquals(fromFebruary.at, moments.nextEclipses(sydney, fromFebruary.at).solar?.at)
        assertTrue(checkNotNull(moments.nextEclipses(sydney, fromFebruary.ends + 1.minutes).solar).at > fromFebruary.at)
    }

    // ---- eclipses of the moon, from NASA's catalogue ----

    private class Catalogued(
        val peak: Instant,
        val total: Boolean,
        val halfPartialMinutes: Double,
        val row: List<String>,
    ) {
        val begins: Instant get() = peak - halfPartialMinutes.minutes
        val ends: Instant get() = peak + halfPartialMinutes.minutes

        /**
         * The moon's height at a place from the catalogue's own numbers, [minutes] from the peak (no air, from the
         * earth's centre): the sky turns 15.04° an hour and the moon slips back about 0.55° an hour against it.
         */
        fun heightAt(place: Place, minutes: Double): Double {
            val (hours, mins) = row[3].split(':').map(String::toInt)
            val sidereal = row[11].toDouble() + SIDEREAL_RATE * (hours + mins / 60.0)
            val turned = (sidereal - row[12].toDouble()) * 15 + place.longitude + minutes / 60 * MOON_DEGREES_PER_HOUR
            val latitude = Math.toRadians(place.latitude)
            val declination = Math.toRadians(row[13].toDouble())
            val sine = sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(Math.toRadians(turned))
            return Math.toDegrees(asin(sine))
        }

        /** Seen from [place], not seen, or null when the catalogue's rounded numbers cannot say. */
        fun seenFrom(place: Place): Boolean? {
            val highest = listOf(-halfPartialMinutes, 0.0, halfPartialMinutes).maxOf { heightAt(place, it) }
            return when {
                highest > CLEARLY_UP -> true
                highest < CLEARLY_DOWN -> false
                else -> null
            }
        }
    }

    private val catalogue: List<Catalogued> = Reference.rows("nasa/lunar-eclipses-2001-2100.txt")
        .filter { it[4][0] == 'P' || it[4][0] == 'T' }
        .map { f ->
            val month = MONTHS.indexOf(f[1]) + 1
            Catalogued(
                peak = Instant.parse("${f[0]}-%02d-${f[2]}T${f[3]}:00Z".format(month)),
                total = f[4][0] == 'T',
                halfPartialMinutes = f[9].removeSuffix("m").toDouble(),
                row = f,
            )
        }

    /** What is wrong with our next eclipse of the moon from [start], or null; "" when the catalogue cannot say. */
    private fun wrongNext(place: Place, start: Instant): String? {
        // An eclipse counts until its partial phase has ended; none here ends within minutes of a start.
        val expected = catalogue.filter { it.ends > start }.firstOrNull { it.seenFrom(place) != false }
        if (expected == null || expected.seenFrom(place) == null) return ""
        val ours = moments.nextEclipses(place, start).lunar
        val height = expected.heightAt(place, 0.0)
        return when {
            ours == null -> "none, the catalogue's next is ${expected.peak}"
            Reference.minutesApart(ours.at, expected.peak) > PEAK_MINUTES -> "${ours.at}, not ${expected.peak}"
            ours.total != expected.total -> "${ours.at}: total ${ours.total}"
            abs(ours.moonAtPeak - height) > CATALOGUE_DEGREES -> "${ours.at}: moon at ${ours.moonAtPeak}°, not $height°"
            else -> null
        }
    }

    @Test
    fun the_next_eclipse_of_the_moon_is_the_catalogues_next_with_the_moon_up() {
        val starts = generateSequence(Instant.parse("2020-01-01T00:00:00Z")) { it + 211.days }
            .takeWhile { it < Instant.parse("2090-01-01T00:00:00Z") }.toList()
        val verdicts = Reference.SITES.flatMap { (name, place) ->
            starts.map { start -> wrongNext(place, start)?.let { if (it.isEmpty()) it else "$name from $start: $it" } }
        }
        val checked = verdicts.count { it == null }
        val undecided = verdicts.count { it == "" }
        val problems = verdicts.filterNotNull().filter { it.isNotEmpty() }
        println("next eclipse of the moon: $checked starts at five places from 2020 to 2090 ($undecided undecided)")
        assertTrue(checked > 400, "starts checked: $checked")
        assertTrue(problems.isEmpty(), "${problems.size} problems:\n" + problems.take(SHOWN).joinToString("\n"))
    }

    /** One eclipse of the moon at one place: Horizons' lines for the moon through it, and the catalogue's row. */
    private class Watched(val name: String, val day: String, val lines: List<Stand>, val catalogued: Catalogued) {
        val highest: Double get() = lines.filter { it.time in catalogued.begins..catalogued.ends }.maxOf { it.altitude }
    }

    @Test
    fun the_moons_height_through_an_eclipse_is_horizons() {
        val table = Reference.rows("horizons/moon-during-eclipses.txt")
            .groupBy({ it[0] }) { Stand(Reference.instant(it[1]), it[2].toDouble(), it[3].toDouble()) }
        val watched = table.flatMap { (name, stands) ->
            listOf("2026-08-28", "2028-01-12", "2028-12-31").map { day ->
                val lines = stands.filter { it.time.toString().startsWith(day) }.sortedBy { it.time }
                Watched(name, day, lines, catalogue.first { it.peak.toString().startsWith(day) })
            }
        }
        val worst = Worst()
        val seen = watched.count { heldToHorizons(it, worst) }
        println("moon through an eclipse: three eclipses at three places, $seen seen; worst height $worst°")
        assertTrue(seen >= 5 && seen < watched.size, "seen $seen of ${watched.size}")
        assertTrue(worst.value <= HEIGHT_DEGREES, "worst height: $worst")
    }

    /** True if we list the eclipse there; either way it must agree with where Horizons has the moon. */
    private fun heldToHorizons(watched: Watched, worst: Worst): Boolean {
        val place = Reference.SITES.getValue(watched.name)
        val day = Instant.parse("${watched.day}T00:00:00Z")
        val eclipse = moments.between(place, day, day + 1.days, TimeZone.UTC)
            .filterIsInstance<NotableMoment.LunarEclipse>().singleOrNull()
        val where = "${watched.name} ${watched.day}"
        if (eclipse == null) {
            assertTrue(watched.highest < MARGIN, "$where: not listed, but Horizons has the moon at ${watched.highest}°")
            return false
        }
        assertTrue(watched.highest > -MARGIN, "$where: listed, but Horizons has the moon under the horizon")
        val ours = listOf(
            eclipse.partialBegins to eclipse.moonAtBegin,
            eclipse.at to eclipse.moonAtPeak,
            eclipse.partialEnds to eclipse.moonAtEnd,
        )
        ours.forEach { (at, height) ->
            val theirs = checkNotNull(Reference.standAt(watched.lines, at)) { "$where $at is off the table" }
            // Under the horizon each service bends light its own way, and nothing is seen.
            if (theirs.altitude > HORIZON) worst.take(abs(height - theirs.altitude)) else assertTrue(height < 0, where)
        }
        return true
    }

    // ---- the autumn full moon ----

    @Test
    fun the_next_autumn_full_moon_is_the_full_moon_nearest_the_equinox() {
        val fullMoons = Reference.phaseTimes(FULL)
        val asked = Instant.parse("2026-12-23T18:41:00Z")
        // September's equinox in the north, March's in the south: where Horizons' sun passes 180° and 0°.
        listOf("MECCA" to 180.0, "LONDON" to 180.0, "SYDNEY" to 0.0, "JAKARTA" to 0.0).forEach { (name, longitude) ->
            val place = Reference.SITES.getValue(name)
            val autumn = Reference.sunAt(longitude)
            val expected = fullMoons.minBy { (it - autumn).absoluteValue }
            val ours = moments.nextHarvestFullMoon(place, asked)
            assertTrue(Reference.minutesApart(ours, expected) <= FULL_MOON_MINUTES, "$name: $ours, Horizons $expected")
            // Still that one through its own week, and the following year's once it has passed.
            assertEquals(ours, moments.nextHarvestFullMoon(place, ours - 3.days))
            val following = moments.nextHarvestFullMoon(place, ours + 1.days)
            assertTrue((following - ours).inWholeDays in 340..400, "$name: then $following")
            val listed = moments.between(place, following - 1.days, following + 1.days, TimeZone.UTC)
                .filterIsInstance<NotableMoment.HarvestFullMoon>().single()
            assertEquals(listed.at, following)
        }
    }

    private companion object {
        val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        const val ARCSECONDS = 3600.0
        const val SIDEREAL_RATE = 1.00273790935
        const val MOON_DEGREES_PER_HOUR = 14.49
        const val FULL = 180.0
        const val SUN_SHOWS_FROM = -0.5
        const val UNSURE = 0.5
        const val CLEARLY_UP = 3.0
        const val CLEARLY_DOWN = -2.0
        const val MARGIN = 0.3
        const val HORIZON = -0.9
        const val SHOWN = 12
        const val PEAK_MINUTES = 1.5 // the catalogue gives whole minutes
        const val CATALOGUE_DEGREES = 2.5 // its sidereal time is to a tenth of an hour, a degree and a half of sky
        const val FULL_MOON_MINUTES = 1.5

        // Measured on 24 December 2026: an eclipse of the sun's contacts and peak 0.6 min, the share covered 0.13 of
        // a percent; the moon's height through an eclipse 0.001°.
        const val EVENT_MINUTES = 1.5
        const val COVERED = 0.005
        const val HEIGHT_DEGREES = 0.01
    }
}
