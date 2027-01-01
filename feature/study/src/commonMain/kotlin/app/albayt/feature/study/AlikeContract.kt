package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.FoundAyah
import app.albayt.core.model.PageFont
import app.albayt.core.model.SharedRun
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «الآيات المتشابهة» of the shelf's tools (design v10 Q1c): the [runs] of words that ayahs share, and for each the
 * first ayah that holds it, whole, as they are read ([shown], by their place in the list), in the [form] the person
 * chose with the [fonts] of the printed one.
 */
data class AlikeUiState(
    val runs: ScreenState<List<SharedRun>> = ScreenState.Loading,
    val shown: Map<Int, FoundAyah> = emptyMap(),
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val problem: Problem? = null,
) : UiState

sealed interface AlikeIntent : UiIntent {
    data object Back : AlikeIntent
    data object Retry : AlikeIntent

    /** The run at [index] is on screen, or nearly: the ayahs around it are read. */
    data class Near(val index: Int) : AlikeIntent
    data class Open(val run: StudyWord.Run) : AlikeIntent
}

sealed interface AlikeEffect : UiEffect {
    data object Back : AlikeEffect
    data class Navigate(val key: AppNavKey) : AlikeEffect
}
