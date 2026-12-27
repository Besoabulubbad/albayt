package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.navigation.HouseAccountsKey
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.Session

/**
 * The people a part is open for by name (O6, «غيّرهم»), over the seam's [House]. The page is opened for a part's id;
 * who they are is asked of the service. "People are chosen on their own page" (the brief, 8b): a row opens its
 * person's page, where the switch is, and «اختر من الحسابات» opens the accounts for one who is not here yet.
 *
 * The list is asked for again when the page comes back to the front, and when the part changes under it.
 */
class ChosenViewModel(private val part: String, session: Session, house: House) :
    OwnerSetsViewModel<ChosenUiState, ChosenIntent, ChosenEffect>(
        ChosenUiState(
            closed = closedFor(session.state.value, house.state.value.parts != null),
            part = AppPart.of(PartId(part)),
            to = accessOf(house.state.value, part)?.let(OpenFor::of),
        ),
        session,
        house,
    ) {

    private var access: PartAccess? = accessOf(house.state.value, part)

    init {
        follow()
    }

    override fun reads(state: HouseState) = state.parts != null

    override fun knows(state: HouseState) = currentState.people != null

    override fun fetching(now: Fetching) = setState { copy(fetching = now) }

    override suspend fun asked(): Answer<Unit, HouseRefusal> =
        when (val answer = house.chosen(PartId(part))) {
            is Answer.Done -> {
                show(answer.value)
                Answer.Done(Unit)
            }
            // There is no such part: that is what the page says, and it is nobody's role that is in question.
            is Answer.Refused -> if (answer.why == HouseRefusal.NoSuchPart) {
                show(emptyList())
                Answer.Done(Unit)
            } else {
                answer
            }
            is Answer.Failed -> answer
        }

    private fun show(rows: List<PersonRow>) = setState { copy(people = rows.map { line(it, browses = true) }) }

    override fun show(state: HouseState, closed: HouseRefusal?) {
        val now = accessOf(state, part)
        val changed = now != access
        access = now
        setState {
            if (closed != null) {
                ChosenUiState(closed = closed, part = this.part)
            } else {
                copy(closed = null, to = now?.let(OpenFor::of))
            }
        }
        // Someone else named a person or took a name off while the page stood open.
        if (changed && closed == null) ask()
    }

    override fun handle(intent: ChosenIntent) {
        when (intent) {
            ChosenIntent.Back -> sendEffect(ChosenEffect.Back)
            ChosenIntent.Shown -> cameToTheFront()
            ChosenIntent.Retry -> ask()
            is ChosenIntent.Open -> if (currentState.people?.any { it.number == intent.number } == true) {
                sendEffect(ChosenEffect.Open(HousePersonKey(intent.number)))
            }
            ChosenIntent.OpenAccounts ->
                if (currentState.closed == null) sendEffect(ChosenEffect.Open(HouseAccountsKey))
        }
    }

    /** This page changes nothing by itself. */
    override val changing = false

    override fun changeLost(cause: Cause) = Unit

    private companion object {
        fun accessOf(state: HouseState, part: String): PartAccess? =
            state.parts?.firstOrNull { it.id.value == part }?.access
    }
}
