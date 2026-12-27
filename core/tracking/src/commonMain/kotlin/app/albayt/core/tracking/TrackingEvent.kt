package app.albayt.core.tracking

import app.albayt.core.live.Moment

/**
 * Everything that can reach the tracking of a live. Each carries the service's moment: the rules have no clock, and
 * the passing of time is an event like any other (docs/specs/live-rules.md, "How the rules are asked").
 */
sealed interface TrackingEvent {
    val at: Moment

    /**
     * The engine's report. The engine itself is a later piece; here it is only this.
     *
     * [since] is the count of resumes the engine had been told when it heard this ([TrackingNotice.ResumeFrom]): a
     * report from before a person's correction says so itself, and is dropped. [number] counts the reports since
     * that resume, from 0 and with none left out, so that one that is missing is known to be missing.
     */
    data class Heard(val since: Int, val number: Long, val hearing: Hearing, override val at: Moment) : TrackingEvent

    /** The engine began to listen, or began again after it stopped. It is told where to resume from. */
    data class Listening(val mark: Mark, override val at: Moment) : TrackingEvent

    /** A person's act, already allowed by the live's rules. */
    data class Acted(val mark: Mark, val act: Act, override val at: Moment) : TrackingEvent

    /** The live went into تلاوة ([on]) or out of it. The service raises it from the live's own state. */
    data class Recitation(val on: Boolean, override val at: Moment) : TrackingEvent

    /** Time passed. The service raises it; the tests generate it like any other event. */
    data class TimePassed(override val at: Moment) : TrackingEvent
}
