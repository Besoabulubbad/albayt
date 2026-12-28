package app.albayt.core.live

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Every number of the live's rules, with the design's values as their start (the map of stage 5, point 35, proposed
 * and taken), so that a test can change any of them. The service may change the numbers that end an unattended live
 * (ADR 0038): [reciterAwayAfter] and [unattendedEndsAfter].
 *
 * Two of them are in no design and are PROPOSED: [remindBefore] (the map of stage 5, point 42) and [notBegunAfter]
 * (this module's own; docs/specs/live-rules.md, "Proposed").
 */
data class LiveNumbers(
    /** On the stage, counting the reciter (the brief, 7.2). */
    val stageSeats: Int = STAGE_SEATS,
    /** After his connection drops, the live is in a break (the answers, point 13). */
    val reciterAwayAfter: Duration = 10.seconds,
    /** With no moderator in it, a live whose reciter is away ends after this (point 13). */
    val unattendedEndsAfter: Duration = 10.minutes,
    /** The longest message (the answers, point 17). */
    val messageLength: Int = MESSAGE_LENGTH,
    /** The counter shows from here (point 17). The screen's, kept with the rest. */
    val messageCounterFrom: Int = MESSAGE_COUNTER_FROM,
    /**
     * One person writes at most [messagesAtOnce] messages within [messagesWithin]: a guard against flooding, "far above
     * normal use" (the answers, point 17). Engineering's: a message every second and a half, kept up for fifteen
     * seconds, which nobody who types reaches, though short answers come in bursts of three to five.
     */
    val messagesAtOnce: Int = MESSAGES_AT_ONCE,
    val messagesWithin: Duration = 15.seconds,
    /** Different people whose reports hide a message (the answers, point 12). */
    val reportsThatHide: Int = REPORTS_THAT_HIDE,
    /** One nudge in this long, for each moderator (the brief, 7.7). */
    val nudgeEvery: Duration = 10.seconds,
    /** «تراجع»: a question, a report and a nudge can be taken back this long (the brief, 7.4 and 7.7; point 12). */
    val takeBackWithin: Duration = 5.seconds,
    /** The wheel returns to the reciter after this long without a touch (the brief, 7.3). The screen's. */
    val wheelReturnsAfter: Duration = 20.seconds,
    /** Joining says it failed after this (point 13). The screen's. */
    val joiningGivesUpAfter: Duration = 10.seconds,
    /**
     * A phone that lost its connection tries this long (point 13). PROPOSED (point 34): its person is still in the
     * live, and still counted, until then.
     */
    val connectionGivesUpAfter: Duration = 30.seconds,
    /** The program on the Mac says the place it heard at least this often, also when nothing changed. PROPOSED. */
    val heardSaidEvery: Duration = 10.seconds,
    /**
     * A phone that was told none for this long of the recitation says that the tracking stopped: two missed, and a
     * little. PROPOSED.
     */
    val heardWithin: Duration = 25.seconds,
    /** The chat kept after a live, when the reciter chose so (the brief, 7.8, S7). */
    val chatKeptFor: Duration = 2.hours,
    /** The owner sets between these many subjects (ADR 0041). */
    val fewestSubjects: Int = FEWEST_SUBJECTS,
    val mostSubjects: Int = MOST_SUBJECTS,
    /** A scheduled live is about to begin, and those who asked are reminded, this long before its hour. */
    val remindBefore: Duration = 10.minutes,
    /** A live that was not begun this long after its hour ends as not begun, so that one that repeats goes on. */
    val notBegunAfter: Duration = 1.hours,
    /** The longest title of a live. PROPOSED: no document gives one. */
    val titleLength: Int = TITLE_LENGTH,
    /** After a declined request to become a reciter, asking again is possible (ADR 0054). */
    val askToReciteAgainAfter: Duration = 7.days,
) {
    fun allowsSubjects(count: Int): Boolean = count in fewestSubjects..mostSubjects

    private companion object {
        const val STAGE_SEATS = 9
        const val MESSAGE_LENGTH = 300
        const val MESSAGE_COUNTER_FROM = 250
        const val MESSAGES_AT_ONCE = 10
        const val REPORTS_THAT_HIDE = 3
        const val FEWEST_SUBJECTS = 2
        const val MOST_SUBJECTS = 6
        const val TITLE_LENGTH = 60
    }
}
