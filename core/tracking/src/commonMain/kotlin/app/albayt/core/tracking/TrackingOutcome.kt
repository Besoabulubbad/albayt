package app.albayt.core.tracking

import app.albayt.core.live.Ayah

/** Why an event changed nothing (docs/specs/tracking-rules.md, "What is refused"). */
enum class TrackingRefusal {
    /** The mode is يدوي, or the automatic mode is not switched on: the engine changes nothing. */
    ByHand,

    /** مقفل or مفتوح was asked for, and the automatic mode has no numbers yet. */
    NotSwitchedOn,

    /** The live is not in تلاوة: the place is held where the recitation left it. */
    NotReciting,

    /** The engine heard this before it was told where to resume from: a person's correction came after it. */
    BeforeTheResume,

    /** The engine names a resume it was never told of. */
    NoSuchResume,

    /** A report with this number was taken already, or is waiting, or was given up waiting for. */
    HeardOrPassed,

    /** The ayah is not in the Quran, or there is none before or after, or the range names nothing in it. */
    NoSuchPlace,

    /** The place is not one of those offered: no such candidate, or no such ayah heard from outside the range. */
    NotOffered,

    /** It is so already: the act or the start arrived twice, or asks for what is. Nothing changes. */
    AlreadySo,
}

/** Who is told. */
enum class Told {
    /** Everyone in the live. */
    Everyone,

    /** The reciter and the moderators in the live. */
    ThoseWhoRun,

    /** The listening engine, wherever it runs. */
    TheEngine,
}

/** What is told. */
sealed interface TrackingNotice {
    /** To everyone: what the wheel shows changed. */
    data class Shows(val sees: ListenerSees) : TrackingNotice

    /**
     * To those who run the live, once for each time it is heard: «سمعنا آية من خارج النطاق», [ayah], and «بقينا على»
     * [stayedOn].
     */
    data class HeardOutside(val ayah: Ayah, val stayedOn: Ayah?) : TrackingNotice

    /**
     * To those who run the live, once for each time: the engine is sure of [ayah], and the place stays [stayedOn],
     * where a person put it.
     */
    data class HeardElsewhere(val ayah: Ayah, val stayedOn: Ayah?) : TrackingNotice

    /** To those who run the live: what they are shown changed ([forThoseWhoRun]). */
    data object RunnersChanged : TrackingNotice

    /**
     * To the engine: go on from [ayah] (from nowhere, when there is no place yet), and say [resume] in every report
     * from now, counting them from 0 again.
     */
    data class ResumeFrom(val resume: Int, val ayah: Ayah?) : TrackingNotice
}

data class TrackingTell(val to: Told, val what: TrackingNotice)

/** What the tracking answers to an event. */
sealed interface TrackingOutcome {
    /** The state as it is now, whatever was answered. */
    val state: TrackingState

    /** What must be told, in order. */
    val tell: List<TrackingTell>

    data class Done(override val state: TrackingState, override val tell: List<TrackingTell>) : TrackingOutcome

    /**
     * Refused, and why. The event changed nothing: [state] and [tell] hold only what the time it arrived at had
     * already brought (an engine that went quiet).
     */
    data class Refused(
        val why: TrackingRefusal,
        override val state: TrackingState,
        override val tell: List<TrackingTell>,
    ) : TrackingOutcome
}

/** What is answered when the tracking of a live is begun. */
sealed interface TrackingOpening {
    data class Opened(val state: TrackingState, val tell: List<TrackingTell>) : TrackingOpening
    data class Refused(val why: TrackingRefusal) : TrackingOpening
}
