package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.PersonId
import app.albayt.core.live.RequestRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.Session
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/**
 * One request to become a reciter, for one who answers it (an owner, a «مشرف أول»; ADR 0054): the whole request,
 * its conversation, «اقبل» and «اعتذر». [person] is whose request it is, as the page's key holds it.
 *
 * - **The service decides.** «اقبل» gives the reciter's role through the rule that gives any role, so the record of
 *   changes gains its line; if that rule refuses, the request is not accepted and the page says so. «اعتذر» may
 *   carry a sentence. Each is asked about first, and each refusal the rules give is said in its own sentence.
 * - **Either side writes while the request is open,** and nobody after its answer.
 * - **A request that is no longer there** (taken back by its person, or thirty days past its answer) says so.
 *
 * Nothing is counted here (tracking plan, rule 6).
 */
@Suppress("TooManyFunctions") // one for each thing the page can be asked, and one for each answer
class RequestAnswerViewModel(
    person: String,
    private val session: Session,
    private val requests: RecitingRequests,
    private val clock: AppClock,
    notices: Notices = NoService.notices,
) : ScreenViewModel<RequestAnswerUiState, RequestAnswerIntent, RequestAnswerEffect>(
    // The request's person is told, on their own phones, wherever the service tells phones at all.
    RequestAnswerUiState(told = notices.state.value != NoticesState.NotHere),
) {

    private val of = PersonId(person)
    private val again = LiveNumbers().askToReciteAgainAfter
    private var asked = false
    private var closedByService: RequestRefusal? = null
    private var seen = session.state.value to requests.state.value
    private var asking: Job? = null
    private var askFailures = 0
    private var sayFailures = 0
    private var acceptFailures = 0
    private var declineFailures = 0

    init {
        setState { follow() }
        launch {
            combine(session.state, requests.state, ::Pair).collect { now ->
                if (now != seen) closedByService = null
                seen = now
                setState { follow() }
            }
        }
    }

    override fun handle(intent: RequestAnswerIntent) {
        when (intent) {
            RequestAnswerIntent.Back -> sendEffect(RequestAnswerEffect.Back)
            RequestAnswerIntent.Shown -> ask()
            is RequestAnswerIntent.Wrote -> wrote(intent.text)
            RequestAnswerIntent.Say -> say()
            RequestAnswerIntent.AskAccept -> if (mayAnswer()) setState { copy(accepting = AcceptSheet()) }
            is RequestAnswerIntent.AnswerAccept -> answerAccept(intent.accept)
            RequestAnswerIntent.AskDecline -> if (mayAnswer()) setState { copy(declining = DeclineSheet()) }
            is RequestAnswerIntent.SentenceTyped -> sentenceTyped(intent.text)
            is RequestAnswerIntent.AnswerDecline -> answerDecline(intent.decline)
        }
    }

    private fun page(): RequestPage? = seen.second.toAnswer?.firstOrNull { it.person.id == of }

    private fun RequestAnswerUiState.open(): Boolean = (stage as? AnswerStage.Shown)?.standing is RequestStanding.Open

    /** It is open, and nothing is being asked: it may be answered. */
    private fun mayAnswer(): Boolean {
        val state = currentState
        return state.closed == null && state.open() && state.accepting == null && state.declining == null
    }

    private fun RequestAnswerUiState.follow(): RequestAnswerUiState {
        val closed = answersClosed(seen.first, seen.second) ?: closedByService
        val page = page().takeIf { closed == null }
        val standing = page?.standing(clock, again)
        val stage = when {
            page != null && standing != null -> AnswerStage.Shown(
                name = page.person.named(),
                picture = page.person.picture,
                since = LocalDate.fromEpochDays(page.memberSince.epochDay),
                standing = standing,
            )
            asked -> AnswerStage.Gone
            stage is AnswerStage.Unknown -> stage
            else -> AnswerStage.Asking
        }
        val open = standing is RequestStanding.Open
        return copy(
            closed = closed,
            stage = stage,
            form = page?.form ?: RequestForm(),
            conversation = page?.lines(forThePerson = false, clock).orEmpty(),
            composer = if (open) composer else Composer(),
            // A question about a request that is no longer open has nothing left to ask.
            accepting = accepting.takeIf { open },
            declining = declining.takeIf { open },
        )
    }

    private fun ask() {
        if (answersClosed(seen.first, seen.second) != null) return
        asking?.cancel()
        if (currentState.stage is AnswerStage.Unknown) setState { copy(stage = AnswerStage.Asking) }
        asking = launch {
            when (val answer = requests.refresh()) {
                is Answer.Done -> {
                    asked = true
                    askFailures = 0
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
        val problem = Problem.of(cause, again = askFailures > 0)
        askFailures++
        setState {
            if (stage is AnswerStage.Shown) copy(stale = problem) else copy(stage = AnswerStage.Unknown(problem))
        }
    }

    // ---- The conversation

    private fun wrote(text: String) {
        val state = currentState
        if (!state.open() || state.composer.sending) return
        setState { copy(composer = Composer(text.take(Said.LONGEST)), refused = null) }
    }

    private fun say() {
        val state = currentState
        val text = state.composer.text.trim()
        if (state.closed != null || !state.open()) return
        if (state.composer.sending || text.isEmpty()) return
        setState { copy(composer = composer.copy(sending = true, failed = null), refused = null) }
        launch {
            when (val answer = requests.say(of, text)) {
                is Answer.Done -> {
                    sayFailures = 0
                    setState { follow().copy(composer = Composer()) }
                }
                is Answer.Refused -> {
                    setState { copy(composer = composer.copy(sending = false)) }
                    refused(answer.why)
                }
                is Answer.Failed -> notSaid(answer.cause)
            }
        }
    }

    private fun notSaid(cause: Cause) {
        val problem = Problem.of(cause, again = sayFailures > 0)
        sayFailures++
        setState { copy(composer = Composer(composer.text, failed = problem)) }
    }

    // ---- The answer

    private fun answerAccept(accept: Boolean) {
        val sheet = currentState.accepting ?: return
        if (sheet.busy) return
        if (!accept) {
            setState { copy(accepting = null) }
            return
        }
        setState { copy(accepting = AcceptSheet(busy = true), refused = null) }
        launch {
            when (val answer = requests.accept(of)) {
                is Answer.Done -> {
                    acceptFailures = 0
                    setState { follow().copy(accepting = null) }
                }
                is Answer.Refused -> {
                    setState { copy(accepting = null) }
                    refused(answer.why)
                }
                is Answer.Failed -> notAccepted(answer.cause)
            }
        }
    }

    private fun notAccepted(cause: Cause) {
        val problem = Problem.of(cause, again = acceptFailures > 0)
        acceptFailures++
        setState { copy(accepting = accepting?.let { AcceptSheet(failed = problem) }) }
    }

    private fun sentenceTyped(text: String) {
        val sheet = currentState.declining ?: return
        if (sheet.busy) return
        setState { copy(declining = DeclineSheet(text.take(Said.LONGEST))) }
    }

    private fun answerDecline(decline: Boolean) {
        val sheet = currentState.declining ?: return
        if (sheet.busy) return
        if (!decline) {
            setState { copy(declining = null) }
            return
        }
        setState { copy(declining = sheet.copy(busy = true, failed = null), refused = null) }
        launch {
            when (val answer = requests.decline(of, sheet.text.trim().takeIf(String::isNotEmpty))) {
                is Answer.Done -> {
                    declineFailures = 0
                    setState { follow().copy(declining = null) }
                }
                is Answer.Refused -> {
                    setState { copy(declining = null) }
                    refused(answer.why)
                }
                is Answer.Failed -> notDeclined(answer.cause)
            }
        }
    }

    private fun notDeclined(cause: Cause) {
        val problem = Problem.of(cause, again = declineFailures > 0)
        declineFailures++
        setState { copy(declining = declining?.copy(busy = false, failed = problem)) }
    }

    /**
     * The rules' own no. Most mean that something changed under the page (its person took the request back,
     * another answered first), so the service is asked what is so, and the reason is said in its own sentence.
     */
    private fun refused(why: RequestRefusal) {
        when (why) {
            RequestRefusal.NeedsAccount, RequestRefusal.NotYours, RequestRefusal.OnlyThoseWhoAnswer ->
                closedByService = why
            RequestRefusal.AlreadySo -> Unit
            // No page asks for the room yet: a page that did is at fault.
            RequestRefusal.RoomClosed -> {
                super.failed(Cause.Unexpected)
                return
            }
            else -> setState { copy(refused = why) }
        }
        setState { follow() }
        ask()
    }

    /** Work of this page that threw what nothing caught: it is said where it was asked, and nothing is left turning. */
    override fun failed(cause: Cause) {
        val state = currentState
        when {
            state.accepting?.busy == true -> notAccepted(cause)
            state.declining?.busy == true -> notDeclined(cause)
            state.composer.sending -> notSaid(cause)
            state.stage == AnswerStage.Asking -> notAsked(cause)
            else -> super.failed(cause)
        }
    }
}
