package app.albayt.core.realtime

import kotlin.math.log10
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How often the loudness of the voices in a room is measured: twenty-five times a second. */
val LEVELS_EVERY: Duration = 40.milliseconds

/**
 * How loud a sound is to an ear, from 0 to 1, by the root of the mean square of its samples ([rms], each sample
 * from -1 to 1). An ear hears by ratios, so this goes by decibels: 0 at 50 below the loudest there is, which is a
 * quiet room through a phone's microphone, and 1 at 10 below it, which is a voice raised close to it.
 */
fun loudnessOf(rms: Double): Float {
    if (rms <= 0.0) return 0f
    val decibels = DECIBELS * log10(rms)
    return ((decibels - QUIET) / (LOUD - QUIET)).coerceIn(0.0, 1.0).toFloat()
}

/** A sound ten times as large is this many decibels up. */
private const val DECIBELS = 20.0

/** In decibels under the loudest a sample can be. */
private const val QUIET = -50.0
private const val LOUD = -10.0
