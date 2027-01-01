package app.albayt.core.astronomy

import app.albayt.core.model.MoonStand
import app.albayt.core.model.Place
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Vector
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.geoVector
import io.github.cosinekitty.astronomy.rotationAxis
import io.github.cosinekitty.astronomy.rotationHorEqj
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * What someone who faces the moon sees: the moon in the middle, [up] towards the zenith and [right] to their right
 * hand. Everything is a direction among the stars of the year 2000. With no observer the sky's north is up, seen from
 * the earth's centre.
 */
internal class MoonView(private val observer: Observer?, private val time: Time) {
    private val moon = seen(Body.Moon)
    private val middle = moon / moon.length()
    private val right: Vector
    private val up: Vector

    init {
        val above = observer?.let { rotationHorEqj(time, it).rotate(Vector(0.0, 0.0, 1.0, time)) }
            ?: Vector(0.0, 0.0, 1.0, time)
        val across = middle.cross(above)
        right = across / across.length()
        up = right.cross(middle)
    }

    /** Where the moon's north points, and where its light comes from. */
    fun stand(): MoonStand = MoonStand(
        north = clockwise(rotationAxis(Body.Moon, time).north),
        light = clockwise(seen(Body.Sun) - moon),
    )

    /** Where [body] is among the stars, from the observer. */
    fun seen(
        body: Body,
    ): Vector = observer?.let { equator(body, time, it, EquatorEpoch.J2000, Aberration.Corrected).vec }
        ?: geoVector(body, time, Aberration.Corrected)

    /**
     * How far a direction of length one is from the moon's middle, in degrees to the right and upwards, its true
     * angle from the moon kept; null beyond [reach] degrees.
     */
    fun place(direction: Vector, reach: Double): Pair<Double, Double>? {
        val along = direction.dot(middle)
        if (along < cos(reach * RADIANS)) return null
        val angle = acos(along.coerceAtMost(1.0)) / RADIANS
        val turn = clockwise(direction) * RADIANS
        return angle * sin(turn) to angle * cos(turn)
    }

    private fun clockwise(towards: Vector): Double =
        (atan2(towards.dot(right), towards.dot(up)) / RADIANS + FULL_CIRCLE) % FULL_CIRCLE

    companion object {
        const val RADIANS = PI / HALF_CIRCLE

        /** The moon from [place] at [time]; while it is down there, as it will stand when it next rises. */
        fun from(place: Place?, time: Time): MoonView {
            val observer = place?.observer() ?: return MoonView(null, time)
            val seen = if (isUp(
                    Body.Moon,
                    observer,
                    time,
                )
            ) {
                time
            } else {
                eventAfter(Body.Moon, observer, Direction.Rise, time)
            }
            return MoonView(observer, seen ?: time)
        }
    }
}

private fun Vector.cross(other: Vector) =
    Vector(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x, t)

private fun Vector.dot(other: Vector) = x * other.x + y * other.y + z * other.z
