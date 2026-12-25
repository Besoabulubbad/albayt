package app.albayt.feature.shelf

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

/** The day a bookmark was kept, as the shelf says it (design v10 Q1c: «اليوم», «الجمعة»; Q9: «أمس»). */
class KeptDayTest {

    private val zone = TimeZone.of("Asia/Riyadh")

    /** Friday 25 December 2026, a quarter to ten in the morning, in the city's own time. */
    private val now = at(2026, 12, 25, hour = 9, minute = 45)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 12, minute: Int = 0) =
        LocalDateTime(year, month, day, hour, minute).toInstant(zone)

    private fun day(year: Int, month: Int, day: Int, hour: Int = 12) =
        KeptDay.of(at(year, month, day, hour), now, zone)

    @Test
    fun today_and_yesterday_are_said_by_name() {
        assertEquals(KeptDay.Today, day(2026, 12, 25, hour = 0))
        assertEquals(KeptDay.Today, KeptDay.of(now, now, zone))
        assertEquals(KeptDay.Yesterday, day(2026, 12, 24, hour = 23), "a day is the calendar's, not twenty-four hours")
        assertEquals(KeptDay.Yesterday, day(2026, 12, 24, hour = 0))
    }

    @Test
    fun the_days_before_that_in_the_last_week_are_their_weekday() {
        assertEquals(KeptDay.Weekday(DayOfWeek.WEDNESDAY), day(2026, 12, 23))
        assertEquals(KeptDay.Weekday(DayOfWeek.SATURDAY), day(2026, 12, 19), "six days ago: the last a weekday names")
    }

    @Test
    fun a_week_ago_or_more_is_a_date_since_the_same_weekday_would_be_taken_for_this_week_s() {
        assertEquals(KeptDay.Date(LocalDate(2026, 12, 18), withYear = false), day(2026, 12, 18), "last Friday")
        assertEquals(KeptDay.Date(LocalDate(2026, 10, 3), withYear = false), day(2026, 10, 3))
    }

    @Test
    fun the_year_is_said_once_the_day_is_more_than_half_a_year_ago() {
        assertEquals(KeptDay.Date(LocalDate(2026, 6, 25), withYear = false), day(2026, 6, 25), "183 days ago")
        assertEquals(KeptDay.Date(LocalDate(2026, 6, 24), withYear = true), day(2026, 6, 24))
        assertEquals(KeptDay.Date(LocalDate(2025, 12, 25), withYear = true), day(2025, 12, 25))
    }

    @Test
    fun the_day_is_read_on_the_phone_s_own_clock() {
        // Half past one at night in Riyadh on the 25th is still the 24th in London: the same moment, another day.
        val moment = at(2026, 12, 25, hour = 1, minute = 30)
        assertEquals(KeptDay.Today, KeptDay.of(moment, now, zone))
        assertEquals(KeptDay.Yesterday, KeptDay.of(moment, now, TimeZone.of("Europe/London")))
    }

    @Test
    fun a_moment_after_now_is_today() {
        // The phone's clock was set back after the bookmark was kept.
        assertEquals(KeptDay.Today, day(2026, 12, 27))
    }
}
