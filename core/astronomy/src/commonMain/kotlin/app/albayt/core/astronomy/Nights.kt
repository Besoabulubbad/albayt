package app.albayt.core.astronomy

import app.albayt.core.model.LunarNight
import app.albayt.core.model.NightMoon
import app.albayt.core.model.NightRise
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.searchRiseSet

/** The moon night by night: what is seen of it in each night's dark hours, and how its rise slips (H5, H8). */
internal object Nights {

    /**
     * The moon in the dark hours of the night that begins at [sunset]: the passage that is up longest between that
     * sunset and the sunrise after it, with its own rise and set, which may fall outside the dark. Where the sun does
     * not rise within a day the dark is taken to last the day.
     */
    fun moon(observer: Observer, sunset: Time): NightMoon {
        val sunrise = searchRiseSet(Body.Sun, observer, Direction.Rise, sunset.addDays(JUST_AFTER), 1.0)
            ?: sunset.addDays(1.0)
        val seen = Paths.upSpans(Body.Moon, observer, sunset, sunrise)
            .maxByOrNull { it.until.toEpochMilliseconds() - it.from.toEpochMilliseconds() }
            ?: return NightMoon(sunset.toInstant(), sunrise.toInstant(), rise = null, set = null, seen = false)
        // A passage cut by the dark's edges has its rise before the sunset or its set after the sunrise.
        val rise = seen.rise ?: eventBefore(Body.Moon, observer, Direction.Rise, sunset)
            ?.let { horizonEvent(Body.Moon, observer, it) }
        val set = seen.set ?: eventAfter(Body.Moon, observer, Direction.Set, sunrise)
            ?.let { horizonEvent(Body.Moon, observer, it) }
        return NightMoon(sunset.toInstant(), sunrise.toInstant(), rise, set, seen = true)
    }

    /** [night]'s moonrise, its delay on the moonrise before it, and its distance from the night's sunset. */
    fun rise(observer: Observer, night: LunarNight): NightRise {
        val sunset = night.began.toTime()
        val rise = moon(observer, sunset).rise ?: return NightRise(night, null, null, null)
        val time = rise.time.toTime()
        val before = eventBefore(Body.Moon, observer, Direction.Rise, time.addDays(-JUST_AFTER))
        return NightRise(
            night = night,
            rise = rise,
            delayMinutes = before?.let { time.minutesAfter(it) - MINUTES_IN_DAY },
            afterSunsetMinutes = time.minutesAfter(sunset),
        )
    }

    /** The sunsets of the [before] nights before the night that begins at [sunset], that night's, and [after] more. */
    fun sunsetsAround(observer: Observer, sunset: Time, before: Int, after: Int): List<Time> {
        val earlier = generateSequence(sunset) { LunarRule.sunsetBefore(observer, it) }.drop(1).take(before).toList()
        val later = generateSequence(sunset) { LunarRule.sunsetAfter(observer, it) }.drop(1).take(after).toList()
        return earlier.reversed() + sunset + later
    }
}
