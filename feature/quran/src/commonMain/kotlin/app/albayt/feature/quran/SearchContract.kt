package app.albayt.feature.quran

import app.albayt.core.common.Problem
import app.albayt.core.domain.AdvancedAnswer
import app.albayt.core.domain.AdvancedSearch
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.SearchAnswer
import app.albayt.core.domain.SearchLevel
import app.albayt.core.domain.SearchPlace
import app.albayt.core.domain.WayOn
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.Surah
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** What the list of places offers: a surah, a juz or a hizb. */
enum class PlaceKind { Surah, Juz, Hizb }

/**
 * What the index knows of a typed place, for the end of its row (design v10 Q6b): how many [ayahs] its surah has,
 * for an ayah or a run of ayahs («الآية ٥٢ من ٧٨»), or the [page] a surah, a juz or a hizb opens at. A typed page
 * says its own number, and has neither.
 */
data class PlaceFacts(val ayahs: Int? = null, val page: Int? = null)

/**
 * Search in القرآن (design v9 Q6, Q7; owner, 2026-12-22; before typing and the typed place, design v10 Q6c and Q6b):
 * simple by default, with places typed as «22:21» or «بقرة ٤٠», and «بحث متقدم» for the rest. Before typing: the
 * [recent] searches. While typing: live results.
 *
 * Simple: [answer] is the smart search, [level] the step on screen with its [hits]; [placeFacts] go with the place
 * the answer names. Advanced: [advanced] holds the reader's choices, and [found] what they find; [panelOpen] while
 * they are being made, [picking] while a surah, juz or hizb is chosen from a list. [shown] are the results loaded so
 * far. While [searching], an empty list does not yet mean that nothing was found.
 *
 * [form] is how a result shows its verse, as the person chose in الإعدادات (ADR 0050). For «رسم المصحف», [fonts]
 * holds the font of each page a shown result is printed on: the page's own, or the fallback until it is on the
 * device.
 *
 * [level] is the reading on screen, and [places] how many places it lights when one word was typed.
 *
 * [studies] is what the one word typed is studied as («ادرس هذه الكلمة», Q6): a row for each, and none where «دراسة» is
 * closed (ADR 0069).
 */
data class SearchUiState(
    val query: String = "",
    val recent: List<String> = emptyList(),
    val answer: SearchAnswer? = null,
    val placeFacts: PlaceFacts? = null,
    val level: SearchLevel? = null,
    val places: Int? = null,
    val hits: List<AyahHit> = emptyList(),
    val shown: List<FoundAyah> = emptyList(),
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val studies: List<StudyWord> = emptyList(),
    val problem: Problem? = null,
    val searching: Boolean = false,
    val advanced: AdvancedSearch? = null,
    val found: AdvancedAnswer? = null,
    val panelOpen: Boolean = false,
    val picking: PlaceKind? = null,
    val surahs: List<Surah> = emptyList(),
) : UiState {
    val hasMore: Boolean get() = shown.size < hits.size

    /** The search could not be run: [problem] is what the page says of it, in its cause's own words. */
    val failed: Boolean get() = problem != null
}

sealed interface SearchIntent : UiIntent {
    data class Type(val text: String) : SearchIntent

    /**
     * The keyboard's search key: a typed place opens at once; words are searched and kept in the recent ones, and the
     * choices close over the results.
     */
    data object Submit : SearchIntent
    data class Pick(val text: String) : SearchIntent

    /** × on one recent search: it alone leaves the list. */
    data class Forget(val text: String) : SearchIntent

    /** «امسح»: every recent search leaves. */
    data object ForgetRecent : SearchIntent
    data class ShowLevel(val level: SearchLevel) : SearchIntent
    data object More : SearchIntent
    data class OpenAyah(val verseKey: String) : SearchIntent
    data object OpenPlace : SearchIntent

    /** «ادرس هذه الكلمة»: the page of one of [SearchUiState.studies]. */
    data class Study(val word: StudyWord) : SearchIntent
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
