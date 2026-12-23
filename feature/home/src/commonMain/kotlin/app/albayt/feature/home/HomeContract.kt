package app.albayt.feature.home

import app.albayt.core.domain.MoonToday
import app.albayt.core.domain.ReadingWeek
import app.albayt.core.domain.TilawaToday
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * الذكر (design v8 A1, as the owner trimmed it on 2026-12-03: no title or day, and تذكرة waits for later). Each part
 * loads on its own: [moon] is computed at once, [tilawa] and [week] follow the reader. Everything is on the device.
 */
data class HomeUiState(
    val moon: MoonToday? = null,
    val tilawa: ScreenState<TilawaToday> = ScreenState.Loading,
    val week: ReadingWeek? = null,
) : UiState

sealed interface HomeIntent : UiIntent {
    data object OpenSearch : HomeIntent
    data object OpenMoon : HomeIntent
    data object OpenTilawa : HomeIntent
    data object OpenStudy : HomeIntent
    data object OpenDiyaa : HomeIntent
    data object Retry : HomeIntent
}

sealed interface HomeEffect : UiEffect {
    /** Push [key] on الذكر's own stack. */
    data class Navigate(val key: AppNavKey) : HomeEffect

    /** Open [path] in the tab it belongs to (search lives in القرآن). */
    data class OpenElsewhere(val path: List<AppNavKey>) : HomeEffect
}
