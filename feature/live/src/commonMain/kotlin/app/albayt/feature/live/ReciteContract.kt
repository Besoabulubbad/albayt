package app.albayt.feature.live

import app.albayt.core.common.Problem
import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.domain.PortionInMushaf
import app.albayt.core.live.Ayah
import app.albayt.core.live.EndReason
import app.albayt.core.live.LiveNumbers
import app.albayt.core.live.PersonId
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.live.SubjectId
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.PageFont
import app.albayt.core.model.ReaderPage
import app.albayt.core.model.SurahNameFont
import app.albayt.core.ui.NudgedWord
import app.albayt.core.ui.ScreenState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlin.time.Duration

/**
 * Whether the reciter is heard now, and where he is not, why: what his page says plainly and at once
 * (docs/specs/screens/live.md, "The reciter's page").
 */
sealed interface Heard {
    /** His microphone is open and sent, while he recites or in a break where he opened it. */
    data object Yes : Heard

    /** A break: his microphone is closed, as every break finds it, until he opens it. */
    data object InBreak : Heard

    /** He closed it himself while reciting. It is his choice and no fault, and is said as one. */
    data object ClosedByHim : Heard

    /** The sound is being joined, or the microphone is opening. */
    data object Joining : Heard

    /** The sound is on, and the voice server does not let this phone speak yet. */
    data object NoLeave : Heard

    /** The phone does not let the app use the microphone. */
    data object PhoneRefuses : Heard

    /** The microphone was open and something other than this page closed it: a call, or the phone. */
    data object MicrophoneClosed : Heard

    /** The connection dropped, to the live or to its sound alone, and the phone is trying again by itself. */
    data object Cut : Heard

    /** The voice server is on the house's Wi-Fi, and the person has not let the app reach devices there. */
    data object NeedsLocalNetwork : Heard

    /** The live is open from another phone of his, and the sound is that one's. */
    data object OtherPhone : Heard

    /** The live's sound stopped on this phone and nothing failed: another sound began, or the room was closed. */
    data object Stopped : Heard

    /** The sound could not be joined, was lost, or the microphone could not be opened. */
    data class Failed(val problem: Problem) : Heard
}

/**
 * Whether it waits for him: nothing on this phone will mend it until he answers. The rest mend by themselves in
 * seconds, or are as he wants them.
 */
val Heard.needsHim: Boolean
    get() = when (this) {
        Heard.PhoneRefuses, Heard.MicrophoneClosed, Heard.NeedsLocalNetwork, Heard.OtherPhone, Heard.Stopped -> true
        Heard.Yes, Heard.InBreak, Heard.ClosedByHim, Heard.Joining, Heard.NoLeave, Heard.Cut, is Heard.Failed -> false
    }

/**
 * A live that runs, as its reciter's page shows it: its [phase], how many listen, how long it has been on air, and
 * whether he is [heard].
 *
 * - [place]: where the recitation is, as he or a moderator set it, and the service said. Null until someone has.
 * - [shown]: in a break, the ayah the listeners are shown. Null where the break shows none.
 * - [going]: the ayah he has just pressed, lit under his finger while the live is told of it.
 * - [unheard]: he recites and nobody hears him, and it waits for him or has lasted. The page then says nothing else.
 * - [heardNow]: he has just begun to be heard, which is said for a moment.
 * - [silent]: his microphone is open, and nothing has come from it for a while.
 * - [someoneCame]: a person has listened since the page opened, so that nobody is "now" and not "yet".
 * - [stage]: who is on the stage, himself first; [seats]: how many it holds. [requests]: who asks to join, the longest
 *   waiting first. They are answered in a break.
 * - [questions]: what the listeners asked, by ayah and subject: how many, and never who.
 * - [returning]: this phone lost its connection to the live and is trying again; what is shown is as it last was.
 */
data class RecitedLive(
    val phase: Phase,
    val listeners: Int,
    val onAirFor: Duration,
    val heard: Heard,
    val place: PlaceInMushaf? = null,
    val shown: PlaceInMushaf? = null,
    val going: AyahKey? = null,
    val unheard: Boolean = false,
    val heardNow: Boolean = false,
    val silent: Boolean = false,
    val someoneCame: Boolean = false,
    val stage: List<OnStage> = emptyList(),
    val seats: Int = LiveNumbers().stageSeats,
    val requests: List<JoinRequest> = emptyList(),
    val questions: Questions = Questions(),
    val returning: Boolean = false,
) {
    /** Nobody can be accepted until somebody leaves the stage. */
    val isFull: Boolean get() = stage.size >= seats

    /** Someone but he is on the stage: the play of a break closes their microphones. */
    val othersOnStage: Boolean get() = stage.any { !it.isReciter }

    val reciting: Boolean get() = phase == Phase.Reciting

    /** An ayah pressed does what it does: not while the phone is cut off, nor while nobody hears him. */
    val takesPresses: Boolean get() = !returning && !unheard
}

/** A person who asks to join the stage, by the name they chose (null for none), and how long they have waited. */
data class JoinRequest(val id: PersonId, val name: String?, val picture: Int?, val minutes: Int)

/**
 * Where he is in a break: at the Mushaf's page (S4), in the room with whoever is on the stage (S5), or at what was
 * asked (S6).
 */
enum class BreakPlace { Page, Room, Questions }

/** The person of the stage he has pressed. [removing]: removing them was pressed, and is asked once more. */
data class AboutPerson(val person: PersonId, val removing: Boolean = false)

/** What the reciter's page is, by where his live stands. */
sealed interface RecitePage {
    /** The schedule is being asked for the live, or he is on the way back into it. */
    data object Loading : RecitePage

    /** This build has no voice (S0 and S1 offer no way here in one). */
    data object NoVoice : RecitePage

    /**
     * «فحص قبل البث» (S2). With [beginning], «ابدأ البث» was pressed and is not answered yet. [failed]: the last
     * press did not begin it; [Tried.problem] is null where no answer came at all.
     */
    data class Check(val beginning: Boolean = false, val failed: Tried? = null) : RecitePage

    /** On air (S3, S3b, S4). */
    data class OnAir(val live: RecitedLive) : RecitePage

    /** «تعذّر الاتصال»: the phone is not in the live, and stopped trying or could not return to it. */
    data class Lost(val failed: Tried) : RecitePage

    /** It ended: [reason] and [lasted] are null where the service did not say them. */
    data class Ended(val reason: EndReason?, val lasted: Duration? = null) : RecitePage

    /** The person holds no role that recites any more, and is no longer this live's reciter (the map's point 18). */
    data object RoleGone : RecitePage

    /** The live may not be begun by whoever asks, and why: another person's live, no role, no account. */
    data class Refused(val why: Refusal) : RecitePage
}

/**
 * A request that did not come through: with its [problem], or null where no answer came in the rules' ten seconds.
 * [voiceAway]: it was answered, and refused because the voice server's program is not there (`VoiceNotThere`): no
 * live begins without its sound, and trying again is the way on once it is back.
 */
data class Tried(val problem: Problem?, val voiceAway: Boolean = false)

/** The Mushaf under the live, as much of it as is read: the pages, their fonts, and where the page turns by itself. */
data class LiveMushaf(
    /** The page the Mushaf opens at: the first of what is recited, or the place already set. Null until it is known. */
    val opening: Int? = null,
    val pages: Map<Int, ScreenState<ReaderPage>> = emptyMap(),
    val fonts: Map<Int, PageFont> = emptyMap(),
    val surahNames: SurahNameFont? = null,
    /** A page to turn to: the place moved there. Null once it is turned to. */
    val turnTo: Int? = null,
    /** The page an ayah of the questions opened in a break. Null where he is at the one he recites from. */
    val aside: Aside? = null,
    /** The ayah he held his finger on while reciting, which has its two acts beside it (S3b). */
    val pressed: AyahKey? = null,
    /** The page in front of him, once a turn to it is over. */
    val inFront: Int? = null,
) {
    /** Whether [ayah] is on the page in front of him. */
    fun hasInFront(ayah: AyahKey): Boolean = (pages[inFront] as? ScreenState.Content)?.data?.page?.lines.orEmpty()
        .any { line -> line is MushafLine.Words && line.words.any { it.ayah == ayah } }
}

/**
 * A page of the Mushaf that an ayah of the questions opened in a break (S6b), beside the one he recites from, which
 * stays as he left it: [ayah], on [page]. [nth] tells it from the live's others, so that each opens anew at its ayah.
 */
data class Aside(val ayah: AyahKey, val page: Int, val nth: Int)

/**
 * What stands lit on the Mushaf page: the recited ayah, or in a break the one the listeners are shown; and the word a
 * moderator nudged him at (S3c).
 */
internal data class LitAyah(val recited: AyahKey?, val shown: AyahKey?, val nudged: NudgedWord? = null)

/** What is asked before the page is left (S7), or that it is left with nothing ended. */
enum class LeavingSheet {
    /** «أنهِ البث؟» */
    End,

    /** With no connection the live cannot be ended: going out leaves it to wait for him, and to end by itself. */
    LeaveCut,
}

/** What the page says over itself for a moment, in one line. */
sealed interface ReciteSaid {
    /** «عدت إلى البث». [inBreak]: the live went to a break while he was away, and waits for his play. */
    data class Returned(val inBreak: Boolean) : ReciteSaid

    /** «اعرضها» was kept: this ayah is the listeners' in the next break. */
    data class WillShow(val place: PlaceInMushaf) : ReciteSaid

    /** What he pressed was not done: with its cause, or null where the rules refused it. */
    data class NotDone(val problem: Problem?) : ReciteSaid

    /** [act] was done to one who writes in the chat, by the [name] they chose, and nothing else shows it. */
    data class DoneInChat(val act: ChatAct, val name: String?) : ReciteSaid
}

/**
 * A moderator's nudge (S3c): a mistake at [ayah], or at the [word] of it they pressed. [by] is whose it is and [name]
 * what they are called; neither is known where the service does not say.
 */
data class HisNudge(val ayah: AyahKey, val word: Int?, val by: PersonId?, val name: String?)

/**
 * The reciter's page of his live (design v10 S2, S3, S3b, S4, S7).
 *
 * - [title] and [portion]: the live's title, and what it recites as it is in the Mushaf; null until each is read.
 * - [busy]: something he pressed is on its way to the service, and the same button takes no second press.
 * - [place]: where he is in a break; while he recites it is the page. [about]: the person whose acts are open.
 * - [subject]: the one subject the questions are looked at under, or null for all.
 * - [chat]: the live's chat as he has it (S3d, S5); [chatSheet]: it is open over the page while he recites.
 * - [nudge]: a moderator told him of a mistake (S3c), until he reads on or says that he saw it.
 * - [onThisNetwork]: the voice server is on the house's own Wi-Fi, so that the phone's leave to reach its devices is
 *   needed before a live begins, as the microphone's is.
 */
data class ReciteUiState(
    val title: String? = null,
    val portion: PortionInMushaf? = null,
    val page: RecitePage = RecitePage.Loading,
    val mushaf: LiveMushaf = LiveMushaf(),
    val sheet: LeavingSheet? = null,
    val busy: Boolean = false,
    val said: ReciteSaid? = null,
    val place: BreakPlace = BreakPlace.Page,
    val about: AboutPerson? = null,
    val subject: SubjectId? = null,
    val chat: ChatIs = ChatIs(),
    val chatSheet: Boolean = false,
    val nudge: HisNudge? = null,
    val onThisNetwork: Boolean = false,
) : UiState {
    val live: RecitedLive? get() = (page as? RecitePage.OnAir)?.live

    /** A sheet is open over the page: what is said then is said over it. */
    val underASheet: Boolean get() = sheet != null || about != null || chatSheet || chat.menu != null

    /**
     * S6b: the ayah of the questions that opened the page he looks at, while the listeners are shown it. Another that
     * he presses there himself has no way back to the questions.
     */
    val answering: AskedAyah?
        get() = live?.takeIf { place == BreakPlace.Page && !it.reciting && it.shown?.key == mushaf.aside?.ayah }
            ?.let { on -> on.questions.ayahs.firstOrNull { it.place.key == on.shown?.key } }
}

sealed interface ReciteIntent : UiIntent {
    /** The way back: out of the check at once; on air it asks first (S7). */
    data object Back : ReciteIntent

    /** «ابدأ البث». */
    data object Begin : ReciteIntent

    /** «أعد المحاولة», where the phone is not in the live. */
    data object Return : ReciteIntent

    /** «أوقف للاستراحة». */
    data object StartBreak : ReciteIntent

    /** The play of a break. */
    data object Resume : ReciteIntent

    /** The page is on screen, opened or come back to: a sound that failed meanwhile is asked for again. */
    data object InFront : ReciteIntent

    /** The page left the front: another app came over it, or the screen went off. */
    data object Hidden : ReciteIntent

    /** The page of the Mushaf on screen changed. */
    data class Shown(val page: Int) : ReciteIntent

    /** The page turned by itself to where it was asked to. */
    data object Turned : ReciteIntent

    /** «أعد المحاولة» of a Mushaf page that could not be read. */
    data class RetryPage(val page: Int) : ReciteIntent

    /** A press on a word of the page: while reciting he is at its ayah, in a break it shows the ayah. */
    data class TapWord(val page: Int, val line: Int, val word: Int) : ReciteIntent

    /** A finger held on a word while reciting: its ayah's two acts (S3b). */
    data class HoldWord(val page: Int, val line: Int, val word: Int) : ReciteIntent

    /** The pressed ayah is let go. */
    data object LetGo : ReciteIntent

    /** «أنا هنا»: the recitation is at the pressed ayah. */
    data object HereIAm : ReciteIntent

    /** «اعرضها»: the listeners are shown the pressed ayah in the next break. */
    data object ShowIt : ReciteIntent

    /** One of the break's places. */
    data class GoTo(val place: BreakPlace) : ReciteIntent

    /** «اقبل» and «ارفض», of a request to join the stage. */
    data class Accept(val person: PersonId) : ReciteIntent
    data class Decline(val person: PersonId) : ReciteIntent

    /** A person of the stage is pressed, and let go. */
    data class OpenPerson(val person: PersonId) : ReciteIntent
    data object ClosePerson : ReciteIntent

    /** What he may do about that person. Removing is asked once more ([AskRemove]) before it is done. */
    data object Mute : ReciteIntent
    data object TakeDown : ReciteIntent
    data object AskRemove : ReciteIntent
    data object Remove : ReciteIntent

    /** «تمّ»: he saw where a moderator nudged him. */
    data object NudgeSeen : ReciteIntent

    /** The chat's button in the bar: while he recites, the sheet over the page; in a break, the room. */
    data object OpenChat : ReciteIntent
    data object CloseChat : ReciteIntent

    /** What he does in the chat. */
    data class InChat(val does: ChatIntent) : ReciteIntent

    /** The questions under one subject, or under all. */
    data class Under(val subject: SubjectId?) : ReciteIntent

    /** An ayah of the questions is pressed, or the next of them: the listeners see it, and its page opens. */
    data class Answer(val ayah: Ayah) : ReciteIntent

    /** His own microphone's control: it closes what is open and opens what he closed, or what a break finds closed. */
    data object Microphone : ReciteIntent

    /** The one act of the line that says he is not heard: the sound is joined again, or the microphone opened. */
    data object TryToBeHeard : ReciteIntent

    /** The ⋯, or Back on air: S7. */
    data object AskEnd : ReciteIntent

    /** «أنهِ البث», or «اخرج» where there is no connection. */
    data object End : ReciteIntent

    /** «تراجع», the scrim or Back. */
    data object Stay : ReciteIntent

    /** The line over the page has been read. */
    data object SaidRead : ReciteIntent
}

sealed interface ReciteEffect : UiEffect {
    data object Back : ReciteEffect

    /** A moment that is felt in the hand, once. */
    sealed interface Felt : ReciteEffect

    /** He has begun to be heard: felt once in the hand, besides being said. */
    data object HeardNow : Felt

    /** Nobody hears him, and it will not mend by itself: felt once, since he may not be looking. */
    data object Unheard : Felt

    /** A moderator nudged him: "the phone vibrates once" (S3c). */
    data object Nudged : Felt
}
