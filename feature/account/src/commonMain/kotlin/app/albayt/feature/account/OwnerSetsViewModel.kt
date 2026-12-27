package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.Session
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine

/**
 * What the pages of what an owner sets share (design v10 O6 to O8), over the seam's [House].
 *
 * - **Whom a page is for is the seam's to say** ([reads]). For anyone else it is closed, in the rules' reason; it
 *   then holds nothing and asks for nothing. A role taken while the page is open closes it.
 * - **What is shown is what the phone last knew** ([show]), from the page's first frame, and the service is asked
 *   again each time the page comes to the front. With nothing known the page waits, or says why it could not be
 *   asked, with «أعد المحاولة»; with something known a failure is one line over it.
 * - **The service's own no** that says the role is gone ([refuse]) closes the page, also where the phone still
 *   believes it holds it, until the seam says something new.
 *
 * Nothing is counted here (tracking plan, rule 6).
 */
abstract class OwnerSetsViewModel<S : UiState, I : UiIntent, E : UiEffect>(
    initial: S,
    private val session: Session,
    protected val house: House,
) : ScreenViewModel<S, I, E>(initial) {

    /** The service's own no, when it came as an answer: it holds until the seam says something new. */
    private var refusedBy: HouseRefusal? = null
    private var seen = session.state.value to house.state.value
    private var closed: HouseRefusal? = null
    private var asking: Job? = null
    private var fetchFailures = 0
    private var changeFailures = 0
    private var shownOnce = false

    /** Whether the seam lets this phone's person read what the page is about. */
    protected abstract fun reads(state: HouseState): Boolean

    /** Whether there is something to show: what the page is about was heard of at least once. */
    protected abstract fun knows(state: HouseState): Boolean

    /** Shows [state], or the page [closed] with nothing of it. */
    protected abstract fun show(state: HouseState, closed: HouseRefusal?)

    protected abstract fun fetching(now: Fetching)

    /** What the page asks of the service when it comes to the front. */
    protected open suspend fun asked(): Answer<Unit, HouseRefusal> = house.refresh()

    /** Follows the session and the house from here on, and asks the service: the last thing a page's `init` does. */
    protected fun follow() {
        closed = closedFor(session.state.value, reads(house.state.value))
        launch {
            combine(session.state, house.state, ::Pair).collect { now ->
                val (who, state) = now
                if (now != seen) refusedBy = null
                seen = now
                val was = closed
                closed = closedFor(who, reads(state)) ?: refusedBy
                if (closed != null) asking?.cancel()
                show(state, closed)
                // The page became this person's: what it shows is asked for.
                if (was != null && closed == null) ask()
            }
        }
        ask()
    }

    /** The page came to the front. The first time, it has just asked. */
    protected fun cameToTheFront() {
        if (shownOnce) ask() else shownOnce = true
    }

    protected fun ask() {
        if (closed != null) return
        asking?.cancel()
        // What was known, and why it could not be asked again, stay until the answer.
        if (!knows(house.state.value)) fetching(Fetching.Under)
        asking = launch {
            when (val answer = asked()) {
                is Answer.Done -> if (knows(house.state.value)) {
                    fetchFailures = 0
                    fetching(Fetching.Done)
                } else {
                    couldNotAsk(Cause.Unexpected)
                }
                is Answer.Refused -> refuse(answer.why)
                is Answer.Failed -> couldNotAsk(answer.cause)
            }
        }
    }

    private fun couldNotAsk(cause: Cause) {
        val again = fetchFailures > 0
        fetchFailures++
        fetching(Fetching.Failed(Problem.of(cause, again)))
    }

    /** The service said the page is not this person's. */
    protected fun refuse(why: HouseRefusal) {
        refusedBy = why
        closed = why
        asking?.cancel()
        show(house.state.value, why)
    }

    /** A change that could not be asked, by [cause]: the second in a row says so (docs/specs/errors.md). */
    protected fun changeFailed(cause: Cause): Problem {
        val again = changeFailures > 0
        changeFailures++
        return Problem.of(cause, again)
    }

    /** A change was answered, or another one is begun: the next failure is a first one. */
    protected fun changeAnswered() {
        changeFailures = 0
    }

    /** Whether a change is on its way, which [changeLost] then answers for. */
    protected abstract val changing: Boolean

    /** The change on its way threw what nothing caught. */
    protected abstract fun changeLost(cause: Cause)

    /** Work of this page that threw what nothing caught: whatever was asking says so, and nothing is left turning. */
    override fun failed(cause: Cause) {
        when {
            changing -> changeLost(cause)
            closed == null && !knows(house.state.value) -> couldNotAsk(cause)
            else -> super.failed(cause)
        }
    }
}
