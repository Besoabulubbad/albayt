package app.albayt.core.ui

import androidx.compose.runtime.Composable
import app.albayt.core.localization.AppFormatter
import app.albayt.core.ui.resources.Res
import app.albayt.core.ui.resources.day_april
import app.albayt.core.ui.resources.day_august
import app.albayt.core.ui.resources.day_date
import app.albayt.core.ui.resources.day_date_year
import app.albayt.core.ui.resources.day_december
import app.albayt.core.ui.resources.day_february
import app.albayt.core.ui.resources.day_january
import app.albayt.core.ui.resources.day_july
import app.albayt.core.ui.resources.day_june
import app.albayt.core.ui.resources.day_march
import app.albayt.core.ui.resources.day_may
import app.albayt.core.ui.resources.day_november
import app.albayt.core.ui.resources.day_october
import app.albayt.core.ui.resources.day_september
import app.albayt.core.ui.resources.day_today
import app.albayt.core.ui.resources.day_weekday_friday
import app.albayt.core.ui.resources.day_weekday_monday
import app.albayt.core.ui.resources.day_weekday_saturday
import app.albayt.core.ui.resources.day_weekday_sunday
import app.albayt.core.ui.resources.day_weekday_thursday
import app.albayt.core.ui.resources.day_weekday_tuesday
import app.albayt.core.ui.resources.day_weekday_wednesday
import app.albayt.core.ui.resources.day_yesterday
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The day something was kept, as the shelf and a study say it (design v10 Q1c and Q9: «اليوم», «أمس», «الجمعة»). The
 * board draws no older day; it is written as the Moon pages write a day (docs/design-requests.md, "Decided, not
 * asked").
 */
sealed interface KeptDay {
    data object Today : KeptDay
    data object Yesterday : KeptDay

    /** Two to six days ago: the weekday alone names it, since the same weekday a week ago is no longer one of these. */
    data class Weekday(val day: DayOfWeek) : KeptDay

    /** A week ago or more: the day and its month («٢٣ ديسمبر»), [withYear] once that is more than half a year ago. */
    data class Date(val date: LocalDate, val withYear: Boolean) : KeptDay

    companion object {
        /**
         * The day of [at] as it is said at [now], both read on the clock of [zone]. A moment after [now] (the phone's
         * clock was set back) is today.
         */
        fun of(at: Instant, now: Instant, zone: TimeZone): KeptDay {
            val day = at.toLocalDateTime(zone).date
            val ago = day.daysUntil(now.toLocalDateTime(zone).date)
            return when {
                ago <= 0 -> Today
                ago == 1 -> Yesterday
                ago < WEEK -> Weekday(day.dayOfWeek)
                else -> Date(day, withYear = ago > HALF_YEAR)
            }
        }

        private const val WEEK = 7
        private const val HALF_YEAR = 183
    }
}

/** [day] in words: «اليوم», «أمس», «الجمعة», «٢٣ ديسمبر», «٢٣ ديسمبر ٢٠٢٥». */
@Composable
fun keptDay(day: KeptDay, format: AppFormatter): String = when (day) {
    KeptDay.Today -> stringResource(Res.string.day_today)
    KeptDay.Yesterday -> stringResource(Res.string.day_yesterday)
    is KeptDay.Weekday -> stringResource(Weekdays[day.day.isoDayNumber - 1])
    is KeptDay.Date -> {
        val month = stringResource(Months[day.date.month.ordinal])
        if (day.withYear) {
            stringResource(Res.string.day_date_year, format.digits(day.date.day), month, format.digits(day.date.year))
        } else {
            stringResource(Res.string.day_date, format.digits(day.date.day), month)
        }
    }
}

/** From Monday, as `isoDayNumber` counts. */
private val Weekdays = listOf(
    Res.string.day_weekday_monday,
    Res.string.day_weekday_tuesday,
    Res.string.day_weekday_wednesday,
    Res.string.day_weekday_thursday,
    Res.string.day_weekday_friday,
    Res.string.day_weekday_saturday,
    Res.string.day_weekday_sunday,
)

private val Months = listOf(
    Res.string.day_january,
    Res.string.day_february,
    Res.string.day_march,
    Res.string.day_april,
    Res.string.day_may,
    Res.string.day_june,
    Res.string.day_july,
    Res.string.day_august,
    Res.string.day_september,
    Res.string.day_october,
    Res.string.day_november,
    Res.string.day_december,
)
