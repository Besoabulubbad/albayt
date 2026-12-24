package app.albayt.core.astronomy

import app.albayt.core.model.HijriMonth
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The name a month of the moon goes by (owner, 24 December 2026): the twelve names in their order, tied to the
 * twelve months of the common calendar, محرم to January and ذو الحجة to December. A month of the moon takes the name
 * of the calendar month its middle falls in, which is the one most of its nights are in, whichever way the month is
 * counted.
 *
 * This is not the Islamic calendar: there a month is the one that follows its conjunction, and moves about eleven
 * days earlier each year. A year has twelve or thirteen months of the moon, so by this naming two months in a row
 * now and then carry one name, or a short month of the calendar is passed over.
 */
internal object MonthNames {

    /** The name of the month whose night 1 begins at the sunset [first]. */
    fun of(observer: Observer, first: Time): HijriMonth {
        // The middle of the month, by the place's own sun time, which needs no time zone.
        val middle = first.ut + HALF_MONTH + observer.longitude / FULL_TURN
        return HijriMonth.byOrder(Time(middle).toInstant().toLocalDateTime(TimeZone.UTC).month.ordinal + 1)
    }

    /** Half the mean time from one new moon to the next, in days. */
    private const val HALF_MONTH = 29.530588861 / 2

    /** A whole turn of the earth, in degrees of longitude: a day of sun time. */
    private const val FULL_TURN = 360.0
}
