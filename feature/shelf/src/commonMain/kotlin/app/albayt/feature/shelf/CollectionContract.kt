package app.albayt.feature.shelf

import app.albayt.core.common.Problem
import app.albayt.core.domain.OpenCollection
import app.albayt.core.domain.OpenFinding
import app.albayt.core.domain.StudyWordRow
import app.albayt.core.model.AyahKey
import app.albayt.core.model.Finding
import app.albayt.core.model.PageFont
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The parts of a study's page (design v10 Q9, Q9b, Q9c): the words it gathers from, its ayahs, and what the person
 * concluded.
 */
enum class StudyPart { Words, Ayahs, Findings }

/** A row of the study's ayahs whose ⋮ is open: the ayah, in the section it was pressed in (null for «بلا قسم»). */
data class AyahInStudy(val key: AyahKey, val section: String? = null)

/** What a card of «الخلاصات» shows (Q9c): the finding, and the day it last changed, as it is said today. */
data class FindingRow(val finding: Finding, val day: KeptDay)

/**
 * One study opened (design v10 Q9, Q9b; docs/specs/screens/study.md): its name, the words it gathers from, and its
 * ayahs in the person's own order. In the code it is still a collection, as it is where it is kept (ADR 0069).
 *
 * - [part] is the part shown: the words when it has any as it opens, or nothing at all; else the ayahs. [words] is
 *   whether the page has parts at all: in a version without «دراسة» it has only the ayahs. [locked], the house has
 *   closed «دراسة» for this person (Q8L): a word's row has the lock and opens nothing, and a kept search still does.
 * - [findings] is what the person concluded, the last changed first, each with its day.
 * - [form] is the form the person chose for a verse in a list (ADR 0050), and [fonts] the page fonts the printed
 *   form draws with, by page.
 * - What is open over the page, one at a time: the page's own [menu]; the menu of the ayah [verseMenu]; what is
 *   [asked] while the study is arranged, its sections, its words, its question and its ties; the name
 *   being typed while the collection is renamed ([renaming]); the question before it is deleted ([deleting]); and
 *   the question before the ayah [removing] is taken out of it.
 * - [problem] is what the page says, in the cause's own words, when the collection cannot be shown.
 */
data class CollectionUiState(
    val collection: ScreenState<OpenCollection> = ScreenState.Loading,
    val part: StudyPart = StudyPart.Ayahs,
    val words: Boolean = false,
    val locked: Boolean = false,
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val findings: List<FindingRow> = emptyList(),
    val menu: Boolean = false,
    val verseMenu: AyahInStudy? = null,
    val asked: StudyAsked? = null,
    val renaming: TypedName? = null,
    val deleting: Boolean = false,
    val removing: AyahKey? = null,
    val problem: Problem? = null,
    /** Whether this phone makes clips: «مقطع فيديو» in an ayah's menu (V1). */
    val clips: Boolean = false,
) : UiState

sealed interface CollectionIntent : UiIntent {
    data object Back : CollectionIntent
    data object Retry : CollectionIntent

    /** «الكلمات»، «الآيات» and «الخلاصات». */
    data class Show(val part: StudyPart) : CollectionIntent

    /** A word's row, and «تابع»: its places, from where the walk stopped. */
    data class OpenWord(val word: StudyWordRow) : CollectionIntent

    /** «أضف كلمة أو بحثًا»: the search, whose results lead to a word's page and can themselves be kept. */
    data object AddWord : CollectionIntent

    /** An ayah's row: the Mushaf opens at it. */
    data class OpenAyah(val key: AyahKey) : CollectionIntent

    /**
     * The note of an ayah: a press on its first line under the ayah, or «ملاحظة» in the ayah's menu, which also
     * opens the page of an ayah that has no note yet, to write one.
     */
    data class OpenNote(val key: AyahKey) : CollectionIntent

    /** «مقطع فيديو», in an ayah's menu: a clip of that ayah. */
    data class MakeClip(val key: AyahKey) : CollectionIntent

    /** «افتح المصحف» of a collection with no ayah yet. */
    data object OpenMushaf : CollectionIntent

    /** The ⋮ of the top bar, and leaving its menu without choosing. */
    data class Menu(val open: Boolean) : CollectionIntent

    /** The ⋮ of an ayah's row, and (null) leaving its menu without choosing. */
    data class VerseMenu(val row: AyahInStudy?) : CollectionIntent

    /** «حرّك لأعلى» and «حرّك لأسفل», from an ayah's menu: one place, among the ayahs it stands with. */
    data class Move(val row: AyahInStudy, val down: Boolean) : CollectionIntent

    /** What is done with the study's words, sections, question and ties. */
    data class Arrange(val what: StudyArranging) : CollectionIntent

    /** A chip of «دراسات متصلة»: that study's page. */
    data class OpenTied(val id: String) : CollectionIntent

    /** A finding's card, and «خلاصة جديدة». */
    data class OpenFinding(val id: String) : CollectionIntent
    data object NewFinding : CollectionIntent

    /** «صدّر نصًّا», from the page's menu: the study as plain text, in the phone's own sheet. */
    data object Export : CollectionIntent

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

    /** The [study] leaves the phone as text, with its [findings] and the ayahs each rests on. */
    data class Export(val study: OpenCollection, val findings: List<OpenFinding>) : CollectionEffect
}
