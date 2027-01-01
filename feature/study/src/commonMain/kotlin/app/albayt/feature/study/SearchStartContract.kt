package app.albayt.feature.study

import app.albayt.core.domain.KeptSearchRow
import app.albayt.core.model.AddedWord
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The rows of «ماذا تريد أن تجمع؟» (design v10 Q7a), each with the search it opens Q7 with. */
enum class SearchStart(internal val search: StudySearch) {
    Places(StudySearch(SoughtWord(""))),
    Together(StudySearch(SoughtWord(""), added = listOf(AddedWord(SoughtWord(""))))),
    Phrase(StudySearch(SoughtWord("", WordWay.AsTyped))),
}

/** Where «بحث متقدم» starts with nothing typed (design v10 Q7a): the searches the person's studies keep ([kept]). */
data class SearchStartUiState(
    val kept: ScreenState<List<KeptSearchRow>> = ScreenState.Loading,
    val surahNames: Map<Int, String> = emptyMap(),
) : UiState

sealed interface SearchStartIntent : UiIntent {
    data object Back : SearchStartIntent
    data object Retry : SearchStartIntent
    data class Start(val start: SearchStart) : SearchStartIntent

    /** «قارن كلمتين», which has a page of its own (Q7e). */
    data object Compare : SearchStartIntent

    /** A kept search is run again. */
    data class Run(val row: KeptSearchRow) : SearchStartIntent
}

sealed interface SearchStartEffect : UiEffect {
    data object Back : SearchStartEffect
    data class Navigate(val key: AppNavKey) : SearchStartEffect
}
