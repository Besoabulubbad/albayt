package app.albayt.feature.shelf

import app.albayt.core.common.Problem
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The two parts of a study's page (design v10 Q9, Q9b): the words it gathers from, and its ayahs. */
enum class StudyPart { Words, Ayahs }

/**
 * One study opened (design v10 Q9, Q9b; docs/specs/screens/study.md): its name, the words it gathers from, and its
 * ayahs in the person's own order. In the code it is still a collection, as it is where it is kept (ADR 0069).
 *
 * - [part] is the part shown: the words when it has any as it opens, else the ayahs. [words] is whether the page has
 *   the two parts at all: where «دراسة» is closed it has only the ayahs.
 * - [form] is the form the person chose for a verse in a list (ADR 0050), and [fonts] the page fonts the printed
 *   form draws with, by page.
 * - What is open over the page, one at a time: the page's own [menu]; the menu of the ayah [verseMenu]; the name
 *   being typed while the collection is renamed ([renaming]); the question before it is deleted ([deleting]); and
 *   the question before the ayah [removing] is taken out of it.
 * - [problem] is what the page says, in the cause's own words, when the collection cannot be shown.
 */
data class CollectionUiState(
    val collection: ScreenState<OpenCollection> = ScreenState.Loading,
    val part: StudyPart = StudyPart.Ayahs,
    val words: Boolean = false,
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val menu: Boolean = false,
    val verseMenu: AyahKey? = null,
    val renaming: TypedName? = null,
    val deleting: Boolean = false,
    val removing: AyahKey? = null,
    val problem: Problem? = null,
) : UiState

sealed interface CollectionIntent : UiIntent {
    data object Back : CollectionIntent
    data object Retry : CollectionIntent

    /** «الكلمات» and «الآيات». */
    data class Show(val part: StudyPart) : CollectionIntent

    /** A word's row, and «تابع»: its places, from where the walk stopped. */
    data class OpenWord(val word: StudyWordRow) : CollectionIntent

    /** «أضف كلمة»: the search, whose results lead to a word's page. */
    data object AddWord : CollectionIntent

    /** An ayah's row: the Mushaf opens at it. */
    data class OpenAyah(val key: AyahKey) : CollectionIntent

    /**
     * The note of an ayah: a press on its first line under the ayah, or «ملاحظة» in the ayah's menu, which also
     * opens the page of an ayah that has no note yet, to write one.
     */
    data class OpenNote(val key: AyahKey) : CollectionIntent

    /** «افتح المصحف» of a collection with no ayah yet. */
    data object OpenMushaf : CollectionIntent

    /** The ⋮ of the top bar, and leaving its menu without choosing. */
    data class Menu(val open: Boolean) : CollectionIntent

    /** The ⋮ of an ayah's row, and (null) leaving its menu without choosing. */
    data class VerseMenu(val key: AyahKey?) : CollectionIntent

    /** «حرّك لأعلى» and «حرّك لأسفل», from an ayah's menu: one place. */
    data class Move(val key: AyahKey, val down: Boolean) : CollectionIntent

    /** «أزل من الدراسة», from an ayah's menu: the question is asked first. */
    data class AskRemove(val key: AyahKey) : CollectionIntent
    data class AnswerRemove(val remove: Boolean) : CollectionIntent

    /** «أعد التسمية», from the page's menu, and leaving its sheet without renaming. */
    data class Rename(val asking: Boolean) : CollectionIntent
    data class NameTyped(val text: String) : CollectionIntent

    /** «احفظ», or the keyboard's done key. */
    data object NameDone : CollectionIntent

    /** «احذف الدراسة», from the page's menu: the question is asked first. */
    data object AskDelete : CollectionIntent
    data class AnswerDelete(val delete: Boolean) : CollectionIntent
}

sealed interface CollectionEffect : UiEffect {
    data object Back : CollectionEffect
    data class Navigate(val key: AppNavKey) : CollectionEffect
}
