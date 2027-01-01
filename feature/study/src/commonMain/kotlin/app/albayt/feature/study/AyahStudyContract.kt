package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahContext
import app.albayt.core.domain.AyahKept
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.StudiedAyah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.SimilarAyah
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The parts of an ayah's page (design v10 Q8, Q8b, Q8c). */
enum class AyahPart { Words, Alike, Mine }

/** «في دراساتي» of an ayah (Q8c): what is [kept] of it, and the day each finding last changed, by its id ([days]). */
data class AyahMine(val kept: AyahKept, val days: Map<String, KeptDay>)

/** «المتشابهة» of an ayah (Q8b): the ayah with what it shares lit ([card]), and the [ayahs] that share it. */
data class AyahAlike(val card: FoundAyah, val ayahs: List<SimilarAyah>)

/**
 * One ayah studied (design v10 Q8): the [ayah] with its words; «السياق», [around] ayahs on each side (0 to 2), which
 * are in [context] once asked for; whether the ayah has its bookmark ([saved]); the sheet of «إلى دراسة» ([pick]);
 * and the [fonts] of the pages that what is shown is printed on. [problem] is why the ayah cannot be shown.
 *
 * [part] is which of its parts is open. The ayahs like it are in [alike] once that part is asked for, read as they are
 * scrolled to ([shown], by their place in the list) and drawn in the [form] the person chose. [mine] is what the person
 * wrote and kept about the ayah, null until it is read.
 */
data class AyahStudyUiState(
    val ayah: ScreenState<StudiedAyah> = ScreenState.Loading,
    val part: AyahPart = AyahPart.Words,
    val alike: AyahAlike? = null,
    val shown: Map<Int, FoundAyah> = emptyMap(),
    val form: TextForm = TextForm.Printed,
    val mine: AyahMine? = null,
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

    /** «الكلمات»، «المتشابهة» and «في دراساتي». */
    data class Part(val part: AyahPart) : AyahStudyIntent

    /** The ayah at [index] of «المتشابهة» is on screen, or nearly: the ones around it are read. */
    data class Near(val index: Int) : AyahStudyIntent

    /** An ayah like this one: its own page, at the ayahs like it. */
    data class OpenAlike(val key: AyahKey) : AyahStudyIntent

    /** «السياق»: one ayah on each side, two, and none. */
    data object Around : AyahStudyIntent
    data class OpenWord(val word: StudyWord) : AyahStudyIntent
    data object OpenNote : AyahStudyIntent

    /** A study that holds the ayah, and a finding that rests on it. */
    data class OpenStudy(val id: String) : AyahStudyIntent
    data class OpenFinding(val studyId: String, val id: String) : AyahStudyIntent

    /** «علامة»: the ayah's bookmark, set or taken off. */
    data object Bookmark : AyahStudyIntent
    data object ToStudy : AyahStudyIntent
    data class Picked(val picked: StudyPicked) : AyahStudyIntent
}

sealed interface AyahStudyEffect : UiEffect {
    data object Back : AyahStudyEffect
    data class Navigate(val key: AppNavKey) : AyahStudyEffect
}
