package app.albayt.feature.moon

import androidx.compose.runtime.Composable
import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.place
import app.albayt.core.localization.placeWithin
import app.albayt.core.model.City
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.moon.resources.Res
import app.albayt.feature.moon.resources.moon_april
import app.albayt.feature.moon.resources.moon_august
import app.albayt.feature.moon.resources.moon_by_minutes_few
import app.albayt.feature.moon.resources.moon_by_minutes_many
import app.albayt.feature.moon.resources.moon_by_minutes_one
import app.albayt.feature.moon.resources.moon_by_minutes_two
import app.albayt.feature.moon.resources.moon_by_span
import app.albayt.feature.moon.resources.moon_crescent_away_few
import app.albayt.feature.moon.resources.moon_crescent_away_many
import app.albayt.feature.moon.resources.moon_crescent_away_one
import app.albayt.feature.moon.resources.moon_crescent_away_two
import app.albayt.feature.moon.resources.moon_day
import app.albayt.feature.moon.resources.moon_day_year
import app.albayt.feature.moon.resources.moon_december
import app.albayt.feature.moon.resources.moon_degrees
import app.albayt.feature.moon.resources.moon_distance
import app.albayt.feature.moon.resources.moon_evening
import app.albayt.feature.moon.resources.moon_february
import app.albayt.feature.moon.resources.moon_hours_few
import app.albayt.feature.moon.resources.moon_hours_many
import app.albayt.feature.moon.resources.moon_hours_one
import app.albayt.feature.moon.resources.moon_hours_two
import app.albayt.feature.moon.resources.moon_january
import app.albayt.feature.moon.resources.moon_july
import app.albayt.feature.moon.resources.moon_june
import app.albayt.feature.moon.resources.moon_march
import app.albayt.feature.moon.resources.moon_may
import app.albayt.feature.moon.resources.moon_minutes_few
import app.albayt.feature.moon.resources.moon_minutes_many
import app.albayt.feature.moon.resources.moon_minutes_one
import app.albayt.feature.moon.resources.moon_minutes_two
import app.albayt.feature.moon.resources.moon_nights_few
import app.albayt.feature.moon.resources.moon_nights_many
import app.albayt.feature.moon.resources.moon_nights_one
import app.albayt.feature.moon.resources.moon_nights_two
import app.albayt.feature.moon.resources.moon_november
import app.albayt.feature.moon.resources.moon_october
import app.albayt.feature.moon.resources.moon_percent
import app.albayt.feature.moon.resources.moon_september
import app.albayt.feature.moon.resources.moon_span_hours
import app.albayt.feature.moon.resources.moon_span_hours_minutes
import app.albayt.feature.moon.resources.moon_weekday_friday
import app.albayt.feature.moon.resources.moon_weekday_monday
import app.albayt.feature.moon.resources.moon_weekday_saturday
import app.albayt.feature.moon.resources.moon_weekday_sunday
import app.albayt.feature.moon.resources.moon_weekday_thursday
import app.albayt.feature.moon.resources.moon_weekday_tuesday
import app.albayt.feature.moon.resources.moon_weekday_wednesday
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/**
 * How the Moon pages say a number, a moment and a day. One place, so that a time, a height or a date reads the same
 * on every one of them.
 */

/**
 * A moment as the city's own clock shows it at that moment: «٤:٤٩ م». Its seconds are dropped, as a clock drops
 * them and as the board does (7:58:50 is «٧:٥٨ ص»).
 */
internal fun AppFormatter.time(at: Instant, zone: TimeZone): String {
    val local = at.toLocalDateTime(zone)
    return clock(local.hour, local.minute)
}

/** Whole degrees: «٥٧°». A full turn is the north again. */
@Composable
internal fun degrees(value: Double, format: AppFormatter): String =
    stringResource(Res.string.moon_degrees, format.digits(value.roundToInt().mod(FULL_TURN)))

/** Degrees to one decimal, for the small heights and widths at the horizon: «٤٫٨°». */
@Composable
internal fun fineDegrees(value: Double, format: AppFormatter): String =
    stringResource(Res.string.moon_degrees, format.tenths((value * TENTHS).roundToLong()))

/** «الشمال الشرقي ، ٥٧°»: a direction in one of eight names, with its degrees from north. */
@Composable
internal fun towards(azimuth: Double, format: AppFormatter): String =
    format.parts(stringResource(directionName(azimuth)), degrees(azimuth, format))

/** A part of a whole to one decimal: «٩٩٫٧٪». */
@Composable
internal fun finePercent(fraction: Double, format: AppFormatter): String =
    stringResource(Res.string.moon_percent, format.tenths((fraction * PER_MILLE).roundToLong()))

/** How far the moon is, to the nearest hundred kilometres: the engine is good to about fifty. */
@Composable
internal fun distance(km: Double, format: AppFormatter): String =
    stringResource(Res.string.moon_distance, format.number((km / HUNDRED_KM).roundToLong() * HUNDRED_KM))

/**
 * A day of the common calendar with its weekday: «الأربعاء ٢٣ ديسمبر». Its year is said when it is more than half
 * a year from [now], so a day without a year is always the nearest one of that name.
 */
@Composable
internal fun day(at: Instant, zone: TimeZone, format: AppFormatter, now: Instant): String {
    val date = at.toLocalDateTime(zone).date
    val weekday = stringResource(Weekdays[date.dayOfWeek.isoDayNumber - 1])
    val month = stringResource(Months[date.month.ordinal])
    return if (at - now > HALF_YEAR || now - at > HALF_YEAR) {
        stringResource(Res.string.moon_day_year, weekday, format.digits(date.day), month, format.digits(date.year))
    } else {
        stringResource(Res.string.moon_day, weekday, format.digits(date.day), month)
    }
}

/** «مساء الجمعة ٨ يناير». */
@Composable
internal fun evening(at: Instant, zone: TimeZone, format: AppFormatter, now: Instant): String =
    stringResource(Res.string.moon_evening, day(at, zone, format, now))

/** «٣٠ ليلة». */
@Composable
internal fun nights(count: Int, format: AppFormatter): String = pluralString(Nights, count, format.digits(count))

/** «بعد ١٦ ليلة». */
@Composable
internal fun nightsAway(count: Int, format: AppFormatter): String = pluralString(Away, count, format.digits(count))

/** «٣١ دقيقة». */
@Composable
internal fun minutes(count: Int, format: AppFormatter): String = pluralString(Minutes, count, format.digits(count))

/** «بـ ٢٦ دقيقة», after a verb. */
@Composable
internal fun byMinutes(count: Int, format: AppFormatter): String = pluralString(ByMinutes, count, format.digits(count))

/** «١٨ ساعة». */
@Composable
internal fun hours(count: Int, format: AppFormatter): String = pluralString(Hours, count, format.digits(count))

/** A stretch of time: «٣١ دقيقة» under an hour, «١ س و٢٨ د» from an hour on. */
@Composable
internal fun span(minutes: Double, format: AppFormatter): String {
    val whole = minutes.roundToInt()
    val hours = whole / MINUTES_IN_HOUR
    val rest = whole % MINUTES_IN_HOUR
    return when {
        hours == 0 -> minutes(whole, format)
        rest == 0 -> stringResource(Res.string.moon_span_hours, format.digits(hours))
        else -> stringResource(Res.string.moon_span_hours_minutes, format.digits(hours), format.digits(rest))
    }
}

/** «بـ ٤٨ دقيقة» under an hour, «بـ ١ س و٢٨ د» from an hour on, after a verb. */
@Composable
internal fun bySpan(minutes: Double, format: AppFormatter): String {
    val whole = minutes.roundToInt()
    return if (whole < MINUTES_IN_HOUR) {
        byMinutes(whole.coerceAtLeast(1), format)
    } else {
        stringResource(Res.string.moon_by_span, span(minutes, format))
    }
}

/** The month of the common calendar at [index] of the year, from 0. */
internal fun monthOfYear(index: Int) = Months[index]

private val Weekdays = listOf(
    Res.string.moon_weekday_monday,
    Res.string.moon_weekday_tuesday,
    Res.string.moon_weekday_wednesday,
    Res.string.moon_weekday_thursday,
    Res.string.moon_weekday_friday,
    Res.string.moon_weekday_saturday,
    Res.string.moon_weekday_sunday,
)

private val Months = listOf(
    Res.string.moon_january,
    Res.string.moon_february,
    Res.string.moon_march,
    Res.string.moon_april,
    Res.string.moon_may,
    Res.string.moon_june,
    Res.string.moon_july,
    Res.string.moon_august,
    Res.string.moon_september,
    Res.string.moon_october,
    Res.string.moon_november,
    Res.string.moon_december,
)

// A count is never zero here; where it could be, it reads as the general form.
private val Nights = Plural(
    zero = Res.string.moon_nights_many,
    one = Res.string.moon_nights_one,
    two = Res.string.moon_nights_two,
    few = Res.string.moon_nights_few,
    many = Res.string.moon_nights_many,
    other = Res.string.moon_nights_many,
)

private val Away = Plural(
    zero = Res.string.moon_crescent_away_many,
    one = Res.string.moon_crescent_away_one,
    two = Res.string.moon_crescent_away_two,
    few = Res.string.moon_crescent_away_few,
    many = Res.string.moon_crescent_away_many,
    other = Res.string.moon_crescent_away_many,
)

private val Minutes = Plural(
    zero = Res.string.moon_minutes_many,
    one = Res.string.moon_minutes_one,
    two = Res.string.moon_minutes_two,
    few = Res.string.moon_minutes_few,
    many = Res.string.moon_minutes_many,
    other = Res.string.moon_minutes_many,
)

internal val ByMinutes = Plural(
    zero = Res.string.moon_by_minutes_many,
    one = Res.string.moon_by_minutes_one,
    two = Res.string.moon_by_minutes_two,
    few = Res.string.moon_by_minutes_few,
    many = Res.string.moon_by_minutes_many,
    other = Res.string.moon_by_minutes_many,
)

private val Hours = Plural(
    zero = Res.string.moon_hours_many,
    one = Res.string.moon_hours_one,
    two = Res.string.moon_hours_two,
    few = Res.string.moon_hours_few,
    many = Res.string.moon_hours_many,
    other = Res.string.moon_hours_many,
)

private const val FULL_TURN = 360
private const val TENTHS = 10
private const val PER_MILLE = 1000
private const val HUNDRED_KM = 100L
private const val MINUTES_IN_HOUR = 60
private val HALF_YEAR = 183.days

/** The city's name in the letters of the language, for a title. */
internal fun City.named(format: AppFormatter): String = format.place(name, latinName)

/** The same inside a line. */
internal fun City.namedWithin(format: AppFormatter): String = format.placeWithin(name, latinName)
