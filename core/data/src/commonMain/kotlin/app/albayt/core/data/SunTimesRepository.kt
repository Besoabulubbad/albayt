package app.albayt.core.data

import app.albayt.core.astronomy.Sky
import app.albayt.core.model.Place
import app.albayt.core.model.SunDay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * The sun over one day at a place: its rise and set and the three twilights, computed on the device. What the daily
 * reading's recommended times are read from (ADR 0062).
 */
fun interface SunTimesRepository {
    /** The sun over the local day [date] of [zone] at [place]. */
    fun sunDay(place: Place, date: LocalDate, zone: TimeZone): SunDay
}

internal class EngineSunTimes(private val sky: Sky) : SunTimesRepository {
    override fun sunDay(place: Place, date: LocalDate, zone: TimeZone): SunDay = sky.sunDay(place, date, zone)
}
