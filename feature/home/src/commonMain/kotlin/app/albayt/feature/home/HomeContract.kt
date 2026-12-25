package app.albayt.feature.home

import app.albayt.core.domain.MoonToday
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The main page (design v10 H1): the head with tonight's moon, and its two places, قُرآن and ذِكر. [moon] is computed
 * on the device, and is null only until that is done.
 */
data class HomeUiState(val moon: MoonToday? = null) : UiState

sealed interface HomeIntent : UiIntent {
    /** The page is on screen again: the moon is read anew, since a night may have passed. */
    data object Shown : HomeIntent
    data object OpenQuran : HomeIntent

    /** ذِكر: the page of the radio (W2c). */
    data object OpenDhikr : HomeIntent
    data object OpenMoon : HomeIntent
    data object OpenAccount : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    /** Open [key] on top of the main page. */
    data class Navigate(val key: AppNavKey) : HomeEffect
}
