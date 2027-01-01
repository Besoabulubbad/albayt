package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahContext
import app.albayt.core.domain.StudiedAyah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * One ayah studied (design v10 Q8): the [ayah] with its words; «السياق», [around] ayahs on each side (0 to 2), which
 * are in [context] once asked for; whether the ayah has its bookmark ([saved]); the sheet of «إلى دراسة» ([pick]);
 * and the [fonts] of the pages that what is shown is printed on. [problem] is why the ayah cannot be shown.
 */
data class AyahStudyUiState(
    val ayah: ScreenState<StudiedAyah> = ScreenState.Loading,
    val around: Int = 0,
    val context: AyahContext? = null,
    val saved: Boolean = false,
    val pick: StudyPick? = null,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val problem: Problem? = null,
) : UiState

sealed interface AyahStudyIntent : UiIntent {
    data object Back : AyahStudyIntent
    data object Retry : AyahStudyIntent

    /** The arrows of the top bar: the ayah before this one, or after it. */
    data class Turn(val to: AyahKey) : AyahStudyIntent

    /** «السياق»: one ayah on each side, two, and none. */
    data object Around : AyahStudyIntent
    data class OpenWord(val word: StudyWord) : AyahStudyIntent
    data object OpenNote : AyahStudyIntent

    /** «علامة»: the ayah's bookmark, set or taken off. */
    data object Bookmark : AyahStudyIntent
    data object ToStudy : AyahStudyIntent
    data class Picked(val picked: StudyPicked) : AyahStudyIntent
}

sealed interface AyahStudyEffect : UiEffect {
    data object Back : AyahStudyEffect
    data class Navigate(val key: AppNavKey) : AyahStudyEffect
}
