package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahContext
import app.albayt.core.domain.FoundAyah
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.SectionNaming
import app.albayt.core.ui.SectionPressed
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** One place of a walk: its [number] from 1, its ayah with this one place lit, and the ayahs around it. */
data class WalkPlace(val number: Int, val verse: FoundAyah, val context: AyahContext)

/**
 * «موضعًا موضعًا» (design v10 C5): the [word], the [place] in hand of [places], «السياق» with [around] ayahs on each
 * side (one when the page opens), and what the person keeps about the ayah: the first line of its note ([note]) and
 * the names of the studies that hold it ([studies]). A walk that began from a [study] has that study's sections, for
 * the ayah to be filed under. Over the page, its [menu] and the sheet of «إلى دراسة» ([pick]).
 */
data class WalkUiState(
    val word: StudyWord? = null,
    val place: ScreenState<WalkPlace> = ScreenState.Loading,
    val places: Int = 0,
    val around: Int = 1,
    val note: String? = null,
    val studies: List<String> = emptyList(),
    val study: WalkStudy? = null,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val menu: Boolean = false,
    val pick: StudyPick? = null,
    val problem: Problem? = null,
) : UiState

sealed interface WalkIntent : UiIntent {
    data object Back : WalkIntent
    data object Retry : WalkIntent

    /** «السابق» and «التالي», or a finger that turns the page. */
    data object Earlier : WalkIntent
    data object Later : WalkIntent
    data object Around : WalkIntent
    data object OpenNote : WalkIntent
    data object ToStudy : WalkIntent
    data class Picked(val picked: StudyPicked) : WalkIntent

    /** A chip of «في دراسة «…»», and the name of a new section. */
    data class Section(val pressed: SectionPressed) : WalkIntent
    data class Naming(val did: SectionNaming) : WalkIntent

    /** The ⋮ of the top bar, and what it holds: every place as a list, and this one in the Mushaf. */
    data class Menu(val open: Boolean) : WalkIntent
    data object AllPlaces : WalkIntent
    data object OpenMushaf : WalkIntent
}

sealed interface WalkEffect : UiEffect {
    data object Back : WalkEffect
    data class Navigate(val key: AppNavKey) : WalkEffect
}
