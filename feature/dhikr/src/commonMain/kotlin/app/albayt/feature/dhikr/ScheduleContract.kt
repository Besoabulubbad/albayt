package app.albayt.feature.dhikr

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveHeard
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
 * account with no name), what was [announced], and how many listen. [mine]: whoever is signed in recites it.
 */
data class LiveOnAir(
    val id: LiveId,
    val title: String,
    val reciter: String?,
    val announced: Announced,
    val listeners: Int,
    val mine: Boolean = false,
)

/**
 * A live that is to come (W2b, and the rows of W2): [at] is its hour, null for one set to begin at once that has
 * not begun; [soon] says its hour is near or the reciter is getting ready (the rules' "about to begin");
 * [reminded] is «ذكّرني» of whoever is signed in; [mine]: they set this live, and may change it and take it off.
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
    val mine: Boolean = false,
)

/**
 * Who looks at the schedule, as the session says: whether anybody is signed in, whether this build offers a way in
 * to someone who is not ([wayIn]), and whether their role may set a live ([recites]: a «قارئ», and an owner, who
 * recites with no other role).
 */
data class Viewer(
    val signedIn: Boolean = false,
    val wayIn: Boolean = false,
    /** The way in is offered on trial, and the page that offers it says so. */
    val onTrial: Boolean = false,
    val recites: Boolean = false,
    /** An owner, who recites with no other role: the line says what he may do, not a role he does not hold. */
    val owner: Boolean = false,
)

/** Whether a reminder that is kept reaches this phone, as the seam's notices say. */
enum class Told {
    /** The service has this phone's address for its person: a word arrives, where the phone lets the app notify. */
    Arrives,

    /** The person turned the account's notices off on this phone, and a live's reminder with them. */
    TurnedOff,

    /** Nothing tells this phone now: its build's service tells none, or the phone could not be given to it. */
    NotTold,
}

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

    /** Nobody is signed in: a reminder is sent to the phone of an account. */
    data object NeedsAccount : ScheduleSaid
}

/**
 * The live's part of ذِكر, and the page «الكل» of every live (W2, W2b, W2c, E3, X1).
 *
 * - [asking]: the live whose «ذكّرني» waits for the answer of the sheet before the phone's own question (X1).
 * - [busy]: the lives whose choice is on its way to the service.
 * - [refreshing]: «أعد المحاولة» was pressed, and the schedule is being asked again.
 * - [said]: the one line over the page.
 * - [viewer]: who looks, which decides whether «ذكّرني» is offered and whether the reciter's line stands (S0).
 * - [told]: whether a reminder reaches this phone.
 * - [canBeHeard]: whether this build, on this phone, has a sound for a live. Where it has none the card of a live on
 *   air says that listening comes later, and nothing of beginning a live is offered.
 * - [heard]: the live this phone hears, or why the one asked for is not heard (W2d): its own card says it.
 *   [failedAgain]: it failed the time before too.
 * - [askingNetwork]: the sheet before the phone's own question about devices on its network is open (ADR 0059).
 */
data class ScheduleUiState(
    val part: LivePart = LivePart.NotHere,
    val viewer: Viewer = Viewer(signedIn = true),
    val told: Told = Told.Arrives,
    val canBeHeard: Boolean = false,
    val heard: LiveHeard = LiveHeard.None,
    val failedAgain: Boolean = false,
    val askingNetwork: Boolean = false,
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

    /** The line over the page is not to stay: the page is left for another. */
    data object SaidRead : ScheduleIntent

    /** «دخول», where a reminder needs an account and this build offers the way in. */
    data object SignIn : ScheduleIntent

    /** «افتح أخبار حسابك», where the account's notices are turned off on this phone. */
    data object OpenNews : ScheduleIntent

    /** «بث جديد», on the reciter's line (S0). */
    data object NewLive : ScheduleIntent

    /** A press on a live the person set: its page, where it is changed or taken off the schedule. */
    data class OpenMine(val live: LiveId) : ScheduleIntent

    /** «ادخل البث» on the card of a live on air, «افتح البث» while it is heard: the live's own page. */
    data class Open(val live: LiveId) : ScheduleIntent

    /** «استمع» on that card, and «أعد المحاولة» where it failed: the live is heard here, and the page stays. */
    data class Listen(val live: LiveId) : ScheduleIntent

    /** «أوقف»: the live is left. */
    data object StopListening : ScheduleIntent

    /**
     * «اسمح»: the phone's own question about devices on its network is opened. With [orSettings], from the card's
     * button after a refusal, the phone's settings follow where it asks no more.
     */
    data class AllowNetwork(val orSettings: Boolean) : ScheduleIntent

    /** «ليس الآن» on that sheet, the scrim or Back: nothing is asked, and the card says what is missing. */
    data object NetworkLater : ScheduleIntent

    /** What the phone answered. */
    data class NetworkAnswered(val allowed: Boolean) : ScheduleIntent

    /** «ابدأ» on the reciter's line, or «عُد إلى بثك» once it is on air: his own page of his live. */
    data class Recite(val live: LiveId) : ScheduleIntent
}

sealed interface ScheduleEffect : UiEffect {
    data object Back : ScheduleEffect

    /** Open the page of every live on top of ذِكر. */
    data object OpenAll : ScheduleEffect

    /** Open the phone's own question about notifications, or its settings where the phone asks no more. */
    data object AskLeave : ScheduleEffect

    /** Open the way in. */
    data object OpenSignIn : ScheduleEffect

    /** Open «أخبار حسابك», where the account's notices are turned on and off for this phone. */
    data object OpenNews : ScheduleEffect

    /** Open the page where a live is set, or with [live] the page of one the person set. */
    data class OpenPlan(val live: LiveId?) : ScheduleEffect

    /** Open the page of a live on air, which enters it. */
    data class OpenLive(val live: LiveId) : ScheduleEffect

    /** Open the reciter's page of a live the person set: its check, or the live itself while it runs. */
    data class OpenRecite(val live: LiveId) : ScheduleEffect

    /** Open the phone's own question about devices on its network; with [orSettings], its settings after it. */
    data class AskNetwork(val orSettings: Boolean) : ScheduleEffect
}
