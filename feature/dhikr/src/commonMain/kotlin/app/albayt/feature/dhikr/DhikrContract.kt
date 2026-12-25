package app.albayt.feature.dhikr

import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * ذِكر (design v10 W2c): the top bar and the two cards. [radio] is what the radio's card shows: it plays in place.
 */
data class DhikrUiState(val radio: RadioAir = RadioAir.Stopped) : UiState

sealed interface DhikrIntent : UiIntent {
    data object Back : DhikrIntent

    /** A press on the dial: it starts the radio, or stops it while it plays or is on its way (W2c). */
    data object PlayRadio : DhikrIntent

    /** A press on the rest of the radio's card: it opens the radio's own page (R1). */
    data object OpenRadio : DhikrIntent
}

sealed interface DhikrEffect : UiEffect {
    data object Back : DhikrEffect

    /** Open the radio's own page (R1) on top of this one. */
    data object OpenRadio : DhikrEffect
}
