package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.StudiedWord
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.model.WordSide
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The parts of a word's page (design v10 C1, C2, C3, C4). */
enum class WordPart { Places, Shapes, Beside, Language }

/**
 * One word studied (design v10 C1, C1b): the [word] with its places and its root's forms; whether the root is shown
 * and not the form ([wholeRoot]); the ayahs read so far, each by its place in the list ([shown]: a list of a thousand
 * ayahs is read as it is scrolled, and from wherever the sheet of the surahs takes it); the [form] the person chose
 * for verses in a list (ADR 0050), with the [fonts] of the printed one; the sheet of the surahs ([surahs]); and the
 * sheet of «إلى دراسة» ([pick]). [problem] is why the word cannot be shown.
 * [part] is which of the word's parts is open: «المواضع», or «الرسم» (C2) or «الجوار» (C3) or «اللغة»
 * (C4), which only a form has. [rootNote] is the first line of what the person wrote on its root.
 */
data class WordStudyUiState(
    val word: ScreenState<StudiedWord> = ScreenState.Loading,
    val part: WordPart = WordPart.Places,
    val wholeRoot: Boolean = false,
    val shown: Map<Int, FoundAyah> = emptyMap(),
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val surahs: Boolean = false,
    val rootNote: String? = null,
    val pick: StudyPick? = null,
    val problem: Problem? = null,
) : UiState

sealed interface WordStudyIntent : UiIntent {
    data object Back : WordStudyIntent
    data object Retry : WordStudyIntent

    /** «المواضع»، «الرسم»، «الجوار» and «اللغة». */
    data class Show(val part: WordPart) : WordStudyIntent

    /** «هذه الصيغة» and «الجذر كله». */
    data class Part(val wholeRoot: Boolean) : WordStudyIntent

    /** The ayah at [index] of the list is on screen, or nearly: the ones around it are read. */
    data class Near(val index: Int) : WordStudyIntent
    data class OpenAyah(val key: AyahKey) : WordStudyIntent

    /** The chip «٣١ سورة», and leaving its sheet. */
    data class Surahs(val open: Boolean) : WordStudyIntent
    data class ToSurah(val number: Int) : WordStudyIntent

    /** A form of the root, or one of the ways the Mushaf writes a form: its own page. */
    data class OpenWord(val word: StudyWord) : WordStudyIntent

    /** «الكل» of one of the lists of «الجوار». */
    data class OpenSide(val side: WordSide) : WordStudyIntent

    /** «ملاحظة على الجذر». */
    data object OpenRootNote : WordStudyIntent

    /** «موضعًا موضعًا». */
    data object Walk : WordStudyIntent
    data object ToStudy : WordStudyIntent
    data class Picked(val picked: StudyPicked) : WordStudyIntent
}

sealed interface WordStudyEffect : UiEffect {
    data object Back : WordStudyEffect
    data class Navigate(val key: AppNavKey) : WordStudyEffect

    /** The list goes to the ayah at [index], which has been read. */
    data class GoTo(val index: Int) : WordStudyEffect
}
