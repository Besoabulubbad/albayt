package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.model.NeighbourCount
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordSide
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** «الكل» of one list of «الجوار» (design v10 C3): all that stands on one [side] of a [form]. */
data class BesideUiState(
    val form: StudyWord.Form? = null,
    val side: WordSide = WordSide.Before,
    val rows: ScreenState<List<NeighbourCount>> = ScreenState.Loading,
    val problem: Problem? = null,
) : UiState

sealed interface BesideIntent : UiIntent {
    data object Back : BesideIntent
    data object Retry : BesideIntent
    data class Open(val word: StudyWord.Beside) : BesideIntent
}

sealed interface BesideEffect : UiEffect {
    data object Back : BesideEffect
    data class Navigate(val key: AppNavKey) : BesideEffect
}
