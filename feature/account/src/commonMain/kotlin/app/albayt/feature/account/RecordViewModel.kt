package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.ScreenViewModel
import kotlinx.coroutines.flow.combine

/**
 * «سجل التغييرات» (design v10 O5), over the seam's [House] (docs/specs/realtime.md): who gave or took which role, to
 * whom and when, newest first. Owners read it; nobody edits it.
 *
 * - **The record is the seam's own state,** given whole and kept current by the service: the page asks for nothing,
 *   so it has no loading and no failure of its own, and a change made by anyone is its first line at once. With no
 *   connection it is the record as the phone last had it.
 * - **Whom it is for is the seam's to say:** [HouseState.record] is null for a person who may not read it, and the
 *   page is then [RecordUiState.closed] with the rules' reason.
 * - **A line whose person deleted their account stays, without the name.**
 *
 * Nothing is counted here (tracking plan, rule 6).
 */
class RecordViewModel(
    session: Session,
    house: House,
    private val clock: AppClock,
) : ScreenViewModel<RecordUiState, RecordIntent, RecordEffect>(shown(session.state.value, house.state.value, clock)) {

    init {
        launch {
            combine(
                session.state,
                house.state,
                ::Pair,
            ).collect { (who, state) -> setState { shown(who, state, clock) } }
        }
    }

    override fun handle(intent: RecordIntent) {
        when (intent) {
            RecordIntent.Back -> sendEffect(RecordEffect.Back)
        }
    }

    private companion object {
        fun shown(who: SessionState, state: HouseState, clock: AppClock): RecordUiState {
            val record = state.record ?: return RecordUiState(closed = closedFor(who, allowed = false))
            return RecordUiState(
                entries = record.map { line ->
                    RecordEntry(
                        by = nameOf(line.by),
                        of = nameOf(line.of),
                        from = line.change.from,
                        to = line.change.to,
                        at = changeTime(line.change.at, clock),
                    )
                },
            )
        }
    }
}
