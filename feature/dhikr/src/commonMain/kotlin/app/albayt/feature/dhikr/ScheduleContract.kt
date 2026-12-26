package app.albayt.feature.dhikr

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.LiveId
import app.albayt.core.live.Repeat
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * What a live recites, as it was announced, with its surahs named from the bundled text. A name is null when that
 * text cannot be read: the line is then left out, never guessed.
 */
sealed interface Announced {
    data class Hizb(val number: Int) : Announced
    data class Juz(val number: Int) : Announced
    data class Surah(val name: String?) : Announced
    data class Range(val fromSurah: String?, val fromAyah: Int, val toSurah: String?, val toAyah: Int) : Announced
}

/**
 * A live that is on air (design v10 W2): its [title], who recites it by the name they chose ([reciter], null for an
 * account with no name), what was [announced], and how many listen.
 */
data class LiveOnAir(
    val id: LiveId,
    val title: String,
    val reciter: String?,
    val announced: Announced,
    val listeners: Int,
)

/**
 * A live that is to come (W2b, and the rows of W2): [at] is its hour, null for one set to begin at once that has
 * not begun; [soon] says its hour is near or the reciter is getting ready (the rules' "about to begin");
 * [reminded] is this phone's own «ذكّرني».
 */
data class LiveToCome(
    val id: LiveId,
    val title: String,
    val reciter: String?,
    val announced: Announced,
    val at: Instant?,
    val repeat: Repeat,
    val soon: Boolean,
    val reminded: Boolean,
)

/** ذِكر's live part, by what the schedule says (docs/specs/realtime.md, "The schedule"). */
sealed interface LivePart {
    /** This build asks no service: nothing of a live is drawn, and the page is as it has been. */
    data object NotHere : LivePart

    /** Asked, and not answered yet. */
    data object Loading : LivePart

    /**
     * The lives on air, then those to come by their hour. [now] and [zone] are the phone's own, as they stood when
     * this was made: the lines say days and hours where the person is.
     */
    data class Known(
        val onAir: List<LiveOnAir>,
        val coming: List<LiveToCome>,
        val now: Instant,
        val zone: TimeZone,
    ) : LivePart

    /** It cannot be known now, and why: no connection (E3), or a service that does not answer. */
    data class Unknown(val cause: Cause) : LivePart
}

/** What the page says over itself after a press, in one line. */
sealed interface ScheduleSaid {
    /** «ذكّرني» could not be kept, or taken back. With [Problem.again] it failed twice for one cause. */
    data class NotKept(val problem: Problem) : ScheduleSaid

    /** The live is no longer in the schedule: it is over, or was taken back. */
    data object LiveGone : ScheduleSaid

    /** It has begun: there is nothing left to be reminded of. */
    data object LiveBegan : ScheduleSaid
}

/**
 * The live's part of ذِكر, and the page «الكل» of every live (W2, W2b, W2c, E3, X1).
 *
 * - [asking]: the live whose «ذكّرني» waits for the answer of the sheet before the phone's own question (X1).
 * - [busy]: the lives whose choice is on its way to the service.
 * - [refreshing]: «أعد المحاولة» was pressed, and the schedule is being asked again.
 * - [said]: the one line over the page.
 */
data class ScheduleUiState(
    val part: LivePart = LivePart.NotHere,
    val asking: LiveId? = null,
    val busy: Set<LiveId> = emptySet(),
    val refreshing: Boolean = false,
    val said: ScheduleSaid? = null,
) : UiState

sealed interface ScheduleIntent : UiIntent {
    /** The way back, on the page of every live. */
    data object Back : ScheduleIntent

    /** The page is on screen: the schedule is asked again, and the lines are counted from this moment. */
    data object Shown : ScheduleIntent

    /** «الكل». */
    data object OpenAll : ScheduleIntent

    /** «أعد المحاولة», where the schedule is not known. */
    data object Retry : ScheduleIntent

    /**
     * «ذكّرني» on [live], or taking it back. [mayNotify] is whether the phone lets the app notify now: where it does
     * not, turning a reminder on asks first (X1).
     */
    data class Remind(val live: LiveId, val on: Boolean, val mayNotify: Boolean) : ScheduleIntent

    /** «اسمح», on the sheet: the reminder is kept, and the phone's own question is opened. */
    data object Allow : ScheduleIntent

    /** «ليس الآن», the scrim or Back: nothing is kept and nothing is asked. */
    data object NotNow : ScheduleIntent

    /** «افتح الإعدادات», where a reminder is on and the phone does not let the app notify. */
    data object OpenNotifySettings : ScheduleIntent

    /** «أعد المحاولة» of the line that says a reminder was not kept. */
    data object RetryRemind : ScheduleIntent

    /** The line over the page has been read, or its time is over. */
    data object SaidRead : ScheduleIntent
}

sealed interface ScheduleEffect : UiEffect {
    data object Back : ScheduleEffect

    /** Open the page of every live on top of ذِكر. */
    data object OpenAll : ScheduleEffect

    /** Open the phone's own question about notifications, or its settings where the phone asks no more. */
    data object AskLeave : ScheduleEffect
}
