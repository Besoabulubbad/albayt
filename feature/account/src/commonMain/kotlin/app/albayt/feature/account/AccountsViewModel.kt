package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Moment
import app.albayt.core.navigation.HousePersonKey
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlin.time.Duration.Companion.milliseconds

/**
 * The accounts (design v10 O3, O3b), over the seam's [House] (docs/specs/realtime.md).
 *
 * - **An owner has the list of everyone** ([HouseState.browses]): it is asked for when the page opens, and the field
 *   narrows it by asking the service to find (the name people see, the full name, the account number, the whole
 *   email). The chips narrow what was given, on the phone.
 * - **A «مشرف أول» has no list** ([HouseState.finds] alone): nothing is listed until he types, and then only the
 *   people who match. He is shown no email, whatever the service sent.
 * - **Both kinds of digits find an account's number** (O3's caption): what is typed is asked for in the digits the
 *   service writes.
 * - **The service is asked a moment after the last key,** or at once by the keyboard's search key. One ask at a
 *   time: a new one takes the place of the one under way. What was found stays on the page until the new answer.
 * - **The list follows what others change.** An owner's is asked again when the record of changes gains a line, and
 *   everyone's when the page comes back to the front, so a role given on a person's page is on that person's row.
 * - **An answer is one of three.** Done is the list. A refusal closes the page with the rules' reason. A failure is
 *   said in its cause's line with «أعد المحاولة»; one that came while a list was only being asked again leaves
 *   the list as it was.
 *
 * Nothing is counted here (tracking plan, rule 6).
 */
class AccountsViewModel(
    private val session: Session,
    private val house: House,
) : ScreenViewModel<AccountsUiState, AccountsIntent, AccountsEffect>(
    shown(session.state.value, house.state.value),
) {

    /** The service's own no, when it came as an answer: it holds until the seam says something new. */
    private var refused: HouseRefusal? = null
    private var seen = session.state.value to house.state.value
    private var newest: Moment? = newestChange(house.state.value)
    private var asking: Job? = null
    private var failures = 0
    private var shownOnce = false

    init {
        launch {
            combine(session.state, house.state, ::Pair).collect { now ->
                val (who, state) = now
                val before = currentState
                if (now != seen) refused = null
                seen = now
                val next = shown(who, state)
                setState { copy(closed = next.closed ?: refused, browses = next.browses) }
                val change = newestChange(state)
                val recordGrew = change != newest
                newest = change
                when {
                    currentState.closed != null -> forget()
                    // The page became this person's, or became the other kind of page: it starts anew.
                    before.closed != null || before.browses != next.browses -> ask(quiet = false)
                    // Someone gave or took a role: the rows are asked for again, under the ones on the page.
                    recordGrew -> ask(quiet = true)
                }
            }
        }
        ask(quiet = false)
    }

    override fun handle(intent: AccountsIntent) {
        when (intent) {
            AccountsIntent.Back -> sendEffect(AccountsEffect.Back)
            AccountsIntent.Shown -> if (shownOnce) ask(quiet = true) else shownOnce = true
            is AccountsIntent.Typed -> typed(intent.words)
            AccountsIntent.Search -> ask(quiet = true)
            is AccountsIntent.Filter -> setState { copy(filter = intent.filter) }
            is AccountsIntent.Open -> open(intent.number)
            AccountsIntent.Retry -> ask(quiet = false)
        }
    }

    private fun typed(words: String) {
        if (currentState.closed != null || words == currentState.words) return
        setState { copy(words = words) }
        ask(quiet = true, pause = true)
    }

    private fun open(number: String) {
        val line = currentState.listed?.firstOrNull { it.number == number } ?: return
        if (line.opens) sendEffect(AccountsEffect.Open(HousePersonKey(number)))
    }

    /** A closed page holds nothing of anyone. */
    private fun forget() {
        asking?.cancel()
        setState { copy(words = "", filter = RoleFilter.All, people = People.Idle) }
    }

    /**
     * Asks the service for the people the page shows: everyone, for an owner who typed nothing, or those the words
     * find. [quiet], what was found before stays until the answer; [pause], the ask waits a moment for the next key.
     */
    private fun ask(quiet: Boolean, pause: Boolean = false) {
        val state = currentState
        if (state.closed != null) return
        asking?.cancel()
        val sought = sought(state.words)
        if (!state.browses && sought.isEmpty()) {
            setState { copy(people = People.Idle) }
            return
        }
        if (!quiet || state.people !is People.Found) setState { copy(people = People.Asking) }
        asking = launch {
            if (pause) delay(TYPING_PAUSE)
            when (val answer = if (sought.isEmpty()) house.everyone() else house.find(sought)) {
                is Answer.Done -> {
                    failures = 0
                    val browses = currentState.browses
                    setState { copy(people = People.Found(answer.value.map { line(it, browses) })) }
                }
                is Answer.Refused -> {
                    refused = answer.why
                    setState { copy(closed = answer.why) }
                    forget()
                }
                is Answer.Failed -> couldNotAsk(answer.cause)
            }
        }
    }

    private fun couldNotAsk(cause: Cause) {
        // A list that was only being asked again stays as it was: nothing the person asked for failed.
        if (currentState.people is People.Found) return
        val again = failures > 0
        failures++
        setState { copy(people = People.Failed(Problem.of(cause, again))) }
    }

    /** Work of this page that threw what nothing caught: the list says so, and nothing is left asking. */
    override fun failed(cause: Cause) {
        if (currentState.people is People.Asking) couldNotAsk(cause) else super.failed(cause)
    }

    private companion object {
        /** How long the page waits after a key before it asks: long enough for the next key of a word. */
        val TYPING_PAUSE = 300.milliseconds

        fun shown(who: SessionState, state: HouseState) = AccountsUiState(
            closed = closedFor(who, state.finds),
            browses = state.browses,
        )

        fun newestChange(state: HouseState): Moment? = state.record?.firstOrNull()?.change?.at
    }
}

/** [row] as a line of the list. Only one who has the list of everyone is shown anything of an email. */
internal fun line(row: PersonRow, browses: Boolean) = PersonLine(
    number = row.number.digits,
    name = nameOf(row.face),
    picture = row.face.picture,
    role = row.role,
    fullName = row.fullName,
    email = emailOf(row, browses),
    opens = browses || row.canBe.isNotEmpty(),
)

/** The name of an account that is there; a null [Face] is an account deleted since. */
internal fun nameOf(face: Face?): PersonName = when {
    face == null -> PersonName.Deleted
    face.name == null -> PersonName.NotChosen
    else -> PersonName.Chosen(face.name.orEmpty())
}

internal fun emailOf(row: PersonRow, browses: Boolean): PersonEmail = when {
    !browses -> PersonEmail.NotShown
    row.email == null -> PersonEmail.Hidden
    else -> PersonEmail.Address(row.email.orEmpty())
}

/**
 * What is asked of the service for [words]: without the spaces around them, and with every digit in the form the
 * service writes an account's number in, so that «٤٨٢١٧٧٣٠» and «۴۸۲۱۷۷۳۰» find the account 48217730.
 */
internal fun sought(words: String): String = words.trim().map { letter ->
    when (letter) {
        in ARABIC_INDIC_ZERO..ARABIC_INDIC_ZERO + LAST_DIGIT -> '0' + (letter - ARABIC_INDIC_ZERO)
        in EASTERN_ZERO..EASTERN_ZERO + LAST_DIGIT -> '0' + (letter - EASTERN_ZERO)
        else -> letter
    }
}.joinToString("")

private const val ARABIC_INDIC_ZERO = '٠'
private const val EASTERN_ZERO = '۰'
private const val LAST_DIGIT = 9
