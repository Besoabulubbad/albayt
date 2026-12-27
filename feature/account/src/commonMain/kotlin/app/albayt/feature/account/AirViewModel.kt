package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.AnnouncementRules
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.announcementAsKept
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.Session

/**
 * «الإذاعة والإعلان» (design v10 O8; ADR 0041), over the seam's [House]: the announcement line, "one line, up to 80
 * characters, no links, with a switch".
 *
 * - **The switch and «احفظ» are the same ask,** the line whole: its words and whether it is shown. The switch takes
 *   the words in the field with it, so that what is shown is what the page says; «احفظ» leaves the switch as it is.
 * - **The switch shows what the service has,** and moves with its answer.
 * - **What is typed is not taken away** by the line arriving from the service: the field follows the kept words only
 *   until something else is typed in it.
 * - **The rules are the service's,** and the page asks them too: a link is said under the field as it is typed.
 */
class AirViewModel(session: Session, house: House) :
    OwnerSetsViewModel<AirUiState, AirIntent, AirEffect>(
        house.state.value.announcement.let { kept ->
            AirUiState(
                closed = closedFor(session.state.value, readsTheLine(house.state.value)),
                kept = kept,
                text = kept?.text.orEmpty(),
            )
        },
        session,
        house,
    ) {

    private var again: (() -> Unit)? = null

    init {
        follow()
    }

    override fun reads(state: HouseState) = readsTheLine(state)

    override fun knows(state: HouseState) = state.announcement != null

    override fun fetching(now: Fetching) = setState { copy(fetching = now) }

    override fun show(state: HouseState, closed: HouseRefusal?) = setState {
        if (closed != null) return@setState AirUiState(closed = closed)
        val now = state.announcement
        val untouched = kept == null || !changed
        copy(closed = null, kept = now, text = if (untouched) now?.text.orEmpty() else text)
    }

    override fun handle(intent: AirIntent) {
        when (intent) {
            AirIntent.Back -> sendEffect(AirEffect.Back)
            AirIntent.Shown -> cameToTheFront()
            AirIntent.Retry -> ask()
            is AirIntent.Typed -> setState {
                copy(text = oneLine(intent.text, AnnouncementRules.LONGEST), failed = null, refused = null)
            }
            is AirIntent.Show -> turn(intent.shown)
            AirIntent.Save -> if (currentState.maySave) set(currentState.shown)
            AirIntent.RetryChange -> if (currentState.failed != null && !currentState.saving) again?.invoke()
        }
    }

    private fun turn(shown: Boolean) {
        val state = currentState
        if (state.kept == null || state.saving || state.shown == shown) return
        // A line with no words cannot be shown. Hiding never waits for the words to be right: the kept ones stay.
        if (shown && announcementAsKept(state.text).isEmpty()) {
            return setState { copy(refused = AnnouncementRefusal.NothingToShow, failed = null) }
        }
        set(shown)
    }

    private fun set(shown: Boolean) {
        val state = currentState
        val kept = state.kept ?: return
        // Turned off while the field holds words that would be refused, the words kept before are kept.
        val text = if (!shown && state.wouldRefuse != null) kept.text else state.text
        again = { set(shown) }
        setState { copy(saving = true, failed = null, refused = null) }
        write {
            when (val answer = house.setAnnouncement(text, shown)) {
                is Answer.Done -> {
                    changeAnswered()
                    setState {
                        val same = this.text == text
                        copy(saving = false, kept = answer.value, text = if (same) answer.value.text else this.text)
                    }
                }
                is Answer.Refused -> notSet(answer.why)
                is Answer.Failed -> changeLost(answer.cause)
            }
        }
    }

    private fun notSet(why: AnnouncementRefusal) {
        changeAnswered()
        when (why) {
            AnnouncementRefusal.NeedsAccount -> refuse(HouseRefusal.NeedsAccount)
            AnnouncementRefusal.NotForYourRole -> refuse(HouseRefusal.NotForYourRole)
            else -> setState { copy(saving = false, refused = why) }
        }
    }

    override val changing: Boolean get() = currentState.saving

    override fun changeLost(cause: Cause) {
        val problem = changeFailed(cause)
        setState { copy(saving = false, failed = problem) }
    }
}

/**
 * Whether the line is this phone's person's to write. An owner's phone that has not heard the line yet has none
 * either, so whose it is is then read from the parts, which the same role reads and which are never null for it.
 */
private fun readsTheLine(state: HouseState): Boolean = state.announcement != null || state.parts != null
