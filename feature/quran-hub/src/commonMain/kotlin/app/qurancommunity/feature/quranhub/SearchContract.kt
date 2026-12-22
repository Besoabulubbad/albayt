package app.qurancommunity.feature.quranhub

import app.qurancommunity.core.domain.AdvancedAnswer
import app.qurancommunity.core.domain.AdvancedSearch
import app.qurancommunity.core.domain.AyahHit
import app.qurancommunity.core.domain.FoundAyah
import app.qurancommunity.core.domain.SearchAnswer
import app.qurancommunity.core.domain.SearchLevel
import app.qurancommunity.core.domain.SearchPlace
import app.qurancommunity.core.domain.WayOn
import app.qurancommunity.core.model.Surah
import app.qurancommunity.core.navigation.AppNavKey
import app.qurancommunity.core.ui.UiEffect
import app.qurancommunity.core.ui.UiIntent
import app.qurancommunity.core.ui.UiState

/** What the list of places offers: a surah, a juz or a hizb. */
enum class PlaceKind { Surah, Juz, Hizb }

/**
 * Search in القرآن (design v9 Q6, Q7; owner, 2026-12-22): simple by default, with places typed as «22:21» or
 * «بقرة ٤٠», and «بحث متقدم» for the rest. Before typing: the recent searches. While typing: live results.
 *
 * Simple: [answer] is the smart search, [level] the step on screen with its [hits]. Advanced: [advanced] holds the
 * reader's choices, and [found] what they find; [panelOpen] while they are being made, [picking] while a surah, juz or
 * hizb is chosen from a list. [shown] are the results loaded so far. While [searching], an empty list does not yet
 * mean that nothing was found.
 */
data class SearchUiState(
    val query: String = "",
    val recent: List<String> = emptyList(),
    val answer: SearchAnswer? = null,
    val level: SearchLevel? = null,
    val hits: List<AyahHit> = emptyList(),
    val shown: List<FoundAyah> = emptyList(),
    val failed: Boolean = false,
    val searching: Boolean = false,
    val advanced: AdvancedSearch? = null,
    val found: AdvancedAnswer? = null,
    val panelOpen: Boolean = false,
    val picking: PlaceKind? = null,
    val surahs: List<Surah> = emptyList(),
) : UiState {
    val hasMore: Boolean get() = shown.size < hits.size

    /** The verse a typed place names, shown under its row. */
    val quickAyah: FoundAyah? get() = shown.singleOrNull()?.takeIf { answer?.place != null && answer.level == null }
}

sealed interface SearchIntent : UiIntent {
    data class Type(val text: String) : SearchIntent

    /**
     * The keyboard's search key: a typed place opens at once; words are searched and kept in the recent ones, and the
     * choices close over the results.
     */
    data object Submit : SearchIntent
    data class Pick(val text: String) : SearchIntent
    data object ForgetRecent : SearchIntent
    data class ShowLevel(val level: SearchLevel) : SearchIntent
    data object More : SearchIntent
    data class OpenAyah(val verseKey: String) : SearchIntent
    data object OpenPlace : SearchIntent
    data object Back : SearchIntent

    /** «بحث متقدم» and its choices. */
    sealed interface Advanced : SearchIntent

    /** The button opens the choices, or closes them over their results. */
    data object ToggleAdvanced : Advanced
    data class Choose(val choices: AdvancedSearch) : Advanced

    /** A surah, juz or hizb is to be chosen from a list; null closes the list. */
    data class ListPlaces(val kind: PlaceKind?) : Advanced
    data class ChoosePlace(val place: SearchPlace) : Advanced

    /** One of the offers under «لم نجد»: the search that does find something. */
    data class Take(val way: WayOn) : Advanced

    /** Back to the simple search. */
    data object LeaveAdvanced : Advanced
}

sealed interface SearchEffect : UiEffect {
    data class Navigate(val key: AppNavKey) : SearchEffect
    data object Back : SearchEffect
}
