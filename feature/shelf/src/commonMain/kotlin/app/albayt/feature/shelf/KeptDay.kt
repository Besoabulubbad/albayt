package app.albayt.feature.shelf

import androidx.compose.runtime.Composable
import app.albayt.core.localization.AppFormatter
import app.albayt.feature.shelf.resources.Res
import app.albayt.feature.shelf.resources.shelf_april
import app.albayt.feature.shelf.resources.shelf_august
import app.albayt.feature.shelf.resources.shelf_date
import app.albayt.feature.shelf.resources.shelf_date_year
import app.albayt.feature.shelf.resources.shelf_december
import app.albayt.feature.shelf.resources.shelf_february
import app.albayt.feature.shelf.resources.shelf_january
import app.albayt.feature.shelf.resources.shelf_july
import app.albayt.feature.shelf.resources.shelf_june
import app.albayt.feature.shelf.resources.shelf_march
import app.albayt.feature.shelf.resources.shelf_may
import app.albayt.feature.shelf.resources.shelf_november
import app.albayt.feature.shelf.resources.shelf_october
import app.albayt.feature.shelf.resources.shelf_september
import app.albayt.feature.shelf.resources.shelf_today
import app.albayt.feature.shelf.resources.shelf_weekday_friday
import app.albayt.feature.shelf.resources.shelf_weekday_monday
import app.albayt.feature.shelf.resources.shelf_weekday_saturday
import app.albayt.feature.shelf.resources.shelf_weekday_sunday
import app.albayt.feature.shelf.resources.shelf_weekday_thursday
import app.albayt.feature.shelf.resources.shelf_weekday_tuesday
import app.albayt.feature.shelf.resources.shelf_weekday_wednesday
import app.albayt.feature.shelf.resources.shelf_yesterday
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The day something was kept, as the shelf says it (design v10 Q1c and Q9: «اليوم», «أمس», «الجمعة»). The board
 * draws no older day; it is written as the Moon pages write a day (docs/design-requests.md, "Decided, not asked").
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
internal fun keptDay(day: KeptDay, format: AppFormatter): String = when (day) {
    KeptDay.Today -> stringResource(Res.string.shelf_today)
    KeptDay.Yesterday -> stringResource(Res.string.shelf_yesterday)
    is KeptDay.Weekday -> stringResource(Weekdays[day.day.isoDayNumber - 1])
    is KeptDay.Date -> {
        val month = stringResource(Months[day.date.month.ordinal])
        if (day.withYear) {
            stringResource(Res.string.shelf_date_year, format.digits(day.date.day), month, format.digits(day.date.year))
        } else {
            stringResource(Res.string.shelf_date, format.digits(day.date.day), month)
        }
    }
}

/** From Monday, as `isoDayNumber` counts. */
private val Weekdays = listOf(
    Res.string.shelf_weekday_monday,
    Res.string.shelf_weekday_tuesday,
    Res.string.shelf_weekday_wednesday,
    Res.string.shelf_weekday_thursday,
    Res.string.shelf_weekday_friday,
    Res.string.shelf_weekday_saturday,
    Res.string.shelf_weekday_sunday,
)

private val Months = listOf(
    Res.string.shelf_january,
    Res.string.shelf_february,
    Res.string.shelf_march,
    Res.string.shelf_april,
    Res.string.shelf_may,
    Res.string.shelf_june,
    Res.string.shelf_july,
    Res.string.shelf_august,
    Res.string.shelf_september,
    Res.string.shelf_october,
    Res.string.shelf_november,
    Res.string.shelf_december,
)
