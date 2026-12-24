package app.albayt.core.astronomy

import app.albayt.core.model.HijriMonth
import app.albayt.core.model.MonthCount
import app.albayt.core.model.Place
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The month counted from the full moon (owner, 24 December 2026): night 1 begins at the first sunset after the
 * moment the moon is fullest, and the month is named as every month here, by its order in the year. Held on
 * the board's evening by hand, and as a rule over five years of full moons in seven cities, from the equator to the
 * far north.
 */
class FullMoonCountTest {

    private val own = EngineSky()
    private val fromFull = EngineSky { MonthCount.FullMoon }

    private val amman = Place(31.955, 35.945)
    private val cities = mapOf(
        "Amman" to amman,
        "Mecca" to Place(21.427, 39.826),
        "Jakarta" to Place(-6.21, 106.85),
        "Istanbul" to Place(41.01, 28.98),
        "London" to Place(51.51, -0.13),
        "Sydney" to Place(-33.87, 151.21),
        "Stockholm" to Place(59.33, 18.07),
    )

    /** The oppositions from December 2026 to the end of 2031, as calendars print the full moons. */
    private val oppositions: List<Instant> = buildList {
        var after = Instant.parse("2026-11-01T00:00:00Z")
        while (after < Instant.parse("2031-12-31T00:00:00Z")) {
            val full = LunarRule.nextPhase(FULL, after.toTime()).toInstant()
            add(full)
            after = full + 1.days
        }
    }

    private fun lit(at: Instant) = own.moon(at).litFraction

    // ---- The board's evening, by hand

    @Test
    fun on_the_boards_evening_it_is_the_last_night_of_the_month_before() {
        // Amman, Wednesday 23 December 2026, 9:41. The moon was last fullest on 24 November, minutes after that
        // day's sunset in Amman, so night 1 began at the sunset of 25 November, and tonight is the twenty-ninth.
        val night = assertNotNull(fromFull.lunarNight(amman, Instant.parse("2026-12-23T18:41:00Z")))
        assertEquals(29, night.number)
        assertEquals("2026-11-25T14:3", night.monthBegan.toString().take(15))
        assertEquals("2026-12-23T14:37", night.began.toString().take(16))
        // Most of that month is in December, the twelfth month of the year, and it is named by that order.
        assertEquals(HijriMonth.DhuAlHijjah, night.month)
        // By the app's own count the same evening is the fifteenth of a month that is also mostly in December: the
        // same name, and only the beginning differs.
        val byCrescent = assertNotNull(own.lunarNight(amman, Instant.parse("2026-12-23T18:41:00Z")))
        assertEquals(15 to HijriMonth.DhuAlHijjah, byCrescent.number to byCrescent.month)
    }

    @Test
    fun the_night_after_the_moon_is_fullest_is_night_one_and_carries_that_moons_month() {
        // The moon is fullest before dawn on Thursday 24 December; the sunset of that day begins night 1 of رجب.
        val before = assertNotNull(fromFull.lunarNight(amman, Instant.parse("2026-12-24T12:00:00Z")))
        assertEquals(29 to HijriMonth.DhuAlHijjah, before.number to before.month)
        // The month that begins then runs to 22 January: mostly in January, the first month.
        val after = assertNotNull(fromFull.lunarNight(amman, Instant.parse("2026-12-24T16:00:00Z")))
        assertEquals(1 to HijriMonth.Muharram, after.number to after.month)
        assertEquals("2026-12-24T14:3", after.began.toString().take(15))
        assertEquals(after.began, after.monthBegan)
    }

    @Test
    fun the_month_runs_from_the_night_after_one_full_moon_to_the_night_of_the_next() {
        val month = assertNotNull(fromFull.lunarMonth(amman, Instant.parse("2026-12-23T18:41:00Z")))
        assertEquals(29, month.nights.size)
        assertEquals(HijriMonth.DhuAlHijjah, month.month)
        assertEquals((1..29).toList(), month.nights.map { it.number })
        // The next full moon is in its last night; the dark moon and the crescent are in its middle.
        assertEquals(29, month.nightAt(month.fullMoon)?.number)
        // The conjunction of 9 December is before dawn, in the night that began on the evening of the 8th.
        assertEquals(14, month.nightAt(month.nextConjunction)?.number)
        assertEquals(15, month.crescent?.let { month.nightAt(it) }?.number, "رجب's crescent, the evening of 9 December")
        assertEquals("2026-12-24T14:3", month.ends.toString().take(15))
        assertTrue(month.lastQuarter < month.nextConjunction && month.nextConjunction < month.firstQuarter)
        assertTrue(month.firstQuarter < month.fullMoon)
    }

    // ---- The rule, over five years and seven cities

    @Test
    fun fullest_is_where_the_lit_part_is_greatest_within_the_hour_of_the_opposition() {
        oppositions.forEach { opposition ->
            val fullest = FullMoonCount.fullest(opposition.toTime()).toInstant()
            assertTrue(abs((fullest - opposition).inWholeMinutes) <= 40, "$opposition: fullest $fullest")
            val most = lit(fullest)
            listOf(-90, -30, -5, 5, 30, 90).forEach { minutes ->
                assertTrue(most >= lit(fullest + minutes.minutes), "$opposition: more lit $minutes minutes away")
            }
            assertTrue(most >= lit(opposition))
        }
    }

    @Test
    fun every_month_begins_at_the_first_sunset_after_the_fullest_moon_and_has_29_or_30_nights() {
        cities.forEach { (name, place) ->
            val observer = place.observer()
            val lengths = mutableSetOf<Int>()
            val names = mutableListOf<HijriMonth>()
            oppositions.dropLast(1).forEach { opposition ->
                val fullest = FullMoonCount.fullest(opposition.toTime())
                val first = LunarRule.sunsetAtOrAfter(observer, fullest).toInstant()
                val month = assertNotNull(fromFull.lunarMonth(place, first + 1.hours), "$name $opposition")
                assertEquals(first, month.nights.first().began, "$name: night 1 is the first sunset after $opposition")
                assertTrue(first >= fullest.toInstant(), "$name: the moon is already past its fullest at night 1")
                assertTrue(first - fullest.toInstant() < 25.hours, "$name: and by less than a day")
                lengths += month.nights.size
                // The fullest moon of the month is in its last night, and the next month begins where it ends.
                assertEquals(month.nights.last().number, month.nightAt(month.fullMoon)?.number, "$name $opposition")
                val next = assertNotNull(fromFull.lunarNight(place, month.ends + 1.hours))
                assertEquals(1, next.number, "$name: the night after the last is night 1")
                assertEquals(month.ends, next.monthBegan)
                // It is named by its order in the year: by the month of the common calendar its middle falls in.
                assertEquals(byOrderOf(month.nights.first().began, place), month.month, "$name $opposition")
                names += month.month
            }
            // Twelve or thirteen such months a year: a name is now and then carried twice in a row, or one is
            // passed over, and never more than that.
            names.zipWithNext().forEach { (one, other) ->
                assertTrue((other.ordinal - one.ordinal + 12) % 12 in 0..2, "$name: $one then $other")
            }
            assertEquals(setOf(29, 30), lengths, name)
        }
    }

    @Test
    fun every_night_of_a_month_knows_its_number() {
        cities.forEach { (name, place) ->
            val month = assertNotNull(fromFull.lunarMonth(place, Instant.parse("2027-08-01T12:00:00Z")))
            month.nights.forEach { night ->
                // Just after its sunset, in its middle, and just before the next.
                listOf(2.minutes, 12.hours, 23.hours).forEach { into ->
                    val found = assertNotNull(fromFull.lunarNight(place, night.began + into))
                    assertEquals(night.number, found.number, "$name night ${night.number} + $into")
                    assertEquals(month.nights.first().began, found.monthBegan)
                }
            }
        }
    }

    @Test
    fun by_the_apps_own_count_too_a_month_is_named_by_its_order_in_the_year() {
        cities.forEach { (name, place) ->
            var at = Instant.parse("2026-12-23T18:41:00Z")
            repeat(26) {
                val month = own.lunarMonth(place, at) ?: return@forEach
                assertEquals(byOrderOf(month.nights.first().began, place), month.month, "$name $at")
                // Every night of it, and the crescent that began it, say the same name.
                assertEquals(month.month, own.lunarNight(place, month.nights.last().began + 1.hours)?.month, name)
                at = month.ends + 12.hours
            }
        }
        // December is the twelfth month: ذو الحجة. January the first: محرم. September the ninth: رمضان.
        assertEquals(HijriMonth.DhuAlHijjah, own.lunarNight(amman, Instant.parse("2026-12-23T18:41:00Z"))?.month)
        assertEquals(HijriMonth.Muharram, own.lunarNight(amman, Instant.parse("2027-01-20T18:00:00Z"))?.month)
        assertEquals(HijriMonth.Ramadan, own.lunarNight(amman, Instant.parse("2027-09-15T18:00:00Z"))?.month)
    }

    /** The name by order of the month that begins at [first]: the calendar month its middle falls in, by sun time. */
    private fun byOrderOf(first: Instant, place: Place): HijriMonth {
        val middle = first + (29.530588861 / 2).days + (place.longitude / 15.0).hours
        return HijriMonth.byOrder(middle.toLocalDateTime(TimeZone.UTC).month.ordinal + 1)
    }

    // ---- What the choice does not touch

    @Test
    fun the_crescent_and_the_sky_are_the_same_whichever_way_the_month_is_counted() {
        val at = Instant.parse("2026-12-23T18:41:00Z")
        assertEquals(own.nextCrescent(amman, at), fromFull.nextCrescent(amman, at))
        assertEquals(own.moon(at), fromFull.moon(at))
        assertEquals(own.moonPath(amman, at), fromFull.moonPath(amman, at))
        // And either count can be asked for by name, whatever the person chose.
        assertEquals(own.lunarNight(amman, at), fromFull.lunarNight(amman, at, MonthCount.Crescent))
        assertEquals(fromFull.lunarNight(amman, at), own.lunarNight(amman, at, MonthCount.FullMoon))
        assertEquals(MonthCount.Crescent, own.monthCount())
        assertEquals(MonthCount.FullMoon, fromFull.monthCount())
    }

    @Test
    fun the_week_of_moonrises_is_numbered_by_the_chosen_count() {
        val week = fromFull.nightRises(amman, Instant.parse("2026-12-23T18:41:00Z"))
        assertEquals(listOf(27, 28, 29, 1, 2, 3, 4), week.map { it.night.number })
        // The moonrises themselves are the sky's, and do not change with the count.
        val byCrescent = own.nightRises(amman, Instant.parse("2026-12-23T18:41:00Z"))
        assertEquals(byCrescent.map { it.rise?.time?.epochSeconds }, week.map { it.rise?.time?.epochSeconds })
        assertEquals(byCrescent.map { it.delayMinutes?.toInt() }, week.map { it.delayMinutes?.toInt() })
    }

    @Test
    fun where_the_sun_does_not_set_no_night_is_counted() {
        val tromso = Place(69.65, 18.96)
        assertNull(fromFull.lunarNight(tromso, Instant.parse("2027-06-21T12:00:00Z")))
        assertNull(fromFull.lunarMonth(tromso, Instant.parse("2027-06-21T12:00:00Z")))
    }

    private companion object {
        const val FULL = 180.0
    }
}
