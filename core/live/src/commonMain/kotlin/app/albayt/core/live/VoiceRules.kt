package app.albayt.core.live

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

// The service's orders to the voice server (ADR 0059; docs/specs/realtime.md, "The service's orders"). The service
// cannot reach the voice server, so it writes an order down and a program beside that server carries it out. What
// kinds there are, what each needs, when one is too old, when the program counts as there, and what is asked when an
// order got no answer are rules, asked by the functions and by the program alike.

/** What the service may order of the voice server. */
enum class VoiceOrderKind {
    /** The room of a live that begins, with the state's number as its first word. */
    MakeRoom,

    /** The room goes, and everyone in it is out. */
    CloseRoom,

    /** One person may open their microphone. */
    GiveLeave,

    /**
     * One person may not speak any more. It is the removal with revocation that ADR 0058 requires: a token their
     * phone saved while it might speak is refused from then on, and they come back in with a fresh listener's pass.
     */
    TakeLeave,

    /** One person's open microphone is closed. They may open it again. */
    Mute,

    /** One person is put out, and every pass of theirs until now is refused. Who is given no new one is the rules'. */
    Remove,

    /** The room's word: the number of the live's state, so that a phone knows there is something newer. */
    SetWord,

    /** The word `set` on the live's reciter ([PlaceSet]), by which the Mac that hears him knows a person's word. */
    SetPlace,
    ;

    /** Whether an order of this kind names one person of the room. */
    val namesAPerson: Boolean get() = this != MakeRoom && this != CloseRoom && this != SetWord

    /** Whether an order of this kind carries the number of the live's state. */
    val carriesANumber: Boolean get() = this == MakeRoom || this == SetWord

    /** Whether an order of this kind carries what the service says of the place ([PlaceSet]). */
    val carriesAPlace: Boolean get() = this == SetPlace

    /**
     * What is ordered when an order of this kind got no answer, so that what the service told nobody was done is
     * not left standing if it was: a microphone given and never confirmed is taken back, a room made and never
     * confirmed is closed. Null for the kinds that close something: done late they do no harm.
     */
    val undoneBy: VoiceOrderKind?
        get() = when (this) {
            MakeRoom -> CloseRoom
            GiveLeave -> TakeLeave
            CloseRoom, TakeLeave, Mute, Remove, SetWord, SetPlace -> null
        }
}

/** What the program answers to an order. */
enum class VoiceAnswer {
    Done,

    /** It was older than [VoiceNumbers.carriedOutWithin] when it was read, and was not carried out. */
    TooOld,

    /** The voice server refused it, or did not answer. */
    NotDone,
}

/**
 * Every number of the service's orders. All are PROPOSED (docs/specs/realtime.md, "The service's orders"): ADR 0059
 * says that each is stated, and leaves which to engineering.
 */
data class VoiceNumbers(
    /** The service waits this long for an order's answer; then what was asked of it has failed. */
    val answeredWithin: Duration = 5.seconds,
    /**
     * An order older than this is refused, not carried out late: "a microphone is never given a minute after it was
     * asked". Less than [answeredWithin], so that what is still carried out can still be answered in time.
     */
    val carriedOutWithin: Duration = 4.seconds,
    /** The program says that it is there this often. */
    val aliveEvery: Duration = 30.seconds,
    /** Not heard from for this long, it counts as not there: two words missed, and a little. */
    val silentAfter: Duration = 75.seconds,
    /** A sign-in the program is handed is good for this long, whatever its library would renew. */
    val signInFor: Duration = 30.minutes,
    /** An order and its answer are deleted once read, and by the clock after this when nobody read them. */
    val orderKeptFor: Duration = 1.minutes,
) {
    /** Whether an order written at [writtenAt] may no longer be carried out at [now]. */
    fun tooOld(writtenAt: Moment, now: Moment): Boolean = now - writtenAt > carriedOutWithin

    /** Whether the program last heard from at [heardAt] (null: never) counts as there at [now]. */
    fun isThere(heardAt: Moment?, now: Moment): Boolean = heardAt != null && now - heardAt <= silentAfter
}
