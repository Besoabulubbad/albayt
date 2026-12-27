package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.PersonId
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.ui.ScreenViewModel

/**
 * «المحجوبون», over the person's own account ([OwnAccount]; docs/specs/realtime.md).
 *
 * - **The list is the account's,** and holds in every live. A person leaves the page when the service has let them go,
 *   and not at the press.
 * - **«ألغِ الحجب» asks nothing first:** it takes nothing away, and the same person can be blocked again from their
 *   next message. One at a time: a press while one is on its way changes nothing.
 * - **A failure** is said in its cause's line with «أعد المحاولة» (docs/specs/errors.md).
 * - **Nobody is signed in** (here or by a deletion elsewhere): the page leaves.
 *
 * Nothing is counted of it: whom a person blocked is theirs (tracking plan, rule 2).
 */
class BlockedViewModel(private val account: OwnAccount) :
    ScreenViewModel<BlockedUiState, BlockedIntent, BlockedEffect>(BlockedUiState(account.state.value.blocked)) {

    /** Whom «أعد المحاولة» asks for again. */
    private var last: PersonId? = null
    private var failures = 0
    private var left = false

    init {
        launch {
            account.state.collect { own ->
                setState { copy(people = own.blocked) }
                if (own.account == null) leave()
            }
        }
    }

    override fun handle(intent: BlockedIntent) {
        when (intent) {
            BlockedIntent.Back -> leave()
            is BlockedIntent.Unblock -> unblock(intent.person)
            BlockedIntent.Retry -> last?.takeIf { currentState.failed != null }?.let(::unblock)
        }
    }

    private fun leave() {
        if (left) return
        left = true
        sendEffect(BlockedEffect.Back)
    }

    private fun unblock(person: PersonId) {
        if (currentState.asked != null) return
        last = person
        setState { copy(asked = person, failed = null) }
        launch {
            when (val answer = account.unblock(person)) {
                is Answer.Done -> {
                    failures = 0
                    setState { copy(asked = null) }
                }
                is Answer.Refused -> when (answer.why) {
                    // Let go already, on another phone, or nobody is signed in any more: the account says which.
                    AccountRefusal.AlreadySo,
                    AccountRefusal.NeedsAccount,
                    -> setState { copy(asked = null) }
                    // No refusal of a block's: a fault of the app, not of the person.
                    AccountRefusal.NameTooShort,
                    AccountRefusal.NameTooLong,
                    AccountRefusal.NoSuchPicture,
                    AccountRefusal.AnOwnerStays,
                    -> failed(Cause.Unexpected)
                }
                is Answer.Failed -> failed(answer.cause)
            }
        }
    }

    override fun failed(cause: Cause) {
        if (currentState.asked == null) return super.failed(cause)
        val again = failures > 0
        failures++
        setState { copy(asked = null, failed = Problem.of(cause, again)) }
    }
}
