package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.Said
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine

/**
 * «طلبك أن تتلو»: a member's own request to become a reciter (ADR 0054), over the seam's [RecitingRequests]
 * (docs/specs/realtime.md). No frame of the design draws it; its look is from pieces that exist
 * (docs/specs/screens/account.md, "The request to recite").
 *
 * - **The service decides, and the page follows the seam.** A press changes nothing by itself. Every answer is one
 *   of three: done, which shows the request as the service now has it; refused, said in the rules' own reason; or
 *   failed, by one of the nine causes, said in that cause's line with «أعد المحاولة».
 * - **The page asks the service what is so each time it comes to the front,** whether or not this phone is told of
 *   an answer or a message ([notices]): what was known stays while it is asked again, and when it cannot be. Its
 *   lines say whether a notice comes to this phone, and never promise one that will not.
 * - **What is typed is kept from each key** ([keep]): it is written with [write], so it outlives the page, and a
 *   person who leaves finds the fields as they left them (docs/specs/errors.md, "A write outlives its page"). One
 *   writing at a time; the newest words are the ones kept last.
 * - **Whom it is for:** a signed-in person with no role, and a person whose request was answered, who reads the
 *   answer here for as long as the service keeps it. For anyone else the page is [RecitingRequestUiState.closed].
 *
 * Counted: the screen's name alone (`reciting_request`, tracking plan v3.17). Nothing of a request is an event.
 */
@Suppress("TooManyFunctions") // one for each thing the page can be asked, and one for each answer
class RecitingRequestViewModel(
    private val session: Session,
    private val requests: RecitingRequests,
    private val clock: AppClock,
    notices: Notices = NoService.notices,
) : ScreenViewModel<RecitingRequestUiState, RecitingRequestIntent, RecitingRequestEffect>(
    RecitingRequestUiState(timeZone = clock.timeZone.id, notice = notices.state.value.line()),
) {
    private val again = LiveNumbers().askToReciteAgainAfter

    /** The service answered what is so, at least once since this page was made. */
    private var asked = false

    /** The service's own no to the page itself: it holds until the seam says something new. */
    private var closedByService: RequestRefusal? = null
    private var seen = session.state.value to requests.state.value

    /** What the fields hold while the request is being written: the person's own keys win over what was kept. */
    private var draft: RequestForm? = null
    private var pending: RequestForm? = null
    private var keeping = false
    private var asking: Job? = null
    private var failures = 0
    private var askFailures = 0
    private var sayFailures = 0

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

    override fun handle(intent: RecitingRequestIntent) {
        when (intent) {
            RecitingRequestIntent.Back -> sendEffect(RecitingRequestEffect.Back)
            RecitingRequestIntent.Shown -> ask()
            RecitingRequestIntent.Begin -> begin()
            is RecitingRequestIntent.Typed -> typed(intent.question, intent.text)
            RecitingRequestIntent.Send -> send()
            RecitingRequestIntent.Retry -> retry()
            RecitingRequestIntent.AskTakeBack -> askTakeBack()
            is RecitingRequestIntent.AnswerTakeBack -> answerTakeBack(intent.takeBack)
            RecitingRequestIntent.TakenBackShown -> setState { copy(takenBack = false) }
            is RecitingRequestIntent.Wrote -> wrote(intent.text)
            RecitingRequestIntent.Say -> say()
        }
    }

    // ---- What the seam says

    private fun signedIn(): SessionState.SignedIn? = seen.first as? SessionState.SignedIn

    /** The page as the seam now has it, with what the person is in the middle of kept. */
    private fun RecitingRequestUiState.follow(): RecitingRequestUiState {
        val mine = seen.second.mine?.takeIf { it.request.state != RequestState.TakenBack }
        val standing = mine?.standing(clock, again)
        val stage = when {
            mine == null -> unknownOr(stage)
            standing == null -> RecitingStage.Writing
            else -> RecitingStage.Sent(standing)
        }
        draft = if (stage == RecitingStage.Writing) draft ?: mine?.form else null
        val open = standing is RequestStanding.Open
        return copy(
            closed = closedFor(mine),
            stage = stage,
            form = draft ?: mine?.form ?: RequestForm(),
            conversation = mine?.lines(forThePerson = true, clock).orEmpty(),
            // Nothing is written after the answer, and what was being written goes with the conversation.
            composer = if (open) composer else Composer(),
            takingBack = takingBack && (open || stage == RecitingStage.Writing),
            draftFailed = draftFailed.takeIf { stage == RecitingStage.Writing },
        )
    }

    /** Why the page is not this person's, or null when it is. */
    private fun closedFor(mine: RequestPage?): RequestRefusal? {
        val who = signedIn()
        return when {
            who == null || !seen.second.served -> RequestRefusal.NeedsAccount
            closedByService != null -> closedByService
            // A person who holds a role has one request to read at most: the one that was answered.
            asked && mine == null && who.account.role != Role.Member -> RequestRefusal.HoldsARole
            else -> null
        }
    }

    /** With no request on the phone: there is none, once the service has said so; until then it is not known. */
    private fun unknownOr(shown: RecitingStage): RecitingStage = when {
        asked -> RecitingStage.None
        shown is RecitingStage.Unknown -> shown
        else -> RecitingStage.Asking
    }

    /** The service is asked what is so now. What is known stays while it is, and when it cannot be. */
    private fun ask() {
        if (signedIn() == null || !seen.second.served) return
        asking?.cancel()
        if (currentState.stage is RecitingStage.Unknown) setState { copy(stage = RecitingStage.Asking) }
        asking = launch {
            when (val answer = requests.refresh()) {
                is Answer.Done -> {
                    asked = true
                    askFailures = 0
                    setState { follow().copy(stale = null) }
                }
                is Answer.Refused -> {
                    asked = true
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
            // With nothing known the page says so in full; with a request on the page, in a line over it.
            if (stage == RecitingStage.Asking || stage is RecitingStage.Unknown) {
                copy(stage = RecitingStage.Unknown(problem))
            } else {
                copy(stale = problem)
            }
        }
    }

    // ---- Writing

    private fun begin() {
        val state = currentState
        val may = state.stage == RecitingStage.None ||
            ((state.stage as? RecitingStage.Sent)?.standing as? RequestStanding.Declined)?.mayAskAgain == true
        if (!may || state.work != null || state.closed != null) return
        working(RecitingWork.Beginning)
        launch {
            when (val answer = requests.begin()) {
                is Answer.Done -> {
                    draft = answer.value.form
                    done()
                }
                is Answer.Refused -> refused(answer.why)
                is Answer.Failed -> failedAt(RecitingWork.Beginning, answer.cause)
            }
        }
    }

    private fun typed(question: RequestQuestion, text: String) {
        val state = currentState
        if (state.stage != RecitingStage.Writing || state.work != null) return
        val form = state.form.answered(question, text)
        if (form == state.form) return
        draft = form
        setState { copy(form = form, refused = null) }
        keep(form)
    }

    /**
     * Keeps [form] as what is written so far. It begins at the key and is done to its end though the page closes
     * (`write`); while one is on its way the newest words wait, and are kept next.
     */
    private fun keep(form: RequestForm) {
        pending = form
        if (keeping) return
        keeping = true
        write {
            try {
                while (true) {
                    val next = pending ?: break
                    pending = null
                    when (val answer = requests.write(next)) {
                        is Answer.Done -> setState { copy(draftFailed = null) }
                        // It was sent or taken back meanwhile: the seam says which, and the page follows it.
                        is Answer.Refused -> Unit
                        is Answer.Failed -> setState { copy(draftFailed = Problem.of(answer.cause)) }
                    }
                }
            } finally {
                keeping = false
            }
        }
    }

    private fun send() {
        val state = currentState
        if (state.stage != RecitingStage.Writing || state.work != null || !state.form.complete) return
        // The phone's own time zone goes with the days and hours, so that they mean one moment to whoever reads.
        val form = state.form.copy(timeZone = clock.timeZone.id)
        pending = null
        working(RecitingWork.Sending)
        launch {
            // What is sent is what the fields hold: it is kept first, and then sent.
            val answer = when (val kept = requests.write(form)) {
                is Answer.Done -> requests.send()
                else -> kept
            }
            when (answer) {
                is Answer.Done -> {
                    done()
                    // An answer will come to it: the moment to ask for the phone's leave to say so.
                    sendEffect(RecitingRequestEffect.Sent)
                }
                is Answer.Refused -> refused(answer.why)
                is Answer.Failed -> failedAt(RecitingWork.Sending, answer.cause)
            }
        }
    }

    // ---- Taking it back

    private fun askTakeBack() {
        val state = currentState
        val stage = state.stage
        val may = stage == RecitingStage.Writing || (stage as? RecitingStage.Sent)?.standing is RequestStanding.Open
        if (may && state.work == null) setState { copy(takingBack = true) }
    }

    private fun answerTakeBack(takeBack: Boolean) {
        if (!currentState.takingBack) return
        setState { copy(takingBack = false) }
        if (takeBack) takeBack()
    }

    private fun takeBack() {
        if (currentState.work != null) return
        pending = null
        working(RecitingWork.TakingBack)
        launch {
            when (val answer = requests.takeBack()) {
                is Answer.Done -> {
                    draft = null
                    failures = 0
                    setState { follow().copy(work = null, takenBack = true, draftFailed = null) }
                }
                is Answer.Refused -> refused(answer.why)
                is Answer.Failed -> failedAt(RecitingWork.TakingBack, answer.cause)
            }
        }
    }

    // ---- The conversation

    private fun wrote(text: String) {
        val state = currentState
        // Nothing is written after the answer: the field is not there, and a key that arrives late changes nothing.
        val open = (state.stage as? RecitingStage.Sent)?.standing is RequestStanding.Open
        if (!open || state.composer.sending) return
        setState { copy(composer = Composer(text.take(Said.LONGEST)), refused = null) }
    }

    private fun say() {
        val state = currentState
        val text = state.composer.text.trim()
        val me = signedIn()?.account?.id
        val open = (state.stage as? RecitingStage.Sent)?.standing is RequestStanding.Open
        if (me == null || !open) return
        if (state.composer.sending || text.isEmpty()) return
        setState { copy(composer = composer.copy(sending = true, failed = null), refused = null) }
        launch {
            when (val answer = requests.say(me, text)) {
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

    /** The line was not sent, and says so: its words stay in the field, to be sent again. */
    private fun notSaid(cause: Cause) {
        val problem = Problem.of(cause, again = sayFailures > 0)
        sayFailures++
        setState { copy(composer = Composer(composer.text, failed = problem)) }
    }

    // ---- Answers

    private fun working(work: RecitingWork) =
        setState { copy(work = work, failed = null, failedAt = null, refused = null) }

    private fun done() {
        failures = 0
        setState { follow().copy(work = null) }
    }

    /**
     * The rules' own no. Most mean that something changed under the page (an answer came first, a role was given),
     * so the service is asked what is so; the reason is said where it is a sentence of its own.
     */
    private fun refused(why: RequestRefusal) {
        when (why) {
            RequestRefusal.NeedsAccount, RequestRefusal.HoldsARole -> closedByService = why
            // It is so already: the seam says how it is, and nothing more is to be said.
            RequestRefusal.AlreadySo -> Unit
            // No page asks for the room yet: a page that did is at fault.
            RequestRefusal.RoomClosed -> {
                failedAt(currentState.work, Cause.Unexpected)
                return
            }
            else -> setState { copy(refused = why) }
        }
        setState { follow().copy(work = null) }
        ask()
    }

    private fun failedAt(work: RecitingWork?, cause: Cause) {
        val problem = Problem.of(cause, again = failures > 0)
        failures++
        setState { copy(work = null, failed = problem, failedAt = work) }
    }

    private fun retry() {
        val state = currentState
        when (state.failedAt) {
            RecitingWork.Beginning -> begin()
            RecitingWork.Sending -> send()
            RecitingWork.TakingBack -> takeBack()
            // What was typed could not be kept: the same words, again.
            null -> if (state.draftFailed != null && state.stage == RecitingStage.Writing) keep(state.form)
        }
    }

    /** Work of this page that threw what nothing caught: it is said where it was asked, and nothing is left turning. */
    override fun failed(cause: Cause) {
        val state = currentState
        when {
            state.work != null -> failedAt(state.work, cause)
            state.composer.sending -> notSaid(cause)
            state.stage == RecitingStage.Asking -> notAsked(cause)
            else -> super.failed(cause)
        }
    }
}
