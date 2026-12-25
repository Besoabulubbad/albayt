package app.albayt.core.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** An answer's `Date` header as a moment: read strictly, and nothing else taken for one. */
class ServerTimeTest {

    @Test
    fun a_date_header_is_read_to_the_second() {
        assertEquals(Instant.parse("2026-12-25T12:00:00Z"), serverTime("Fri, 25 Dec 2026 12:00:00 GMT"))
        assertEquals(Instant.parse("1994-11-06T08:49:37Z"), serverTime("Sun, 06 Nov 1994 08:49:37 GMT"))
        assertEquals(Instant.parse("2028-02-29T23:59:59Z"), serverTime("Tue, 29 Feb 2028 23:59:59 GMT"))
        assertEquals(Instant.parse("2027-01-01T00:00:00Z"), serverTime(" Fri, 01 Jan 2027 00:00:00 GMT "))
        assertEquals(Instant.parse("1970-01-01T00:00:00Z"), serverTime("Thu, 01 Jan 1970 00:00:00 GMT"))
        assertEquals(Instant.parse("2100-03-01T00:00:00Z"), serverTime("Mon, 01 Mar 2100 00:00:00 GMT"))
    }

    @Test
    fun every_day_of_ten_years_is_the_day_the_standard_library_says() {
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        var day = Instant.parse("2026-01-01T06:07:08Z")
        repeat(TEN_YEARS_OF_DAYS) {
            val (date, time) = day.toString().removeSuffix("Z").split('T')
            val (year, month, of) = date.split('-')
            assertEquals(day, serverTime("Mon, $of ${months[month.toInt() - 1]} $year $time GMT"), date)
            day = Instant.fromEpochSeconds(day.epochSeconds + DAY_S)
        }
    }

    @Test
    fun what_is_missing_or_not_a_date_is_no_time() {
        val none = listOf(
            null,
            "",
            "yesterday",
            "Fri, 25 Dec 2026 12:00:00", // no zone
            "Fri, 25 Dec 2026 12:00:00 UTC",
            "Fri, 25 Dec 2026 12:00:00 +0300",
            "Fri, 31 Nov 2026 12:00:00 GMT", // November has thirty days
            "Mon, 29 Feb 2027 12:00:00 GMT", // not a leap year
            "Thu, 29 Feb 2100 12:00:00 GMT", // nor is a century's
            "Fri, 00 Dec 2026 12:00:00 GMT",
            "Fri, 25 Dec 2026 24:00:00 GMT",
            "Fri, 25 Dec 2026 12:60:00 GMT",
            "Fri, 25 Dec 2026 12:00:60 GMT",
            "Fri, 25 Dec 2026 12:00 GMT",
            "Fri, 25 Dec 26 12:00:00 GMT",
            "Fri, 5 Dec 2026 12:00:00 GMT",
            "Fri, 25 Dec 1969 12:00:00 GMT",
            "Fri, 25 Dez 2026 12:00:00 GMT",
            "Fri 25 Dec 2026 12:00:00 GMT",
            "Friday, 25-Dec-26 12:00:00 GMT", // the old forms are not read
            "Fri Dec 25 12:00:00 2026",
            "Fri, -5 Dec 2026 12:00:00 GMT",
            "Fri, 25 Dec 2026 1x:00:00 GMT",
        )
        none.forEach { assertNull(serverTime(it), "$it") }
    }

    private companion object {
        const val TEN_YEARS_OF_DAYS = 3_653
        const val DAY_S = 86_400L
    }
}
