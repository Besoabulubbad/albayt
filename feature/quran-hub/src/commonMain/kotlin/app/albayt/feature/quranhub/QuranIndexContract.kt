package app.albayt.feature.quranhub

import app.albayt.core.domain.QuranIndex
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** Which list the index shows (design v8 C1). */
enum class IndexTab { Surahs, Juz, Hizbs }

/** القرآن's index (design v8 C1): the search way in, then السور / الأجزاء / الأحزاب. [invite] to the downloads. */
data class QuranIndexUiState(
    val index: ScreenState<QuranIndex> = ScreenState.Loading,
    val tab: IndexTab = IndexTab.Surahs,
    val invite: Boolean = false,
) : UiState

sealed interface QuranIndexIntent : UiIntent {
    data object Back : QuranIndexIntent
    data class SelectTab(val tab: IndexTab) : QuranIndexIntent
    data object OpenSearch : QuranIndexIntent
    data object OpenDownloads : QuranIndexIntent

    /** The card about the downloads is closed for good. */
    data object CloseInvitation : QuranIndexIntent
    data class OpenPage(val page: Int) : QuranIndexIntent
    data object Retry : QuranIndexIntent
}

sealed interface QuranIndexEffect : UiEffect {
    data object Back : QuranIndexEffect
    data class Navigate(val key: AppNavKey) : QuranIndexEffect
}
