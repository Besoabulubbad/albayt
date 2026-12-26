package app.albayt.feature.dhikr

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * The day of a live, as its line says it (design v10 W2, W2b: «غدًا ٦:٠٠ ص», «الاثنين ٧:٠٠ م»): today, tomorrow, the
 * weekday's name through the six days after today, and the weekday with its date from then on (the Moon's «الأحد
 * ٢٧ ديسمبر», H10). A live whose day has passed and that never began is said by its date too.
 */
sealed interface LiveDay {
    data object Today : LiveDay
    data object Tomorrow : LiveDay
    data class Weekday(val day: DayOfWeek) : LiveDay

    /** [month] is 1 for January. */
    data class Date(val weekday: DayOfWeek, val day: Int, val month: Int) : LiveDay
}

/** How long until a live's hour, in the one unit a line names: «بعد ٢٠ دقيقة», «بعد ٩ ساعات» (W2b). */
sealed interface LiveAway {
    data class Minutes(val count: Int) : LiveAway
    data class Hours(val count: Int) : LiveAway
}

/**
 * When a live is, where the person is: its [day], its [hour] and [minute] on the phone's own clock, and how far
 * [away] its hour is. [away] is null from a whole day on, where the day's word says it, and for an hour that has
 * passed: nothing is said of a live that is late but its hour.
 */
data class LiveWhen(val day: LiveDay, val hour: Int, val minute: Int, val away: LiveAway?) {
    /** Within the six days after today, or today: what «هذا الأسبوع» lists. */
    val thisWeek: Boolean get() = day !is LiveDay.Date
}

/**
 * [at], as a person in [zone] reads it at [now]. The day is counted on the calendar of [zone], so a live at half
 * past midnight is «غدًا» at eleven at night and «اليوم» an hour and a half later, and a night that the clocks
 * change in is one day like any other.
 */
fun liveWhen(at: Instant, now: Instant, zone: TimeZone): LiveWhen {
    val local = at.toLocalDateTime(zone)
    val ahead = now.toLocalDateTime(zone).date.daysUntil(local.date)
    val day = when (ahead) {
        0 -> LiveDay.Today
        1 -> LiveDay.Tomorrow
        in 2..LAST_NAMED_DAY -> LiveDay.Weekday(local.dayOfWeek)
        else -> LiveDay.Date(local.dayOfWeek, local.day, local.month.number)
    }
    val left = at - now
    val away = when {
        left <= Duration.ZERO -> null
        // A minute that has begun is counted, so the line never says «بعد ٠ دقيقة».
        left < 1.hours -> LiveAway.Minutes(((left.inWholeSeconds + MINUTE - 1) / MINUTE).toInt())
        left < 1.days -> LiveAway.Hours(left.inWholeHours.toInt())
        else -> null
    }
    return LiveWhen(day, local.hour, local.minute, away)
}

/**
 * A day of the calendar as a line says it, counted from [today]: the day's stepper of the page that sets a live
 * names a day as a live's own line will.
 */
fun planDay(day: LocalDate, today: LocalDate): LiveDay = when (today.daysUntil(day)) {
    0 -> LiveDay.Today
    1 -> LiveDay.Tomorrow
    in 2..LAST_NAMED_DAY -> LiveDay.Weekday(day.dayOfWeek)
    else -> LiveDay.Date(day.dayOfWeek, day.day, day.month.number)
}

/** The sixth day after today is the last one said by its weekday alone: the seventh has today's own name. */
private const val LAST_NAMED_DAY = 6

/** A minute, in seconds. */
private const val MINUTE = 60
