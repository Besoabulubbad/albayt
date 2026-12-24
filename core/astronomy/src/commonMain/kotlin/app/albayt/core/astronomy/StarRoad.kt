package app.albayt.core.astronomy

import app.albayt.core.model.NearStar
import app.albayt.core.model.Road
import app.albayt.core.model.RoadPosition
import app.albayt.core.model.RoadStar
import app.albayt.core.model.RoadStretch
import app.albayt.core.model.StarGroup
import app.albayt.core.model.StarOnRoad
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.constellation
import io.github.cosinekitty.astronomy.eclipticGeoMoon
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.equatorialToEcliptic
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.rotationEctEqj
import io.github.cosinekitty.astronomy.sunPosition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * «طريقه بين النجوم» (design v10, H9): the road the sun and the moon travel, cut into the thirteen star groups it
 * passes through by the sky's agreed borders, with nine bright stars near it.
 *
 * Everything is measured along the road as it lies on the day asked (the ecliptic of date), as seen from the earth's
 * centre; only the angle between the moon and a star is taken from the place, when one is given.
 */
internal object StarRoad {

    fun at(time: Time, observer: Observer?): Road {
        val stretches = stretches(time)
        val sun = sunPosition(time)
        val sunStretch = stretchAt(stretches, sun.elon)
        val moon = eclipticGeoMoon(time)
        val moonAmongStars = geoVector(Body.Moon, time, Aberration.None)
        return Road(
            stretches = stretches,
            stars = STARS.map { star ->
                equatorialToEcliptic(star.direction(time)).let { StarOnRoad(star.name, it.elon, it.elat) }
            },
            sun = RoadPosition(sun.elon, sun.elat, sunStretch, group = sunStretch),
            moon = RoadPosition(moon.lon, moon.lat, stretchAt(stretches, moon.lon), group = groupOf(moonAmongStars)),
            nearestStar = nearestStar(time, observer, moonAmongStars),
        )
    }

    /** The star nearest the moon, by the angle between them from [observer], or from the earth's centre. */
    private fun nearestStar(time: Time, observer: Observer?, fromCentre: Vector): NearStar {
        val moon = observer?.let { equator(Body.Moon, time, it, EquatorEpoch.J2000, Aberration.None).vec } ?: fromCentre
        return STARS.map { NearStar(it.name, moon.angleWith(it.direction(time))) }.minBy { it.separation }
    }

    /**
     * The thirteen stretches on the day of [time]: the road is walked in steps narrower than its shortest stretch,
     * and each change of group between two steps is then closed in on by halving.
     */
    private fun stretches(time: Time): List<RoadStretch> {
        val toStars = rotationEctEqj(time)
        fun groupOn(longitude: Double): StarGroup {
            val radians = longitude * RADIANS
            return checkNotNull(groupOf(toStars.rotate(Vector(cos(radians), sin(radians), 0.0, time))))
        }
        val borders = (0 until FULL_CIRCLE.toInt() step WALK_DEGREES).mapNotNull { start ->
            var before = start.toDouble()
            var after = before + WALK_DEGREES
            val leaving = groupOn(before)
            val entering = groupOn(after)
            if (leaving == entering) return@mapNotNull null
            repeat(HALVINGS) {
                val middle = (before + after) / 2
                if (groupOn(middle) == leaving) before = middle else after = middle
            }
            entering to (before + after) / 2 % FULL_CIRCLE
        }
        check(borders.size == StarGroup.entries.size) { "the road crosses ${borders.size} borders" }
        return borders.indices.map { i ->
            RoadStretch(borders[i].first, from = borders[i].second, to = borders[(i + 1) % borders.size].second)
        }.sortedBy { it.group }
    }

    /** The stretch of the road [longitude] is at; the one that passes 360° ends at a smaller number than it begins. */
    private fun stretchAt(stretches: List<RoadStretch>, longitude: Double): StarGroup = stretches.first {
        if (it.from <= it.to) longitude >= it.from && longitude < it.to else longitude >= it.from || longitude < it.to
    }.group

    /** The star group a direction among the stars lies in, or null when it is in none of the thirteen. */
    private fun groupOf(amongStars: Vector): StarGroup? =
        amongStars.toEquatorial().let { GROUPS[constellation(it.ra, it.dec).symbol] }

    /**
     * A star by its place in the Yale Bright Star Catalogue, 5th edition (Hoffleit and Warren, 1991): right ascension
     * and declination for the year 2000, and its yearly drift across the sky in seconds of arc.
     */
    private class Star(
        val name: RoadStar,
        private val rightAscension: Double,
        private val declination: Double,
        private val driftEast: Double,
        private val driftNorth: Double,
    ) {
        /** Where the star is among the stars of 2000 at [time], as a direction of length one. */
        fun direction(time: Time): Vector {
            val years = time.tt / DAYS_PER_YEAR
            val north = (declination + driftNorth * years / ARCSECONDS) * RADIANS
            val east = (rightAscension + driftEast * years / ARCSECONDS / cos(declination * RADIANS)) * RADIANS
            return Vector(cos(north) * cos(east), cos(north) * sin(east), sin(north), time)
        }
    }

    private fun hours(hours: Int, minutes: Int, seconds: Double) =
        (hours + minutes / SIXTY + seconds / (SIXTY * SIXTY)) * DEGREES_PER_HOUR

    private fun degrees(sign: Int, degrees: Int, minutes: Int, seconds: Int) =
        sign * (degrees + minutes / SIXTY + seconds / (SIXTY * SIXTY))

    private const val RADIANS = PI / 180.0
    private const val DEGREES_PER_HOUR = 15.0
    private const val SIXTY = 60.0
    private const val ARCSECONDS = 3600.0
    private const val DAYS_PER_YEAR = 365.25
    private const val WALK_DEGREES = 2 // the shortest stretch, the Scorpion's, is over 6°
    private const val HALVINGS = 24 // 2° halved 24 times: closer than a tenth of a second of arc

    private val GROUPS = mapOf(
        "Ari" to StarGroup.Aries,
        "Tau" to StarGroup.Taurus,
        "Gem" to StarGroup.Gemini,
        "Cnc" to StarGroup.Cancer,
        "Leo" to StarGroup.Leo,
        "Vir" to StarGroup.Virgo,
        "Lib" to StarGroup.Libra,
        "Sco" to StarGroup.Scorpius,
        "Oph" to StarGroup.Ophiuchus,
        "Sgr" to StarGroup.Sagittarius,
        "Cap" to StarGroup.Capricornus,
        "Aqr" to StarGroup.Aquarius,
        "Psc" to StarGroup.Pisces,
    )

    // HR 1165, 1457, 1791, 2421, 2891, 2990, 3982, 5056 and 6134, as the catalogue prints them.
    private val STARS = listOf(
        Star(RoadStar.Alcyone, hours(3, 47, 29.1), degrees(+1, 24, 6, 18), +0.019, -0.046),
        Star(RoadStar.Aldebaran, hours(4, 35, 55.2), degrees(+1, 16, 30, 33), +0.063, -0.190),
        Star(RoadStar.Elnath, hours(5, 26, 17.5), degrees(+1, 28, 36, 27), +0.022, -0.175),
        Star(RoadStar.Alhena, hours(6, 37, 42.7), degrees(+1, 16, 23, 57), +0.042, -0.042),
        Star(RoadStar.Castor, hours(7, 34, 36.0), degrees(+1, 31, 53, 18), -0.171, -0.098),
        Star(RoadStar.Pollux, hours(7, 45, 18.9), degrees(+1, 28, 1, 34), -0.628, -0.046),
        Star(RoadStar.Regulus, hours(10, 8, 22.3), degrees(+1, 11, 58, 2), -0.248, +0.006),
        Star(RoadStar.Spica, hours(13, 25, 11.6), degrees(-1, 11, 9, 41), -0.041, -0.028),
        Star(RoadStar.Antares, hours(16, 29, 24.4), degrees(-1, 26, 25, 55), -0.010, -0.020),
    )
}
