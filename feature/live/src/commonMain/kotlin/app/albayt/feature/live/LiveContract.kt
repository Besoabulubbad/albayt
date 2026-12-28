package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.domain.LiveSound
import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.SoundState
import app.albayt.core.live.EndReason
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import app.albayt.core.model.PageFont
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/**
 * A person on the stage, as the service sent them: the name they chose ([name], null for an account with none),
 * the number of their picture, whether their microphone is open, and whether they are this live's reciter. What
 * else a person holds in the house is not sent with a seat, so the page says of nobody but the reciter what they
 * are. [runs]: they are among those who run this live, whom nobody blocks.
 */
data class OnStage(
    val id: PersonId,
    val name: String?,
    val picture: Int?,
    val micOpen: Boolean,
    val isReciter: Boolean,
    /** The person holding this phone, on the stage of somebody else's live: the strip calls them «أنت» (L4c). */
    val isMe: Boolean = false,
    val runs: Boolean = false,
)

/** The sheet of a person of the stage (L4e): what a listener may do about them. */
data class PersonMenu(val person: OnStage, val acts: List<ChatAct>)

/** Why the fixed ayah of a break is the one it is, where this phone can tell. */
enum class FixedWhy {
    /** It is the last place this phone was shown while the reciter recited («آخر آية تُليت»). */
    LastRecited,

    /** It is another ayah than that place: the reciter chose it («اختارها القارئ»). */
    Chosen,
}

/**
 * What the wheel's head says of the place: the five values the tracking's rules give a listener
 * (docs/specs/tracking-rules.md, "What a listener is shown"), by the same names, so that the head of what a phone is
 * sent fits here as it is when the live's rules carry it (the map of stage 5, point 48b).
 *
 * Today a phone is sent an ayah and no head, and a place is only ever set by a person: the page takes [ByHand].
 */
enum class PlaceHead {
    /** «يستمع ليجد الموضع»: the engine is listened to and has said nothing sure yet. */
    Finding,

    /** «يتبع القارئ»: the last thing that happened is a lock the rules took, or a person's act. */
    Following,

    /** «نتأكد من الموضع»: the engine said something the rules did not take; the place is where it was last sure. */
    Unsure,

    /** «التتبّع متوقف ، آخر آية»: the engine lost the place, or has said nothing for too long. */
    Stopped,

    /**
     * The place is set by hand. The board does not draw it, and what the head says is the screen's: «يتبع القارئ»
     * over a place a person set (the map's point 47), and «نتأكد من الموضع» while nobody has set one.
     */
    ByHand,
}

/** What the page shows of the Quran, by what the service sent and what the phone could read of it. */
sealed interface PlaceShown {
    /**
     * The live has no place that a person set, or the address it sent names no ayah: no verse is shown, and the
     * page says that the place is not known (L3h). Listeners never see a guessed verse.
     */
    data object None : PlaceShown

    /** A place was sent and its verses are being read from the phone. Nothing is said of it yet. */
    data object Reading : PlaceShown

    /** A place was sent and the phone could not read its verses: said with its cause. */
    data class Unreadable(val problem: Problem) : PlaceShown

    /**
     * The verses on the page. [reciter] is where the recitation is, as the service last said, and [band] the ayah
     * the wheel holds: the reciter's, or the one the person rolled it to ([browsing]). [held] says whose the wheel
     * is: also while the person holds it on the reciter's own ayah it does not roll with him. [onHand] is what the
     * wheel can roll through.
     *
     * In a break [band] is the fixed ayah, [reciter] is the same, and [fixed] says why it is that ayah where the
     * phone can tell.
     */
    data class At(
        val band: LiveVerse,
        val reciter: LiveVerse,
        val onHand: VersesOnHand,
        val held: Boolean = false,
        val fixed: FixedWhy? = null,
    ) : PlaceShown {
        val browsing: Boolean get() = band.key != reciter.key
    }
}

/**
 * A live that runs, as this phone was last sent it: its [phase] (reciting, a break, or a break that waits for a
 * reciter whose connection dropped), how many listen, who is on the stage with the reciter first, how many seats
 * the stage has, whether the chat is open, what is shown of the Quran, and what the wheel's head says of it.
 */
data class OnAirLive(
    val phase: Phase,
    val listeners: Int,
    val stage: List<OnStage>,
    val seats: Int,
    val chatOpen: Boolean,
    val place: PlaceShown,
    val head: PlaceHead = PlaceHead.ByHand,
) {
    /**
     * The live is recited and its reciter closed his own microphone, which is his to do: the recitation has not
     * stopped by the rules, and nobody hears it. The page says so, and shows nobody as heard.
     */
    val isMuted: Boolean get() = phase == Phase.Reciting && stage.any { it.isReciter && !it.micOpen }
}

/** What the page is, by how this phone is in the live. */
sealed interface LivePage {
    /** «جارٍ الدخول» (L6). [phase] is the live's state where the schedule already says it, for the pill. */
    data class Entering(val phase: Phase? = null) : LivePage

    /**
     * «تعذّر الدخول»: no answer came in ten seconds ([problem] is null), or the request failed with a cause, which
     * is said in its own line.
     */
    data class NotEntered(val problem: Problem?) : LivePage

    /** The live has not begun: it is to come, or with [soon] about to begin. The page enters it when it begins. */
    data class NotBegun(val soon: Boolean) : LivePage

    /**
     * In the live (L3a, L4a, L6b). With [returning] the phone lost its connection and is trying again: the live is
     * shown as it was last seen, held (L6a). Without [isInside] it was heard beside the app until now, and the service
     * has not said yet that it is inside: the live is shown as it is, and its buttons are off.
     */
    data class OnAir(val live: OnAirLive, val returning: Boolean = false, val isInside: Boolean = true) : LivePage {
        /** What is pressed here is asked of the live now. */
        val takesPresses: Boolean get() = isInside && !returning
    }

    /** «تعذّر الاتصال»: the phone stopped trying. Entering again is the way back. */
    data class ConnectionLost(val cause: Cause) : LivePage

    /** «انتهى البث» (L5). [reason] is null where the service did not say how it ended. */
    data class Ended(val reason: EndReason?) : LivePage

    /** «أخرجك المشرف من هذا البث» (L6d): nothing can be asked of this live until it ends. */
    data object Removed : LivePage

    /** Entering was refused for a reason no listener should meet: said plainly, with the way back. */
    data class Refused(val why: Refusal) : LivePage
}

/**
 * The listener's page of a live (design v10 L3a with L3c, L3d, L3e, L3f, L3g, L3h, L4c, L5, L6, L6a, L6b, L6d, X2).
 *
 * - [chat]: the live's chat as this person has it; it is on the page in a break, and while the live is recited behind
 *   its button, in [chatSheet] (L3i, L3j).
 * - [person]: somebody of the stage whose sheet is open.
 * - [asks]: whether a question about an ayah can be asked here at all, and [askSheet] the one being asked (L3e).
 * - [title]: the live's title, from the live itself once the phone is in it, from the schedule before that, and
 *   null where neither says it.
 * - [signedIn]: whether a person is signed in on this phone. A visitor listens and is counted like anyone; what
 *   needs an account is offered with its own pieces.
 * - [sound]: the sound of this live on this phone ([LiveSound]).
 * - [soundAgain]: the sound failed again after it was tried again, which changes what is worth saying.
 * - [askingNetwork]: the sheet before the phone's own question about devices on its network is open: the voice
 *   server is on the house's Wi-Fi, and the phone needs its person's leave to reach it (ADR 0059).
 * - [fonts]: the font of each page an ayah on hand is printed on, from the moment that ayah is on hand; one that is
 *   not on the phone yet is the fallback, and changes when it arrives.
 * - [people]: «في البث» is open over the page (L3c).
 * - [standing]: what the foot of the page has for this person: the hand, or their seat on the stage (L3g, L4c).
 * - [seatSheet]: the sheet about their seat that is open: before the phone's question about the microphone (X2), or
 *   before leaving the stage.
 * - [tools]: what whoever runs the live has besides (M1, M2, M5), or null for a listener.
 * - [said]: the one line over the page.
 */
data class LiveUiState(
    val title: String? = null,
    val page: LivePage = LivePage.Entering(),
    val signedIn: Boolean = false,
    val sound: SoundState = SoundState.NotBuilt,
    val soundAgain: Boolean = false,
    val askingNetwork: Boolean = false,
    val fonts: Map<Int, PageFont> = emptyMap(),
    val people: Boolean = false,
    val standing: Standing = Standing.None,
    val seatSheet: SeatSheet? = null,
    val asks: Boolean = false,
    val askSheet: AskSheet? = null,
    val chat: ChatIs = ChatIs(),
    val chatSheet: Boolean = false,
    val person: PersonMenu? = null,
    val tools: ToolsAre? = null,
    val said: LiveSaid? = null,
) : UiState {
    /**
     * Whether this person has a chat before them: it is on, or it was closed over words they had not sent, which stay
     * in the field for them (L3j).
     */
    val hasChat: Boolean get() = chat.isOpen || chat.writing == Writing.ClosedOnWords

    /** Whether this person is on the stage from this phone: Back asks them before it takes them off it. */
    val sitsHere: Boolean
        get() = (standing as? Standing.Seated)?.let { it.microphone != OwnMicrophoneIs.OnAnotherPhone } == true

    /** Whether a sheet or a menu is over the page, which Back closes first. */
    val isCovered: Boolean
        get() = people || chatSheet || askingNetwork || seatSheet != null || askSheet != null || person != null ||
            chat.menu != null || tools?.hasSheet == true

    /**
     * Whether there is a recitation to follow with the eye: the phone's screen is held lit for it, as it is for a
     * page that is read. Not in a break, whose one ayah does not move; nor once the live has ended or the phone has
     * stopped trying to return to it.
     *
     * It is held lit also while this person's microphone is open: a screen that dimmed and locked under a person who
     * speaks would close it, since the app is then no longer in front.
     */
    val isFollowed: Boolean
        get() = (page as? LivePage.OnAir)?.live?.phase == Phase.Reciting ||
            (standing as? Standing.Seated)?.microphone == OwnMicrophoneIs.Open
}

sealed interface LiveIntent : UiIntent {
    /**
     * The way back: the page closes, and the live goes on beside the app while it is heard. A person on the stage is
     * asked first: beside it nobody has a seat.
     */
    data object Back : LiveIntent

    /** «أعد المحاولة»: entering is asked again. */
    data object Retry : LiveIntent

    /** A press on the stage's strip: everyone in the live (L3c). */
    data object OpenPeople : LiveIntent

    /** The sheet is closed. */
    data object ClosePeople : LiveIntent

    /**
     * The person has the wheel, and it holds the ayah at [place] in the Mushaf's order: rolled by a finger, a press
     * on an ayah beside the band, or by name. With [moving] it is still on its way: the wait after which it returns
     * begins once it rests.
     */
    data class Browse(val place: Int, val moving: Boolean) : LiveIntent

    /** «عُد مع القارئ». */
    data object ReturnToReciter : LiveIntent

    /** «مواعيد البث», where the live has not begun or has ended. */
    data object OpenSchedule : LiveIntent

    /** The line over the page has been read. */
    data object SaidRead : LiveIntent

    /** The page is on screen, opened or come back to: a sound that failed meanwhile is asked for again. */
    data object Shown : LiveIntent

    /** «أعد المحاولة» or «استمع» of the sound's line: the sound is joined anew. */
    data object HearAgain : LiveIntent

    /**
     * «اسمح»: the phone's own question about devices on its network is opened. With [orSettings], from the sound's
     * line after it was refused: where the phone asks no more, its settings for the app open.
     */
    data class AllowNetwork(val orSettings: Boolean) : LiveIntent

    /** «ليس الآن», the scrim or Back, on the sheet: nothing is asked, and the live goes on without its sound. */
    data object NotNow : LiveIntent

    /** What the phone says of that leave after it was asked. */
    data class NetworkAnswered(val allowed: Boolean) : LiveIntent

    /** The page is no longer in front: the app was left, a call took the screen, the phone was locked. */
    data object Hidden : LiveIntent

    /** The hand: a request to join the stage, or, raised, that request taken back. «ألغِ» of its line is the same. */
    data object Hand : LiveIntent

    /** What is done in the chat, by its own words for it. */
    data class InChat(val does: ChatIntent) : LiveIntent

    /** The chat's button while the live is recited (L3i), and its sheet closed again. */
    data object OpenChat : LiveIntent
    data object CloseChat : LiveIntent

    /** A press on somebody of the stage in «في البث»; [Report] and [Block] are of whoever's sheet is open (L4e). */
    data class OpenPerson(val person: PersonId) : LiveIntent
    data object ClosePerson : LiveIntent
    data object Report : LiveIntent
    data object Block : LiveIntent

    /** «تراجع», for as long as the line of a report stands. */
    data object TakeBackReport : LiveIntent

    /** Something a moderator does ([ToolsAre]). */
    data class Tool(val does: ToolIntent) : LiveIntent

    /** «اسأل عن الآية ١٥٢»: the sheet of a question about the ayah in the band (L3e). */
    data object Ask : LiveIntent
    data class ChooseSubject(val subject: SubjectId) : LiveIntent
    data object SendQuestion : LiveIntent
    data object CloseAsk : LiveIntent

    /** «تراجع», for as long as its line stands (L3f). */
    data object TakeBackQuestion : LiveIntent

    /** The microphone's line of a person on the stage: what is open is closed, and what is closed is opened. */
    data object Microphone : LiveIntent

    /** Whether the phone lets the app use the microphone, as it stands and after it was asked. */
    data class MicrophoneIs(val leave: MicrophoneLeave) : LiveIntent

    /** «اسمح» of the sheet (X2): the phone's own question about the microphone is opened. */
    data object AllowMicrophone : LiveIntent

    /** «ليس الآن» of that sheet: back to the listeners, and the seat is free. */
    data object NotNowMicrophone : LiveIntent

    /** «غادر المنصة», which is asked once. */
    data object AskLeaveStage : LiveIntent

    /** «غادر». */
    data object LeaveStage : LiveIntent

    /** «ابقَ», the scrim or Back over a sheet about the seat: nothing is changed. */
    data object CloseSeatSheet : LiveIntent
}

sealed interface LiveEffect : UiEffect {
    data object Back : LiveEffect

    /** Open the page of every live, in this page's place. */
    data object OpenSchedule : LiveEffect

    /** Open the phone's own question about devices on its network; with [orSettings], its settings after it. */
    data class AskNetwork(val orSettings: Boolean) : LiveEffect

    /** The same, of the phone's microphone. */
    data class AskMicrophone(val orSettings: Boolean) : LiveEffect

    /** A visitor raised a hand: what needs an account opens the way in (A4). */
    data object SignIn : LiveEffect
}
