package app.albayt.core.realtime

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How often the loudness of the voices in a room is measured and drawn: twenty-five times a second. */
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

/**
 * The loudness of voices as an eye should see it: quick to rise with a voice and slow to fall after it, so that a
 * long note holds, a breath between two words does not flicker, and a voice that ends goes down gently. A step at a
 * time, one for each [LEVELS_EVERY]; it knows no clock.
 */
class VoiceEase {
    private val shown = HashMap<VoiceName, Float>()

    /**
     * One step from what is shown towards [levels]. What it answers holds only the voices that are seen at all,
     * in fortieths, so that a change too small to see is no change.
     */
    fun next(levels: Map<VoiceName, Float>): Map<VoiceName, Float> {
        (shown.keys + levels.keys).forEach { name ->
            val now = shown[name] ?: 0f
            val to = levels[name] ?: 0f
            val next = now + (to - now) * (if (to > now) RISE else FALL)
            if (abs(to - next) > NEAR) shown[name] = next else if (to > 0f) shown[name] = to else shown.remove(name)
        }
        return shown.mapValues { (_, level) -> (level * STEPS).roundToInt() / STEPS }.filterValues { it > 0f }
    }

    /** Whether what is shown has come to [levels]: another step would change nothing. */
    fun isAt(levels: Map<VoiceName, Float>): Boolean =
        (shown.keys + levels.keys).all { (shown[it] ?: 0f) == (levels[it] ?: 0f) }

    private companion object {
        /** Of the way to a louder level in one step: nine tenths of it in a tenth of a second and a little. */
        const val RISE = 0.55f

        /** Of the way to a quieter one: half of it in a quarter of a second. */
        const val FALL = 0.11f
        const val NEAR = 0.01f
        const val STEPS = 40f
    }
}

/**
 * [Voice.levels] as a page draws them ([VoiceEase]): at most one change for each [LEVELS_EVERY], and none at all
 * while nothing changes visibly, so that a page with no voice in it is not drawn again. Like the levels themselves
 * it is measured only while it is collected.
 */
fun Flow<Map<VoiceName, Float>>.eased(): Flow<Map<VoiceName, Float>> {
    val levels = this
    return flow {
        coroutineScope {
            val heard = levels.stateIn(this)
            val ease = VoiceEase()
            while (true) {
                val now = heard.value
                emit(ease.next(now))
                if (ease.isAt(now)) heard.first { it != now } else delay(LEVELS_EVERY)
            }
        }
    }.distinctUntilChanged()
}

/** A sound ten times as large is this many decibels up. */
private const val DECIBELS = 20.0

/** In decibels under the loudest a sample can be. */
private const val QUIET = -50.0
private const val LOUD = -10.0
