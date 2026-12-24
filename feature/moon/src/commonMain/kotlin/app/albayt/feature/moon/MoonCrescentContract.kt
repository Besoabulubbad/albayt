package app.albayt.feature.moon

import app.albayt.core.domain.CrescentAhead
import app.albayt.core.domain.MomentsAhead
import app.albayt.core.domain.MoonRoad
import app.albayt.core.domain.MoonWithSun
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The next crescent (design v10 H6). [crescent] is computed on the device and is null until that is done; where the
 * first night cannot be found for the city ([unavailable]) the page holds only its bar and the way back.
 */
data class MoonCrescentUiState(val crescent: CrescentAhead? = null, val unavailable: Boolean = false) : UiState

/**
 * The moon's notable moments (design v10 H10). [moments] is computed on the device and is null until that is done;
 * [unavailable] without a city.
 */
data class MoonMomentsUiState(val moments: MomentsAhead? = null, val unavailable: Boolean = false) : UiState

/**
 * The moon read against the sun (design v10 H8). [sun] is computed on the device and is null until that is done;
 * [unavailable] without a city, or where nights cannot be counted for it.
 */
data class MoonSunUiState(val sun: MoonWithSun? = null, val unavailable: Boolean = false) : UiState

/** Why the moon changes (design v10 H9). [road] is computed on the device and is null until that is done. */
data class MoonWhyUiState(val road: MoonRoad? = null, val unavailable: Boolean = false) : UiState

/** What a person can do on a moon page that only shows: go back. */
sealed interface MoonPageIntent : UiIntent {
    data object Back : MoonPageIntent
}

sealed interface MoonPageEffect : UiEffect {
    data object Back : MoonPageEffect
}
