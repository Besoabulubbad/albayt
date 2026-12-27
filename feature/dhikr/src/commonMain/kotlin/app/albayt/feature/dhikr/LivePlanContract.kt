package app.albayt.feature.dhikr

import app.albayt.core.common.Problem
import app.albayt.core.live.LiveId
import app.albayt.core.live.Weekday
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate

/** What a live recites, as S1's segments name it. «من آية إلى آية» is not here: no picker is drawn for its two ends. */
enum class PortionKind { Hizb, Juz, Surah }

/** «يتكرر»: لا، كل يوم، أيام محددة. */
enum class RepeatKind { Once, Daily, Days }

/** What the page says after a press, in one line: the service's own refusal, or a failure with its cause. */
sealed interface PlanSaid {
    /** The live could not be set or changed. With [Problem.again] it failed twice for one cause. */
    data class NotSet(val problem: Problem) : PlanSaid

    /** The live could not be taken off the schedule. */
    data class NotCancelled(val problem: Problem) : PlanSaid

    /** The hour passed while the page stood open. */
    data object HourPassed : PlanSaid

    /** The person holds no role that sets a live, or no longer does. */
    data object NotAReciter : PlanSaid

    /** The live is another person's. */
    data object NotYours : PlanSaid

    /** It has begun: it is ended, not changed or cancelled. */
    data object Begun : PlanSaid

    /** It is no longer in the schedule: it is over, or was taken off from another phone. */
    data object Gone : PlanSaid

    /** Nobody is signed in any more. */
    data object NeedsAccount : PlanSaid

    /** A refusal this page has no sentence for. */
    data object Refused : PlanSaid
}

/**
 * «بث جديد» (design v10 S1), and the page of a live the person set.
 *
 * - [live]: the live whose page this is, or null for a new one. [ready]: its plan has been read from the schedule;
 *   until then the page shows nothing to change. [gone]: the schedule holds no such live.
 * - [kind] and [number]: what is recited; [surah] names the surah from the bundled text, null when it cannot be
 *   read.
 * - [day], [hour] and [minute] are the phone's own, where its person is; [today] bounds the day.
 * - [passed]: the hour chosen is not after now. [longest]: the longest title the rules take.
 * - [days]: the weekdays of «أيام محددة», the weekday of [day] always among them; empty for any other [repeat].
 * - [near]: the live is about to begin, and those who asked were told so.
 * - [begins]: this build has a sound for a live, so one may be set to begin now. [atOnce]: «الآن» is chosen, and the
 *   plan has no day, no hour and no repeat to choose.
 * - [busy]: a request is on its way. [cancelling]: the question before «ألغِ البث» is up.
 */
data class LivePlanUiState(
    val live: LiveId? = null,
    val ready: Boolean = true,
    val gone: Boolean = false,
    val kind: PortionKind = PortionKind.Hizb,
    val number: Int = 1,
    val surah: String? = null,
    val title: String = "",
    val longest: Int = 0,
    val today: LocalDate,
    val day: LocalDate,
    val hour: Int,
    val minute: Int,
    val passed: Boolean = false,
    val repeat: RepeatKind = RepeatKind.Once,
    val days: Set<Weekday> = emptySet(),
    val near: Boolean = false,
    val busy: Boolean = false,
    val cancelling: Boolean = false,
    val said: PlanSaid? = null,
    val begins: Boolean = false,
    val atOnce: Boolean = false,
) : UiState {
    val titleTooLong: Boolean get() = title.trim().length > longest

    /** Everything a plan needs is there, and its hour is to come. */
    val whole: Boolean
        get() = title.isNotBlank() && !titleTooLong && (atOnce || !passed)

    val lastNumber: Int get() = kind.last
}

/** How many there are of each: sixty hizbs, thirty juz, 114 surahs. */
val PortionKind.last: Int
    get() = when (this) {
        PortionKind.Hizb -> HIZBS
        PortionKind.Juz -> JUZ
        PortionKind.Surah -> SURAHS
    }

sealed interface LivePlanIntent : UiIntent {
    data object Back : LivePlanIntent

    /** A segment of «ماذا ستقرأ؟». */
    data class Kind(val kind: PortionKind) : LivePlanIntent

    /** The stepper under it: one less, or one more. */
    data class Step(val by: Int) : LivePlanIntent
    data class Title(val text: String) : LivePlanIntent

    /** «الآن» or «لاحقًا», under «الموعد». */
    data class AtOnce(val now: Boolean) : LivePlanIntent

    /** The three steppers of «الموعد»: a day, an hour, five minutes, less or more. */
    data class Day(val by: Int) : LivePlanIntent
    data class Hour(val by: Int) : LivePlanIntent
    data class Minute(val by: Int) : LivePlanIntent
    data class Repeats(val repeat: RepeatKind) : LivePlanIntent

    /** A weekday of «أيام محددة», chosen or let go. The day's own weekday is not let go: its press does nothing. */
    data class Weekly(val day: Weekday) : LivePlanIntent

    /** «حدّد الموعد», «احفظ التغيير», or «التالي: فحص الصوت». */
    data object Submit : LivePlanIntent

    /** «ألغِ هذا البث»: the question first. */
    data object AskCancel : LivePlanIntent

    /** «ألغِ البث», in the question. */
    data object Cancel : LivePlanIntent

    /** «تراجع», the scrim or Back: the live stays. */
    data object Keep : LivePlanIntent

    /** «أعد المحاولة» of the line that says a request failed. */
    data object Retry : LivePlanIntent

    /** The line over the page has been read. */
    data object SaidRead : LivePlanIntent
}

sealed interface LivePlanEffect : UiEffect {
    data object Back : LivePlanEffect

    /** The live is set to begin now: the check before it opens in this page's place (S2). */
    data class OpenRecite(val live: LiveId) : LivePlanEffect
}

private const val HIZBS = 60
private const val JUZ = 30
private const val SURAHS = 114
