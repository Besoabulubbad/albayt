package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.ui.ScreenViewModel
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

// «أخبار حسابك» (ADR 0054; no frame of the design draws it): whether this phone is told, by a notification, of what
// happens to its person's account. A page of الإعدادات, laid out as its other pages are, from pieces that exist.

/**
 * «أخبار حسابك».
 *
 * - [closed]: nothing tells this phone, so the page is nobody's: nobody is signed in, or the build's service tells no
 *   phone. Nothing else of it is drawn.
 * - [wanted]: the person's choice on this phone. [allowed]: whether the phone lets the app notify.
 * - [answers]: the person answers requests to recite, and is told of those too, which the page then lists.
 * - [working]: the service is being told of a choice; the switch waits for its answer.
 * - [failed]: why the service could not be told, and [failedOn] which choice it was, so that «أعد المحاولة» asks the
 *   same again. It is also why the phone could not be put on the service's list when the app last tried by itself.
 */
data class AccountNewsUiState(
    val closed: Boolean = true,
    val wanted: Boolean = false,
    val allowed: Boolean = false,
    val answers: Boolean = false,
    val working: Boolean = false,
    val failed: Problem? = null,
    val failedOn: Boolean = true,
) : UiState

sealed interface AccountNewsIntent : UiIntent {
    data object Back : AccountNewsIntent

    /** The switch «نبّهني على هذا الهاتف». */
    data class Choose(val on: Boolean) : AccountNewsIntent

    /** «أعد المحاولة» under a choice the service could not be told. */
    data object Retry : AccountNewsIntent

    /** «اسمح», where the phone does not let the app notify: the phone's own question, or its settings. */
    data object Allow : AccountNewsIntent

    /** The phone's leave may have changed: the person answered its question, or came back from its settings. */
    data object LeaveAnswered : AccountNewsIntent
}

sealed interface AccountNewsEffect : UiEffect {
    data object Back : AccountNewsEffect

    /** The page's route asks the phone for its leave. */
    data object AskLeave : AccountNewsEffect
}

/**
 * «أخبار حسابك», over the seam's [Notices] (docs/specs/realtime.md, "A phone is told").
 *
 * - **The service decides, and the page follows the seam.** A press on the switch changes nothing by itself: off is
 *   off once the service has taken this phone off its list, and on once it has the phone. A choice it could not be
 *   told stays as it was, and says why with «أعد المحاولة».
 * - **The phone's leave is the phone's.** Where it does not let the app notify, the page says so and offers «اسمح»;
 *   the choice itself is kept, and takes effect when the phone allows it.
 * - **Whom it is for:** a signed-in person, in a build whose service tells phones. For anyone else it is closed.
 *
 * Counted: nothing. Nothing of an account is an event (tracking plan, rule 6), and the page has no screen name.
 */
class AccountNewsViewModel(
    private val notices: Notices,
    requests: RecitingRequests,
) : ScreenViewModel<AccountNewsUiState, AccountNewsIntent, AccountNewsEffect>(
    AccountNewsUiState().following(notices.state.value, failures = 0)
        .copy(answers = requests.state.value.toAnswer != null),
) {
    private var failures = 0

    /** The line under the switch is about the person's own last choice, which the service could not be told. */
    private var choiceFailed = false

    init {
        launch {
            notices.state.collect { now ->
                // A choice that is being asked, or could not be, keeps its own line until it is asked again.
                setState { if (working || choiceFailed) seen(now) else following(now, failures) }
            }
        }
        launch { requests.state.collect { setState { copy(answers = it.toAnswer != null) } } }
    }

    override fun handle(intent: AccountNewsIntent) {
        when (intent) {
            AccountNewsIntent.Back -> sendEffect(AccountNewsEffect.Back)
            is AccountNewsIntent.Choose -> choose(intent.on)
            AccountNewsIntent.Retry -> choose(currentState.failedOn)
            AccountNewsIntent.Allow -> if (!currentState.closed) sendEffect(AccountNewsEffect.AskLeave)
            AccountNewsIntent.LeaveAnswered -> launch { notices.leaveAnswered() }
        }
    }

    private fun choose(on: Boolean) {
        val state = currentState
        if (state.closed || state.working) return
        choiceFailed = false
        setState { copy(working = true, failed = null) }
        // The choice is the person's, and is asked though the page closes at once.
        write {
            when (val answer = notices.want(on)) {
                is Answer.Done -> {
                    failures = 0
                    setState { following(notices.state.value, failures).copy(working = false) }
                }
                is Answer.Refused -> setState { copy(working = false) }
                is Answer.Failed -> failedWith(answer.cause, on)
            }
        }
    }

    private fun failedWith(cause: Cause, on: Boolean) {
        val problem = Problem.of(cause, again = failures > 0)
        failures++
        choiceFailed = true
        setState { seen(notices.state.value).copy(working = false, failed = problem, failedOn = on) }
    }
}

/** Why the service could not be given this phone when the app last tried by itself, or null. */
private fun NoticesState.failed(): Cause? = (this as? NoticesState.Here)?.failed

/** The page as the seam has it, with the line of a choice the person made kept as it is. */
private fun AccountNewsUiState.seen(now: NoticesState): AccountNewsUiState = when (now) {
    NoticesState.NotHere -> copy(closed = true)
    is NoticesState.Here -> copy(closed = false, wanted = now.wanted, allowed = now.allowed)
}

/** The page as the seam has it, with why the phone could not be given by itself, if it could not. */
private fun AccountNewsUiState.following(now: NoticesState, failures: Int): AccountNewsUiState =
    seen(now).copy(failed = now.failed()?.let { Problem.of(it, again = failures > 0) }, failedOn = true)
