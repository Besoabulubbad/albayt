package app.albayt.core.astronomy

import app.albayt.core.astronomy.Reference.Worst
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import app.albayt.core.model.Place
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The moon night by night (design v10: a night's card on H5, the delay bars of H8) against two published tables of
 * rises and sets: the US Naval Observatory's year 2019 at 29° N 81° W, and JPL Horizons at Mecca, Jakarta, Sydney,
 * London and Tromsø. The expected answer for a night is worked out here from the tables alone: the dark hours run
 * from a sunset to the next sunrise, and the moon of a night is the passage that is up longest in them.
 *
 * Every time on these pages is shown to the minute, and both tables give whole minutes, so a rise or a set is held
 * to 1.5 minutes, and a difference of two of them (the delay, the gap to sunset) to 2.5.
 */
class NightsReferenceTest {

    private val sky = EngineSky()

    private class Table(
        val name: String,
        val place: Place,
        val sunrises: List<Instant>,
        val sunsets: List<Instant>,
        val rises: List<Instant>,
        val sets: List<Instant>,
    ) {
        val all: List<Instant> = (sunrises + sunsets + rises + sets).sorted()

        // A table breaks where nothing is listed for nine days: the file holds several stretches of dates for a place.
        val breaks: List<Pair<Instant, Instant>> = all.zipWithNext().filter { (a, b) -> b - a > 9.days }
    }

    private class ExpectedNight(
        val sunset: Instant,
        val sunrise: Instant,
        val rise: Instant?,
        val set: Instant?,
        val seen: Boolean,
    )

    private val tables: List<Table> = buildList {
        val usno = Reference.rows("usno/riseset.txt").filter { it[1] == "-81" && it[2] == "29" }
        fun usnoTimes(body: String, kind: String) =
            usno.filter { it[0] == body && it[4] == kind }.map { Reference.instant(it[3]) }.sorted()
        add(
            Table(
                name = "USNO 29N 81W",
                place = Reference.USNO_PLACE,
                sunrises = usnoTimes("Sun", "r"),
                sunsets = usnoTimes("Sun", "s"),
                rises = usnoTimes("Moon", "r"),
                sets = usnoTimes("Moon", "s"),
            ),
        )
        val horizons = Reference.rows("horizons/rise-transit-set.txt")
        Reference.SITES.forEach { (name, place) ->
            fun times(body: String, kind: String) = horizons
                .filter { it[0] == name && it[1] == body && it[2] == kind }.map { Reference.instant(it[3]) }.sorted()
            add(Table(name, place, times("Sun", "r"), times("Sun", "s"), times("Moon", "r"), times("Moon", "s")))
        }
    }

    /**
     * What the tables say of the night that begins at [sunset], or null when they cannot say: within three days of
     * an end of a table, with no sunrise within a day, or when the moon is up in the dark for under five minutes (the
     * tables' whole minutes cannot decide such a night). A rise more than two days before the night, or a set more
     * than two days after it, is beyond what the engine looks for, and is expected as null.
     */
    private fun expected(table: Table, sunset: Instant): ExpectedNight? {
        val sunrise = table.sunrises.firstOrNull { it > sunset }?.takeIf { it - sunset < 1.days } ?: return null
        val start = table.breaks.lastOrNull { it.second <= sunset }?.second ?: table.all.first()
        val end = table.breaks.firstOrNull { it.first >= sunrise }?.first ?: table.all.last()
        if (sunset - start < 3.days || end - sunrise < 3.days) return null
        val best = table.rises.filter { it >= start }
            .mapNotNull { rise -> table.sets.firstOrNull { it > rise && it <= end }?.let { rise to it } }
            .map { (rise, set) -> Triple(rise, set, minOf(set, sunrise) - maxOf(rise, sunset)) }
            .filter { it.third > Duration.ZERO }.maxByOrNull { it.third }
        val nearest = (table.rises + table.sets)
            .minOf { minOf((it - sunset).absoluteValue, (it - sunrise).absoluteValue) }
        return when {
            best == null -> ExpectedNight(sunset, sunrise, null, null, seen = false).takeIf { nearest >= 5.minutes }
            best.third < 5.minutes -> null
            else -> ExpectedNight(
                sunset = sunset,
                sunrise = sunrise,
                rise = best.first.takeIf { sunset - it < 2.days },
                set = best.second.takeIf { it - sunrise < 2.days },
                seen = true,
            )
        }
    }

    /** Our own sunset for the table's: asked an hour before, while the sun is still up or about to be. */
    private fun ourSunset(place: Place, theirs: Instant): Instant? =
        sky.sunPath(place, theirs - 1.hours).set?.time?.takeIf { Reference.minutesApart(it, theirs) <= EVENT_MINUTES }

    /** The worst of our night against the tables', in minutes; an end one of the two lacks counts as far off. */
    private fun worstOf(ours: NightMoon, theirs: ExpectedNight): Double =
        listOf(ours.darkEnds to theirs.sunrise, ours.rise?.time to theirs.rise, ours.set?.time to theirs.set)
            .maxOf { (mine, table) ->
                when {
                    mine != null && table != null -> Reference.minutesApart(mine, table)
                    mine == table -> 0.0
                    else -> FAR_OFF
                }
            }

    @Test
    fun the_moon_of_each_night_rises_and_sets_as_the_tables_say() {
        val problems = mutableListOf<String>()
        tables.forEach { table ->
            val worst = Worst()
            val nights = table.sunsets.mapNotNull { sunset -> expected(table, sunset) }
            nights.forEach { theirs ->
                val began = ourSunset(table.place, theirs.sunset)
                val ours = began?.let { sky.nightMoon(table.place, it) }
                when {
                    ours == null -> problems += "${table.name} ${theirs.sunset}: our sunset is not the table's"
                    ours.seen != theirs.seen -> problems += "${table.name} ${theirs.sunset}: seen ${ours.seen}"
                    else -> worst.take(worstOf(ours, theirs))
                }
            }
            val unseen = nights.count { !it.seen }
            println(
                "night moon, ${table.name}: ${nights.size} nights ($unseen with no moon in the dark); worst $worst min",
            )
            assertTrue(nights.size >= MIN_NIGHTS.getValue(table.name), "${table.name}: nights checked ${nights.size}")
            if (worst.value > EVENT_MINUTES) problems += "${table.name}: a rise or a set off by $worst min"
        }
        assertTrue(problems.isEmpty(), "${problems.size} problems:\n" + problems.take(SHOWN).joinToString("\n"))
    }

    @Test
    fun the_nightly_delay_and_the_gap_to_sunset_follow_the_tables() {
        val problems = mutableListOf<String>()
        tables.filter { it.name != "TROMSO" }.forEach { table ->
            val delay = Worst()
            val gap = Worst()
            var nights = 0
            // Every fifth night of the table is asked for, with the nights around it as H8 draws them.
            table.sunsets.filterIndexed { index, _ -> index % 5 == 2 }.forEach { asked ->
                val week = sky.nightRises(table.place, asked + 10.minutes)
                assertEquals(7, week.size, "${table.name} $asked")
                assertTrue(numbered(week), "${table.name} $asked: nights ${week.map { it.night.number }}")
                nights += week.count { hold(it, table, delay, gap, problems) }
            }
            println("nightly delay, ${table.name}: $nights nights; worst delay $delay min, gap to sunset $gap min")
            assertTrue(nights > 20, "${table.name}: nights checked $nights")
            if (delay.value > DIFFERENCE_MINUTES) problems += "${table.name}: delay off by $delay min"
            if (gap.value > DIFFERENCE_MINUTES) problems += "${table.name}: gap to sunset off by $gap min"
        }
        assertTrue(problems.isEmpty(), "${problems.size} problems:\n" + problems.take(SHOWN).joinToString("\n"))
    }

    /** Each night follows the one before it: the next number, or night 1 after a month's last. */
    private fun numbered(week: List<NightRise>): Boolean = week.zipWithNext().all { (a, b) ->
        b.night.number == a.night.number + 1 || (b.night.number == 1 && a.night.number >= SHORTEST_MONTH)
    }

    /** Holds one night's rise to the tables; false when the tables have nothing to say of it. */
    private fun hold(ours: NightRise, table: Table, delay: Worst, gap: Worst, problems: MutableList<String>): Boolean {
        val sunset = table.sunsets.minBy { (it - ours.night.began).absoluteValue }
        val onTable = Reference.minutesApart(sunset, ours.night.began) <= EVENT_MINUTES
        val theirs = expected(table, sunset)?.takeIf { onTable }
        val rise = theirs?.rise
        val before = rise?.let { r -> table.rises.lastOrNull { it < r } }
        val ourDelay = ours.delayMinutes
        val ourGap = ours.afterSunsetMinutes
        return when {
            theirs == null -> false
            rise == null || before == null -> {
                if (ours.rise != null && !theirs.seen) problems += "${table.name} $sunset: a rise with no moon"
                false
            }
            ourDelay == null || ourGap == null -> {
                problems += "${table.name} $sunset: no delay"
                false
            }
            else -> {
                delay.take(abs(ourDelay - (Reference.minutesFrom(before, rise) - MINUTES_PER_DAY)))
                gap.take(abs(ourGap - Reference.minutesFrom(sunset, rise)))
                true
            }
        }
    }

    private companion object {
        const val EVENT_MINUTES = 1.5
        const val DIFFERENCE_MINUTES = 2.5
        const val MINUTES_PER_DAY = 1440.0
        const val FAR_OFF = 999.0
        const val SHORTEST_MONTH = 28
        const val SHOWN = 15
        val MIN_NIGHTS = mapOf(
            "USNO 29N 81W" to 340,
            "MECCA" to 80,
            "JAKARTA" to 30,
            "SYDNEY" to 55,
            "LONDON" to 80,
            "TROMSO" to 20,
        )
    }
}
