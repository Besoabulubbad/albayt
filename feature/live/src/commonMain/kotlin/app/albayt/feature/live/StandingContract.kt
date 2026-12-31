package app.albayt.feature.live

import app.albayt.core.common.Problem
import app.albayt.core.live.Ayah
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Where this person stands in the live: what the foot of the listener's page has for them (L3g, L4c). */
sealed interface Standing {
    /**
     * Nothing is offered: the live is not running for this phone, its person is its reciter, or this build has no
     * sound for a live, so that somebody let onto the stage could not be heard.
     */
    data object None : Standing

    /** Among the listeners, with a hand to raise. */
    data class Listens(val hand: HandIs) : Standing

    /** On the stage. [leaving]: they are on their way down, and nothing more can be pressed. */
    data class Seated(val microphone: OwnMicrophoneIs, val leaving: Boolean = false) : Standing
}

/** The hand of somebody who listens. */
enum class HandIs {
    Down,

    /** A press on it is on its way to the live: no second one is taken. */
    OnItsWay,

    /** The request was sent, and waits for the reciter: the live says so, and a press takes it back. */
    Up,
}

/**
 * The microphone of a person on the stage, as their page shows it. It is **this phone's own word** and not the live's:
 * [Open] only while the sound is really sent and the person wants it so. The live is told of it after.
 */
enum class OwnMicrophoneIs {
    /** While the live is recited: closed, and it cannot be opened. */
    HeldClosed,

    /** A press opens it. */
    Closed,

    /** Asked of the live, and not open yet. */
    Opening,

    /** Everyone hears it. */
    Open,

    /** The person refused it at the phone's question, and the phone would ask once more. */
    RefusedOnce,

    /** The phone asks no more: its settings are the one way. */
    RefusedForGood,

    /** This phone has no sound of the live now, so there is nothing to speak into: the sound's own line says why. */
    NoSound,

    /** The seat is on another phone of theirs, which is the one that speaks. */
    OnAnotherPhone,
}

/** Whether the phone lets the app use its microphone. */
enum class MicrophoneLeave { NotAsked, Allowed, RefusedOnce, RefusedForGood }

/** A sheet about this person's seat. */
enum class SeatSheet {
    /** «افتح الميكروفون لتتكلم», before the phone's own question (X2). */
    AskMicrophone,

    /** «تغادر المنصة؟». */
    LeaveStage,
}

/**
 * What the page says over itself in one line, and for how long ([lasts]). A line that comes while the page is not in
 * front waits for the person to come back to it.
 */
sealed class LiveSaid(val lasts: Duration = SEAT_LASTS) {
    /** «عدت إلى البث», "for three seconds" (the answers, point 13). */
    data object Returned : LiveSaid(LIVE_LASTS)

    /** «عاد القارئ». */
    data object ReciterIsBack : LiveSaid(LIVE_LASTS)

    /** «أُرسل طلب الانضمام.», or that the stage is full now; with «ألغِ». */
    data class HandSent(val stageFull: Boolean) : LiveSaid()

    /** The microphone opens by itself: the request was accepted; the recitation paused. Said before anybody hears. */
    data object AcceptedOpen : LiveSaid()
    data object NowOpen : LiveSaid()

    /** ... and could not then (the app was not in front, a call, no connection): it is theirs to open. */
    data object Accepted : LiveSaid()
    data object MayOpen : LiveSaid()

    /** The request, or the seat, did not outlive the time this phone was away from the live. */
    data object HandGone : LiveSaid()
    data object SeatGone : LiveSaid()

    /** They came down by themselves. */
    data object CameDown : LiveSaid()

    /** Whoever runs the live took them down, or closed their microphone. */
    data object TakenDown : LiveSaid()
    data object Muted : LiveSaid()

    /** The microphone was open and is closed: the recitation went on; the app was left; a call; no connection. */
    data object ClosedForRecitation : LiveSaid()
    data object ClosedAway : LiveSaid()
    data object ClosedByCall : LiveSaid()
    data object ClosedByCut : LiveSaid()

    /** Both at once: back in the live, and the microphone that was open is closed. */
    data object ReturnedClosed : LiveSaid()

    /**
     * «وصل سؤالك عن الآية ١٥١ ، شرح كلمات.», with «تراجع» for as [long] as the service still takes it back; that it
     * was asked before; and that it came too late to be taken back.
     */
    data class QuestionSent(val about: AskedAbout, val subject: String, val long: Duration) : LiveSaid(long)
    data object QuestionAskedBefore : LiveSaid()
    data object QuestionStays : LiveSaid()

    /** What the chat says once: a report that arrived, with «تراجع»; somebody blocked; or what did not come through. */
    data class InChat(val what: ChatSaid) : LiveSaid()

    /**
     * «نُكز القارئ عند الآية ١٥٢.», or at the [word] of it that they pressed (M2), with «تراجع» for as [long] as the
     * service still takes it back; that ten seconds have not passed since the last; and that it came too late to be
     * taken back.
     */
    data class Nudged(val ayah: Ayah, val word: Int?, val long: Duration) : LiveSaid(long)
    data object NudgeTooSoon : LiveSaid()
    data object NudgeStays : LiveSaid()

    /** What they pressed did not come through, and why. */
    data class NotDone(val what: Pressed, val problem: Problem) : LiveSaid()

    /** It says that the person's microphone is closed, which is no longer so once they open it. */
    val saysItIsClosed: Boolean
        get() = when (this) {
            Accepted, MayOpen, Muted, ClosedForRecitation, ClosedAway, ClosedByCall, ClosedByCut, ReturnedClosed -> true
            is NotDone -> what == Pressed.OpenMicrophone
            Returned, ReciterIsBack, is HandSent, HandGone, SeatGone, CameDown, TakenDown -> false
            AcceptedOpen, NowOpen, is QuestionSent, QuestionAskedBefore, QuestionStays, is InChat -> false
            is Nudged, NudgeTooSoon, NudgeStays -> false
        }

    /** It says that the microphone is open, which is no longer so once anything closes it. */
    val saysItIsOpen: Boolean get() = this == AcceptedOpen || this == NowOpen

    enum class Pressed {
        RaiseHand, TakeBackHand, OpenMicrophone, LeaveStage, SendQuestion, TakeBackQuestion,

        /**
         * A moderator's: the place, the nudge, what they do about somebody on the stage or who asks to join, or about
         * what was reported, and the end of a live whose reciter is away.
         */
        MovePlace, Nudge, TakeBackNudge, OnTheStage, AboutAReport, EndTheLive,
    }
}

private val LIVE_LASTS = 3.seconds

/** The board's five seconds for a line with an action, and for what a person must not miss of their own voice. */
private val SEAT_LASTS = 5.seconds
