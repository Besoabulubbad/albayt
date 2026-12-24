package app.albayt.feature.moon

import app.albayt.core.domain.MoonOverCity
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlin.time.Instant

/**
 * Where the moon is now (design v10 H7).
 *
 * - [sky] is the moon over the chosen city at [asOf], computed on the device; null until that is done.
 * - [compass] says whether the phone has a compass. [heading] is where the top of the phone points, in whole
 *   degrees from north, once the compass has said so. Without a compass the direction is given in words only.
 * - [unavailable] without a city.
 */
data class MoonNowUiState(
    val sky: MoonOverCity? = null,
    val asOf: Instant? = null,
    val compass: Boolean = false,
    val heading: Float? = null,
    val unavailable: Boolean = false,
) : UiState

sealed interface MoonNowIntent : UiIntent {
    /** A minute has passed on the page: the moon has moved. */
    data object Tick : MoonNowIntent
    data object Back : MoonNowIntent
}
