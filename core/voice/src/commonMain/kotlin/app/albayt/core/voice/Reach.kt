package app.albayt.core.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Whether the voice server still answers a phone, on one of the two ways between them ([Ways]). The library says that a
 * connection is lost only once it has failed to resume it for ten seconds, some fifteen to twenty after the last word
 * (docs/specs/realtime.md, "The Android side"), and until then a person goes on speaking to nobody, or listening to
 * nothing. So whoever drives the library tells this, now and then, how much has come from the server so far; a server
 * that is there answers several times a second while it is sent something.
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

        /** The same for the way it hears by: in a silent room the two ask "are you there" more rarely. */
        val HEARING_LOST_AFTER = 5.seconds

        /** How often the count is taken. */
        val LOOKS_EVERY = 1.seconds
    }
}

/**
 * The two ways between a phone and the voice server, each a connection of its own: the one it hears by, for as long as
 * it is in the room, and the one it speaks by, while it does. A listener who hears nothing any more is told as somebody
 * who speaks to nobody is: until 28 December 2026 only the second was looked at, and for eight seconds of silence a
 * page said that the reciter was reciting.
 */
internal class Ways {
    private val hears = Reach(Reach.HEARING_LOST_AFTER)
    private var speaks = Reach()

    /** The way it speaks by is looked at until it is back, also by a phone that has stopped speaking for it. */
    val isSpeakingLost get() = speaks.isLost
    private val isLost get() = hears.isLost || speaks.isLost

    /**
     * How much has come in all by the moment [at] on the way it hears by ([hearing]) and on the one it speaks by
     * ([speaking]); null for one that is not looked at, or did not say. Answers true when the phone is found to be cut
     * off, false when both ways are there again, and null while nothing changed.
     */
    fun heard(hearing: Long?, speaking: Long?, at: Duration): Boolean? {
        val before = isLost
        // Nothing has come yet by a way nobody in the room has needed.
        if (hearing != null && (hearing > 0 || hears.isLost)) hears.heard(hearing, at)
        // A microphone that opens again is not judged by when the last one was heard.
        if (speaking != null) speaks.heard(speaking, at) else if (!speaks.isLost) speaks = Reach()
        return isLost.takeIf { it != before }
    }
}
