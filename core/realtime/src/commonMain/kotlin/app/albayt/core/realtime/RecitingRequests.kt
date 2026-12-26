package app.albayt.core.realtime

import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.RequestRefusal
import kotlinx.coroutines.flow.StateFlow

/**
 * What a person writes to ask to become a reciter (ADR 0054). Every answer is the person's own words: what they
 * would like to recite and for whom; what they are looking for in reciting here; what they have recited for others
 * before; the days and hours that suit them, with their time zone taken from the phone. No phone number, no address,
 * no document.
 *
 * It does not ask which reading a person recites in: the app names no riwayah anywhere (the owner, 26 December
 * 2026), so the question the ADR first listed is struck.
 */
data class RequestForm(
    val wouldRecite: String = "",
    val lookingFor: String = "",
    val recitedBefore: String = "",
    val suitableTimes: String = "",
    val timeZone: String = "",
) {
    companion object {
        /** The longest one answer may be. The service's own guard against a flood; a page keeps its fields to it. */
        const val LONGEST_ANSWER = 2000
    }
}

/**
 * One line of a request's conversation. Text only. It says which side wrote it, and not who: [byThePerson] for the
 * request's own person, and otherwise one of those who answer. So nothing in a conversation names anyone, and an
 * account that is deleted leaves nothing of itself in another person's request.
 */
data class Said(val byThePerson: Boolean, val text: String, val at: Moment) {
    companion object {
        /** The longest one line may be, and the sentence of a decline with it. */
        const val LONGEST = 1000
    }
}

/**
 * A request with everything of it: where it stands ([request]), whose it is, what was written, and its one
 * conversation. [declinedWith] is the sentence a decline may carry.
 */
data class RequestPage(
    val request: ReciterRequest,
    val person: Face,
    val memberSince: LocalDay,
    val form: RequestForm,
    val conversation: List<Said> = emptyList(),
    val declinedWith: String? = null,
)

/**
 * [mine] is the person's own request, or null when they have none. [toAnswer] are the requests this person may
 * answer, newest first, or null for someone who answers none (anyone but an owner and a «مشرف أول»).
 *
 * [served]: somebody is signed in, to a service that keeps requests. False in a build with no service and for a
 * visitor, to whom nothing of a request is offered: "the app says only what is true of its build" (ADR 0048).
 */
data class RequestsState(
    val mine: RequestPage? = null,
    val toAnswer: List<RequestPage>? = null,
    val served: Boolean = false,
)

/**
 * The request to become a reciter: written, sent, taken back; its conversation; its answer; and the room its
 * person is heard in. One request at a time for a person, so a request is named by whose it is.
 */
interface RecitingRequests {
    val state: StateFlow<RequestsState>

    /**
     * Asks the service again for what is so now: an answer, a new message, a new request to answer. A page asks it
     * as it opens, whether or not its phone is told of them ([Notices]); a service that sends its state by itself
     * answers at once. What was known stays when it cannot be asked. What a page shows has then been seen by its
     * person, and a notice the phone showed of it goes.
     */
    suspend fun refresh(): Answer<Unit, RequestRefusal>

    /** Begins a request, with nothing written yet. */
    suspend fun begin(): Answer<RequestPage, RequestRefusal>

    /** Keeps what is written so far. What was sent is not rewritten. */
    suspend fun write(form: RequestForm): Answer<RequestPage, RequestRefusal>

    suspend fun send(): Answer<RequestPage, RequestRefusal>

    /** Takes the request back. It and its conversation are deleted at once. */
    suspend fun takeBack(): Answer<Unit, RequestRefusal>

    /** Writes in the conversation of [of]'s request: its person, or one who answers it. */
    suspend fun say(of: PersonId, text: String): Answer<RequestPage, RequestRefusal>

    /** Accepts: the person is given the reciter's role, through the rule that gives any role. */
    suspend fun accept(of: PersonId): Answer<RequestPage, RequestRefusal>

    /** Declines, with a sentence or without one. */
    suspend fun decline(of: PersonId, with: String? = null): Answer<RequestPage, RequestRefusal>

    /** Opens or closes the room the person is heard in. Only those who answer. */
    suspend fun openRoom(of: PersonId, open: Boolean): Answer<RequestPage, RequestRefusal>

    /**
     * Whether this person may enter the room now: the request's person, and those who answer it, while it is
     * open. The way into its sound is then asked of [VoiceDoor].
     */
    suspend fun enterRoom(of: PersonId): Answer<Unit, RequestRefusal>
}
