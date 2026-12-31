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
 *   page then holds only its bar and the way back, and with a city ([noNights]) the one sentence that says why
 *   (round 4, point 10).
 * - How the month is counted is the month's own ([MoonMonth.count]): the row «بداية الشهر» says it, and opens the
 *   page where it is chosen. The month is counted again when the choice changes.
 */
data class MoonMonthUiState(
    val month: MoonMonth? = null,
    val selected: Int = 0,
    val unavailable: Boolean = false,
    val noNights: Boolean = false,
) : UiState

sealed interface MoonMonthIntent : UiIntent {
    data object Back : MoonMonthIntent

    /** A tap on the night at [index] of the month. */
    data class Select(val index: Int) : MoonMonthIntent

    /** The arrow to the month before. */
    data object Earlier : MoonMonthIntent

    /** The arrow to the month after. */
    data object Later : MoonMonthIntent

    /** The row «بداية الشهر» under the line about the count. */
    data object OpenSettings : MoonMonthIntent
}

sealed interface MoonMonthEffect : UiEffect {
    data object Back : MoonMonthEffect

    /** Open the Moon's page of settings, where the count is chosen. */
    data object OpenSettings : MoonMonthEffect
}
