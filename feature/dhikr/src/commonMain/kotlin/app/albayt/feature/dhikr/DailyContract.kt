package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.HizbSpan
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «تلاوة اليوم» (ADR 0062, docs/specs/screens/daily-reading.md): the hizb in hand, today's recitations with their
 * times and calls, and the two sheets over the page.
 *
 * - [loading] until the day is first read; [failed] where the Mushaf's parts could not be read.
 * - [day] is today as the rules give it; it is kept on screen while a sheet changes it.
 * - [time] is the id of the recitation whose sheet is open, [startFrom] the hizb «ابدأ من حزب آخر» shows.
 */
data class DailyUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val day: DailyDay? = null,
    val time: String? = null,
    val startFrom: HizbSpan? = null,
) : UiState {
    /** The recitation whose sheet is open, as it is today. */
    val sitting: DailySitting? get() = day?.sittings?.firstOrNull { it.time.id == time }
}

sealed interface DailyIntent : UiIntent {
    data object Back : DailyIntent

    /** The page came back on screen: the day is read again, since it may be another day. */
    data object Shown : DailyIntent

    /** The page's one filled button: «ابدأ», «تابع من الصفحة …», «اقرأ الحزب …». */
    data object Read : DailyIntent
    data object Retry : DailyIntent

    /** The line that says no city is chosen. */
    data object OpenCity : DailyIntent

    /** A recitation's row. */
    data class OpenTime(val id: String) : DailyIntent

    /** «أضف وقتًا»: a time of the person's own, whose sheet opens at once. */
    data object Add : DailyIntent
    data object CloseSheet : DailyIntent

    /** What a recitation's sheet changes. Each is kept at once. */
    sealed interface Time : DailyIntent {
        data class On(val on: Boolean) : Time

        /** An hour less or more. */
        data class Hour(val by: Int) : Time

        /** Five minutes less or more, on the fives. */
        data class Minute(val by: Int) : Time

        /** «عُد إلى وقت الشمس». */
        data object BySun : Time
        data class Call(val call: DailyCall) : Time

        /** «احذف هذا الوقت», for a time the person added. */
        data object Delete : Time
    }

    /** «ابدأ من حزب آخر» and its sheet. */
    sealed interface Hizb : DailyIntent {
        data object Open : Hizb
        data class Step(val by: Int) : Hizb

        /** «ابدأ من هنا»: the hizb shown is in hand, at its first page. */
        data object Start : Hizb
    }
}

sealed interface DailyEffect : UiEffect {
    data object Back : DailyEffect

    /** The page where the city is chosen. */
    data object OpenCity : DailyEffect

    /** Open the Mushaf at [page] in the reading's mode. [first] is the person's first «ابدأ». */
    data class Read(val page: Int, val first: Boolean) : DailyEffect
}

/**
 * What the phone lets the app do, which the page's lines speak of: whether it may notify, whether an alarm may ring
 * at its exact minute, and whether this phone has the app's alarm at all ([alarms]; where it has not, «منبّه» is
 * not offered). [allowNotifications] and [allowExact] are the presses that ask for the first two.
 */
data class DailyLeaves(
    val notifications: Boolean = true,
    val exact: Boolean = true,
    val alarms: Boolean = true,
    val allowNotifications: () -> Unit = {},
    val allowExact: () -> Unit = {},
)
