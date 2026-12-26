package app.albayt.feature.account

import app.albayt.core.common.AppClock
import app.albayt.core.common.Problem
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.Said
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate

// The request to become a reciter (ADR 0054; no frame of the design draws it): what its three pages show. The
// person's own page, «طلبك أن تتلو»; and, for those who may give the reciter's role, the list «طلبات التلاوة» and one
// request opened. Each follows the seam's `RecitingRequests` and decides nothing (docs/specs/realtime.md).

/**
 * The four questions of a request, in the order the page asks them (ADR 0054). Which reading a person recites in is
 * not asked: the app names no riwayah (the owner, 26 December 2026).
 */
enum class RequestQuestion {
    WouldRecite,
    LookingFor,
    RecitedBefore,
    SuitableTimes,
}

/** What [question]'s field holds. */
fun RequestForm.answer(question: RequestQuestion): String = when (question) {
    RequestQuestion.WouldRecite -> wouldRecite
    RequestQuestion.LookingFor -> lookingFor
    RequestQuestion.RecitedBefore -> recitedBefore
    RequestQuestion.SuitableTimes -> suitableTimes
}

/** The form with [question] answered as [text], kept to an answer's length: a key past it changes nothing. */
fun RequestForm.answered(question: RequestQuestion, text: String): RequestForm {
    val kept = text.take(RequestForm.LONGEST_ANSWER)
    return when (question) {
        RequestQuestion.WouldRecite -> copy(wouldRecite = kept)
        RequestQuestion.LookingFor -> copy(lookingFor = kept)
        RequestQuestion.RecitedBefore -> copy(recitedBefore = kept)
        RequestQuestion.SuitableTimes -> copy(suitableTimes = kept)
    }
}

/** Every question has words in its answer: the request may be sent. */
val RequestForm.complete: Boolean get() = RequestQuestion.entries.all { answer(it).isNotBlank() }

/**
 * One line of a conversation as a page draws it. A line says which side wrote it and never who
 * ([Said.byThePerson]); [mine] is whether that is the side of the one who reads.
 */
data class SaidLine(val mine: Boolean, val text: String, val at: ChangeTime)

/**
 * The conversation's field. [text] is what it holds; [sending], a line is on its way; [failed] is why the last one
 * could not be sent: its words stay in the field, and «أعد المحاولة» sends them again.
 */
data class Composer(val text: String = "", val sending: Boolean = false, val failed: Problem? = null)

/** Where a request stands, as a page says it. */
sealed interface RequestStanding {
    /** Sent, and not answered: it can be written in. [talked], its conversation has a line. */
    data class Open(val talked: Boolean, val since: ChangeTime) : RequestStanding
    data class Accepted(val at: ChangeTime) : RequestStanding

    /**
     * Declined, with the [sentence] if one was given. [againOn] is the day asking again becomes possible, a week
     * later; [mayAskAgain] once that day has come.
     */
    data class Declined(
        val sentence: String?,
        val at: ChangeTime,
        val againOn: LocalDate,
        val mayAskAgain: Boolean,
    ) : RequestStanding
}

/** What the person's own page shows («طلبك أن تتلو»). */
sealed interface RecitingStage {
    /** The service is asked what is so, and nothing is known yet. */
    data object Asking : RecitingStage

    /** It could not be asked, and nothing is known: the page says why. */
    data class Unknown(val problem: Problem) : RecitingStage

    /** No request: the page says what one is, and offers to begin. */
    data object None : RecitingStage

    /** Being written: the four questions, each with why it is asked. */
    data object Writing : RecitingStage

    /** Sent, in conversation, accepted or declined. */
    data class Sent(val standing: RequestStanding) : RecitingStage
}

/** What the person's page is asking of the service. */
enum class RecitingWork { Beginning, Sending, TakingBack }

/**
 * «طلبك أن تتلو».
 *
 * - [closed]: the page is not this person's, in the rules' own reason. Nothing else of it is drawn.
 * - [form]: what the fields hold while it is being written, and what was sent afterwards.
 * - [timeZone]: the phone's own, shown under the question about days and hours, and sent with the request.
 * - [work]: what is being asked now; nothing else can be pressed until it is answered. [failed] is why the last
 *   ask could not be made, and [failedAt] which it was, so that «أعد المحاولة» asks the same again.
 * - [refused]: the rules' own no to the last ask, said in its sentence.
 * - [draftFailed]: what was typed could not be kept; the words stay in their fields.
 * - [stale]: the service could not be asked again, so what is shown is what the phone last knew.
 * - [takingBack]: the question before «اسحب الطلب» is open. [takenBack]: a line says the request was taken back.
 * - [notice]: whether a notice of the answer or of a message reaches this phone, which the page's lines say.
 */
data class RecitingRequestUiState(
    val closed: RequestRefusal? = null,
    val stage: RecitingStage = RecitingStage.Asking,
    val form: RequestForm = RequestForm(),
    val timeZone: String = "",
    val conversation: List<SaidLine> = emptyList(),
    val composer: Composer = Composer(),
    val work: RecitingWork? = null,
    val failed: Problem? = null,
    val failedAt: RecitingWork? = null,
    val refused: RequestRefusal? = null,
    val draftFailed: Problem? = null,
    val stale: Problem? = null,
    val takingBack: Boolean = false,
    val takenBack: Boolean = false,
    val notice: NoticeLine = NoticeLine.Never,
) : UiState

sealed interface RecitingRequestIntent : UiIntent {
    data object Back : RecitingRequestIntent

    /** The page came to the front: the service is asked what is so now. Also «أعد المحاولة» of that ask. */
    data object Shown : RecitingRequestIntent

    /** «ابدأ الطلب», and «اطلب من جديد» a week after a decline. */
    data object Begin : RecitingRequestIntent
    data class Typed(val question: RequestQuestion, val text: String) : RecitingRequestIntent

    /** «أرسل الطلب». */
    data object Send : RecitingRequestIntent

    /** «أعد المحاولة» under what failed: the same ask again. */
    data object Retry : RecitingRequestIntent

    /** «اسحب الطلب», and «احذف ما كتبت» while it is being written: the question is asked first. */
    data object AskTakeBack : RecitingRequestIntent
    data class AnswerTakeBack(val takeBack: Boolean) : RecitingRequestIntent

    /** The line that says the request was taken back has been shown its time. */
    data object TakenBackShown : RecitingRequestIntent
    data class Wrote(val text: String) : RecitingRequestIntent

    /** «أرسل» under the conversation's field, and «أعد المحاولة» after a line that failed. */
    data object Say : RecitingRequestIntent
}

sealed interface RecitingRequestEffect : UiEffect {
    data object Back : RecitingRequestEffect

    /**
     * The request was sent: an answer will come to it. It is the moment the phone's leave to notify is asked for,
     * once, by the page's route, for a person the phone does not yet let the app notify.
     */
    data object Sent : RecitingRequestEffect
}

/**
 * Whether a notice of a request reaches this phone, as a page says it (ADR 0054; the seam's `Notices`). A page
 * never promises a notice that will not come.
 */
enum class NoticeLine {
    /** The service tells this phone: its person wants it, the phone allows it, and the service has the phone. */
    Arrives,

    /** The service tells phones, and not this one now: turned off here, not allowed by the phone, or not given yet. */
    NotOnThisPhone,

    /** Nothing tells any phone of this build: what happened is found when the app is opened. */
    Never,
}

/** What the seam says of this phone's notices, as a page's line. */
internal fun NoticesState.line(): NoticeLine = when (this) {
    NoticesState.NotHere -> NoticeLine.Never
    is NoticesState.Here -> if (arrive) NoticeLine.Arrives else NoticeLine.NotOnThisPhone
}

/** One request as a row of «طلبات التلاوة»: whose it is, since when they are in the house, and its first words. */
data class RequestRow(
    val person: String,
    val name: PersonName,
    val picture: Int?,
    val since: LocalDate,
    val firstWords: String,
    val state: RequestState,
    val at: ChangeTime,
)

/** The requests, as far as they are known. */
sealed interface RequestList {
    data object Asking : RequestList
    data class Known(val rows: List<RequestRow>) : RequestList
    data class Failed(val problem: Problem) : RequestList
}

/**
 * «طلبات التلاوة»: the requests those who may give the reciter's role answer, newest first. [closed]: the page is
 * not this person's. [stale]: the service could not be asked again, and the list is the one the phone last had.
 * [notice]: whether a notice of a new request reaches this phone, which the empty list says.
 */
data class RequestsUiState(
    val closed: RequestRefusal? = null,
    val requests: RequestList = RequestList.Asking,
    val stale: Problem? = null,
    val notice: NoticeLine = NoticeLine.Never,
) : UiState

sealed interface RequestsIntent : UiIntent {
    data object Back : RequestsIntent

    /** The page came to the front; also «أعد المحاولة». */
    data object Shown : RequestsIntent
    data class Open(val person: String) : RequestsIntent
}

sealed interface RequestsEffect : UiEffect {
    data object Back : RequestsEffect
    data class Open(val key: AppNavKey) : RequestsEffect
}

/** The request one who answers has open. */
sealed interface AnswerStage {
    data object Asking : AnswerStage
    data class Unknown(val problem: Problem) : AnswerStage

    /** It is no longer there: taken back by its person, or thirty days past its answer. */
    data object Gone : AnswerStage
    data class Shown(
        val name: PersonName,
        val picture: Int?,
        val since: LocalDate,
        val standing: RequestStanding,
    ) : AnswerStage
}

/** The question before «اقبل». [busy] once answered with yes; [failed] is why it could not be asked. */
data class AcceptSheet(val busy: Boolean = false, val failed: Problem? = null)

/** «اعتذر», with the sentence it may carry ([text]). */
data class DeclineSheet(val text: String = "", val busy: Boolean = false, val failed: Problem? = null)

/**
 * One request, for one who answers it: the whole request, its conversation, «اقبل» and «اعتذر». At most one sheet
 * is open. [refused] is the rules' own no to the last ask. [told]: the service tells the request's person of a
 * message and of the answer, if their phone allows it, which the field and the decline's sheet say.
 */
data class RequestAnswerUiState(
    val closed: RequestRefusal? = null,
    val stage: AnswerStage = AnswerStage.Asking,
    val form: RequestForm = RequestForm(),
    val conversation: List<SaidLine> = emptyList(),
    val composer: Composer = Composer(),
    val accepting: AcceptSheet? = null,
    val declining: DeclineSheet? = null,
    val refused: RequestRefusal? = null,
    val stale: Problem? = null,
    val told: Boolean = false,
) : UiState

sealed interface RequestAnswerIntent : UiIntent {
    data object Back : RequestAnswerIntent
    data object Shown : RequestAnswerIntent
    data class Wrote(val text: String) : RequestAnswerIntent
    data object Say : RequestAnswerIntent

    /** «اقبل»: the question is asked first. */
    data object AskAccept : RequestAnswerIntent
    data class AnswerAccept(val accept: Boolean) : RequestAnswerIntent

    /** «اعتذر»: the sheet with the sentence opens. */
    data object AskDecline : RequestAnswerIntent
    data class SentenceTyped(val text: String) : RequestAnswerIntent
    data class AnswerDecline(val decline: Boolean) : RequestAnswerIntent
}

sealed interface RequestAnswerEffect : UiEffect {
    data object Back : RequestAnswerEffect
}

/** [page]'s conversation as [forThePerson] (its own person, or one who answers) reads it. */
internal fun RequestPage.lines(forThePerson: Boolean, clock: AppClock): List<SaidLine> =
    conversation.map { SaidLine(mine = it.byThePerson == forThePerson, text = it.text, at = changeTime(it.at, clock)) }

/**
 * Where [page] stands once it was sent, or null while it is being written or was taken back. The day asking again
 * becomes possible is [again] after a decline, on the phone's own calendar; the service is what decides.
 */
internal fun RequestPage.standing(clock: AppClock, again: kotlin.time.Duration): RequestStanding? {
    val at = changeTime(request.since, clock)
    return when (request.state) {
        RequestState.Sent, RequestState.InConversation ->
            RequestStanding.Open(talked = request.state == RequestState.InConversation, since = at)
        RequestState.Accepted -> RequestStanding.Accepted(at)
        RequestState.Declined -> {
            val from = request.since + again
            RequestStanding.Declined(
                sentence = declinedWith,
                at = at,
                againOn = changeTime(from, clock).day,
                mayAskAgain = clock.now().toEpochMilliseconds() >= from.ms,
            )
        }
        RequestState.BeingWritten, RequestState.TakenBack -> null
    }
}

/** The first words of what a person would recite, for a row: a line's worth, cut at a word. */
internal fun firstWords(text: String): String {
    val plain = text.trim().replace(Regex("\\s+"), " ")
    if (plain.length <= FIRST_WORDS) return plain
    val cut = plain.take(FIRST_WORDS)
    val atWord = cut.substringBeforeLast(' ', cut)
    return "$atWord…"
}

private const val FIRST_WORDS = 60
