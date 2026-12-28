package app.albayt.core.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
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
    private var last: Long? = null
    private var since = Duration.ZERO
    private var wasOffline = false

    /** Nothing has come since the count before the last. */
    var isQuiet = false
        private set

    /**
     * [count] in all has come by the moment [at]. True once the server is found to be lost: nothing came for
     * [lostAfter], or for a second only where the phone has no network at all ([isOffline]). One that came back in less
     * than that second is given the whole time anew: the library takes its connection up again by itself then, and a
     * connection that is closed in the middle of that can end the app (docs/specs/realtime.md, "The way back").
     */
    fun isLost(count: Long, at: Duration, isOffline: Boolean = false): Boolean {
        val before = last
        last = count
        isQuiet = before != null && count <= before
        if (!isQuiet || wasOffline && !isOffline) since = at
        wasOffline = isOffline
        return at - since >= if (isOffline) LOST_OFFLINE_AFTER else lostAfter
    }

    companion object {
        /** Longer than any pause of a server that is there, and short enough that little is said to nobody. */
        val LOST_AFTER = 4.seconds

        /** The same for the way it hears by: in a silent room the two ask "are you there" more rarely. */
        val HEARING_LOST_AFTER = 5.seconds

        /** With no network at all nothing can come, and a second of nothing is enough. */
        val LOST_OFFLINE_AFTER = 1.seconds

        /** How often the count is taken; and once nothing has come, how soon it is taken again. */
        val LOOKS_EVERY = 1.seconds
        val LOOKS_AGAIN_AFTER = 500.milliseconds
    }
}

/** What says that the server is there on one of the two ways: WebRTC's own counts of the way, by its names for them. */
internal enum class ServerIsThere(val counts: List<String>) {
    /**
     * Sound that comes, an answer to the phone's own "are you there", and the server asking the same of the phone. In a
     * silent room the first is missing, and the second alone comes every two or three seconds: one lost on the way
     * would be a cut that was none (docs/specs/realtime.md, "The Android side").
     */
    ByWhatItHears(listOf("bytesReceived", "responsesReceived", "requestsReceived")),

    /** What the server asks is left out: it says nothing of whether what the phone sends arrives. */
    ByWhatItAnswers(listOf("bytesReceived", "responsesReceived")),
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

    /** Nothing has come by one of the two since the look before the last. */
    val isQuiet: Boolean get() = hears.isQuiet || speaks.isQuiet

    /**
     * How much has come in all by the moment [at] on the way it hears by ([hearing]) and on the one it speaks by
     * ([speaking]); null for one that is not looked at, or did not say. True once the phone is found to be cut off.
     * [isOffline]: the phone has no network at all.
     */
    fun areLost(hearing: Long?, speaking: Long?, at: Duration, isOffline: Boolean = false): Boolean {
        // Nothing has come yet by a way nobody in the room has needed.
        val hearsNothing = hearing != null && hearing > 0 && hears.isLost(hearing, at, isOffline)
        // A microphone that opens again is not judged by when the last one was heard.
        if (speaking == null) speaks = Reach()
        val speaksToNobody = speaking != null && speaks.isLost(speaking, at, isOffline)
        return hearsNothing || speaksToNobody
    }
}
