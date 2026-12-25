package app.albayt.feature.quran

import app.albayt.core.domain.QuranIndex
import app.albayt.core.model.SurahNameFont
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * Which list the index shows (the board's Q1, Q1b and Q1c). [Shelf] is «المرجعيات»: its list is another feature's,
 * handed to the index's screen ([IndexShelf]).
 */
enum class IndexTab { Surahs, Juz, Shelf }

/**
 * قُرآن's index (the board's Q1): the search way in, the tabs, and the list of the chosen [tab]. [surahNames] is the
 * font the surahs' names are drawn in, once it is on the device. [menu] is whether the ⋮ menu is open.
 */
data class QuranIndexUiState(
    val index: ScreenState<QuranIndex> = ScreenState.Loading,
    val tab: IndexTab = IndexTab.Surahs,
    val surahNames: SurahNameFont? = null,
    val menu: Boolean = false,
) : UiState

sealed interface QuranIndexIntent : UiIntent {
    data object Back : QuranIndexIntent
    data class SelectTab(val tab: IndexTab) : QuranIndexIntent
    data object OpenSearch : QuranIndexIntent

    /** The ⋮ of the top bar, and leaving its menu without choosing. */
    data object OpenMenu : QuranIndexIntent
    data object CloseMenu : QuranIndexIntent

    /** «التنزيلات», a row of the menu. */
    data object OpenDownloads : QuranIndexIntent

    /** «عرض الآيات وأسماء السور», a row of the menu: the page of that setting, the same one الإعدادات opens. */
    data object OpenTextForm : QuranIndexIntent
    data class OpenPage(val page: Int) : QuranIndexIntent
    data object Retry : QuranIndexIntent
}

sealed interface QuranIndexEffect : UiEffect {
    data object Back : QuranIndexEffect
    data class Navigate(val key: AppNavKey) : QuranIndexEffect
}
