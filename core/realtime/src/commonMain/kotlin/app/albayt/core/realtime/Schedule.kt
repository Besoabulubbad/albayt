package app.albayt.core.realtime

import app.albayt.core.common.Cause
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.Phase
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Refusal
import app.albayt.core.live.Repeat
import kotlinx.coroutines.flow.StateFlow

/**
 * A live as its card shows it, to come or on air (W2, W2b, H1b): enough to draw the card and its count without
 * entering the live. [at] is null for a live set to begin at once. [reminded] is this phone's own «ذكّرني».
 */
data class LiveCard(
    val id: LiveId,
    val title: String,
    val portion: Portion,
    val reciter: Face,
    val at: Moment?,
    val repeat: Repeat,
    val phase: Phase,
    val listeners: Int,
    val reminded: Boolean,
)

sealed interface ScheduleState {
    /** This build asks no service. Nothing of a live is drawn: not an empty list, which would say there is none. */
    data object NotHere : ScheduleState

    /** Asked, and not answered yet. */
    data object Loading : ScheduleState

    /**
     * The lives on air first, then those to come by their hour. [everyLive]: this phone asked to be told of every
     * live as it begins.
     */
    data class Known(val lives: List<LiveCard>, val everyLive: Boolean, val asOf: Moment) : ScheduleState

    /**
     * It cannot be known now, and why: no connection (E3), or a service that does not answer. [last] is what was
     * known before, for a screen that would rather show that with a line over it.
     */
    data class Unknown(val cause: Cause, val last: Known?) : ScheduleState
}

enum class ScheduleRefusal {
    /** There is no such live, or it is over. */
    NoSuchLive,

    /** It has begun: there is nothing left to be reminded of. */
    AlreadyBegun,
}

/**
 * The lives to come and the ones on air. The reminders are this phone's, not the account's: a visitor asks for
 * them too (ADR 0054).
 */
interface Schedule {
    val state: StateFlow<ScheduleState>

    /** Asks again («أعد المحاولة»). */
    suspend fun refresh(): Answer<Unit, Nothing>

    /**
     * «ذكّرني» on one live, or taking it back: this phone is told a little before its hour, and again when it
     * really begins. The leave to notify is the phone's own and is asked before this.
     */
    suspend fun remind(live: LiveId, on: Boolean): Answer<Unit, ScheduleRefusal>

    /** Tell this phone of every live as it begins. Off until asked. */
    suspend fun tellOfEveryLive(on: Boolean): Answer<Unit, Nothing>

    /**
     * A «قارئ» or an owner sets a live (S1) and is then its reciter: for [at], the moment of the plan's day and minute where he is, or to begin now
     * (null).
     */
    suspend fun set(plan: Plan, at: Moment?): Answer<LiveId, Refusal>
}
