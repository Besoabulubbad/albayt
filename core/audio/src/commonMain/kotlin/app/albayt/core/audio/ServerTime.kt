package app.albayt.core.audio

import kotlin.time.Instant

/**
 * The time an HTTP answer carries in its `Date` header («Fri, 25 Dec 2026 12:00:00 GMT», the one form a server sends
 * today: RFC 9110's IMF-fixdate), or null when there is none or it is not written so. Whole seconds, in world time.
 *
 * It is read strictly: a day that is not in its month, an hour past 23 or a zone that is not GMT is no time at all.
 * The two older forms the RFC still lets a reader accept are not read; an answer written in one of them teaches the
 * radio's clock nothing, which is the same as no answer.
 */
internal fun serverTime(header: String?): Instant? {
    val parts = header?.trim()?.split(' ').orEmpty()
    if (parts.size != DATE_PARTS || parts[0] !in DAYS || parts.last() != "GMT") return null
    val time = parts[CLOCK].split(':').map { number(it, digits = 2) }
    val month = MONTHS.indexOf(parts[MONTH]) + 1
    val date = listOf(number(parts[YEAR], YEAR_DIGITS), month, number(parts[DAY], digits = 2))
    val numbers = (date + time).filterNotNull()
    return if (time.size == CLOCK_PARTS && numbers.size == date.size + time.size) moment(numbers) else null
}

/** [text] as a number of exactly [digits] plain digits, or null. */
private fun number(text: String, digits: Int): Int? =
    text.takeIf { it.length == digits && it.all { digit -> digit in '0'..'9' } }?.toInt()

/** The moment of a year, a month, a day, an hour, a minute and a second, or null when there is no such moment. */
private fun moment(numbers: List<Int>): Instant? {
    val (year, month, day) = numbers
    val (hour, minute, second) = numbers.drop(DATE_NUMBERS)
    val date = year >= FIRST_YEAR && month >= 1 && day in 1..daysIn(month, year)
    val time = hour <= LAST_HOUR && minute <= LAST_SIXTIETH && second <= LAST_SIXTIETH
    if (!date || !time) return null
    val seconds = ((daysSince1970(year, month, day) * HOURS + hour) * SIXTY + minute) * SIXTY + second
    return Instant.fromEpochSeconds(seconds)
}

private fun leap(year: Int) = year % LEAP_EVERY == 0 && (year % CENTURY != 0 || year % LEAP_CENTURY == 0)

private fun daysIn(month: Int, year: Int): Int =
    if (month == FEBRUARY && leap(year)) MONTH_DAYS[month - 1] + 1 else MONTH_DAYS[month - 1]

/** The days from 1 January 1970 to the given day, counted year by year and month by month. */
private fun daysSince1970(year: Int, month: Int, day: Int): Long {
    var days = 0L
    for (earlier in FIRST_YEAR until year) days += if (leap(earlier)) YEAR_DAYS + 1 else YEAR_DAYS
    for (earlier in 1 until month) days += daysIn(earlier, year)
    return days + day - 1
}

private val DAYS = setOf("Mon,", "Tue,", "Wed,", "Thu,", "Fri,", "Sat,", "Sun,")
private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val MONTH_DAYS = listOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
private const val FEBRUARY = 2
private const val DATE_PARTS = 6

/** Where each part stands in «Fri, 25 Dec 2026 12:00:00 GMT», split at its spaces. */
private const val DAY = 1
private const val MONTH = 2
private const val YEAR = 3
private const val CLOCK = 4

/** A year, a month and a day come before the hour. */
private const val DATE_NUMBERS = 3
private const val CLOCK_PARTS = 3
private const val YEAR_DIGITS = 4
private const val FIRST_YEAR = 1970
private const val YEAR_DAYS = 365
private const val LEAP_EVERY = 4
private const val CENTURY = 100
private const val LEAP_CENTURY = 400
private const val HOURS = 24L
private const val SIXTY = 60L
private const val LAST_HOUR = 23
private const val LAST_SIXTIETH = 59
