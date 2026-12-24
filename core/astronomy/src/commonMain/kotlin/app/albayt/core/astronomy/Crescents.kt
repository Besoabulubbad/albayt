package app.albayt.core.astronomy

import app.albayt.core.model.CrescentEvening
import app.albayt.core.model.NextCrescent
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Topocentric
import io.github.cosinekitty.astronomy.illumination
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** The western horizon on the evenings around a first night (design v10, H6). */
internal object Crescents {

    /**
     * The first night after [conjunction] with the evening before it and the evening after.
     * Throws [LunarRule.NoSunset] where the rule cannot apply.
     */
    fun around(observer: Observer, conjunction: Time): NextCrescent {
        val first = LunarRule.firstNight(observer, conjunction)
        return NextCrescent(
            conjunction = conjunction.toInstant(),
            before = evening(observer, LunarRule.sunsetBefore(observer, first), conjunction),
            first = evening(observer, first, conjunction),
            after = evening(observer, LunarRule.sunsetAfter(observer, first), conjunction),
            // The month this crescent begins, named as the app names months: by its order in the year.
            named = MonthNames.of(observer, first),
        )
    }

    fun evening(observer: Observer, sunset: Time, conjunction: Time): CrescentEvening {
        val sun = horizontal(Body.Sun, observer, sunset)
        val moon = horizontal(Body.Moon, observer, sunset)
        val moonset = LunarRule.moonsetNear(observer, sunset)
        return CrescentEvening(
            sunset = horizonEvent(Body.Sun, observer, sunset),
            moonset = moonset?.let { horizonEvent(Body.Moon, observer, it) },
            lagMinutes = moonset?.minutesAfter(sunset),
            altitude = moon.altitude,
            azimuthFromSunset = signedAngle(moon.azimuth - sun.azimuth),
            litFraction = illumination(Body.Moon, sunset).phaseFraction,
            ageHours = (sunset.ut - conjunction.ut) * HOURS_IN_DAY,
            tilt = tilt(
                moon = horizontal(Body.Moon, observer, sunset, Refraction.None),
                sun = horizontal(Body.Sun, observer, sunset, Refraction.None),
            ),
        )
    }

    /**
     * The way the moon's lit edge faces: the direction from the moon to the sun across the sky, measured at the moon
     * from straight up, clockwise as the person sees it. The same formula as a ship's first bearing to a far port,
     * with the point overhead as the pole; taken without refraction, which lifts both bodies but does not turn the
     * moon.
     */
    private fun tilt(moon: Topocentric, sun: Topocentric): Double {
        val across = (sun.azimuth - moon.azimuth) * RADIANS
        val moonHeight = moon.altitude * RADIANS
        val sunHeight = sun.altitude * RADIANS
        val sideways = sin(across) * cos(sunHeight)
        val upward = cos(moonHeight) * sin(sunHeight) - sin(moonHeight) * cos(sunHeight) * cos(across)
        return (atan2(sideways, upward) / RADIANS + FULL_CIRCLE) % FULL_CIRCLE
    }

    private const val RADIANS = PI / 180.0
}
