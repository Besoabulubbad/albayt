package app.albayt.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameMillis
import app.albayt.core.designsystem.tokens.Durations
import app.albayt.core.designsystem.tokens.Easings
import app.albayt.core.designsystem.tokens.LiveTimings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * How a person's voice stands, as their circle shows it ([PersonCircle]), wherever they are met: on the stage, in
 * «في البث», in a room where one person is heard, on a moderator's page. A screen says which of the three it is and
 * gives the loudness as it was measured; how that looks, rests and moves is here and in the pieces, and nowhere else.
 */
@Immutable
sealed interface PersonVoice {

    /** They are not heard now: the circle alone. */
    data object Still : PersonVoice

    /**
     * They are heard: the ring of `accent`. With [loudness] (0 to 1, as it was measured) the ring lives with the
     * voice; without it, where the app cannot measure it, the ring stands as the board draws it.
     */
    @Immutable
    class Heard(val loudness: (() -> Float)? = null) : PersonVoice

    /** Their connection is lost and they are waited for: the circle faded, with no ring. The words beside it say it. */
    data object Lost : PersonVoice
}

/**
 * [loudness] as an eye should see it ([VoiceEase]), for a piece to read where it draws. The piece takes the loudness as
 * it was measured and eases it here itself, so that no screen has to.
 *
 * - **Its reading composes nothing**, here as well: it is followed from outside the composition.
 * - **Every piece steps on the same beat** ([VOICE_BEAT] of the screen's own clock), so that a ring and the bars beside
 *   it change in one frame and the page is drawn once for them all.
 * - **At rest nothing runs.** Once the voice is reached the piece waits for the loudness to change; and a page that is
 *   not in front has no frames, so nothing steps there either.
 */
@Composable
internal fun easedVoice(loudness: () -> Float): () -> Float {
    val measured by rememberUpdatedState(loudness)
    val ease = remember { VoiceEase(Snapshot.withoutReadObservation { loudness() }) }
    val shown = remember { mutableFloatStateOf(ease.shown) }
    LaunchedEffect(ease) {
        while (true) {
            if (ease.isAt(measured())) snapshotFlow { measured() }.first { !ease.isAt(it) }
            val now = withFrameMillis { it }
            shown.floatValue = ease.next(measured())
            delay(untilTheBeat(now))
        }
    }
    return remember { { shown.floatValue } }
}

/** From [now], in milliseconds of the screen's clock, to the next beat; the on-air dot's pulse is on every second. */
internal fun untilTheBeat(now: Long, beat: Long = VOICE_BEAT): Long = beat - now % beat

/**
 * One voice's loudness, a step at a time ([VOICE_BEAT]), as the board has it (K7): up at once, within one beat, and
 * down over `slow` with the standard easing, so that a long note holds, a breath between two words does not flicker,
 * and a voice that ends goes down gently. It starts where the voice is, and knows no clock.
 */
internal class VoiceEase(start: Float = 0f) {
    private var at = start.coerceIn(0f, 1f)

    /** Where the fall it is in began, and how many of its steps were taken; none while it does not fall. */
    private var from = at
    private var fallen = 0

    /** What is drawn: in fortieths, so that a change too small to see is no change. */
    val shown: Float get() = (at * STEPS).roundToInt() / STEPS

    /** One step towards [loudness]; what is drawn after it. */
    fun next(loudness: Float): Float {
        val to = loudness.coerceIn(0f, 1f)
        if (to >= at) {
            at = to
            fallen = 0
            return shown
        }
        if (fallen == 0) from = at
        fallen++
        // Towards where the voice is now, and never up again on the way: a louder voice ends the fall.
        val eased = from + (to - from) * Easings.standard.transform(fallen.toFloat() / FALL_STEPS)
        at = if (fallen >= FALL_STEPS) to else eased.coerceIn(to, at)
        if (at == to) fallen = 0
        return shown
    }

    /** Whether it has come to [loudness]: another step would change nothing. */
    fun isAt(loudness: Float): Boolean = at == loudness.coerceIn(0f, 1f)

    private companion object {
        /** A fall takes `slow`: this many beats. */
        const val FALL_STEPS = Durations.slow / LiveTimings.voiceBeatMs
        const val STEPS = 40f
    }
}

/** How often a voice is drawn, in milliseconds (`live.voiceBeatMs`): twenty-five times a second at most. */
internal const val VOICE_BEAT = LiveTimings.voiceBeatMs.toLong()
