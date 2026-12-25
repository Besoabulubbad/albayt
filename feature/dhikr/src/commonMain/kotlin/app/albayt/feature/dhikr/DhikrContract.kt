package app.albayt.feature.dhikr

import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * ذِكر, the page's frame (design v10 W2c): the top bar and the two cards, with the radio's card stopped. The radio
 * cannot play yet, so the page has one state, and nothing on it says what is on air: the app does not know, and does
 * not guess. [soon] is true while the line «قريبًا» answers a press on the radio's card or on its dial.
 */
data class DhikrUiState(val soon: Boolean = false) : UiState

sealed interface DhikrIntent : UiIntent {
    data object Back : DhikrIntent

    /** A press on the dial: it will play or stop the radio in place (W2c). */
    data object PlayRadio : DhikrIntent

    /** A press on the rest of the radio's card: it will open the radio's own page (R1). */
    data object OpenRadio : DhikrIntent

    /** The line «قريبًا» has been shown long enough. */
    data object SoonShown : DhikrIntent
}

sealed interface DhikrEffect : UiEffect {
    data object Back : DhikrEffect
}
