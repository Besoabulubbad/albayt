package app.albayt.feature.dhikr

import androidx.compose.runtime.Composable
import app.albayt.core.live.Repeat
import app.albayt.core.live.Weekday
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.Plural
import app.albayt.core.ui.pluralString
import app.albayt.feature.dhikr.resources.Res
import app.albayt.feature.dhikr.resources.live_april
import app.albayt.feature.dhikr.resources.live_august
import app.albayt.feature.dhikr.resources.live_date
import app.albayt.feature.dhikr.resources.live_day_hour
import app.albayt.feature.dhikr.resources.live_december
import app.albayt.feature.dhikr.resources.live_february
import app.albayt.feature.dhikr.resources.live_friday
import app.albayt.feature.dhikr.resources.live_hizb
import app.albayt.feature.dhikr.resources.live_in_hour
import app.albayt.feature.dhikr.resources.live_in_hours_few
import app.albayt.feature.dhikr.resources.live_in_hours_many
import app.albayt.feature.dhikr.resources.live_in_hours_two
import app.albayt.feature.dhikr.resources.live_in_minute
import app.albayt.feature.dhikr.resources.live_in_minutes_few
import app.albayt.feature.dhikr.resources.live_in_minutes_many
import app.albayt.feature.dhikr.resources.live_in_minutes_two
import app.albayt.feature.dhikr.resources.live_january
import app.albayt.feature.dhikr.resources.live_july
import app.albayt.feature.dhikr.resources.live_june
import app.albayt.feature.dhikr.resources.live_juz
import app.albayt.feature.dhikr.resources.live_listeners_many
import app.albayt.feature.dhikr.resources.live_listeners_one
import app.albayt.feature.dhikr.resources.live_listeners_two
import app.albayt.feature.dhikr.resources.live_listeners_zero
import app.albayt.feature.dhikr.resources.live_march
import app.albayt.feature.dhikr.resources.live_may
import app.albayt.feature.dhikr.resources.live_monday
import app.albayt.feature.dhikr.resources.live_no_hour
import app.albayt.feature.dhikr.resources.live_november
import app.albayt.feature.dhikr.resources.live_october
import app.albayt.feature.dhikr.resources.live_range
import app.albayt.feature.dhikr.resources.live_reciter
import app.albayt.feature.dhikr.resources.live_repeats_daily
import app.albayt.feature.dhikr.resources.live_repeats_on
import app.albayt.feature.dhikr.resources.live_saturday
import app.albayt.feature.dhikr.resources.live_september
import app.albayt.feature.dhikr.resources.live_soon
import app.albayt.feature.dhikr.resources.live_sunday
import app.albayt.feature.dhikr.resources.live_surah
import app.albayt.feature.dhikr.resources.live_thursday
import app.albayt.feature.dhikr.resources.live_today
import app.albayt.feature.dhikr.resources.live_tomorrow
import app.albayt.feature.dhikr.resources.live_tuesday
import app.albayt.feature.dhikr.resources.live_wednesday
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

// The lines of a live, as ذِكر and the page of every live write them. Every number goes through the app's
// formatter, a name stands apart from the words around it, and no line follows a person's gender: the role is named
// as a role, and the name comes after a colon as the person wrote it (the owner, 26 December 2026).

/** «القارئ: أنس», or null for a reciter who has chosen no name: the line then says nothing of who recites. */
@Composable
internal fun reciterLine(name: String?, format: AppFormatter): String? =
    name?.takeIf { it.isNotBlank() }?.let { stringResource(Res.string.live_reciter, format.isolate(it)) }

/** What was announced: «الحزب ٣», «سورة الكهف», «من البقرة ١٤٢ إلى البقرة ٢٠٢». Null where a surah has no name. */
@Composable
internal fun announcedLine(announced: Announced, format: AppFormatter): String? = when (announced) {
    is Announced.Hizb -> stringResource(Res.string.live_hizb, format.digits(announced.number))
    is Announced.Juz -> stringResource(Res.string.live_juz, format.digits(announced.number))
    is Announced.Surah -> announced.name?.let { stringResource(Res.string.live_surah, it) }
    is Announced.Range -> {
        val from = announced.fromSurah
        val to = announced.toSurah
        if (from == null || to == null) {
            null
        } else {
            stringResource(
                Res.string.live_range,
                format.reference(from, announced.fromAyah),
                format.reference(to, announced.toAyah),
            )
        }
    }
}

/**
 * When a live to come is, and who recites it, as one line of parts (W2b: «غدًا ٦:٠٠ ص ، بعد ٩ ساعات ، القارئ:
 * أنس»). [withAway] adds how far its hour is, which the card of the next live says and the rows do not. A live
 * whose hour is near says «يبدأ بعد قليل» in that place, on the card and in a row.
 */
@Composable
internal fun comingLine(
    live: LiveToCome,
    now: Instant,
    zone: TimeZone,
    format: AppFormatter,
    withAway: Boolean,
): String {
    val at = live.at?.let { liveWhen(it, now, zone) }
    val hour = whenLine(live, now, zone, format)
    val away = when {
        live.soon -> stringResource(Res.string.live_soon)
        withAway -> at?.away?.let { awayWords(it, format) }
        else -> null
    }
    return format.parts(listOfNotNull(hour, away, reciterLine(live.reciter, format)))
}

/** The day and the hour of a live to come, on the phone's own clock («غدًا ٦:٠٠ ص»); «لم يبدأ بعد» for one with no hour. */
@Composable
internal fun whenLine(live: LiveToCome, now: Instant, zone: TimeZone, format: AppFormatter): String {
    val at = live.at?.let { liveWhen(it, now, zone) } ?: return stringResource(Res.string.live_no_hour)
    return stringResource(Res.string.live_day_hour, dayWord(at.day, format), format.clock(at.hour, at.minute))
}

@Composable
internal fun dayWord(day: LiveDay, format: AppFormatter): String = when (day) {
    LiveDay.Today -> stringResource(Res.string.live_today)
    LiveDay.Tomorrow -> stringResource(Res.string.live_tomorrow)
    is LiveDay.Weekday -> stringResource(day.day.word())
    is LiveDay.Date -> stringResource(
        Res.string.live_date,
        stringResource(day.weekday.word()),
        format.digits(day.day),
        stringResource(MONTHS[day.month - 1]),
    )
}

@Composable
private fun awayWords(away: LiveAway, format: AppFormatter): String = when (away) {
    is LiveAway.Minutes -> pluralString(IN_MINUTES, away.count, format.digits(away.count))
    is LiveAway.Hours -> pluralString(IN_HOURS, away.count, format.digits(away.count))
}

/** «يتكرر: كل يوم», «يتكرر: الاثنين ، الخميس»; null for a live that is once. The days are in the week's own order. */
@Composable
internal fun repeatLine(repeat: Repeat, format: AppFormatter): String? = when (repeat) {
    Repeat.Once -> null
    Repeat.Daily -> stringResource(Res.string.live_repeats_daily)
    is Repeat.OnDays -> {
        val days = WEEK.filter { it in repeat.days }.map { stringResource(it.word()) }
        if (days.isEmpty()) null else stringResource(Res.string.live_repeats_on, format.parts(days))
    }
}

/** How many listen, as a screen reader hears the card's number («١٬٤٢٠ يستمعون»). */
@Composable
internal fun listenersSaid(count: Int, format: AppFormatter): String =
    pluralString(LISTENERS, count, format.number(count))

private fun DayOfWeek.word(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.live_monday
    DayOfWeek.TUESDAY -> Res.string.live_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.live_wednesday
    DayOfWeek.THURSDAY -> Res.string.live_thursday
    DayOfWeek.FRIDAY -> Res.string.live_friday
    DayOfWeek.SATURDAY -> Res.string.live_saturday
    DayOfWeek.SUNDAY -> Res.string.live_sunday
}

internal fun Weekday.word(): StringResource = when (this) {
    Weekday.Monday -> Res.string.live_monday
    Weekday.Tuesday -> Res.string.live_tuesday
    Weekday.Wednesday -> Res.string.live_wednesday
    Weekday.Thursday -> Res.string.live_thursday
    Weekday.Friday -> Res.string.live_friday
    Weekday.Saturday -> Res.string.live_saturday
    Weekday.Sunday -> Res.string.live_sunday
}

/** The week as an Arabic calendar writes it, from Saturday: the order a line names a live's days in. */
private val WEEK = listOf(
    Weekday.Saturday,
    Weekday.Sunday,
    Weekday.Monday,
    Weekday.Tuesday,
    Weekday.Wednesday,
    Weekday.Thursday,
    Weekday.Friday,
)

private val MONTHS = listOf(
    Res.string.live_january,
    Res.string.live_february,
    Res.string.live_march,
    Res.string.live_april,
    Res.string.live_may,
    Res.string.live_june,
    Res.string.live_july,
    Res.string.live_august,
    Res.string.live_september,
    Res.string.live_october,
    Res.string.live_november,
    Res.string.live_december,
)

private val IN_MINUTES = Plural(
    zero = Res.string.live_in_minute,
    one = Res.string.live_in_minute,
    two = Res.string.live_in_minutes_two,
    few = Res.string.live_in_minutes_few,
    many = Res.string.live_in_minutes_many,
    other = Res.string.live_in_minutes_many,
)

private val IN_HOURS = Plural(
    zero = Res.string.live_in_hour,
    one = Res.string.live_in_hour,
    two = Res.string.live_in_hours_two,
    few = Res.string.live_in_hours_few,
    many = Res.string.live_in_hours_many,
    other = Res.string.live_in_hours_many,
)

private val LISTENERS = Plural(
    zero = Res.string.live_listeners_zero,
    one = Res.string.live_listeners_one,
    two = Res.string.live_listeners_two,
    few = Res.string.live_listeners_many,
    many = Res.string.live_listeners_many,
    other = Res.string.live_listeners_many,
)
