package app.albayt.feature.home

import app.albayt.core.domain.MoonToday
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The main page (design v10 H1): the head with tonight's moon, قُرآن, and the places that are closed for now.
 * [moon] is computed on the device, and is null only until that is done. [soon] is true while the line «قريبًا»
 * answers a tap on a closed place.
 */
data class HomeUiState(val moon: MoonToday? = null, val soon: Boolean = false) : UiState

sealed interface HomeIntent : UiIntent {
    /** The page is on screen again: the moon is read anew, since a night may have passed. */
    data object Shown : HomeIntent
    data object OpenQuran : HomeIntent
    data object OpenMoon : HomeIntent
    data object OpenAccount : HomeIntent

    /** A tap on a place that is closed for now. */
    data object OpenClosed : HomeIntent

    /** The line «قريبًا» has been shown long enough. */
    data object SoonShown : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    /** Open [key] on top of the main page. */
    data class Navigate(val key: AppNavKey) : HomeEffect
}
