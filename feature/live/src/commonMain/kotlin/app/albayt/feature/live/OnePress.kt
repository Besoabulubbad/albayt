package app.albayt.feature.live

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * A double tap is one press. In a list whose rows go once they are answered, the next row is under the finger by the
 * second tap, and what was meant for one person would be done to two.
 */
internal class OnePress(private val time: TimeSource) {
    private var last: TimeMark? = null

    /** Whether a press now is another than the one before it, and not the second tap of the same. */
    fun isAnother(): Boolean {
        val before = last
        last = time.markNow()
        return before == null || before.elapsedNow() >= DOUBLE_TAP
    }

    private companion object {
        /** As long as Android takes two taps for one double tap. */
        val DOUBLE_TAP = 300.milliseconds
    }
}
