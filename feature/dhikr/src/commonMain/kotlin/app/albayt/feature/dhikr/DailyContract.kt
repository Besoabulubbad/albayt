package app.albayt.feature.dhikr

import app.albayt.core.domain.DailyCall
import app.albayt.core.domain.DailyDay
import app.albayt.core.domain.DailySitting
import app.albayt.core.domain.DailyUpcoming
import app.albayt.core.domain.HizbSpan
import app.albayt.core.model.City
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * «تلاوة اليوم» (ADR 0062, docs/specs/screens/daily-reading.md; the board's T0 to T7): the first opening, the day's
 * page, «أتممت الحزب», «أوقات التلاوة» and «ابدأ من حزب آخر», which are pages of their own on the same state.
 *
 * - [loading] until the day is first read; [failed] where the Mushaf's parts could not be read.
 * - [day] is today as the rules give it; it is kept on screen while a sheet changes it. [upcoming] is the
 *   recitation that comes next, and [city] the name of the city the sun's times are for.
 * - [time] is the id of the recitation whose sheet is open.
 * - [hizbs] are the Mushaf's sixty, once «ابدأ من حزب آخر» has read them; [startFrom] is the one it asks about.
 * - [finished] is the hizb that was just finished in the Mushaf: while it stands, the page is «أتممت الحزب».
 * - [asking], the sheet before the phone's question about notifications is up.
 */
data class DailyUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val day: DailyDay? = null,
    val upcoming: DailyUpcoming? = null,
    val city: City? = null,
    val time: String? = null,
    val hizbs: List<HizbSpan>? = null,
    val startFrom: HizbSpan? = null,
    val finished: HizbSpan? = null,
    val asking: Boolean = false,
) : UiState {
    /** The recitation whose sheet is open, as it is today. */
    val sitting: DailySitting? get() = day?.sittings?.firstOrNull { it.time.id == time }
}

sealed interface DailyIntent : UiIntent {
    /** A press that only leads somewhere: the model changes nothing and says where. */
    sealed interface Way : DailyIntent

    /** A press that changes what is kept, from a row that is in no sheet. */
    sealed interface Kept : DailyIntent

    data object Back : Way

    /** The page came back on screen: the day is read again, since it may be another day. */
    data object Shown : DailyIntent

    /**
     * «تلاوة اليوم» itself came on screen, at first or back from the Mushaf: as [Shown], and where a hizb was just
     * finished there the page is «أتممت الحزب».
     */
    data object Returned : DailyIntent

    /**
     * «ابدأ» of the first opening: from now the recitations call. [mayNotify] is whether the phone lets the app
     * notify; where it does not and a recitation calls, the sheet that asks comes up.
     */
    data class Begin(val mayNotify: Boolean) : DailyIntent

    /** The page's one filled button: «ابدأ الحزب …», «تابع من الصفحة …», and «اقرأ من الحزب … الآن». */
    data object Read : DailyIntent
    data object Retry : DailyIntent

    /** The row of the city. */
    data object OpenCity : Way

    /** The sliders in the bar: «أوقات التلاوة». */
    data object OpenTimes : Way

    /** The row «ابدأ من حزب آخر». */
    data object OpenHizbs : Way

    /** A recitation's row. */
    data class OpenTime(val id: String) : DailyIntent

    /** The chip at a row's end on the first opening: the next of «إشعار», «منبّه», «بلا تذكير». */
    data class NextCall(val id: String, val alarms: Boolean, val mayNotify: Boolean) : Kept

    /** A row's switch on «أوقات التلاوة». */
    data class Switch(val id: String, val on: Boolean) : Kept

    /** «أضف تلاوة»: a time of the person's own, whose sheet opens at once, on the clock. */
    data object Add : Kept
    data object CloseSheet : DailyIntent

    /** What a recitation's sheet changes. Each is kept at once. */
    sealed interface Time : DailyIntent {
        /** «وقت أختاره», and a press on a time of the person's own: the clock is asked for. */
        data object Choose : Time

        /** The minute of the day the person chose on the clock. */
        data class At(val minute: Int) : Time

        /** An hour less or more, where the sheet has its own steppers. */
        data class Hour(val by: Int) : Time

        /** Five minutes less or more, on the fives. */
        data class Minute(val by: Int) : Time

        /** «مع الشمس», and «عُد إلى وقت الشمس». */
        data object BySun : Time
        data class Call(val call: DailyCall, val mayNotify: Boolean) : Time

        /** «احذف هذه التلاوة», for a time the person added. */
        data object Delete : Time
    }

    /** «بعد عشر دقائق», the switch. */
    data class Snooze(val on: Boolean) : Kept

    /** «صوت المنبّه». */
    data object Sound : Way

    /** The sheet before the phone's question: «اسمح», and «ليس الآن». */
    sealed interface Leave : DailyIntent {
        data object Allow : Leave
        data object NotNow : Leave
    }

    /** The page «ابدأ من حزب آخر». */
    sealed interface Hizb : DailyIntent {
        /** The page came on screen: the day is read, and the sixty with it. */
        data object Shown : Hizb

        /** A hizb's row: the page asks once before the place moves, and only closes where it is there already. */
        data class Ask(val number: Int) : Hizb

        /** «ابدأ من هنا»: the hizb asked about is in hand, at its first page, and the page closes. */
        data object Start : Hizb
    }
}

sealed interface DailyEffect : UiEffect {
    data object Back : DailyEffect

    /** The page where the city is chosen. */
    data object OpenCity : DailyEffect

    /** «أوقات التلاوة». */
    data object OpenTimes : DailyEffect

    /** «ابدأ من حزب آخر». */
    data object OpenHizbs : DailyEffect

    /** Open the Mushaf at [page] in the reading's mode. */
    data class Read(val page: Int) : DailyEffect

    /** The phone's own question about notifications. */
    data object AskToNotify : DailyEffect

    /** The phone's own clock, opened at [minute] of the day. */
    data class PickTime(val minute: Int) : DailyEffect

    /** The phone's page where the alarm's sound is chosen. */
    data object ChooseSound : DailyEffect
}

/**
 * What the phone lets the app do, which the pages' lines speak of.
 *
 * - [notifications]: whether it may notify. Where it may not, a recitation's row says so in place of how it calls.
 * - [exact]: whether an alarm may ring at its exact minute; [allowExact] opens the phone's page for that leave.
 * - [alarms]: whether this phone has the app's alarm at all. Where it has not, «منبّه» is not offered.
 * - [clock]: whether the phone has a clock picker of its own. Where it has not, a recitation's sheet steps its time.
 */
data class DailyLeaves(
    val notifications: Boolean = true,
    val exact: Boolean = true,
    val alarms: Boolean = true,
    val clock: Boolean = true,
    val allowExact: () -> Unit = {},
)
