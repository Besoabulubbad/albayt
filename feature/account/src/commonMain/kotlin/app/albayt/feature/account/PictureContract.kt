package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «صورتك» (design v10 A1c). [name] is the name the person chose, whose letter is the first of the choices; it is
 * null when nobody is signed in or no name is chosen yet, and the page then has nothing to choose for and leaves.
 * [chosen] is the picture the ring marks: the one just pressed while it is on its way, otherwise the one the
 * account keeps; null is the letter. [failed] is why the last choice could not be kept.
 */
data class PictureUiState(
    val name: String? = null,
    val chosen: Int? = null,
    val saving: Boolean = false,
    val failed: Problem? = null,
) : UiState

sealed interface PictureIntent : UiIntent {
    data object Back : PictureIntent

    /** A press on a picture, by its number, or on «حرف اسمك» ([picture] null). It chooses and saves at once. */
    data class Choose(val picture: Int?) : PictureIntent

    /** «أعد المحاولة»: the choice that could not be kept, again. */
    data object Retry : PictureIntent
}

sealed interface PictureEffect : UiEffect {
    data object Back : PictureEffect
}
