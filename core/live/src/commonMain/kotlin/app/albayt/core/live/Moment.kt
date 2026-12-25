package app.albayt.core.live

import kotlin.jvm.JvmInline
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A moment on the service's clock, in milliseconds. The rules have no clock: every event carries its moment, and the
 * passing of time is itself an event the service raises (the map of stage 5, point 36, proposed and taken).
 */
@JvmInline
value class Moment(val ms: Long) : Comparable<Moment> {
    operator fun plus(time: Duration): Moment = Moment(ms + time.inWholeMilliseconds)
    operator fun minus(time: Duration): Moment = Moment(ms - time.inWholeMilliseconds)
    operator fun minus(other: Moment): Duration = (ms - other.ms).milliseconds
    override fun compareTo(other: Moment): Int = ms.compareTo(other.ms)
}

internal fun later(a: Moment, b: Moment?): Moment = if (b != null && b > a) b else a
