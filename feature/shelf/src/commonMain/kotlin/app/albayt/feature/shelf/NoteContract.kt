package app.albayt.feature.shelf

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.NoteWords
import app.albayt.core.domain.OpenNote
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The page a note is written on (docs/specs/screens.md, "Notes"): the ayah, or the run of ayahs, the note is on,
 * and the field it is written in.
 *
 * - [note] is the place with its ayahs, once they are read. [text] is what the field holds: the note that was kept
 *   there when the page opened, then whatever the person types.
 * - [kept] is whether the place has a note on the device now: only then is there one to delete, and the ⋮ shows.
 *   [failed] is what could not be done at the last try, keeping what is typed or deleting the note: the page says
 *   so and offers to try again.
 * - [form] is the form the person chose for a verse in a list (ADR 0050), and [fonts] the page fonts the printed
 *   form draws with, by page.
 * - Over the page, one at a time: its [menu], and the question before the note is deleted ([deleting]).
 * - [problem] is what the page says, in the cause's own words, when the place cannot be shown.
 */
data class NoteUiState(
    val note: ScreenState<OpenNote> = ScreenState.Loading,
    val text: String = "",
    val kept: Boolean = false,
    val failed: NoteFailure? = null,
    val failedBy: Cause? = null,
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val menu: Boolean = false,
    val deleting: Boolean = false,
    val problem: Problem? = null,
) : UiState {
    /** The field holds all a note may: it takes no more, and the line under it says so. */
    val full: Boolean get() = text.length >= NoteWords.MAX_LENGTH

    /** How many characters the field holds, once that is near the most a note may: the count under the field. */
    val count: Int? get() = text.length.takeIf { it >= NoteWords.NEAR_LIMIT }
}

/** What the note's page could not do with the note on the device. */
enum class NoteFailure { Keep, Delete }

sealed interface NoteIntent : UiIntent {
    data object Back : NoteIntent
    data object Retry : NoteIntent

    /** The field's words changed. */
    data class Typed(val text: String) : NoteIntent

    /** The app left the front (another app, the phone's lock): what is typed is kept at once. */
    data object Left : NoteIntent

    /** «أعد المحاولة», after what was typed could not be kept, or the note could not be deleted. */
    data object TryAgain : NoteIntent

    /** The ⋮ of the top bar, and leaving its menu without choosing. */
    data class Menu(val open: Boolean) : NoteIntent

    /** «احذف الملاحظة», from the menu: the question is asked first. */
    data object AskDelete : NoteIntent
    data class AnswerDelete(val delete: Boolean) : NoteIntent
}

sealed interface NoteEffect : UiEffect {
    data object Back : NoteEffect
}
