package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Holder
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.decideRequest
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestPage
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.Said
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.random.Random

/**
 * The request to become a reciter, on Firebase (docs/specs/realtime.md, "The Android side"; ADR 0054): the third
 * real area behind the seam, asked as the person's own account is. Every step is one request to the function
 * `house`, as whoever is signed in; its answer is the rules' own (`decideRequest`), and is passed on as it is.
 *
 * - **The service decides, and no phone reads the database.** What a person may read (their own request, and for
 *   those who answer every request that was sent) is asked of the function too ([refresh]), where a listener
 *   would have been. So an answer or a new message arrives when the service is asked: as a page opens, at each
 *   start, each time the app returns to the front, and when a word from the messaging service says there is
 *   something ([NoticesOnFirebase]).
 * - **A step's answer carries the request as it now is,** so the state changes with the answer and nothing is asked
 *   twice.
 * - **What is being written is kept on this phone** ([drafts]), and reaches the service only when it is sent: a
 *   request still being written is its person's alone, and the service holds only that one was begun. Whether it
 *   may still be written is the rules' own word, asked on the phone over what the service last said.
 * - **A line that was not answered is sent again under the same name,** so the service keeps it once.
 * - **A sign-in that is no more** ends the session ([ended]), and the request that learned it answers that nobody
 *   is signed in.
 *
 * [me] is who is signed in, or null; [ask] is one request to `house` as that person; [roleGiven] is told when
 * accepting gave a role, so that an owner's record of changes has its line before the answer; [seen] is told when a
 * page of a request asked and was answered, so that the phone's notice of it goes.
 */
@Suppress("TooManyFunctions") // the seam's ten requests, and the steps they share
internal class RequestsOnFirebase(
    private val me: () -> Account?,
    private val ask: suspend (JsonObject) -> Asked,
    private val drafts: KeptSession,
    private val ended: suspend () -> Unit,
    private val roleGiven: suspend () -> Unit = {},
    private val seen: () -> Unit = {},
) : RecitingRequests {

    private val gate = Mutex()
    private val requests = MutableStateFlow(RequestsState())
    override val state: StateFlow<RequestsState> = requests

    /** A line whose answer never came: the same words to the same request go out under the same name. */
    private var unanswered: Triple<PersonId, String, String>? = null

    /**
     * Who is signed in changed. Somebody: the area is served, with nothing known of their requests yet. Nobody:
     * nothing of anyone stays, and nothing is offered.
     */
    fun follow(account: Account?) {
        val same = account != null && account.id == shownFor
        shownFor = account?.id
        if (!same) requests.value = RequestsState(served = account != null)
    }

    /** Whose requests the state holds. */
    private var shownFor: PersonId? = null

    /** Whether the room of [person]'s request is open, by the requests as the service last gave them. */
    fun roomIsOpen(person: PersonId): Boolean =
        (listOfNotNull(requests.value.mine) + requests.value.toAnswer.orEmpty())
            .any { it.request.person == person && it.request.roomOpen }

    /** An account deleted on this phone takes what it was writing with it. */
    fun forget(person: PersonId) {
        drafts.keepDraft(person.value, null)
    }

    /** A page asks: what it shows has then been seen by its person. */
    override suspend fun refresh(): Answer<Unit, RequestRefusal> = again().also { if (it is Answer.Done) seen() }

    /** The service is asked what is so now, by a page or quietly by the session itself. */
    suspend fun again(): Answer<Unit, RequestRefusal> = gate.withLock {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        when (val asked = ask(READ)) {
            is Asked.Done -> {
                val mine = (asked.given["mine"] as? JsonObject)?.let(::pageOf)?.withDraft(who)
                val toAnswer = (asked.given["toAnswer"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonObject)?.let(::pageOf) }
                // What this phone was writing for a request that is no longer being written has nothing to be for.
                if (mine?.request?.state != RequestState.BeingWritten) drafts.keepDraft(who.id.value, null)
                if (me()?.id == who.id) requests.value = RequestsState(mine, toAnswer, served = true)
                Answer.Done(Unit)
            }
            is Asked.Refused -> refusal(asked.why)
            is Asked.Unknown -> noMore()
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    override suspend fun begin(): Answer<RequestPage, RequestRefusal> = own("Start") { who ->
        // A request begun anew begins with nothing: what this phone held of the last one goes first.
        drafts.keepDraft(who.id.value, null)
    }

    /**
     * Kept on this phone, and sent with «أرسل الطلب». Whether a request may still be written is what the rules say
     * of sending it, asked here over the request as the service last gave it: nothing leaves the phone.
     */
    override suspend fun write(form: RequestForm): Answer<RequestPage, RequestRefusal> = gate.withLock {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        val mine = requests.value.mine
        val holder = Holder(who.id, who.role)
        // The rule does not depend on the moment: it is asked at the request's own.
        val at = mine?.request?.since ?: Moment(0)
        when (val may = decideRequest(mine?.request, holder, holder, RequestAsk.Send, at)) {
            is RequestOutcome.Refused -> Answer.Refused(may.why)
            is RequestOutcome.Done -> when {
                mine == null -> Answer.Refused(RequestRefusal.NoRequest)
                !drafts.keepDraft(who.id.value, form) -> Answer.Failed(Cause.Storage)
                else -> mine.copy(form = form).also { page -> requests.update { it.copy(mine = page) } }
                    .let { Answer.Done(it) }
            }
        }
    }

    override suspend fun send(): Answer<RequestPage, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        val form = drafts.draft(who.id.value) ?: requests.value.mine?.form
        val answer = step(who, who.id, "Send") { if (form != null) put("form", form) }
        // Sent, what was being written is the service's to keep.
        if (answer is Answer.Done) drafts.keepDraft(who.id.value, null)
        return answer
    }

    override suspend fun takeBack(): Answer<Unit, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        return when (val asked = stepAsked(who, who.id, "TakeBack")) {
            is Answer.Done -> {
                drafts.keepDraft(who.id.value, null)
                requests.update { it.copy(mine = null) }
                Answer.Done(Unit)
            }
            is Answer.Refused -> asked
            is Answer.Failed -> asked
        }
    }

    override suspend fun say(of: PersonId, text: String): Answer<RequestPage, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        val words = text.trim()
        // Words with nothing in them are a fault of the app, not a reason of the rules.
        if (words.isEmpty()) return Answer.Failed(Cause.Unexpected)
        val name = unanswered?.takeIf { it.first == of && it.second == words }?.third ?: lineName()
        val answer = step(who, of, "Write") {
            put("text", words)
            put("id", name)
        }
        unanswered = Triple(of, words, name).takeIf { answer is Answer.Failed }
        return answer
    }

    override suspend fun accept(of: PersonId): Answer<RequestPage, RequestRefusal> =
        other(of, "Accept").also { if (it is Answer.Done) roleGiven() }

    override suspend fun decline(of: PersonId, with: String?): Answer<RequestPage, RequestRefusal> {
        val sentence = with?.trim()?.takeIf(String::isNotEmpty)
        return other(of, "Decline") { if (sentence != null) put("text", sentence) }
    }

    override suspend fun openRoom(of: PersonId, open: Boolean): Answer<RequestPage, RequestRefusal> =
        other(of, if (open) "OpenRoom" else "CloseRoom")

    override suspend fun enterRoom(of: PersonId): Answer<Unit, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        return when (val asked = stepAsked(who, of, "EnterRoom")) {
            is Answer.Done -> Answer.Done(Unit)
            is Answer.Refused -> asked
            is Answer.Failed -> asked
        }
    }

    // ---- One step

    private suspend fun own(step: String, first: (Account) -> Unit = {}): Answer<RequestPage, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        return step(who, who.id, step, first = { first(who) })
    }

    private suspend fun other(
        of: PersonId,
        step: String,
        more: JsonObjectBuilder.() -> Unit = {},
    ): Answer<RequestPage, RequestRefusal> {
        val who = me() ?: return Answer.Refused(RequestRefusal.NeedsAccount)
        return step(who, of, step, more = more)
    }

    /** One step of [of]'s request, answered with the request as it now is, which the state then shows. */
    private suspend fun step(
        who: Account,
        of: PersonId,
        step: String,
        first: () -> Unit = {},
        more: JsonObjectBuilder.() -> Unit = {},
    ): Answer<RequestPage, RequestRefusal> = when (val asked = stepAsked(who, of, step, more)) {
        is Answer.Done -> {
            val page = (asked.value["page"] as? JsonObject)?.let(::pageOf)
            if (page == null) {
                Answer.Failed(Cause.Unexpected)
            } else {
                first()
                val shown = if (of == who.id) page.withDraft(who) else page
                if (me()?.id == who.id) requests.update { it.with(shown, mine = of == who.id) }
                Answer.Done(shown)
            }
        }
        is Answer.Refused -> asked
        is Answer.Failed -> asked
    }

    private suspend fun stepAsked(
        who: Account,
        of: PersonId,
        step: String,
        more: JsonObjectBuilder.() -> Unit = {},
    ): Answer<JsonObject, RequestRefusal> = gate.withLock {
        val what = buildJsonObject {
            put("ask", "request")
            put("step", step)
            if (of != who.id) put("person", of.value)
            more()
        }
        when (val asked = ask(what)) {
            is Asked.Done -> Answer.Done(asked.given)
            is Asked.Refused -> refusal(asked.why)
            is Asked.Unknown -> noMore()
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    /** The rules' own word as the seam's refusal. A word this app does not know is a fault of the app. */
    private fun refusal(word: String): Answer<Nothing, RequestRefusal> =
        RequestRefusal.entries.firstOrNull { it.name == word }?.let { Answer.Refused(it) }
            ?: Answer.Failed(Cause.Unexpected)

    /** The sign-in is no more: the phone is signed out, and the request is answered as a visitor's. */
    private suspend fun noMore(): Answer<Nothing, RequestRefusal> {
        ended()
        return Answer.Refused(RequestRefusal.NeedsAccount)
    }

    // ---- What the service answers, as the seam has it

    /** While it is being written, the request's words are this phone's: the ones it kept, if it kept any. */
    private fun RequestPage.withDraft(who: Account): RequestPage =
        if (request.state != RequestState.BeingWritten) this else copy(form = drafts.draft(who.id.value) ?: form)

    private fun RequestsState.with(page: RequestPage, mine: Boolean): RequestsState = if (mine) {
        copy(mine = page)
    } else {
        // Newest first, as the service gives them.
        val others = toAnswer.orEmpty().filter { it.person.id != page.person.id } + page
        val newestFirst = compareByDescending<RequestPage> { it.request.since }.thenBy { it.person.id.value }
        copy(toAnswer = others.sortedWith(newestFirst))
    }

    /** A request in a function's answer; null for an answer that is not one. */
    private fun pageOf(given: JsonObject): RequestPage? {
        val person = given.word("person")?.let(::PersonId) ?: return null
        val state = given.word("state")?.let { word -> RequestState.entries.firstOrNull { it.name == word } }
        val since = (given["since"] as? JsonPrimitive)?.longOrNull
        val memberSince = (given["memberSince"] as? JsonPrimitive)?.intOrNull
        if (state == null || since == null || memberSince == null) return null
        val form = given["form"] as? JsonObject
        val said = (given["said"] as? JsonArray).orEmpty().mapNotNull { line ->
            val words = (line as? JsonObject)?.word("text")
            val at = ((line as? JsonObject)?.get("at") as? JsonPrimitive)?.longOrNull
            if (words == null || at == null) null else Said(line.word("side") == THE_PERSON, words, Moment(at))
        }
        return RequestPage(
            request = ReciterRequest(
                person = person,
                state = state,
                since = Moment(since),
                roomOpen = (given["roomOpen"] as? JsonPrimitive)?.booleanOrNull == true,
            ),
            person = Face(person, given.word("name"), (given["picture"] as? JsonPrimitive)?.intOrNull),
            memberSince = LocalDay(memberSince),
            form = RequestForm(
                wouldRecite = form?.word(WOULD_RECITE).orEmpty(),
                lookingFor = form?.word(LOOKING_FOR).orEmpty(),
                recitedBefore = form?.word(RECITED_BEFORE).orEmpty(),
                suitableTimes = form?.word(SUITABLE_TIMES).orEmpty(),
                timeZone = form?.word(TIME_ZONE).orEmpty(),
            ),
            conversation = said,
            declinedWith = given.word("sentence"),
        )
    }

    private fun JsonObjectBuilder.put(field: String, form: RequestForm) = putJsonObject(field) {
        put(WOULD_RECITE, form.wouldRecite)
        put(LOOKING_FOR, form.lookingFor)
        put(RECITED_BEFORE, form.recitedBefore)
        put(SUITABLE_TIMES, form.suitableTimes)
        put(TIME_ZONE, form.timeZone)
    }

    private fun JsonObject.word(field: String): String? =
        (get(field) as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content

    private fun lineName(): String = Random.nextBytes(LINE_NAME_BYTES).joinToString("") { byte ->
        (byte.toInt() and BYTE).toString(HEX).padStart(2, '0')
    }

    private companion object {
        val READ = buildJsonObject { put("ask", "requests") }

        /** The side of a line its request's own person wrote (`firebase/functions/src/accounts/requests.ts`). */
        const val THE_PERSON = "person"

        // The form's fields, as the function names them.
        const val WOULD_RECITE = "what"
        const val LOOKING_FOR = "seeking"
        const val RECITED_BEFORE = "before"
        const val SUITABLE_TIMES = "times"
        const val TIME_ZONE = "zone"

        const val LINE_NAME_BYTES = 16
        const val BYTE = 0xff
        const val HEX = 16
    }
}
