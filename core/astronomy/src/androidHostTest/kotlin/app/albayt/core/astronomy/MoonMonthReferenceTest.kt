package app.albayt.core.astronomy

import app.albayt.core.model.LunarMonth
import app.albayt.core.model.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * What H5 adds to a month: the moments its moon is half lit, full and half lit again, the nights that hold them (the
 * five named nights), and the evening the month ends. The moments are held to the US Naval Observatory's published
 * quarters and to JPL Horizons; the nights to Horizons' sunsets. A night is named by a moment to the minute at most,
 * so 1.5 minutes.
 */
class MoonMonthReferenceTest {

    private val sky = EngineSky()

    /** Every month from the one [from] is in until [until], at [place]. */
    private fun months(place: Place, from: Instant, until: Instant): List<LunarMonth> = buildList {
        var at = from
        while (at < until) {
            val month = checkNotNull(sky.lunarMonth(place, at))
            add(month)
            at = month.ends + 12.hours
        }
    }

    /** A month's four moments, each with the moon's elongation at it. */
    private fun moments(month: LunarMonth): List<Pair<Double, Instant>> = listOf(
        FIRST_QUARTER to month.firstQuarter,
        FULL to month.fullMoon,
        LAST_QUARTER to month.lastQuarter,
        NEW to month.nextConjunction,
    )

    private fun worst(months: List<LunarMonth>, published: (Double) -> List<Instant>): Double =
        months.flatMap(::moments).maxOf { (angle, ours) -> published(angle).minOf { Reference.minutesApart(it, ours) } }

    @Test
    fun the_quarters_and_the_full_moon_of_a_month_are_the_published_ones() {
        val mecca = Reference.SITES.getValue("MECCA")
        val in2027 = months(mecca, Instant.parse("2026-12-20T00:00:00Z"), Instant.parse("2027-11-25T00:00:00Z"))
        val horizons = worst(in2027) { Reference.phaseTimes(it) }

        val usno = Reference.rows("usno/moonphases.txt")
            .groupBy({ it[0].toInt() * FIRST_QUARTER }) { Instant.parse(it[1]) }
        val sydney = Reference.SITES.getValue("SYDNEY")
        val others = months(sydney, Instant.parse("2030-01-10T00:00:00Z"), Instant.parse("2030-11-20T00:00:00Z")) +
            months(mecca, Instant.parse("2020-01-10T00:00:00Z"), Instant.parse("2020-11-10T00:00:00Z"))
        val observatory = worst(others) { usno.getValue(it) }

        println(
            "month's quarters: ${in2027.size} months of 2027 against Horizons, worst ${"%.2f".format(horizons)} min; " +
                "${others.size} months of 2020 and 2030 against the Naval Observatory, worst " +
                "${"%.2f".format(observatory)} min",
        )
        assertTrue(in2027.size >= 11 && others.size >= 20)
        assertTrue(horizons <= MOMENT_MINUTES, "against Horizons: $horizons min")
        assertTrue(observatory <= MOMENT_MINUTES, "against the Naval Observatory: $observatory min")
        (in2027 + others).forEach { month ->
            val inOrder = listOf(month.conjunction) + moments(month).map { it.second }
            assertEquals(inOrder.sorted(), inOrder, "the moments of ${month.month} come in order")
        }
    }

    @Test
    fun a_moment_is_in_the_night_whose_sunset_came_last_before_it() {
        val sunsets = Reference.rows("horizons/rise-transit-set.txt")
            .filter { it[1] == "Sun" && it[2] == "s" }.groupBy({ it[0] }) { Reference.instant(it[3]) }
        // The stretches of dates Horizons' sunsets cover at each place, and the moments of the months inside them.
        val placed = listOf(
            Triple("MECCA", "2026-12-05", "2027-01-20"),
            Triple("LONDON", "2026-12-05", "2027-01-20"),
            Triple("MECCA", "2027-08-28", "2027-10-01"),
            Triple("LONDON", "2027-08-28", "2027-10-01"),
            Triple("JAKARTA", "2027-03-05", "2027-04-05"),
            Triple("SYDNEY", "2027-06-04", "2027-07-06"),
        ).flatMap { (name, from, until) ->
            val start = Instant.parse("${from}T00:00:00Z")
            val end = Instant.parse("${until}T00:00:00Z")
            months(Reference.SITES.getValue(name), start, end - 10.days)
                .flatMap { month -> moments(month).map { Triple(name, month, it.second) } }
                .filter { (_, _, moment) -> moment > start + 1.days && moment < end }
        }
        var checked = 0
        placed.forEach { (name, month, moment) ->
            val sunset = sunsets.getValue(name).last { it <= moment }
            if (moment - sunset < 3.minutes) return@forEach // on the sunset itself: either night
            val night = checkNotNull(month.nightAt(moment)) { "$name $moment is in no night of its month" }
            val apart = Reference.minutesApart(night.began, sunset)
            assertTrue(apart <= SUNSET_MINUTES, "$name $moment: night began ${night.began}, Horizons' sunset $sunset")
            checked++
        }
        println("named nights: $checked moments placed against Horizons' sunsets")
        assertTrue(checked >= 20, "moments checked: $checked")
    }

    @Test
    fun a_month_ends_where_the_next_begins_and_its_nights_know_their_moon() {
        val mecca = Reference.SITES.getValue("MECCA")
        val list = months(mecca, Instant.parse("2026-12-20T00:00:00Z"), Instant.parse("2027-06-01T00:00:00Z"))
        list.zipWithNext().forEach { (month, next) ->
            assertEquals(month.ends, next.nights.first().began)
            assertEquals(month.nextConjunction, next.conjunction)
            assertEquals(month.ends, sky.nextCrescent(mecca, month.nights[10].began)?.first?.sunset?.time)
            assertEquals(month.nights.last(), month.nightAt(month.ends - 1.minutes))
            assertNull(month.nightAt(month.ends))
            assertNull(month.nightAt(month.nights.first().began - 1.minutes))
            assertEquals(month.nights[4], month.nightAt(month.nights[4].began))
        }
        list.flatMap { month -> month.nights.map { month to it } }.forEach { (month, night) ->
            assertEquals(sky.moon(night.began).phaseAngle, night.phaseAngle)
            // Growing before the full moon, shrinking after it.
            val growing = night.began < month.fullMoon
            assertEquals(growing, night.phaseAngle < FULL, "night ${night.number} of ${month.month}")
        }
    }

    private companion object {
        const val NEW = 0.0
        const val FIRST_QUARTER = 90.0
        const val FULL = 180.0
        const val LAST_QUARTER = 270.0
        const val MOMENT_MINUTES = 1.5
        const val SUNSET_MINUTES = 1.5
    }
}
