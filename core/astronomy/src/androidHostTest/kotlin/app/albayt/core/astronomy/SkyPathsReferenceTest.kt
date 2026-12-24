package app.albayt.core.astronomy

import app.albayt.core.astronomy.Reference.Stand
import app.albayt.core.astronomy.Reference.Worst
import app.albayt.core.model.Place
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.UpSpan
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The paths of the sun and the moon and the hours each is up (design v10, H4, H7 and H8) against JPL Horizons at five
 * places: Mecca and Jakarta in the tropics, London and Sydney at mid-latitudes north and south, and Tromsø above the
 * polar circle, where in these tables the sun does not rise for seven weeks, does not set for ten, and the moon
 * stays up or down for days.
 *
 * What the pages show and the tolerance it asks for: a direction or a height in whole degrees (H4, H7, H8) needs
 * half a degree, and H6 shows a height to a tenth, so a twentieth; a rise or a set to the minute needs a minute, and
 * Horizons gives the minute an event falls in, so a little over a minute is the closest a comparison can be held.
 */
class SkyPathsReferenceTest {

    private val sky = EngineSky()

    private class Event(val kind: Char, val time: Instant, val azimuth: Double, val altitude: Double)

    /** One body at one place: Horizons' rises, transits and sets, and its five-minute lines in unbroken runs. */
    private class Case(val site: String, val body: String) {
        val place: Place = Reference.SITES.getValue(site)
        val isSun: Boolean = body == "Sun"
    }

    private val cases = Reference.SITES.keys.flatMap { site -> Reference.BODIES.map { Case(site, it) } }

    private val events: Map<Pair<String, String>, List<Event>> = Reference.rows("horizons/rise-transit-set.txt")
        .groupBy({ it[0] to it[1] }) { Event(it[2][0], Reference.instant(it[3]), it[4].toDouble(), it[5].toDouble()) }
        .mapValues { (_, list) -> list.sortedBy { it.time } }

    private val stands: Map<Pair<String, String>, List<List<Stand>>> = Reference.rows("horizons/sky-positions.txt")
        .groupBy({ it[0] to it[1] }) { Stand(Reference.instant(it[2]), it[3].toDouble(), it[4].toDouble()) }
        .mapValues { (_, list) -> Reference.runs(list.sortedBy { it.time }) { a, b -> b.time - a.time > 5.minutes } }

    private fun events(case: Case) = events.getValue(case.site to case.body)

    private fun runs(case: Case) = stands.getValue(case.site to case.body)

    private fun path(case: Case, at: Instant): SkyPath =
        if (case.isSun) sky.sunPath(case.place, at) else sky.moonPath(case.place, at)

    private fun up(case: Case, from: Instant, until: Instant): List<UpSpan> =
        if (case.isSun) sky.sunUp(case.place, from, until) else sky.moonUp(case.place, from, until)

    private fun apart(ours: SkyPosition, theirs: Stand) = theirs.apartFrom(ours.azimuth, ours.altitude)

    @Test
    fun the_moon_stands_where_horizons_puts_it() {
        val high = Worst()
        val low = Worst()
        var checked = 0
        cases.filter { !it.isSun }.forEach { case ->
            // Under the horizon nothing is seen, and each service bends light its own way.
            runs(case).flatten().filter { it.altitude >= HORIZON }.forEach { theirs ->
                val error = apart(sky.moonPosition(case.place, theirs.time), theirs)
                (if (theirs.altitude >= LOW) high else low).take(error)
                checked++
            }
        }
        println("moon positions: $checked checked; worst above $LOW° $high°, near the horizon $low°")
        assertTrue(checked > 1000, "positions checked: $checked")
        assertTrue(high.value <= POSITION_DEGREES, "worst above $LOW°: $high")
        assertTrue(low.value <= HORIZON_DEGREES, "worst near the horizon: $low")
    }

    @Test
    fun every_point_of_a_path_is_on_horizons_path() {
        val high = Worst()
        val low = Worst()
        var points = 0
        // Each table is asked at three of its moments, so more than one passage is drawn.
        val asked = cases.flatMap { case -> runs(case).map { case to it } }.flatMap { (case, run) ->
            listOf(1, 10, 19).map { run.first().time + it.hours }.filter { it < run.last().time }
                .map { Triple(case, run, it) }
        }
        asked.forEach { (case, run, at) ->
            path(case, at).points.forEach { point ->
                val theirs = Reference.standAt(run, point.time) ?: return@forEach
                (if (theirs.altitude >= LOW) high else low).take(apart(point, theirs))
                points++
            }
        }
        println("paths: ${asked.size} drawn, $points points checked; worst above $LOW° $high°, lower $low°")
        assertTrue(points > 1500, "points checked: $points")
        assertTrue(high.value <= POSITION_DEGREES, "worst above $LOW°: $high")
        assertTrue(low.value <= HORIZON_DEGREES, "worst near the horizon: $low")
    }

    /** One passage in Horizons' table: its rise, its set, its transit if listed, and the set before it. */
    private class Passage(val case: Case, val rise: Event, val set: Event, val top: Event?, val downSince: Instant?)

    /** Every passage of under two days in the table; the passages of days are tested apart. */
    private fun passages(case: Case): List<Passage> {
        val list = events(case)
        return list.indices.filter { list[it].kind == 'r' }.mapNotNull { index ->
            val rise = list[index]
            val set = list.drop(index + 1).firstOrNull { it.kind == 's' }?.takeIf { it.time - rise.time < 2.days }
                ?: return@mapNotNull null
            val before = list.take(index).lastOrNull { it.kind != 't' }
            Passage(
                case = case,
                rise = rise,
                set = set,
                top = list.firstOrNull { it.kind == 't' && it.time > rise.time && it.time < set.time },
                downSince = before?.takeIf { it.kind == 's' && rise.time - it.time < 2.days }?.time,
            )
        }
    }

    @Test
    fun a_path_rises_peaks_and_sets_when_and_where_horizons_says() {
        val problems = mutableListOf<String>()
        val minutes = Worst()
        val azimuth = Worst()
        val top = Worst()
        val all = cases.flatMap { passages(it) }
        all.forEachIndexed { index, passage ->
            // Asked in the middle of the passage and, every other time, while the body is still down before it.
            val middle = passage.rise.time + (passage.set.time - passage.rise.time) / 2
            val before = passage.downSince?.let { it + (passage.rise.time - it) / 2 }
            val path = path(passage.case, before?.takeIf { index % 2 == 0 } ?: middle)
            val problem = hold(path, passage, minutes, azimuth, top)
            if (problem != null) problems += "${passage.case.site} ${passage.case.body} ${passage.rise.time}: $problem"
        }
        println("path events: ${all.size} passages; worst time $minutes min, direction $azimuth°, highest $top°")
        assertTrue(all.size > 700, "passages checked: ${all.size}")
        assertTrue(problems.isEmpty(), problems.take(SHOWN).joinToString("\n"))
        assertTrue(minutes.value <= EVENT_MINUTES, "worst time: $minutes min")
        assertTrue(azimuth.value <= EVENT_AZIMUTH_DEGREES, "worst direction: $azimuth")
        assertTrue(top.value <= TOP_DEGREES, "worst highest point: $top")
    }

    /** Holds one of our paths to Horizons' passage; returns what is wrong with it beyond numbers, if anything. */
    private fun hold(path: SkyPath, theirs: Passage, minutes: Worst, azimuth: Worst, top: Worst): String? {
        val rise = path.rise ?: return "no rise"
        val set = path.set ?: return "no set"
        minutes.take(
            Reference.minutesApart(rise.time, theirs.rise.time),
            Reference.minutesApart(set.time, theirs.set.time),
        )
        azimuth.take(
            abs(Reference.angleBetween(rise.azimuth, theirs.rise.azimuth)),
            abs(Reference.angleBetween(set.azimuth, theirs.set.azimuth)),
        )
        val highest = path.highest
        if (theirs.top != null && highest != null) {
            minutes.take(Reference.minutesApart(highest.time, theirs.top.time))
            // Overhead a body crosses a quarter of a degree a minute, and the table is to the minute.
            if (theirs.top.altitude < OVERHEAD) top.take(abs(highest.altitude - theirs.top.altitude))
        }
        val whole = path.points.first().time == rise.time && path.points.last().time == set.time
        return if (whole) null else "the points do not run from the rise to the set"
    }

    private class Expected(val from: Instant, val until: Instant, val rose: Boolean, val set: Boolean) {
        override fun toString() = "$from..$until"
    }

    /** One day of one table, from noon UT to the next noon. */
    private class Day(val case: Case, val table: List<Event>, val from: Instant) {
        val until: Instant = from + 1.days
    }

    /** Every day of every table but its first and its last; a table breaks where nothing is listed for five days. */
    private fun days(case: Case): List<Day> =
        Reference.runs(events(case)) { a, b -> b.time - a.time > 5.days }.flatMap { table ->
            val first = Instant.parse(table.first().time.toString().substring(0, DATE_LENGTH) + "T12:00:00Z") + 1.days
            generateSequence(first) { it + 1.days }.takeWhile { it + 2.days < table.last().time }
                .map { Day(case, table, it) }.toList()
        }

    /** What Horizons' table says of a day: up at its start after a rise, or after a transit above the horizon. */
    private fun expected(day: Day): List<Expected> {
        val last = day.table.last { it.time <= day.from }
        var up = last.kind == 'r' || (last.kind == 't' && last.altitude > 0)
        var start = day.from
        var rose = false
        val result = mutableListOf<Expected>()
        day.table.filter { it.time > day.from && it.time < day.until && it.kind != 't' }.forEach { event ->
            if (event.kind == 's' && up) result += Expected(start, event.time, rose, set = true)
            if (event.kind == 'r') {
                start = event.time
                rose = true
            }
            up = event.kind == 'r'
        }
        if (up) result += Expected(start, day.until, rose, set = false)
        return result
    }

    /** The worst edge in minutes, or null if the two lists are not the same stretches. */
    private fun compare(expected: List<Expected>, ours: List<UpSpan>): Double? {
        val same = expected.size == ours.size && expected.zip(ours)
            .all { (theirs, mine) -> (mine.rise != null) == theirs.rose && (mine.set != null) == theirs.set }
        if (!same) return null
        return expected.zip(ours).maxOfOrNull { (theirs, mine) ->
            maxOf(Reference.minutesApart(mine.from, theirs.from), Reference.minutesApart(mine.until, theirs.until))
        } ?: 0.0
    }

    @Test
    fun the_hours_each_is_up_match_horizons_day_by_day() {
        val problems = mutableListOf<String>()
        val edge = Worst()
        val all = cases.flatMap { days(it) }
        var spans = 0
        all.forEach { day ->
            val theirs = expected(day)
            val ours = up(day.case, day.from, day.until)
            spans += theirs.size
            val worst = compare(theirs, ours)
            // An event within two minutes of the day's edge can fall on either side of it.
            val onEdge = day.table.any { it.kind != 't' && minOf(gap(it, day.from), gap(it, day.until)) < 2 }
            when {
                worst != null -> edge.take(worst)
                !onEdge -> problems += "${day.case.site} ${day.case.body} ${day.from}: ours $ours, theirs $theirs"
            }
        }
        println("hours up: ${all.size} days at five places, $spans stretches; worst edge $edge min")
        assertTrue(all.size > 700, "days checked: ${all.size}")
        assertTrue(problems.isEmpty(), problems.take(SHOWN).joinToString("\n"))
        assertTrue(edge.value <= EVENT_MINUTES, "worst edge: $edge min")
    }

    private fun gap(event: Event, edge: Instant) = Reference.minutesApart(event.time, edge)

    @Test
    fun above_the_polar_circle_the_midnight_sun_turns_without_a_rise_or_a_set() {
        // Horizons has no sunset at Tromsø from 18 May to 26 July 2027.
        val case = Case("TROMSO", "Sun")
        val midsummer = Instant.parse("2027-06-21T00:00:00Z")
        val sun = sky.sunPath(case.place, midsummer)
        assertNull(sun.rise)
        assertNull(sun.set)
        assertNull(sun.riseAngle)
        assertEquals(midsummer, sun.points.first().time)
        assertEquals(midsummer + 1.days, sun.points.last().time)
        assertTrue(sun.points.all { it.altitude > 0 }, "the midnight sun stays up")
        val run = runs(case).first { it.first().time == midsummer }
        val worst = sun.points.maxOf { apart(it, checkNotNull(Reference.standAt(run, it.time))) }
        assertTrue(worst <= POSITION_DEGREES, "the midnight sun's turn: $worst")
        val top = events(case).first { it.kind == 't' && it.time > midsummer }
        assertTrue(abs(checkNotNull(sun.highest).altitude - top.altitude) <= TOP_DEGREES)
        val whole = sky.sunUp(case.place, midsummer, midsummer + 1.days).single()
        assertNull(whole.rise)
        assertNull(whole.set)
        println("polar: the midnight sun's turn within ${"%.3f".format(worst)}°")
    }

    @Test
    fun above_the_polar_circle_the_midwinter_sun_stays_down_and_the_moon_stays_up() {
        // Horizons has no sunrise at Tromsø from 27 November 2026 to 15 January 2027.
        val tromso = Reference.SITES.getValue("TROMSO")
        val midwinter = Instant.parse("2026-12-23T00:00:00Z")
        assertTrue(sky.sunPath(tromso, midwinter).points.isEmpty(), "the sun does not come up")
        assertTrue(sky.sunUp(tromso, midwinter, midwinter + 1.days).isEmpty())

        // The same day the full moon does not set: Horizons has it rise on 20 December and set on the 26th.
        val case = Case("TROMSO", "Moon")
        val rose = events(case).last { it.kind == 'r' && it.time < midwinter }
        val sets = events(case).first { it.kind == 's' && it.time > midwinter }
        assertTrue(sets.time - rose.time > 5.days, "the moon stays up from ${rose.time} to ${sets.time}")
        val moon = sky.moonPath(tromso, midwinter)
        assertNull(moon.rise, "it rose more than two days before")
        assertNull(moon.set, "it sets more than two days after")
        assertEquals(midwinter + 1.days, moon.points.last().time)
        val run = runs(case).first { it.first().time == midwinter }
        val worst = moon.points.maxOf { apart(it, checkNotNull(Reference.standAt(run, it.time))) }
        assertTrue(worst <= POSITION_DEGREES, "the moon's turn: $worst")
        val whole = sky.moonUp(tromso, midwinter, midwinter + 1.days).single()
        assertEquals(midwinter, whole.from)
        assertEquals(midwinter + 1.days, whole.until)

        // A day after its rise, the rise is still in reach and the set is not: the path runs a day past the moment.
        val early = sky.moonPath(tromso, rose.time + 30.hours)
        assertTrue(Reference.minutesApart(checkNotNull(early.rise).time, rose.time) <= EVENT_MINUTES)
        assertNull(early.set)
        assertEquals(early.rise?.time, early.points.first().time)
        assertEquals(rose.time + 30.hours + 1.days, early.points.last().time)

        // And on its way down, with the set inside two days: the path ends at Horizons' minute.
        val ending = sky.moonPath(tromso, sets.time - 30.hours)
        assertNull(ending.rise)
        assertTrue(Reference.minutesApart(checkNotNull(ending.set).time, sets.time) <= EVENT_MINUTES)
        println("polar: the moon's turn within ${"%.3f".format(worst)}°")
    }

    @Test
    fun the_summer_suns_path_is_the_solstice_days() {
        val worst = Worst()
        // Asked in March 2027: the nearest summer solstice is June 2027 in the north, December 2026 in the south.
        listOf("MECCA" to "2027-06-21", "LONDON" to "2027-06-21", "SYDNEY" to "2026-12-2").forEach { (name, day) ->
            val case = Case(name, "Sun")
            val path = sky.summerSunPath(case.place, Instant.parse("2027-03-01T00:00:00Z"))
            val run = runs(case).first { run -> run.any { it.time.toString().startsWith(day) } }
            val errors = path.points
                .mapNotNull { point -> Reference.standAt(run, point.time)?.let { apart(point, it) } }
            assertTrue(errors.size > path.points.size * 0.9, "$name: ${errors.size} points in the table")
            worst.take(errors.max())
            // 90° less the gap between the place's latitude and the sun's 23.44° at the solstice.
            val expectedTop = 90 - abs(abs(case.place.latitude) - OBLIQUITY)
            assertTrue(abs(checkNotNull(path.highest).altitude - expectedTop) <= 0.05, "$name: top ${path.highest}")
        }
        println("summer sun: three places; worst point $worst°")
        assertTrue(worst.value <= HORIZON_DEGREES, "worst point: $worst")
    }

    /**
     * The angle a body's daily circle makes with the horizon is the angle at the body between the point overhead and
     * the pole: cos q = (sin φ − sin δ sin h) / (cos δ cos h) (Meeus, Astronomical Algorithms, chapter 14). At sunrise
     * the sun's centre is at h = −0.833°. Here δ is read from Horizons: the sun's height at its transit is
     * 90° − |φ − δ|.
     */
    @Test
    fun the_suns_path_leaves_the_horizon_at_the_angle_of_the_spherical_formula() {
        val worst = Worst()
        val tops = cases.filter { it.isSun && it.site != "TROMSO" }
            .flatMap { case -> events(case).filter { it.kind == 't' }.map { case to it } }
        tops.forEach { (case, top) ->
            val south = top.azimuth > 90 && top.azimuth < 270
            val gap = 90 - top.altitude
            val declination = if (south) case.place.latitude - gap else case.place.latitude + gap
            // Measured from the pole of the place's own half of the earth.
            val towardPole = Math.toRadians(if (case.place.latitude >= 0) declination else -declination)
            val latitude = Math.toRadians(abs(case.place.latitude))
            val h = Math.toRadians(SUNRISE_ALTITUDE)
            val cosine = (sin(latitude) - sin(towardPole) * sin(h)) / (cos(towardPole) * cos(h))
            val angle = checkNotNull(sky.sunPath(case.place, top.time).riseAngle)
            worst.take(abs(angle - Math.toDegrees(acos(cosine))))
        }
        println("sun's rise angle: ${tops.size} days at four places; worst $worst°")
        assertTrue(tops.size > 250, "days checked: ${tops.size}")
        assertTrue(worst.value <= RISE_ANGLE_DEGREES, "worst rise angle: $worst")
    }

    private companion object {
        const val LOW = 3.0
        const val HORIZON = -0.9
        const val OBLIQUITY = 23.44
        const val OVERHEAD = 88.0
        const val SUNRISE_ALTITUDE = -0.833
        const val DATE_LENGTH = 10
        const val SHOWN = 12

        // Measured on 24 December 2026: positions 0.001° (0.004° through the test's own interpolation), near the
        // horizon 0.036°; events 1.00 min; directions at an event 0.23° (a body moves that far along the horizon
        // within the table's minute); the highest point 0.006°; the rise angle 0.14°.
        const val POSITION_DEGREES = 0.01
        const val HORIZON_DEGREES = 0.05
        const val EVENT_MINUTES = 1.2
        const val EVENT_AZIMUTH_DEGREES = 0.3
        const val TOP_DEGREES = 0.02
        const val RISE_ANGLE_DEGREES = 0.25
    }
}
