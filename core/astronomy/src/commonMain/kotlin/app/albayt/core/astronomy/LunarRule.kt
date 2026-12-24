package app.albayt.core.astronomy

import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.searchMoonPhase
import io.github.cosinekitty.astronomy.searchRiseSet

/**
 * The steps of the lunar-night rule (ADR 0046, «من الهلال»): a night begins at sunset, and night 1 is the first evening
 * after the conjunction on which the moon sets after the sun at the place.
 */
internal object LunarRule {

    /** The rule can't be applied here: no sunset (or no conjunction found) where one is needed. */
    class NoSunset : Exception()

    fun sunsetAfter(observer: Observer, time: Time): Time =
        searchRiseSet(Body.Sun, observer, Direction.Set, time.addDays(MINUTE), REACH_DAYS) ?: throw NoSunset()

    fun sunsetBefore(observer: Observer, time: Time): Time =
        searchRiseSet(Body.Sun, observer, Direction.Set, time.addDays(-MINUTE), -REACH_DAYS) ?: throw NoSunset()

    /** The last sunset at or before [time]: the one the night [time] falls in began at. */
    fun sunsetAtOrBefore(observer: Observer, time: Time): Time =
        searchRiseSet(Body.Sun, observer, Direction.Set, time, -REACH_DAYS) ?: throw NoSunset()

    /** The first sunset at or after [time]. */
    fun sunsetAtOrAfter(observer: Observer, time: Time): Time =
        searchRiseSet(Body.Sun, observer, Direction.Set, time, REACH_DAYS) ?: throw NoSunset()

    /** The first sunset after [conjunction] whose evening sees the moon set after the sun. */
    fun firstNight(observer: Observer, conjunction: Time): Time {
        var sunset = searchRiseSet(Body.Sun, observer, Direction.Set, conjunction, REACH_DAYS) ?: throw NoSunset()
        var tried = 1
        while (!moonSetsAfter(observer, sunset)) {
            if (tried++ == EVENINGS_TO_TRY) throw NoSunset()
            sunset = sunsetAfter(observer, sunset)
        }
        return sunset
    }

    /** The moonset of an evening: the one within six hours of its [sunset], before or after it. */
    fun moonsetNear(observer: Observer, sunset: Time): Time? =
        searchRiseSet(Body.Moon, observer, Direction.Set, sunset.addDays(-QUARTER_DAY), HALF_DAY)

    fun previousNewMoon(before: Time): Time = previousPhase(0.0, before)

    /** The last time at or before [before] the moon's elongation from the sun was [angle] (0 new, 180 full). */
    fun previousPhase(angle: Double, before: Time): Time {
        var found = searchMoonPhase(angle, before.addDays(-SYNODIC_SEARCH), SYNODIC_SEARCH) ?: throw NoSunset()
        var next = searchMoonPhase(angle, found.addDays(1.0), SYNODIC_SEARCH)
        while (next != null && next.ut <= before.ut) {
            found = next
            next = searchMoonPhase(angle, found.addDays(1.0), SYNODIC_SEARCH)
        }
        return found
    }

    /** The first time after [after] the moon's elongation from the sun reaches [angle] (0 new, 180 full). */
    fun nextPhase(angle: Double, after: Time): Time =
        searchMoonPhase(angle, after, SYNODIC_SEARCH) ?: throw NoSunset()

    private fun moonSetsAfter(observer: Observer, sunset: Time): Boolean {
        val moonset = moonsetNear(observer, sunset)
        return moonset != null && moonset.ut > sunset.ut
    }

    private const val MINUTE = 1.0 / 1440
    private const val QUARTER_DAY = 0.25
    private const val HALF_DAY = 0.5
    private const val EVENINGS_TO_TRY = 4
    private const val SYNODIC_SEARCH = 35.0
}
