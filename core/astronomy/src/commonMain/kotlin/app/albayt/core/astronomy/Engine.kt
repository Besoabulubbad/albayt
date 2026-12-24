package app.albayt.core.astronomy

import app.albayt.core.model.HorizonEvent
import app.albayt.core.model.Place
import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Direction
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.Topocentric
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.searchRiseSet
import kotlin.time.Instant

// What every part of the sky layer needs of Astronomy Engine: its clock, its observer, and where a body stands.

internal const val MINUTES_IN_DAY = 1440.0
internal const val HOURS_IN_DAY = 24.0
internal const val FULL_CIRCLE = 360.0
internal const val HALF_CIRCLE = 180.0

/** One second, in days: the step past an event before searching for the next of its kind. */
internal const val JUST_AFTER = 1.0 / 86_400

/** How far back or ahead a rise or a set is looked for before a body is taken to stay up or down. */
internal const val REACH_DAYS = 2.0

internal fun Place.observer() = Observer(latitude, longitude, elevationMeters)

internal fun Instant.toTime(): Time = Time.fromMillisecondsSince1970(toEpochMilliseconds())

internal fun Time.toInstant(): Instant = Instant.fromEpochMilliseconds(toMillisecondsSince1970())

internal fun Time.minutesAfter(other: Time): Double = (ut - other.ut) * MINUTES_IN_DAY

/** Where [body] stands from the observer: as seen, with [refraction], or without it for the geometry alone. */
internal fun horizontal(
    body: Body,
    observer: Observer,
    time: Time,
    refraction: Refraction = Refraction.Normal,
): Topocentric = equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected)
    .let { horizon(time, observer, it.ra, it.dec, refraction) }

/** A rise or a set at [time], with the direction the body stands in at that moment. */
internal fun horizonEvent(body: Body, observer: Observer, time: Time) =
    HorizonEvent(time.toInstant(), horizontal(body, observer, time).azimuth)

/** The last rise or set of [body] before [time], within [REACH_DAYS]. */
internal fun eventBefore(body: Body, observer: Observer, direction: Direction, time: Time): Time? =
    searchRiseSet(body, observer, direction, time, -REACH_DAYS)

/** The next rise or set of [body] after [time], within [REACH_DAYS]. */
internal fun eventAfter(body: Body, observer: Observer, direction: Direction, time: Time): Time? =
    searchRiseSet(body, observer, direction, time, REACH_DAYS)

/**
 * Whether [body] is up at [time], by its last rise and set: up from the moment its upper edge shows to the moment it
 * is gone, as the rise and set times themselves are counted. Where neither happened in the last two days (high
 * latitudes), by its height.
 */
internal fun isUp(body: Body, observer: Observer, time: Time): Boolean {
    val rose = eventBefore(body, observer, Direction.Rise, time)
    val set = eventBefore(body, observer, Direction.Set, time)
    return when {
        rose != null && set != null -> rose.ut > set.ut
        rose != null -> true
        set != null -> false
        else -> horizontal(body, observer, time).altitude > 0
    }
}

/** An angle brought into −180..180. */
internal fun signedAngle(degrees: Double): Double {
    val turned = ((degrees % FULL_CIRCLE) + FULL_CIRCLE) % FULL_CIRCLE
    return if (turned > HALF_CIRCLE) turned - FULL_CIRCLE else turned
}
