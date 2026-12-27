package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.PersonId
import app.albayt.core.realtime.Face
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «المحجوبون» (design v10 A3; its page is on no frame): the [people] this account blocked in a live, as it keeps
 * them. [asked] is the one whose «ألغِ الحجب» is on its way; [failed] is why the last could not be done.
 */
data class BlockedUiState(
    val people: List<Face> = emptyList(),
    val asked: PersonId? = null,
    val failed: Problem? = null,
) : UiState

sealed interface BlockedIntent : UiIntent {
    data object Back : BlockedIntent

    /** «ألغِ الحجب» on a person's row. */
    data class Unblock(val person: PersonId) : BlockedIntent

    /** «أعد المحاولة»: the same person, again. */
    data object Retry : BlockedIntent
}

sealed interface BlockedEffect : UiEffect {
    data object Back : BlockedEffect
}
