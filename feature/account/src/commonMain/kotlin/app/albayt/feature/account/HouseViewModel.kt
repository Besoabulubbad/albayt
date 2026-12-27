package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Moment
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HouseAirKey
import app.albayt.core.navigation.HousePartsKey
import app.albayt.core.navigation.HouseRecordKey
import app.albayt.core.navigation.HouseRequestsKey
import app.albayt.core.navigation.HouseSubjectsKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * «إدارة البيت» (design v10 O2), over the seam's [House] (docs/specs/realtime.md): the way to the accounts, to what is
 * open, to the question subjects, to the radio and the announcement line, and to the record of changes.
 *
 * - **Whom it is for is the seam's to say.** Only an owner has the list of everyone ([HouseState.browses]). For
 *   anyone else the page is [HouseUiState.closed], in the rules' reason, and asks the service for nothing.
 * - **The count of accounts is asked,** when the page opens and each time it comes back to the front. While it is
 *   asked again the count that was known stays; one that could not be asked says why in its row.
 * - **The record's line follows the record,** which the seam gives whole: a change made by anyone shows at once.
 * - **The lines of what the owner sets are what the phone last knew,** and follow the seam. They are asked for again
 *   with the count; a row with nothing known says so only once it could not be asked.
 *
 * Nothing is counted here: the screens of a person who holds a role have no name (tracking plan, rule 6).
 */
class HouseViewModel(
    private val session: Session,
    private val house: House,
    private val clock: AppClock,
    private val requests: RecitingRequests,
) : ScreenViewModel<HouseUiState, HouseIntent, HouseEffect>(
    shown(session.state.value, house.state.value, refused = null, clock).copy(requests = waiting(requests.state.value)),
) {

    /** The service's own no, when it came as an answer: it holds until the seam says something new. */
    private var refused: HouseRefusal? = null
    private var seen = session.state.value to house.state.value
    private var counting: Job? = null
    private var asking: Job? = null
    private var failures = 0
    private var shownOnce = false

    init {
        launch {
            combine(session.state, house.state, ::Pair).collect { now ->
                val (who, state) = now
                val was = currentState.closed
                if (now != seen) refused = null
                seen = now
                setState {
                    shown(who, state, refused, clock).copy(accounts = accounts, requests = requests, unasked = unasked)
                }
                // The page became this person's: what it shows is asked for.
                if (was != null && currentState.closed == null) count()
            }
        }
        // The requests to recite that wait: the row's line follows them, and they are asked for with the count.
        launch { requests.state.collect { state -> setState { copy(requests = waiting(state)) } } }
        count()
    }

    override fun handle(intent: HouseIntent) {
        when (intent) {
            HouseIntent.Back -> sendEffect(HouseEffect.Back)
            HouseIntent.Shown -> if (shownOnce) count() else shownOnce = true
            HouseIntent.OpenAccounts -> open(HouseEffect.Open(HouseAccountsKey))
            HouseIntent.OpenRecord -> open(HouseEffect.Open(HouseRecordKey))
            HouseIntent.OpenRequests -> if (currentState.requests != null) open(HouseEffect.Open(HouseRequestsKey))
            HouseIntent.OpenParts -> open(HouseEffect.Open(HousePartsKey))
            HouseIntent.OpenSubjects -> open(HouseEffect.Open(HouseSubjectsKey))
            HouseIntent.OpenAir -> open(HouseEffect.Open(HouseAirKey))
        }
    }

    /** A closed page opens nothing. */
    private fun open(effect: HouseEffect) {
        if (currentState.closed == null) sendEffect(effect)
    }

    private fun count() {
        if (currentState.closed != null) return
        // Whether or not this phone is told of a new request, it is asked for, quietly. What was known stays if it
        // cannot be.
        if (currentState.requests != null) launch { requests.refresh() }
        asking?.cancel()
        asking = launch {
            val answer = house.refresh()
            setState { copy(unasked = answer is Answer.Failed) }
        }
        counting?.cancel()
        // A count that is known stays while it is asked again.
        if (currentState.accounts !is AccountsCount.Known) setState { copy(accounts = AccountsCount.Asking) }
        counting = launch {
            when (val answer = house.everyone()) {
                is Answer.Done -> {
                    failures = 0
                    setState { copy(accounts = AccountsCount.Known(answer.value.size)) }
                }
                is Answer.Refused -> {
                    refused = answer.why
                    setState { copy(closed = answer.why) }
                }
                is Answer.Failed -> unknown(answer.cause)
            }
        }
    }

    private fun unknown(cause: Cause) {
        val again = failures > 0
        failures++
        // What was known is not taken away by a count that could not be asked again.
        if (currentState.accounts !is AccountsCount.Known) {
            setState { copy(accounts = AccountsCount.Unknown(Problem.of(cause, again))) }
        }
    }

    /** Work of this page that threw what nothing caught: the count's row says so, and nothing is left asking. */
    override fun failed(cause: Cause) {
        if (currentState.accounts is AccountsCount.Asking) unknown(cause) else super.failed(cause)
    }

    private companion object {
        /** When the newest line of the record was written, of a role or of a part (O5). */
        fun lastChange(state: HouseState): Moment? = listOfNotNull(
            state.record?.firstOrNull()?.change?.at,
            state.opened?.firstOrNull()?.change?.at,
        ).maxOrNull()

        fun shown(who: SessionState, state: HouseState, refused: HouseRefusal?, clock: AppClock) = HouseUiState(
            closed = closedFor(who, state.browses) ?: refused,
            lastChange = lastChange(state)?.let { changeTime(it, clock) },
            parts = partsShown(state.parts),
            // There are two subjects at least: none is "not said yet".
            subjects = state.subjects?.size?.takeIf { it > 0 },
            announced = state.announcement?.shown,
        )
    }
}

/** [moment] of the service's clock as the phone's own day and hour, with today beside it. */
internal fun changeTime(moment: Moment, clock: AppClock): ChangeTime {
    val at = Instant.fromEpochMilliseconds(moment.ms).toLocalDateTime(clock.timeZone)
    return ChangeTime(at.date, at.time, clock.today())
}
