package app.albayt.core.astronomy

import app.albayt.core.model.LunarMonth
import app.albayt.core.model.LunarNight
import app.albayt.core.model.MonthCount
import app.albayt.core.model.MonthNight
import app.albayt.core.model.MoonState
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.illumination
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToInt

/** Says which way of counting the month the person chose; the app's own until they choose the other. */
fun interface MonthCountSource {
    fun current(): MonthCount
}

/**
 * The month counted from the full moon (owner, 24 December 2026): night 1 begins at the first sunset after the
 * moment the moon is fullest, so the moon is already waning through all of night 1, and the fullest moon is in the
 * month's last night. Such a month runs from one full moon to the next, and has 29 or 30 nights wherever the sun
 * sets every day.
 *
 * "Fullest" is the moment the lit part of the moon's face is greatest. It is within about half an hour of the
 * moment the moon is opposite the sun along the sun's road, which is what calendars print as the full moon; the two
 * are not the same moment because the moon is seldom exactly on that road.
 *
 * The month is named by the month of the common calendar most of its nights fall in (owner, the same day: "the
 * real month name, not the Hijri calendar that keeps changing each year"). A year has twelve or thirteen such
 * months, so now and then two months in a row carry one name, or a short month of the calendar is passed over.
 */
internal object FullMoonCount {

    /** The moment the lit part is greatest, near the [opposition] it belongs to. */
    fun fullest(opposition: Time): Time {
        var low = opposition.ut - SEARCH_DAYS
        var high = opposition.ut + SEARCH_DAYS
        repeat(STEPS) {
            val third = (high - low) / THIRDS
            if (lit(low + third) < lit(high - third)) low += third else high -= third
        }
        return Time((low + high) / 2)
    }

    private fun lit(ut: Double): Double = illumination(Body.Moon, Time(ut)).phaseFraction

    /** «الليلة n» at [time] by this count. */
    fun night(observer: Observer, time: Time): LunarNight {
        val began = LunarRule.sunsetAtOrBefore(observer, time)
        // The last moment of fullness at or before this night's sunset. An opposition just after the sunset may
        // belong to a fullness just before it, so the search starts a little later than the sunset.
        var full = fullest(LunarRule.previousPhase(FULL, began.addDays(SEARCH_DAYS)))
        if (full.ut > began.ut) full = fullest(LunarRule.previousPhase(FULL, full.addDays(-1.0)))
        val first = LunarRule.sunsetAtOrAfter(observer, full)
        // Sunsets a day apart drift by minutes, never by half a day: the whole days between two say how many.
        val number = (began.ut - first.ut).roundToInt() + 1
        // The same sunset found from either side differs by a hair: night 1 begins exactly where the month does.
        val sunset = if (number == 1) first else began
        return LunarNight(
            number = number,
            began = sunset.toInstant(),
            monthBegan = first.toInstant(),
            conjunction = LunarRule.previousNewMoon(full).toInstant(),
            commonMonth = mostlyIn(observer, first, endOf(observer, first)),
        )
    }

    /** Every night of the month [night] is in, from the night after one full moon to the night of the next. */
    fun month(observer: Observer, night: LunarNight, moon: (Time) -> MoonState): LunarMonth {
        val first = night.monthBegan.toTime()
        val nextFull = nextFullest(first)
        val ends = LunarRule.sunsetAtOrAfter(observer, nextFull)
        val nights = mutableListOf<MonthNight>()
        var began = first
        while (began.ut < ends.ut - MINUTE) {
            val state = moon(began)
            nights += MonthNight(nights.size + 1, began.toInstant(), state.litFraction, state.phase, state.phaseAngle)
            began = LunarRule.sunsetAfter(observer, began)
        }
        // The dark moon, the crescent and the first quarter fall in the middle of such a month.
        val newMoon = LunarRule.nextPhase(NEW, first)
        val crescent = runCatching { LunarRule.firstNight(observer, newMoon) }.getOrNull()
        return LunarMonth(
            conjunction = night.conjunction,
            nextConjunction = newMoon.toInstant(),
            nights = nights,
            ends = ends.toInstant(),
            firstQuarter = LunarRule.nextPhase(FIRST_QUARTER, newMoon).toInstant(),
            fullMoon = nextFull.toInstant(),
            lastQuarter = LunarRule.nextPhase(LAST_QUARTER, first.addDays(-1.0)).toInstant(),
            crescent = crescent?.toInstant(),
            commonMonth = mostlyIn(observer, first, ends),
        )
    }

    /** The moment the moon is next fullest after the month that began at [first] did. */
    private fun nextFullest(first: Time): Time = fullest(LunarRule.nextPhase(FULL, first.addDays(1.0)))

    /** The sunset that ends the month that began at [first]: the first one after its full moon. */
    private fun endOf(observer: Observer, first: Time): Time = LunarRule.sunsetAtOrAfter(observer, nextFullest(first))

    /**
     * The month of the common calendar (1 to 12) most of a month's nights fall in: the one its middle falls in, by
     * the place's own sun time, which needs no time zone.
     */
    private fun mostlyIn(observer: Observer, first: Time, ends: Time): Int {
        val middle = (first.ut + ends.ut) / 2 + observer.longitude / FULL_TURN
        return Time(middle).toInstant().toLocalDateTime(TimeZone.UTC).month.ordinal + 1
    }

    private const val NEW = 0.0
    private const val FIRST_QUARTER = 90.0
    private const val FULL = 180.0
    private const val LAST_QUARTER = 270.0
    private const val MINUTE = 1.0 / 1440

    /** A whole turn of the earth, in degrees of longitude: a day of sun time. */
    private const val FULL_TURN = 360.0

    /** Two hours on either side of the opposition, in days: four times the most the two moments are apart. */
    private const val SEARCH_DAYS = 2.0 / 24

    private const val THIRDS = 3

    /** Enough thirds to bring four hours down to under a second. */
    private const val STEPS = 40
}
