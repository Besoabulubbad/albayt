package app.albayt.feature.shelf

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.OpenFinding
import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.PageFont
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.KeptDay
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * The page of one finding (design v10 Q9d): what the person concluded, in their words, and the ayahs it rests on.
 *
 * - [finding] is what is kept of it, once it is read; [written] and [changed] are its days as they are said today.
 *   [text] is what the field holds: the words kept when the page opened, then whatever the person types.
 * - [failed] is what could not be done at the last try, and [failedBy] why: the page says so under the field.
 * - The ayahs are always in their printed shape, whichever form the lists are in: a word is chosen in them by a press
 *   on it. [fonts] are the page fonts they are drawn with, by page.
 * - Over the page, one at a time ([over]).
 * - [problem] is what the page says, in the cause's own words, when the finding cannot be shown.
 */
data class FindingUiState(
    val finding: ScreenState<OpenFinding> = ScreenState.Loading,
    val written: KeptDay? = null,
    val changed: KeptDay? = null,
    val text: String = "",
    val failed: FindingFailure? = null,
    val failedBy: Cause? = null,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val over: FindingSheet? = null,
    val problem: Problem? = null,
) : UiState

/** What the page could not do with the finding on the device. */
enum class FindingFailure { Keep, Ayahs, Delete }

/** What is open over a finding's page. */
sealed interface FindingSheet {
    data object Menu : FindingSheet
    data object Delete : FindingSheet

    /** «صيغ سابقة»: the wordings it had, each with the day it was replaced. */
    data class Wordings(val days: Map<String, KeptDay>) : FindingSheet

    /** The ⋮ of an ayah it rests on, and the words of that ayah, one of which may be meant. */
    data class Ayah(val key: AyahKey) : FindingSheet
    data class Words(val key: AyahKey) : FindingSheet
}

sealed interface FindingIntent : UiIntent {
    data object Back : FindingIntent
    data object Retry : FindingIntent

    /** The field's words changed. */
    data class Typed(val text: String) : FindingIntent

    /** The app left the front, or another page came over this one: what is typed is kept at once. */
    data object Left : FindingIntent

    /** «أعد المحاولة», after what was typed could not be kept, or the finding could not be deleted. */
    data object TryAgain : FindingIntent

    data class Open(val sheet: FindingSheet) : FindingIntent
    data object OpenWordings : FindingIntent
    data object Close : FindingIntent

    /** «أعد هذه الصيغة»: an earlier wording takes the place of the words, which join the earlier ones. */
    data class BringBack(val wording: EarlierWording) : FindingIntent

    /** A press on a word of an ayah it rests on, by its place in the line of words (0-based). */
    data class Mean(val key: AyahKey, val place: Int) : FindingIntent
    data class Lift(val key: AyahKey) : FindingIntent
    data class OpenAyah(val key: AyahKey) : FindingIntent

    /** «أضف آية من الدراسة». */
    data object AddAyah : FindingIntent

    data object Copy : FindingIntent

    /** «احذف», once it was asked. */
    data object Delete : FindingIntent
}

sealed interface FindingEffect : UiEffect {
    data object Back : FindingEffect
    data class Navigate(val key: AppNavKey) : FindingEffect

    /** «انسخ»: [words] as the field holds them, with the ayahs [finding] rests on. */
    data class Copy(val words: String, val finding: OpenFinding) : FindingEffect
}
