package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.RequestRefusal
import app.albayt.core.navigation.HouseRequestKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/**
 * «طلبات التلاوة»: the requests to become a reciter, for those who may give that role (an owner, a «مشرف أول»;
 * ADR 0054), over the seam's [RecitingRequests]. Newest first, as the service gives them.
 *
 * - **Whom it is for is the seam's to say** ([RequestsState.toAnswer] is null for anyone who answers none). For
 *   anyone else the page is closed, in the rules' reason, and asks the service for nothing.
 * - **The list is asked for** when the page opens and each time it comes back to the front, since nothing tells a
 *   phone of a new request yet. The list that was known stays while it is asked again, and when it cannot be.
 *
 * Nothing is counted here: the screens of a person who holds a role have no name (tracking plan, rule 6).
 */
class RequestsViewModel(
    private val session: Session,
    private val requests: RecitingRequests,
    private val clock: AppClock,
    notices: Notices = NoService.notices,
) : ScreenViewModel<RequestsUiState, RequestsIntent, RequestsEffect>(
    RequestsUiState(notice = notices.state.value.line()),
) {

    private var asked = false
    private var closedByService: RequestRefusal? = null
    private var seen = session.state.value to requests.state.value
    private var asking: Job? = null
    private var failures = 0

    init {
        setState { follow() }
        launch {
            combine(session.state, requests.state, ::Pair).collect { now ->
                if (now != seen) closedByService = null
                seen = now
                setState { follow() }
            }
        }
        launch { notices.state.collect { setState { copy(notice = it.line()) } } }
    }

    override fun handle(intent: RequestsIntent) {
        when (intent) {
            RequestsIntent.Back -> sendEffect(RequestsEffect.Back)
            RequestsIntent.Shown -> ask()
            // A closed page opens nothing.
            is RequestsIntent.Open ->
                if (currentState.closed == null) sendEffect(RequestsEffect.Open(HouseRequestKey(intent.person)))
        }
    }

    private fun RequestsUiState.follow(): RequestsUiState {
        val closed = answersClosed(seen.first, seen.second) ?: closedByService
        val known = seen.second.toAnswer
        return copy(
            closed = closed,
            requests = when {
                closed != null || known == null -> RequestList.Asking
                // A list the phone has is shown at once; an empty one only once the service has said it is empty.
                asked || known.isNotEmpty() -> RequestList.Known(known.map { it.row(clock) })
                requests is RequestList.Failed -> requests
                else -> RequestList.Asking
            },
        )
    }

    private fun ask() {
        if (answersClosed(seen.first, seen.second) != null) return
        asking?.cancel()
        if (currentState.requests is RequestList.Failed) setState { copy(requests = RequestList.Asking) }
        asking = launch {
            when (val answer = requests.refresh()) {
                is Answer.Done -> {
                    asked = true
                    failures = 0
                    setState { follow().copy(stale = null) }
                }
                is Answer.Refused -> {
                    closedByService = answer.why
                    setState { follow().copy(stale = null) }
                }
                is Answer.Failed -> notAsked(answer.cause)
            }
        }
    }

    private fun notAsked(cause: Cause) {
        val problem = Problem.of(cause, again = failures > 0)
        failures++
        setState {
            if (requests is RequestList.Known) copy(stale = problem) else copy(requests = RequestList.Failed(problem))
        }
    }

    /** Work of this page that threw what nothing caught: the list says so, and nothing is left asking. */
    override fun failed(cause: Cause) {
        if (currentState.requests is RequestList.Asking) notAsked(cause) else super.failed(cause)
    }
}

/**
 * Why the pages of those who answer are closed to the person on this phone, or null when they are theirs. The app
 * only shows or hides: the service decides each request.
 */
internal fun answersClosed(session: SessionState, state: RequestsState): RequestRefusal? = when {
    session !is SessionState.SignedIn || !state.served -> RequestRefusal.NeedsAccount
    state.toAnswer == null -> RequestRefusal.OnlyThoseWhoAnswer
    else -> null
}

/** A person as a line names them: the name they chose, or that they have chosen none yet. */
internal fun Face.named(): PersonName = name?.let { PersonName.Chosen(it) } ?: PersonName.NotChosen

internal fun RequestPage.row(clock: AppClock) = RequestRow(
    person = person.id.value,
    name = person.named(),
    picture = person.picture,
    since = LocalDate.fromEpochDays(memberSince.epochDay),
    firstWords = firstWords(form.wouldRecite),
    state = request.state,
    at = changeTime(request.since, clock),
)
