package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.ComparedSide
import app.albayt.core.domain.ComparedWords
import app.albayt.core.domain.WaysOfAWord
import app.albayt.core.model.AddedWord
import app.albayt.core.model.SoughtWord
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordWay
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «قارن كلمتين» (design v10 Q7e): the two words as they stand in [search], the second one its added word, both taken
 * the same way; what comparing them gave ([compared]; null while one is missing and until the first count); the list
 * that is open ([side]) and what is in it ([found]); and the sheet of «بأي صورة» ([choosing]) with what each way finds
 * of the two ([ways]; null until it is read).
 */
data class CompareUiState(
    val search: StudySearch = StudySearch(SoughtWord(""), added = listOf(AddedWord(SoughtWord("")))),
    val compared: ComparedWords? = null,
    val side: ComparedSide = ComparedSide.Together,
    val found: FoundUiState = FoundUiState(),
    val choosing: Boolean = false,
    val ways: List<WaysOfAWord>? = null,
    val problem: Problem? = null,
) : UiState {
    val first: SoughtWord get() = search.first
    val second: SoughtWord get() = search.added.firstOrNull()?.word ?: SoughtWord("", first.way)

    /** There is nothing to compare yet. */
    val isMissing: Boolean get() = first.isBlank || second.isBlank
}

sealed interface CompareIntent : UiIntent {
    data object Back : CompareIntent
    data object Retry : CompareIntent
    data class TypeFirst(val text: String) : CompareIntent
    data class TypeSecond(val text: String) : CompareIntent

    /** «بأي صورة», of both words. */
    data class Choose(val open: Boolean) : CompareIntent
    data class Take(val way: WordWay) : CompareIntent

    /** A name over the table: all the places of that word. */
    data object OpenFirst : CompareIntent
    data object OpenSecond : CompareIntent
    data class Show(val side: ComparedSide) : CompareIntent

    /** What is done in the open list. */
    data class InList(val intent: FoundIntent) : CompareIntent
}

sealed interface CompareEffect : UiEffect {
    data object Back : CompareEffect
    data class Navigate(val key: AppNavKey) : CompareEffect

    /** The open list begins anew, and is shown from its top. */
    data object ToList : CompareEffect
}
