package app.albayt.core.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Whether the voice server still answers a phone that sends its microphone. The library says that a connection is lost
 * only once it has failed to resume it for ten seconds, some fifteen to twenty after the last word (docs/specs/
 * realtime.md, "The Android side"), and until then a person goes on speaking to nobody. So whoever drives the library
 * tells this, now and then, how much has come from the server so far; a server that is there answers several times a
 * second while it is sent something.
 *
 * It knows no clock: each count comes with its moment.
 */
internal class Reach(private val lostAfter: Duration = LOST_AFTER) {
    var isLost = false
        private set

    private var last: Long? = null
    private var since = Duration.ZERO

    /**
     * [count] in all has come by the moment [at]. Answers true when the server is found to be lost, false when it
     * answers again, and null while nothing changed. A count that is lower than the last is a connection made anew,
     * which has not said anything yet.
     */
    fun heard(count: Long, at: Duration): Boolean? {
        val before = last
        last = count
        if (before == null || count > before) {
            since = at
            return if (isLost) false.also { isLost = false } else null
        }
        val lostNow = !isLost && at - since >= lostAfter
        if (lostNow) isLost = true
        return true.takeIf { lostNow }
    }

    companion object {
        /** Longer than any pause of a server that is there, and short enough that little is said to nobody. */
        val LOST_AFTER = 4.seconds

        /** How often the count is taken. */
        val LOOKS_EVERY = 1.seconds
    }
}
