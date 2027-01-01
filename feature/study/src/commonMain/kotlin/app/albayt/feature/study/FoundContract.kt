package app.albayt.feature.study

import app.albayt.core.common.Problem
import app.albayt.core.domain.AyahHit
import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.LooserSearch
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PageFont
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.TextForm
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.StudyPick
import app.albayt.core.ui.StudyPicked
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The four ways to look at one result (design v10 Q7c). */
enum class FoundLook { InOrder, BySurah, ByForm, ByShape }

/** What a part of the result is named by. */
sealed interface PartName {
    data class Surah(val number: Int) : PartName

    /** A form, or as many as the phrase that was searched has words. */
    data class Form(val words: List<StudyWord>) : PartName
    data class Shape(val letters: String) : PartName
}

/** Which side of a found ayah another stands on that is shown with it («في آيتين متتاليتين»). */
enum class Beside { Before, After }

/** A line of the result: the heading of a part that opens, or an ayah. */
sealed interface FoundLine {
    /** [count] is of ayahs for a surah, and of places for a form and for a shape. */
    data class Part(val name: PartName, val count: Int, val open: Boolean) : FoundLine
    data class Verse(val hit: AyahHit, val beside: Beside? = null) : FoundLine
}

/** How much was found. [dropped], the search had more words than are searched at once. */
data class FoundCounts(val ayahs: Int, val places: Int, val surahs: Int, val dropped: Boolean = false)

/**
 * What an advanced search found (design v10 Q7c): its [counts]; the [lines] of the chosen [look], with the ayahs read
 * so far ([shown]); the nearest searches that do find something, where this one found nothing ([looser]); the sheet
 * that asks what to keep ([keeping]) and the one of the studies ([pick]); and the studies that keep this search
 * ([keptIn], by name). [locked], «دراسة» is closed for this person (Q8L): a search they kept is the simple list, with
 * no other ways to look, no conditions and no walk.
 */
data class FoundUiState(
    val search: StudySearch? = null,
    val counts: ScreenState<FoundCounts> = ScreenState.Loading,
    val look: FoundLook = FoundLook.InOrder,
    val lines: List<FoundLine> = emptyList(),
    val shown: Map<AyahHit, FoundAyah> = emptyMap(),
    val form: TextForm = TextForm.Printed,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val surahNames: Map<Int, String> = emptyMap(),
    val looser: List<LooserSearch> = emptyList(),
    val keeping: Boolean = false,
    val pick: StudyPick? = null,
    val keptIn: List<String> = emptyList(),
    val locked: Boolean = false,
    val problem: Problem? = null,
) : UiState

sealed interface FoundIntent : UiIntent {
    data object Back : FoundIntent
    data object Retry : FoundIntent

    /** The sliders: the conditions, as they are. */
    data object Conditions : FoundIntent
    data class Look(val look: FoundLook) : FoundIntent

    /** A part's heading: its ayahs open under it, or close. */
    data class Turn(val name: PartName) : FoundIntent

    /** The line at [index] is on screen, or nearly: the ayahs around it are read. */
    data class Near(val index: Int) : FoundIntent
    data class OpenAyah(val key: AyahKey) : FoundIntent
    data class Take(val looser: LooserSearch) : FoundIntent
    data object Walk : FoundIntent

    /** «احفظ في دراسة», and leaving its sheet. */
    data class Keep(val asking: Boolean) : FoundIntent
    data object KeepSearch : FoundIntent
    data object KeepAyahs : FoundIntent
    data class Picked(val picked: StudyPicked) : FoundIntent
}

sealed interface FoundEffect : UiEffect {
    data object Back : FoundEffect
    data class Navigate(val key: AppNavKey) : FoundEffect

    /** [key] takes the place of this page and of the conditions under it. */
    data class Replace(val key: AppNavKey) : FoundEffect

    /** The list goes back to its beginning: it is another list now. */
    data object ToTop : FoundEffect
}
