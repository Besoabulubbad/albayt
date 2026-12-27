package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/**
 * «حساب» (design v10 O4, O4b, O4c), over the seam's [House] (docs/specs/realtime.md): one person as the one who asks
 * may see them, and their role given and taken. The page is opened for an account's [number]; who that is, what of
 * them may be seen and which roles may be given are asked of the service.
 *
 * - **The service decides.** A press changes nothing on the page by itself: the role shown is the one the service
 *   last said, and after every answer the person is asked for again, so the choices are the service's own.
 * - **Giving a role asks nothing** and is said in a line with «تراجع» for five seconds. **Taking one away or
 *   lowering it is asked about first** ([takesAway]; O4b), and so is taking ownership (O4c).
 * - **An answer is one of three.** Done is the role as it now is. A refusal is said in the rules' own reason, and
 *   the person is shown as the service has them. A failure is said in its cause's line with «أعد المحاولة», in the
 *   question if it was asked there and under the options otherwise.
 * - **A role changed by someone else while the page is open** arrives by the record of changes, which an owner is
 *   given whole: the page asks again, shows the role as it is, closes a question that no longer holds, and says
 *   so. A «مشرف أول» has no record: he learns of it at his next press, by the service's refusal.
 * - **A page that is no longer this person's to see** (their own role was taken, they signed out) is closed with
 *   the rules' reason and holds nothing of anyone.
 *
 * - **«مفتوح له» is an owner's alone** (O4): the seam gives the parts to nobody else. A switch asks the service and
 *   nothing before it, also when it takes the part away: the same switch gives it back. What it shows is the state
 *   the service last said.
 *
 * Nothing is counted here (tracking plan, rule 6).
 */
@Suppress("TooManyFunctions") // the page's two changes, a role and a part, each with its question, answer and failure
class PersonViewModel(
    private val number: String,
    private val session: Session,
    private val house: House,
) : ScreenViewModel<PersonUiState, PersonIntent, PersonEffect>(
    PersonUiState(closed = closedFor(session.state.value, house.state.value.finds)),
) {

    /** The service's own no, when it came as an answer: it holds until the seam says something new. */
    private var refusedBy: HouseRefusal? = null
    private var seen = session.state.value to house.state.value
    private var newest: RoleChange? = newestChange(house.state.value)

    /** The account the page shows, once the service said whose number this is. */
    private var person: PersonId? = null

    /** The role the page last knew the person to hold. */
    private var believed: Role? = null

    /** What «أعد المحاولة» under the options asks again. */
    private var again: (() -> Unit)? = null
    private var loading: Job? = null
    private var loadFailures = 0
    private var changeFailures = 0

    /** What «أعد المحاولة» under the switches asks again. */
    private var againPart: (() -> Unit)? = null

    init {
        launch {
            combine(session.state, house.state, ::Pair).collect { now ->
                val (who, state) = now
                val wasClosed = currentState.closed != null
                if (now != seen) refusedBy = null
                seen = now
                val closed = closedFor(who, state.finds) ?: refusedBy
                val line = newestChange(state)
                val grew = line != newest
                newest = line
                when {
                    closed != null -> close(closed)
                    wasClosed -> {
                        setState { copy(closed = null) }
                        load()
                    }
                    // Someone else gave or took this person's role while the page is open.
                    grew && line != null && line.of == person && line.by != me(who) -> changedElsewhere()
                }
                if (closed == null) setState { copy(parts = partsOf(state, person)) }
            }
        }
        load()
    }

    override fun handle(intent: PersonIntent) {
        when (intent) {
            PersonIntent.Back -> sendEffect(PersonEffect.Back)
            PersonIntent.Retry -> if (currentState.body is PersonBody.Failed) load()
            is PersonIntent.Choose -> choose(intent.role)
            PersonIntent.AskRemoveOwnership -> askRemoveOwnership()
            is PersonIntent.Answer -> answer(intent.take)
            PersonIntent.RetryChange -> if (currentState.failed != null && !busy()) again?.invoke()
            PersonIntent.Undo -> undo()
            PersonIntent.GivenShown -> setState { copy(given = null) }
            is PersonIntent.OfAPart -> ofAPart(intent)
        }
    }

    private fun ofAPart(intent: PersonIntent.OfAPart) = when (intent) {
        is PersonIntent.SwitchPart -> switchPart(intent.part, intent.open)
        PersonIntent.RetryPart ->
            if (currentState.partSaid is PartSaid.Failed && !busy()) againPart?.invoke() ?: Unit else Unit
    }

    private fun shownPerson(): PersonShown? = (currentState.body as? PersonBody.Shown)?.person

    /** A change is on its way, or a question is open: nothing else is asked meanwhile. */
    private fun busy(): Boolean =
        currentState.saving || currentState.question != null || currentState.partSaid is PartSaid.Saving

    /** A closed page holds nothing of anyone. */
    private fun close(why: HouseRefusal) {
        loading?.cancel()
        person = null
        believed = null
        again = null
        againPart = null
        setState { PersonUiState(closed = why, body = PersonBody.Asking) }
    }

    // Who this is.

    private fun load() {
        if (currentState.closed != null) return
        loading?.cancel()
        setState { PersonUiState() }
        loading = launch {
            when (val got = fetch()) {
                is Fetched.Row -> {
                    loadFailures = 0
                    show(got.row)
                }
                Fetched.Gone -> setState { copy(body = PersonBody.Gone) }
                is Fetched.Refused -> {
                    refusedBy = got.why
                    close(got.why)
                }
                is Fetched.Failed -> couldNotLoad(got.cause)
            }
        }
    }

    private fun couldNotLoad(cause: Cause) {
        val repeated = loadFailures > 0
        loadFailures++
        setState { copy(body = PersonBody.Failed(Problem.of(cause, repeated))) }
    }

    /** The account's number finds its own account, and may find others by a name that holds the same digits. */
    private suspend fun fetch(): Fetched = when (val answer = house.find(number)) {
        is Answer.Done ->
            answer.value.firstOrNull { it.number.digits == number }?.let { Fetched.Row(it) } ?: Fetched.Gone
        is Answer.Refused -> Fetched.Refused(answer.why)
        is Answer.Failed -> Fetched.Failed(answer.cause)
    }

    private fun show(row: PersonRow) {
        person = row.face.id
        believed = row.role
        val state = house.state.value
        setState { copy(body = PersonBody.Shown(shownOf(row, state.browses)), parts = partsOf(state, row.face.id)) }
        // An owner's phone that has not heard yet what is open asks, quietly: the switches come with the answer.
        if (state.parts?.isEmpty() == true) launch { house.refresh() }
    }

    /**
     * The person as the service has them now, under what the page shows. False when the service could not be asked:
     * the page then keeps what it has.
     */
    private suspend fun refresh(): Boolean = when (val got = fetch()) {
        is Fetched.Row -> {
            show(got.row)
            true
        }
        Fetched.Gone -> {
            setState { PersonUiState(body = PersonBody.Gone) }
            true
        }
        is Fetched.Refused -> {
            refusedBy = got.why
            close(got.why)
            true
        }
        is Fetched.Failed -> false
    }

    private fun changedElsewhere() {
        launch {
            val before = believed
            if (refresh() && believed != before && shownPerson() != null) {
                // A question about a role the person no longer holds has nothing left to ask.
                setState {
                    copy(
                        changedElsewhere = true,
                        question = question?.takeIf { it.busy },
                        given = null,
                        refused = null,
                        failed = null,
                    )
                }
            }
        }
    }

    // The role, given and taken.

    private fun choose(role: Role) {
        val shown = shownPerson() ?: return
        if (busy() || role == shown.role || role !in shown.choices) return
        if (takesAway(shown.role, role)) ask(RoleQuestion(shown.role, role)) else give(role, undo = true)
    }

    private fun askRemoveOwnership() {
        val shown = shownPerson() ?: return
        if (busy() || !shown.removesOwnership) return
        ask(RoleQuestion(shown.role, Role.Member))
    }

    private fun ask(question: RoleQuestion) {
        changeFailures = 0
        setState { said().copy(question = question) }
    }

    /** The page with nothing said on it of a change before this one. */
    private fun PersonUiState.said() = copy(failed = null, refused = null, changedElsewhere = false, given = null)

    /** Gives [role] with no question. [undo], the line that says so offers «تراجع». */
    private fun give(role: Role, undo: Boolean) {
        val id = person ?: return
        val before = shownPerson()?.role ?: return
        again = { give(role, undo) }
        setState { said().copy(saving = true) }
        launch {
            when (val answer = house.setRole(id, role)) {
                is Answer.Done -> {
                    changeFailures = 0
                    settle(answer.value)
                    setState { copy(saving = false, given = RoleGiven(role, before).takeIf { undo }) }
                }
                is Answer.Refused -> notGiven(answer.why)
                is Answer.Failed -> changeFailed(answer.cause)
            }
        }
    }

    private fun undo() {
        val given = currentState.given ?: return
        if (busy()) return
        give(given.before, undo = false)
    }

    private fun answer(take: Boolean) {
        val question = currentState.question?.takeUnless { it.busy } ?: return
        if (take) take(question) else setState { copy(question = null) }
    }

    /** The question was answered with yes: the role is asked for, and the sheet stays until it is answered. */
    private fun take(question: RoleQuestion) {
        val id = person ?: return
        setState { said().copy(question = question.copy(busy = true, failed = null)) }
        launch {
            when (val answer = house.setRole(id, question.to)) {
                is Answer.Done -> {
                    changeFailures = 0
                    settle(answer.value)
                    setState { copy(question = null) }
                }
                is Answer.Refused -> notGiven(answer.why)
                is Answer.Failed -> changeFailed(answer.cause)
            }
        }
    }

    // The parts of the app, opened and closed for this person (O4, «مفتوح له»).

    private fun switchPart(part: AppPart, open: Boolean) {
        val shown = currentState.parts.firstOrNull { it.part == part } ?: return
        if (busy() || shown.to == OpenFor.Everyone || shown.theirs == open) return
        val id = person ?: return
        againPart = { switchPart(part, open) }
        setState { copy(partSaid = PartSaid.Saving(part)) }
        write {
            when (val answer = house.setPartFor(part.id, id, open)) {
                is Answer.Done -> {
                    changeFailures = 0
                    setState { copy(partSaid = null) }
                }
                is Answer.Refused -> partRefused(part, answer.why)
                is Answer.Failed -> partFailed(answer.cause)
            }
        }
    }

    /** The service would not: a role that is gone closes the page; else the reason is said, and who this is asked. */
    private suspend fun partRefused(part: AppPart, why: HouseRefusal) {
        if (why.closesThePage) {
            refusedBy = why
            close(why)
        } else {
            setState { copy(partSaid = PartSaid.Refused(part, why)) }
            refresh()
        }
    }

    private fun partFailed(cause: Cause) {
        val repeated = changeFailures > 0
        changeFailures++
        val problem = Problem.of(cause, repeated)
        setState { copy(partSaid = partSaid?.let { PartSaid.Failed(it.part, problem) }) }
    }

    /** The change was made: the person is asked for again, so that the page shows what the service has. */
    private suspend fun settle(change: RoleChange) {
        if (refresh()) return
        // The service could not be asked again: the role is the one its answer gave, and the choices wait.
        believed = change.to
        setState {
            val shown = (body as? PersonBody.Shown)?.person ?: return@setState this
            val choices = shown.choices.takeUnless { shown.role.isOwner }.orEmpty()
            copy(body = PersonBody.Shown(shown.copy(role = change.to, choices = choices, removesOwnership = false)))
        }
    }

    /**
     * The service would not make the change. Its reason is said, and the person is shown as the service has them
     * now: most refusals mean that something changed under the page.
     */
    private suspend fun notGiven(why: RoleRefusal) {
        // A visitor is not a role anyone is given: the page drew a choice it should not have. A fault of the app.
        if (why == RoleRefusal.NotARole) return changeFailed(Cause.Unexpected)
        setState { copy(saving = false, question = null, refused = why) }
        refresh()
    }

    private fun changeFailed(cause: Cause) {
        val repeated = changeFailures > 0
        changeFailures++
        val problem = Problem.of(cause, repeated)
        setState {
            when {
                question?.busy == true -> copy(question = question.copy(busy = false, failed = problem))
                else -> copy(saving = false, failed = problem)
            }
        }
    }

    /** Work of this page that threw what nothing caught: whatever was asking says so, and nothing is left turning. */
    override fun failed(cause: Cause) {
        val state = currentState
        when {
            state.saving || state.question?.busy == true -> changeFailed(cause)
            state.partSaid is PartSaid.Saving -> partFailed(cause)
            state.closed == null && state.body is PersonBody.Asking -> couldNotLoad(cause)
            else -> super.failed(cause)
        }
    }

    private sealed interface Fetched {
        data class Row(val row: PersonRow) : Fetched
        data object Gone : Fetched
        data class Refused(val why: HouseRefusal) : Fetched
        data class Failed(val cause: Cause) : Fetched
    }

    private companion object {
        fun newestChange(state: HouseState): RoleChange? = state.record?.firstOrNull()?.change

        fun me(who: SessionState): PersonId? = (who as? SessionState.SignedIn)?.account?.id

        /** The parts on [person]'s page, as the seam has them for an owner; none for anyone else. */
        fun partsOf(state: HouseState, person: PersonId?): List<PersonPart> = AppPart.entries.mapNotNull { part ->
            val access = state.parts?.firstOrNull { it.id == part.id }?.access
            access?.takeIf { person != null }?.let { PersonPart(part, OpenFor.of(it), it.opensFor(person)) }
        }
    }
}

/**
 * [row] as its page shows it. The options are the role the person holds and those the service says may be given
 * now; an owner's page has none, since "owners are named on the server only" (O4c), and neither has the page of a
 * person nothing may be given to.
 */
internal fun shownOf(row: PersonRow, browses: Boolean): PersonShown {
    val gives = !row.role.isOwner && row.canBe.isNotEmpty()
    return PersonShown(
        name = nameOf(row.face),
        picture = row.face.picture,
        role = row.role,
        fullName = row.fullName,
        email = emailOf(row, browses),
        number = row.number.digits,
        since = LocalDate.fromEpochDays(row.since.epochDay),
        choices = if (gives) roleChoices.filter { it == row.role || it in row.canBe } else emptyList(),
        removesOwnership = row.role.isOwner && Role.Member in row.canBe,
    )
}
