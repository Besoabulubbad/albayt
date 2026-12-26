package app.albayt.feature.dhikr

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * When a live is, as its line says it (design v10 W2, W2b): the day's word and the hour where the person is, and how
 * far the hour is. The cases that go wrong by themselves are here: midnight, a time zone that is not the service's,
 * the night the clocks change, and a live whose hour has passed.
 */
class LiveWhenTest {

    private val amman = TimeZone.of("Asia/Amman")
    private val berlin = TimeZone.of("Europe/Berlin")

    @Test
    fun the_boards_own_line_is_tomorrow_at_six_in_nine_hours() {
        // W2b: «غدًا ٦:٠٠ ص ، بعد ٩ ساعات», read at nine in the evening.
        val now = Instant.parse("2027-01-01T18:00:00Z") // 21:00 in Amman
        val at = Instant.parse("2027-01-02T03:00:00Z") // 06:00 in Amman
        assertEquals(LiveWhen(LiveDay.Tomorrow, 6, 0, LiveAway.Hours(9)), liveWhen(at, now, amman))
    }

    @Test
    fun the_hour_is_the_phones_own_and_not_the_services() {
        val now = Instant.parse("2027-01-01T10:00:00Z")
        val at = Instant.parse("2027-01-01T18:30:00Z")
        assertEquals(LiveWhen(LiveDay.Today, 21, 30, LiveAway.Hours(8)), liveWhen(at, now, amman))
        assertEquals(LiveWhen(LiveDay.Today, 19, 30, LiveAway.Hours(8)), liveWhen(at, now, berlin))
        assertEquals(LiveWhen(LiveDay.Today, 18, 30, LiveAway.Hours(8)), liveWhen(at, now, TimeZone.UTC))
    }

    @Test
    fun a_live_after_midnight_is_tomorrow_before_it_and_today_after_it() {
        val at = Instant.parse("2027-01-01T21:30:00Z") // half past midnight in Amman, on the second
        val before = Instant.parse("2027-01-01T20:00:00Z") // eleven at night, on the first
        assertEquals(LiveWhen(LiveDay.Tomorrow, 0, 30, LiveAway.Hours(1)), liveWhen(at, before, amman))
        val after = Instant.parse("2027-01-01T21:10:00Z") // ten past midnight, on the second
        assertEquals(LiveWhen(LiveDay.Today, 0, 30, LiveAway.Minutes(20)), liveWhen(at, after, amman))
        // The same two moments are one evening in a place further west: «اليوم» both times.
        assertEquals(LiveDay.Today, liveWhen(at, before, TimeZone.UTC).day)
    }

    @Test
    fun the_days_after_tomorrow_are_named_and_the_seventh_is_said_by_its_date() {
        val now = Instant.parse("2027-01-01T09:00:00Z") // a Friday
        fun dayIn(days: Int) = liveWhen(now + (days * 24).hours, now, TimeZone.UTC).day
        assertEquals(LiveDay.Today, dayIn(0))
        assertEquals(LiveDay.Tomorrow, dayIn(1))
        assertEquals(LiveDay.Weekday(DayOfWeek.SUNDAY), dayIn(2))
        assertEquals(LiveDay.Weekday(DayOfWeek.THURSDAY), dayIn(6))
        // A week on is a Friday again: its name alone would be read as today's.
        assertEquals(LiveDay.Date(DayOfWeek.FRIDAY, 8, 1), dayIn(7))
        assertEquals(LiveDay.Date(DayOfWeek.MONDAY, 1, 2), dayIn(31))
        assertEquals(true, liveWhen(now + (6 * 24).hours, now, TimeZone.UTC).thisWeek)
        assertEquals(false, liveWhen(now + (7 * 24).hours, now, TimeZone.UTC).thisWeek)
    }

    @Test
    fun how_far_it_is_is_said_in_minutes_then_in_whole_hours_and_not_from_a_day_on() {
        val now = Instant.parse("2027-01-01T09:00:00Z")
        fun away(at: Instant) = liveWhen(at, now, TimeZone.UTC).away
        assertEquals(LiveAway.Minutes(1), away(now + 20.seconds), "a minute that has begun is a minute")
        assertEquals(LiveAway.Minutes(20), away(now + 20.minutes))
        assertEquals(LiveAway.Minutes(59), away(now + 59.minutes))
        assertEquals(LiveAway.Hours(1), away(now + 60.minutes))
        assertEquals(LiveAway.Hours(9), away(now + 9.hours + 50.minutes), "nine hours and fifty minutes is nine hours")
        assertEquals(LiveAway.Hours(23), away(now + 23.hours + 59.minutes))
        assertNull(away(now + 24.hours), "from a day on, the day's word says it")
    }

    @Test
    fun a_live_whose_hour_has_passed_says_its_hour_and_nothing_of_how_far() {
        val now = Instant.parse("2027-01-01T09:00:00Z")
        assertEquals(LiveWhen(LiveDay.Today, 8, 45, null), liveWhen(now - 15.minutes, now, TimeZone.UTC))
        assertNull(liveWhen(now, now, TimeZone.UTC).away, "at its own minute it is not «بعد» anything")
        // A day that has passed is said by its date: «أمس» is no word of a schedule.
        assertEquals(LiveDay.Date(DayOfWeek.THURSDAY, 31, 12), liveWhen(now - 24.hours, now, TimeZone.UTC).day)
    }

    @Test
    fun the_night_the_clocks_go_forward_is_one_day_and_the_hour_is_the_new_clocks() {
        // Berlin, 28 March 2027: at two in the night the clock reads three.
        val now = Instant.parse("2027-03-27T20:00:00Z") // 21:00 on the 27th, winter time
        val at = Instant.parse("2027-03-28T04:00:00Z") // 06:00 on the 28th, summer time
        assertEquals(LiveWhen(LiveDay.Tomorrow, 6, 0, LiveAway.Hours(8)), liveWhen(at, now, berlin))
        // Two days on is a Monday, though only forty-seven hours pass between the two midnights.
        val monday = Instant.parse("2027-03-28T22:30:00Z") // 00:30 on the 29th
        assertEquals(LiveDay.Weekday(DayOfWeek.MONDAY), liveWhen(monday, now, berlin).day)
    }

    @Test
    fun the_night_the_clocks_go_back_is_one_day_too() {
        // Berlin, 31 October 2027: at three in the night the clock reads two again.
        val now = Instant.parse("2027-10-30T20:00:00Z") // 22:00 on the 30th, summer time
        val at = Instant.parse("2027-10-31T05:00:00Z") // 06:00 on the 31st, winter time
        assertEquals(LiveWhen(LiveDay.Tomorrow, 6, 0, LiveAway.Hours(9)), liveWhen(at, now, berlin))
        val late = Instant.parse("2027-10-31T22:30:00Z") // 23:30 on the 31st
        assertEquals(LiveDay.Tomorrow, liveWhen(late, now, berlin).day)
    }
}
