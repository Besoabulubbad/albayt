package app.albayt.core.astronomy

import app.albayt.core.model.Culmination
import app.albayt.core.model.SkyPath
import app.albayt.core.model.SkyPosition
import app.albayt.core.model.UpSpan
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.searchHourAngle
import io.github.cosinekitty.astronomy.searchRiseSet
import io.github.cosinekitty.astronomy.seasons
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** The paths of the sun and the moon across the sky, and the hours each is up (design v10, H4 and H8). */
internal object Paths {

    /** The passage [body] is on at [time], or the next one if it is down: see [SkyPath]. */
    fun path(body: Body, observer: Observer, time: Time, stepMinutes: Int): SkyPath {
        val up = isUp(body, observer, time)
        val rise = if (up) {
            eventBefore(body, observer, Direction.Rise, time)
        } else {
            eventAfter(body, observer, Direction.Rise, time) ?: return NOTHING
        }
        // From just after the rise: asked at the rise itself, a sun that only grazes the horizon "sets" at once.
        val set = eventAfter(body, observer, Direction.Set, if (up) time else checkNotNull(rise).addDays(JUST_AFTER))
        val start = rise ?: time
        // With no set in reach the path runs on for a day: past the moment asked if the body is up, else past its rise.
        val end = set ?: (if (up) time else start).addDays(1.0)
        val step = stepMinutes / MINUTES_IN_DAY
        val times = generateSequence(start) { it.addDays(step) }.takeWhile { it.ut < end.ut }.toList() + end
        val highest = searchHourAngle(body, observer, 0.0, start).takeIf { it.time.ut < end.ut }
        return SkyPath(
            rise = rise?.let { horizonEvent(body, observer, it) },
            set = set?.let { horizonEvent(body, observer, it) },
            highest = highest?.let { Culmination(it.time.toInstant(), it.hor.altitude) },
            riseAngle = rise?.let { riseAngle(body, observer, it) },
            points = times.map { t ->
                horizontal(body, observer, t).let { SkyPosition(t.toInstant(), it.azimuth, it.altitude) }
            },
        )
    }

    /**
     * The sun's path on the day of the summer solstice nearest [time], in the place's own half of the earth: June in
     * the north, December in the south.
     */
    fun summerSunPath(observer: Observer, time: Time, stepMinutes: Int): SkyPath {
        val year = time.toInstant().toLocalDateTime(TimeZone.UTC).year
        val solstice = (year - 1..year + 1)
            .map { seasons(it).run { if (observer.latitude >= 0) juneSolstice else decemberSolstice } }
            .minBy { abs(it.ut - time.ut) }
        // The sun is highest at local noon; half a day before it is night, or the sun is at its lowest.
        val noon = searchHourAngle(Body.Sun, observer, 0.0, solstice.addDays(-HALF_DAY))
        return path(Body.Sun, observer, noon.time, stepMinutes)
    }

    /** The stretches of [from]..[until] through which [body] is above the horizon, in time order: see [UpSpan]. */
    fun upSpans(body: Body, observer: Observer, from: Time, until: Time): List<UpSpan> {
        val spans = mutableListOf<UpSpan>()
        var rise: Time? = null
        var cursor = from
        var up = isUp(body, observer, from)
        while (cursor.ut < until.ut) {
            val next = searchRiseSet(
                body,
                observer,
                if (up) Direction.Set else Direction.Rise,
                cursor.addDays(JUST_AFTER),
                until.ut - cursor.ut,
            )?.takeIf { it.ut < until.ut }
            if (up) {
                spans += UpSpan(
                    from = (rise ?: from).toInstant(),
                    until = (next ?: until).toInstant(),
                    rise = rise?.let { horizonEvent(body, observer, it) },
                    set = next?.let { horizonEvent(body, observer, it) },
                )
            }
            rise = if (up) null else next
            up = !up
            cursor = next ?: until
        }
        return spans
    }

    /**
     * The angle between the path and the horizon at rise, from the climb over the first two minutes of the true path
     * (no refraction, which bends the view near the horizon but not the path).
     */
    private fun riseAngle(body: Body, observer: Observer, rise: Time): Double {
        val a = horizontal(body, observer, rise, Refraction.None)
        val b = horizontal(body, observer, rise.addDays(2 / MINUTES_IN_DAY), Refraction.None)
        return atan2(b.altitude - a.altitude, abs(signedAngle(b.azimuth - a.azimuth))) * DEGREES_PER_RADIAN
    }

    private val NOTHING = SkyPath(null, null, null, null, emptyList())
    private const val HALF_DAY = 0.5
    private const val DEGREES_PER_RADIAN = 180.0 / PI
}
