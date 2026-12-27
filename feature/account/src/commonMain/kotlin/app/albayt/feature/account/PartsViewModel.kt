package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PersonId
import app.albayt.core.live.takesFromPeople
import app.albayt.core.navigation.HouseChosenKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.Session

/**
 * «ما هو مفتوح» (design v10 O6; ADR 0040), over the seam's [House]: each part of the app that can be opened, for
 * nobody, for people named or for everyone.
 *
 * - **The service decides.** A press changes nothing on the page by itself: the segment chosen is the state the
 *   service last said, and the seam has the new one before the answer.
 * - **Opening a part asks nothing.** Taking it from those who have it, or letting go of those named for it, is asked
 *   about first ([takesFromPeople]), as taking a role is (O4b).
 * - **One change at a time.** While one is on its way no other press is taken.
 */
class PartsViewModel(session: Session, house: House) :
    OwnerSetsViewModel<PartsUiState, PartsIntent, PartsEffect>(
        PartsUiState(
            closed = closedFor(session.state.value, house.state.value.parts != null),
            parts = partsShown(house.state.value.parts),
        ),
        session,
        house,
    ) {

    private var again: (() -> Unit)? = null

    init {
        follow()
    }

    override fun reads(state: HouseState) = state.parts != null

    override fun knows(state: HouseState) = !state.parts.isNullOrEmpty()

    override fun fetching(now: Fetching) = setState { copy(fetching = now) }

    override fun show(state: HouseState, closed: HouseRefusal?) = setState {
        if (closed != null) {
            PartsUiState(closed = closed)
        } else {
            val parts = partsShown(state.parts)
            copy(
                closed = null,
                parts = parts,
                // A question about a state the part is no longer in has nothing left to ask.
                question = question?.takeIf { asked ->
                    asked.busy || parts.any { it.part == asked.part.part && it.to == asked.part.to }
                },
            )
        }
    }

    override fun handle(intent: PartsIntent) {
        when (intent) {
            PartsIntent.Back -> sendEffect(PartsEffect.Back)
            PartsIntent.Shown -> cameToTheFront()
            PartsIntent.Retry -> ask()
            is PartsIntent.Open -> open(intent.part, intent.to)
            is PartsIntent.Answer -> answer(intent.change)
            PartsIntent.RetryChange -> if (currentState.said is PartSaid.Failed) again?.invoke()
            is PartsIntent.OpenPeople -> openPeople(intent.part)
        }
    }

    private fun openPeople(part: AppPart) {
        if (currentState.parts.any { it.part == part && it.to == OpenFor.People }) {
            sendEffect(PartsEffect.Open(HouseChosenKey(part.id.value)))
        }
    }

    /** A change is on its way, or a question is open: nothing else is asked meanwhile. */
    private fun busy() = currentState.question != null || currentState.said is PartSaid.Saving

    private fun open(part: AppPart, to: OpenFor) {
        val shown = currentState.parts.firstOrNull { it.part == part } ?: return
        if (busy() || shown.to == to) return
        changeAnswered()
        if (takes(shown, to)) setState { copy(question = PartQuestion(shown, to), said = null) } else set(part, to)
    }

    /** The rule asks of the people named; the page needs only whether there are any. */
    private fun takes(shown: PartShown, to: OpenFor): Boolean {
        val was = if (shown.to == OpenFor.People) {
            PartAccess.Chosen(List(shown.people) { PersonId("$it") }.toSet())
        } else {
            shown.to.access()
        }
        return takesFromPeople(was, to.access())
    }

    private fun set(part: AppPart, to: OpenFor) {
        again = { set(part, to) }
        setState { copy(said = PartSaid.Saving(part)) }
        write {
            when (val answer = house.setPart(part.id, to.access())) {
                is Answer.Done -> {
                    changeAnswered()
                    setState { copy(said = null) }
                }
                is Answer.Refused -> notChanged(part, answer.why)
                is Answer.Failed -> changeLost(answer.cause)
            }
        }
    }

    private fun answer(change: Boolean) {
        val question = currentState.question?.takeUnless { it.busy } ?: return
        if (!change) return setState { copy(question = null) }
        setState { copy(question = question.copy(busy = true, failed = null)) }
        write {
            when (val answer = house.setPart(question.part.part.id, question.to.access())) {
                is Answer.Done -> {
                    changeAnswered()
                    setState { copy(question = null) }
                }
                is Answer.Refused -> notChanged(question.part.part, answer.why)
                is Answer.Failed -> changeLost(answer.cause)
            }
        }
    }

    /** The service would not. A role that is gone closes the page; any other reason is said under the part. */
    private fun notChanged(part: AppPart, why: HouseRefusal) {
        changeAnswered()
        if (why.closesThePage) refuse(why) else setState { copy(question = null, said = PartSaid.Refused(part, why)) }
    }

    override val changing: Boolean
        get() = currentState.question?.busy == true || currentState.said is PartSaid.Saving

    override fun changeLost(cause: Cause) {
        val problem = changeFailed(cause)
        setState {
            val saving = said as? PartSaid.Saving
            when {
                question?.busy == true -> copy(question = question.copy(busy = false, failed = problem))
                saving != null -> copy(said = PartSaid.Failed(saving.part, problem))
                else -> this
            }
        }
    }
}

/** Whether this no is about who asks, so that the page is not theirs, and not about what was asked. */
internal val HouseRefusal.closesThePage: Boolean
    get() = this == HouseRefusal.NeedsAccount || this == HouseRefusal.NotForYourRole
