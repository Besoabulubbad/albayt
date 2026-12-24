package app.albayt.core.astronomy

import app.albayt.core.astronomy.Reference.Stand
import app.albayt.core.astronomy.Reference.Worst
import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.NextCrescent
import app.albayt.core.model.Place
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The next crescent's page (design v10, H6) against JPL Horizons: fourteen first nights at Mecca, London, Jakarta and
 * Sydney, each with the evening before it and the evening after, in every season of 2027.
 *
 * Which evening is night 1 is decided here from Horizons' own sunsets and moonsets. The western horizon is then held
 * to what the page shows: times to the minute (Horizons gives the minute an event falls in, so 1.5 minutes, and 2.5
 * for the difference of two); the crescent's height and its distance from the sunset point to a tenth of a degree,
 * so a twentieth; the lit part to a tenth of a percent; the age in whole hours. Heights and directions are compared
 * at our own moment of sunset, between Horizons' lines for the minutes around it.
 */
class CrescentReferenceTest {

    private val sky = EngineSky()

    /** One minute of an evening: where Horizons puts the moon and the sun, as seen and with no air. */
    private class Minute(val time: Instant, val seen: Pair<Stand, Stand>, val airless: Pair<Stand, Stand>)

    /** One place: Horizons' evening lines, its sunsets and its moonsets. */
    private class Site(
        val name: String,
        val place: Place,
        val minutes: List<Minute>,
        val sunsets: List<Instant>,
        val moonsets: List<Instant>,
    ) {
        /** Horizons' lines for the minute before [at] and the minute after it, or null off the table. */
        fun around(at: Instant): Pair<Minute, Minute>? {
            val after = minutes.indexOfFirst { it.time >= at }
            val joined = after > 0 && minutes[after].time - minutes[after - 1].time <= 1.minutes
            return if (joined) minutes[after - 1] to minutes[after] else null
        }

        /** The moonset of an evening: the one within six hours of its sunset. */
        fun moonsetNear(sunset: Instant): Instant? =
            moonsets.filter { (it - sunset).absoluteValue < 6.hours }.minByOrNull { (it - sunset).absoluteValue }
    }

    private val sites: List<Site> = run {
        val sets = Reference.rows("horizons/rise-transit-set.txt").filter { it[2] == "s" }
            .groupBy({ it[0] to it[1] }) { Reference.instant(it[3]) }
        Reference.rows("horizons/evenings.txt").groupBy { it[0] }.map { (name, rows) ->
            val minutes = rows.map { f ->
                val time = Reference.instant(f[1])
                fun stand(at: Int) = Stand(time, f[at].toDouble(), f[at + 1].toDouble())
                Minute(time, seen = stand(2) to stand(4), airless = stand(6) to stand(8))
            }
            val place = Reference.SITES.getValue(name)
            Site(name, place, minutes, sunsets = sets.getValue(name to "Sun"), moonsets = sets.getValue(name to "Moon"))
        }
    }

    private class Measures {
        val conjunction = Worst()
        val sunset = Worst()
        val moonset = Worst()
        val lag = Worst()
        val height = Worst()
        val beside = Worst()
        val direction = Worst()
        val lit = Worst()
        val age = Worst()
        val tilt = Worst()
    }

    /** A first night to check: Horizons' conjunction, and the sunset its own tables make night 1. */
    private class Case(val site: Site, val conjunction: Instant, val first: Instant)

    /** Night 1 from Horizons alone: the first evening after the conjunction on which the moon sets after the sun. */
    private fun cases(): List<Case> = sites.flatMap { site ->
        Reference.phaseTimes(0.0).mapNotNull { conjunction ->
            // The evenings after this conjunction, as far as Horizons' evening lines go.
            val evenings = site.sunsets
                .filter { it > conjunction && it < conjunction + 80.hours && site.around(it) != null }
            val first = evenings.takeIf { it.size >= 3 }?.firstOrNull { sunset ->
                site.moonsetNear(sunset)?.let { it > sunset } == true
            }
            first?.let { Case(site, conjunction, it) }
        }
    }

    @Test
    fun the_first_night_and_the_evenings_beside_it_match_horizons() {
        val problems = mutableListOf<String>()
        val worst = Measures()
        val all = cases()
        var evenings = 0
        all.forEach { case ->
            val ours = sky.nextCrescent(case.site.place, case.conjunction - 2.days)
            val problem = wrongNight(ours, case)
            if (ours == null || problem != null) {
                problems += "${case.site.name} ${case.conjunction}: $problem"
                return@forEach
            }
            worst.conjunction.take(Reference.minutesApart(ours.conjunction, case.conjunction))
            evenings += listOf(ours.before, ours.first, ours.after).count { hold(it, case, worst, problems) }
        }
        println(
            "crescents: ${all.size} first nights, $evenings evenings; worst conjunction ${worst.conjunction} min, " +
                "sunset ${worst.sunset} min, moonset ${worst.moonset} min, lag ${worst.lag} min, " +
                "height ${worst.height}°, beside the sunset ${worst.beside}°, " +
                "sunset's direction ${worst.direction}°, lit ${worst.lit} of a percent, age ${worst.age} h, " +
                "tilt ${worst.tilt}°",
        )
        assertTrue(all.size >= 12, "first nights checked: ${all.size}")
        assertTrue(evenings >= 3 * 12 - 2, "evenings checked: $evenings")
        assertTrue(problems.isEmpty(), "${problems.size} problems:\n" + problems.take(SHOWN).joinToString("\n"))
        assertTrue(worst.conjunction.value <= 1.0, "conjunction ${worst.conjunction}")
        assertTrue(worst.sunset.value <= EVENT_MINUTES && worst.moonset.value <= EVENT_MINUTES, "sunset or moonset")
        assertTrue(worst.lag.value <= DIFFERENCE_MINUTES, "lag ${worst.lag}")
        val degrees = maxOf(worst.height.value, worst.beside.value, worst.direction.value)
        assertTrue(degrees <= TENTH_SHOWN, "height, distance from the sunset or its direction: $degrees")
        assertTrue(worst.lit.value <= LIT_PERCENT, "lit ${worst.lit}")
        assertTrue(worst.age.value <= AGE_HOURS, "age ${worst.age}")
        assertTrue(worst.tilt.value <= TILT_DEGREES, "tilt ${worst.tilt}")
    }

    private fun wrongNight(ours: NextCrescent?, case: Case): String? = when {
        ours == null -> "no crescent"
        Reference.minutesApart(ours.first.sunset.time, case.first) > EVENT_MINUTES ->
            "night 1 at ${ours.first.sunset.time}, Horizons' tables say ${case.first}"
        else -> null
    }

    /** Holds one evening to Horizons; false if it is off the table. */
    private fun hold(evening: CrescentEvening, case: Case, worst: Measures, problems: MutableList<String>): Boolean {
        val at = evening.sunset.time
        val lines = case.site.around(at) ?: return false
        val sunset = case.site.sunsets.minBy { (it - at).absoluteValue }
        worst.sunset.take(Reference.minutesApart(at, sunset))
        holdMoonset(evening, case.site, sunset, worst, problems)

        val moon = between(lines, at) { it.seen.first }
        val sun = between(lines, at) { it.seen.second }
        // Under the horizon the two services bend light differently, and the page shows no height there.
        if (moon.altitude > HORIZON) worst.height.take(abs(evening.altitude - moon.altitude))
        val beside = Reference.angleBetween(moon.azimuth, sun.azimuth)
        worst.beside.take(abs(Reference.angleBetween(evening.azimuthFromSunset, beside)))
        worst.direction.take(abs(Reference.angleBetween(evening.sunset.azimuth, sun.azimuth)))
        val tilt = tilt(between(lines, at) { it.airless.first }, between(lines, at) { it.airless.second })
        worst.tilt.take(abs(Reference.angleBetween(evening.tilt, tilt)))
        worst.age.take(abs(evening.ageHours - (at - case.conjunction).inWholeSeconds / SECONDS_PER_HOUR))
        worst.lit.take(abs(evening.litFraction * PERCENT - litAt(at)))
        return true
    }

    private fun holdMoonset(
        evening: CrescentEvening,
        site: Site,
        sunset: Instant,
        worst: Measures,
        problems: MutableList<String>,
    ) {
        val theirs = site.moonsetNear(sunset)
        val ours = evening.moonset?.time
        val lag = evening.lagMinutes
        if (theirs == null || ours == null || lag == null) {
            if ((theirs == null) != (ours == null)) problems += "${site.name} $sunset: moonset $ours, Horizons $theirs"
            return
        }
        worst.moonset.take(Reference.minutesApart(ours, theirs))
        worst.lag.take(abs(lag - Reference.minutesFrom(sunset, theirs)))
    }

    private fun between(pair: Pair<Minute, Minute>, at: Instant, pick: (Minute) -> Stand): Stand =
        checkNotNull(Reference.standAt(listOf(pick(pair.first), pick(pair.second)), at))

    /** The lit part of the moon's disk at [at], in percent, on the line between Horizons' two lines around it. */
    private fun litAt(at: Instant): Double {
        val table = Reference.geocentric
        val next = table.indexOfFirst { it.time >= at }
        val a = table[next - 1]
        val b = table[next]
        val share = (at - a.time).inWholeSeconds.toDouble() / (b.time - a.time).inWholeSeconds
        return a.moon.litPercent + (b.moon.litPercent - a.moon.litPercent) * share
    }

    /**
     * The way the lit edge faces, from where Horizons puts the two bodies with no air: the bearing from the moon to
     * the sun, measured from straight up.
     */
    private fun tilt(moon: Stand, sun: Stand): Double {
        val across = Math.toRadians(sun.azimuth - moon.azimuth)
        val moonHeight = Math.toRadians(moon.altitude)
        val sunHeight = Math.toRadians(sun.altitude)
        val y = sin(across) * cos(sunHeight)
        val x = cos(moonHeight) * sin(sunHeight) - sin(moonHeight) * cos(sunHeight) * cos(across)
        return (Math.toDegrees(atan2(y, x)) + Reference.TURN) % Reference.TURN
    }

    private companion object {
        const val HORIZON = -0.9
        const val SHOWN = 12
        const val PERCENT = 100
        const val SECONDS_PER_HOUR = 3600.0
        const val EVENT_MINUTES = 1.5
        const val DIFFERENCE_MINUTES = 2.5

        // Measured on 24 December 2026: the conjunction 0.71 min; sunset 1.00, moonset 0.99 and the lag 0.94 min;
        // the height 0.003°, the distance from the sunset point and the sunset's direction 0.001°; the lit part
        // 0.009 of a percent; the age 0.012 h; the tilt 0.02°.
        const val TENTH_SHOWN = 0.01
        const val LIT_PERCENT = 0.02
        const val AGE_HOURS = 0.05
        const val TILT_DEGREES = 0.1
    }
}
