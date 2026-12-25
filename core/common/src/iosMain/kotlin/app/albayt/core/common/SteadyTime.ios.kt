package app.albayt.core.common

import platform.posix.CLOCK_MONOTONIC_RAW
import platform.posix.clock_gettime_nsec_np
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

/**
 * The clock that counts on while the phone sleeps and takes no adjustment (`CLOCK_MONOTONIC_RAW`). Not
 * `mach_absolute_time`, which stands still while the phone sleeps.
 */
actual val SteadyTime: TimeSource.WithComparableMarks = object : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = clock_gettime_nsec_np(CLOCK_MONOTONIC_RAW.toUInt()).toLong()
}
