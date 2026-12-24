package app.albayt.feature.moon

import app.albayt.core.domain.MoonMonth
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The moon's month, night by night (design v10 H5).
 *
 * - [month] is computed on the device, and is null until that is done: nothing is drawn before it.
 * - [selected] is the place in the month of the night whose card is shown: tonight in the month now, the first
 *   night in any other.
 * - [unavailable] is true where the month cannot be counted for the city (no city, or days without a sunset): the
 *   page then holds only its bar and the way back.
 */
data class MoonMonthUiState(
    val month: MoonMonth? = null,
    val selected: Int = 0,
    val unavailable: Boolean = false,
) : UiState

sealed interface MoonMonthIntent : UiIntent {
    data object Back : MoonMonthIntent

    /** A tap on the night at [index] of the month. */
    data class Select(val index: Int) : MoonMonthIntent

    /** The arrow to the month before. */
    data object Earlier : MoonMonthIntent

    /** The arrow to the month after. */
    data object Later : MoonMonthIntent
}

sealed interface MoonMonthEffect : UiEffect {
    data object Back : MoonMonthEffect
}
