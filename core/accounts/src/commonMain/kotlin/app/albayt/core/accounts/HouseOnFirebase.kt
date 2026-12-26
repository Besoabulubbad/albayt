package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.browsesAccounts
import app.albayt.core.live.changeRole
import app.albayt.core.live.findsAPerson
import app.albayt.core.live.houseRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PartRow
import app.albayt.core.realtime.PersonRow
import app.albayt.core.realtime.RecordLine
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlin.concurrent.Volatile

/** What the owner's page needs of the session it follows: who asks, and what follows the service's answers. */
internal interface Signed {
    /** Who is signed in on this phone now, or null. */
    val account: Account?

    /** One request to [function], as whoever is signed in. */
    suspend fun ask(function: String, what: JsonObject): Asked

    /**
     * Runs [then] alone, with whoever is signed in, if that is still [account]'s person: nothing else changes
     * what the phone shows meanwhile, and nothing of one person is shown to the next.
     */
    suspend fun stillAs(account: Account, then: (Account) -> Unit)

    /** The service no longer knows [account]'s sign-in: the phone is signed out. */
    suspend fun ended(account: Account)

    /** The service is asked who this person is now. */
    suspend fun again()
}

/**
 * What the service said of the house, for one person. Each part is null when it was not asked or could not be,
 * and what the phone knew of it then stays. [recordAsSaid] is the record in the service's own words, to be kept.
 */
internal class Known(
    val record: List<RecordLine>? = null,
    val recordAsSaid: String? = null,
    val parts: List<PartRow>? = null,
    val open: Set<PartId>? = null,
)

/**
 * Roles and the owner's page on Firebase (docs/specs/realtime.md, "The Android side"; ADR 0040, ADR 0041,
 * ADR 0054, ADR 0056): the seam's [House] over the function `house`, asked as the session and the account are.
 *
 * - **The service decides, every time.** Whoever is signed in is asked for; the function reads their role from
 *   their account's record at that moment and judges with the shared rules. Nothing is judged here for a person
 *   who is signed in: a refusal is the service's own word, passed on.
 * - **A phone nobody is signed in on asks nobody** (ADR 0057). The function takes no request without a sign-in,
 *   and the rules' answer to a visitor needs nothing the phone does not have: it is given from the same shared
 *   rules. So such a phone is told of nothing that is open either: its house is a build's with no service.
 * - **A person is shown as the service sent them.** The full name and the email are in an answer only for the
 *   roles the rules name, by the function; nothing is taken out here, and nothing is added.
 * - **What to show or hide follows the session's role** ([show]): who finds, who has the list, who reads the
 *   record. It is asked with the role and arrives with it, at a sign-in, at each start and at each return to the
 *   app. The record is also asked again with the list of everyone and after every role this phone gave or took,
 *   and is kept on the phone, so an owner's pages say what was last known from a start's first moment and with no
 *   connection.
 * - **A no that shows the phone's role is out of date** (a role taken elsewhere) has the service asked who the
 *   person is now, before the answer is given: the pages that were theirs close with it.
 * - **There is no listener.** A role given or taken on another phone reaches this one's pages at its next asking.
 *
 * [show] is called by the session alone, one call at a time; a request of this class that changes what is shown
 * does so through [Signed.stillAs].
 */
@Suppress("TooManyFunctions") // the four requests, what each reads of an answer, and the state they share
internal class HouseOnFirebase(
    private val signed: Signed,
    private val kept: KeptSession,
) : House {

    private val shown = MutableStateFlow(HouseState())
    override val state: StateFlow<HouseState> = shown

    /** Whose house is shown. */
    @Volatile
    private var whose: PersonId? = null

    // What is shown.

    /** What the phone kept of the house: the record as the service last gave it. */
    fun asKept(): Known = Known(record = kept.record?.let(::parsed)?.let(::linesOf))

    /**
     * Shows the house as [account]'s role holds it, or as a phone nobody is signed in on has it. What [known]
     * holds takes the place of what was known; the rest stays, for the same person, and is forgotten for another.
     */
    fun show(account: Account?, known: Known? = null) {
        val role = account?.role ?: Role.Visitor
        val same = account?.id == whose
        val was = shown.value
        val reads = houseRefusal(role, HouseAsk.ReadRecord) == null
        whose = account?.id
        shown.value = HouseState(
            open = if (account == null) emptySet() else known?.open ?: was.open.takeIf { same }.orEmpty(),
            finds = role.findsAPerson,
            browses = role.browsesAccounts,
            record = if (reads) known?.record ?: was.record.takeIf { same }.orEmpty() else null,
            parts = if (houseRefusal(role, HouseAsk.ReadParts) == null) {
                known?.parts ?: was.parts.takeIf { same }.orEmpty()
            } else {
                null
            },
        )
        val said = known?.recordAsSaid
        when {
            // The record is an owner's: it leaves the phone with the role.
            !reads -> if (kept.record != null) kept.record = null
            said != null && said != kept.record -> kept.record = said
        }
    }

    /**
     * Asks the service what [account]'s role holds of the house: for an owner, the record and the parts; for
     * everyone, what is open for them. It changes nothing by itself: the session shows it with the role.
     */
    suspend fun known(account: Account): Known = coroutineScope {
        val readsParts = houseRefusal(account.role, HouseAsk.ReadParts) == null
        val record = async { if (houseRefusal(account.role, HouseAsk.ReadRecord) == null) recordAsked() else null }
        val parts = async { if (readsParts) partsAsked() else null }
        // One who is given the parts whole needs no second asking of what is open for them.
        val open = async { if (readsParts) null else openAsked() }
        val lines = record.await()?.let(::linesOf)
        Known(
            record = lines,
            // A record that cannot be read is not kept in the place of one that can.
            recordAsSaid = record.await()?.takeIf { lines != null }?.toString(),
            parts = parts.await(),
            open = parts.await()?.openFor(account.id) ?: open.await(),
        )
    }

    private fun List<PartRow>.openFor(person: PersonId): Set<PartId> =
        filter { it.access.opensFor(person) }.map { it.id }.toSet()

    private suspend fun recordAsked(): JsonArray? =
        (signed.ask(HOUSE, RECORD) as? Asked.Done)?.given?.get("lines") as? JsonArray

    private suspend fun partsAsked(): List<PartRow>? =
        ((signed.ask(HOUSE, PARTS) as? Asked.Done)?.given?.get("parts") as? JsonObject)?.let(::partsOf)

    /** The parts open for whoever asks: for everyone, or for them by name. The service says which, and no more. */
    private suspend fun openAsked(): Set<PartId>? =
        ((signed.ask(HOUSE, OPEN) as? Asked.Done)?.given?.get("open") as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { part -> part.isString }?.content }?.map(::PartId)?.toSet()

    // The requests.

    override suspend fun everyone(): Answer<List<PersonRow>, HouseRefusal> = coroutineScope {
        val me = signed.account ?: return@coroutineScope asAVisitor(HouseAsk.Browse)
        // One who has the list reads the record: it is asked for beside the list, so that an owner who opens the
        // page has the lines others wrote since, without leaving the app.
        val record = async { if (houseRefusal(me.role, HouseAsk.ReadRecord) == null) recordAsked() else null }
        val people = people(me, HouseAsk.Browse, listOf(BROWSE))
        record.await()?.let { lines -> recorded(me, lines) }
        people
    }

    /** The record as the service just gave it is shown and kept; one that cannot be read changes nothing. */
    private suspend fun recorded(me: Account, said: JsonArray) {
        val lines = linesOf(said) ?: return
        signed.stillAs(me) { show(it, Known(record = lines, recordAsSaid = said.toString())) }
    }

    override suspend fun find(words: String): Answer<List<PersonRow>, HouseRefusal> {
        val me = signed.account ?: return asAVisitor(HouseAsk.Find)
        val sought = words.trim()
        // Nothing is sought, so nobody is found and nobody is asked.
        if (sought.isEmpty()) {
            return houseRefusal(me.role, HouseAsk.Find)?.let { Answer.Refused(it) } ?: Answer.Done(emptyList())
        }
        return people(me, HouseAsk.Find, hows(sought).map { how -> finding(how, sought) })
    }

    /**
     * A role was given by another way than this page: a request to recite was accepted (ADR 0054), which gives the
     * role through the rule that gives any role. The record gained its line, so an owner's is asked for again, and
     * the state has that line before the answer is given.
     */
    suspend fun roleGiven() {
        val me = signed.account ?: return
        if (houseRefusal(me.role, HouseAsk.ReadRecord) != null) return
        recordAsked()?.let { lines -> recorded(me, lines) }
    }

    override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> {
        val me = signed.account ?: return Answer.Refused(aVisitorGives(of, to))
        return when (val asked = signed.ask(HOUSE, giving(of, to))) {
            is Asked.Done -> {
                val change = (asked.given["line"] as? JsonObject)?.let(::changeOf)
                    ?: return Answer.Failed(Cause.Unexpected)
                // The record gained this line: it is asked for again, so that the state has changed before the answer.
                recordAsked()?.let { lines -> recorded(me, lines) }
                Answer.Done(change)
            }
            is Asked.Refused -> {
                val why = RoleRefusal.entries.firstOrNull { it.name == asked.why }
                // The phone believed this person gives roles, and the service says otherwise: their role changed.
                val stale = when (why) {
                    RoleRefusal.GivesNothing -> me.role.givesTheRecitersRole
                    RoleRefusal.OnlyAnOwner -> me.role.isOwner
                    else -> false
                }
                if (stale) signed.again()
                why?.let { Answer.Refused(it) } ?: Answer.Failed(Cause.Unexpected)
            }
            is Asked.Unknown -> {
                signed.ended(me)
                Answer.Refused(aVisitorGives(of, to))
            }
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    override suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal> {
        val me = signed.account ?: return asAVisitor(HouseAsk.SetPart)
        return when (val asked = signed.ask(HOUSE, setting(part, access))) {
            is Asked.Done -> {
                partsAsked()?.let { rows ->
                    signed.stillAs(me) { show(it, Known(parts = rows, open = rows.openFor(it.id))) }
                }
                Answer.Done(Unit)
            }
            is Asked.Refused -> refused(me, HouseAsk.SetPart, asked.why)
            is Asked.Unknown -> ended(me)
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    /**
     * The people [asks] find, each asked at once. One failure is the whole request's: a list that may lack
     * someone is not shown as the list.
     */
    private suspend fun people(
        me: Account,
        ask: HouseAsk,
        asks: List<JsonObject>,
    ): Answer<List<PersonRow>, HouseRefusal> {
        val answers = coroutineScope { asks.map { async { signed.ask(HOUSE, it) } }.awaitAll() }
        val failed = answers.firstNotNullOfOrNull { it as? Asked.Failed }
        val refusal = answers.firstNotNullOfOrNull { it as? Asked.Refused }
        return when {
            answers.any { it is Asked.Unknown } -> ended(me)
            failed != null -> Answer.Failed(failed.cause)
            refusal != null -> refused(me, ask, refusal.why)
            else -> {
                val rows = answers.map { rowsOf((it as Asked.Done).given) ?: return Answer.Failed(Cause.Unexpected) }
                Answer.Done(rows.flatten().distinctBy { it.face.id })
            }
        }
    }

    /** The rules' answer to a phone nobody is signed in on, which the function is never asked for. */
    private fun asAVisitor(ask: HouseAsk): Answer<Nothing, HouseRefusal> =
        Answer.Refused(houseRefusal(Role.Visitor, ask) ?: HouseRefusal.NeedsAccount)

    private fun aVisitorGives(of: PersonId, to: Role): RoleRefusal =
        (changeRole(Holder(NOBODY, Role.Visitor), Holder(of, Role.Member), to, Moment(0)) as? RoleOutcome.Refused)?.why
            ?: RoleRefusal.GivesNothing

    /** The service's own no. One that shows the phone's role is out of date has the service asked who this is. */
    private suspend fun refused(me: Account, ask: HouseAsk, word: String): Answer<Nothing, HouseRefusal> {
        val why = HouseRefusal.entries.firstOrNull { it.name == word } ?: return Answer.Failed(Cause.Unexpected)
        if (why == HouseRefusal.NotForYourRole && houseRefusal(me.role, ask) == null) signed.again()
        return Answer.Refused(why)
    }

    /** The sign-in is no more: the phone is signed out, and the request is answered as a visitor's. */
    private suspend fun ended(me: Account): Answer<Nothing, HouseRefusal> {
        signed.ended(me)
        return Answer.Refused(HouseRefusal.NeedsAccount)
    }

    // What is asked, in the function's own words (`firebase/functions/src/accounts/owners.ts`).

    /**
     * How words are looked for. The function finds by one thing at a time, and the words say which: eight digits
     * are an account's number; words with an @ are a whole email; anything else is a name, looked for both as the
     * name people see and as the full name.
     */
    private fun hows(sought: String): List<String> = when {
        AccountNumber(sought).wellFormed -> listOf("number")
        '@' in sought -> listOf("email")
        else -> listOf("name", "fullName")
    }

    private fun finding(how: String, text: String) = buildJsonObject {
        put("ask", "find")
        put("how", how)
        put("text", text)
    }

    private fun giving(of: PersonId, to: Role) = buildJsonObject {
        put("ask", "give")
        put("of", of.value)
        put("to", to.name)
    }

    private fun setting(part: PartId, access: PartAccess) = buildJsonObject {
        put("ask", "setPart")
        put("part", part.value)
        put(
            "access",
            when (access) {
                PartAccess.Closed -> CLOSED
                is PartAccess.Chosen -> CHOSEN
                PartAccess.Everyone -> EVERYONE
            },
        )
        putJsonArray("people") {
            (access as? PartAccess.Chosen)?.people?.forEach { add(JsonPrimitive(it.value)) }
        }
    }

    // What is read of an answer. An answer that is not what it must be is no answer: nothing is guessed from it.

    private fun parsed(said: String): JsonArray? = try {
        Json.parseToJsonElement(said) as? JsonArray
    } catch (@Suppress("SwallowedException") e: SerializationException) {
        null
    }

    private fun rowsOf(given: JsonObject): List<PersonRow>? =
        (given["people"] as? JsonArray)?.map { (it as? JsonObject)?.let(::rowOf) ?: return null }

    /** A person as the service sent them: with a full name or an email only where the answer holds one. */
    @Suppress("ReturnCount") // each thing a person must have, or the answer is not one
    private fun rowOf(said: JsonObject): PersonRow? {
        val id = said.word("id") ?: return null
        val number = said.word("number")?.let(::AccountNumber)?.takeIf { it.wellFormed } ?: return null
        val role = roleNamed(said.word("role"))?.takeIf { it.signedIn } ?: return null
        val since = said.whole("since") ?: return null
        val canBe = (said["canBe"] as? JsonArray)?.map { roleNamed((it as? JsonPrimitive)?.content) ?: return null }
        return PersonRow(
            face = Face(PersonId(id), said.word("name"), said.whole("picture")),
            number = number,
            role = role,
            since = LocalDay(since),
            fullName = said.word("fullName"),
            email = said.word("email"),
            canBe = canBe?.toSet() ?: return null,
        )
    }

    @Suppress("ReturnCount") // each thing a change must have, or the answer is not one
    private fun changeOf(said: JsonObject): RoleChange? {
        val by = said.word("by") ?: return null
        val of = said.word("of") ?: return null
        val from = roleNamed(said.word("from")) ?: return null
        val to = roleNamed(said.word("to")) ?: return null
        return RoleChange(PersonId(by), PersonId(of), from, to, Moment(said.long("at") ?: return null))
    }

    /** The record, newest first as the service gives it; null when a line of it cannot be read. */
    private fun linesOf(said: JsonArray): List<RecordLine>? =
        said.map { (it as? JsonObject)?.let(::lineOf) ?: return null }

    private fun lineOf(said: JsonObject): RecordLine? {
        val change = changeOf(said) ?: return null
        return RecordLine(
            change = change,
            by = faceOf(change.by, said, "byName", "byPicture"),
            of = faceOf(change.of, said, "ofName", "ofPicture"),
            byService = change.by.value == THE_SERVICE,
        )
    }

    /** Nobody's face stands where an account was deleted, or where the service itself gave the role. */
    private fun faceOf(id: PersonId, said: JsonObject, name: String, picture: String): Face? =
        if (id.value == GONE || id.value == THE_SERVICE) null else Face(id, said.word(name), said.whole(picture))

    private fun partsOf(said: JsonObject): List<PartRow>? =
        said.map { (id, part) -> PartRow(PartId(id), accessOf(part) ?: return null) }

    private fun accessOf(said: JsonElement): PartAccess? = when ((said as? JsonObject)?.word("access")) {
        CLOSED -> PartAccess.Closed
        EVERYONE -> PartAccess.Everyone
        CHOSEN -> (said["people"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { id -> id.isString }?.content }
            ?.let { people -> PartAccess.Chosen(people.map(::PersonId).toSet()) }
        else -> null
    }

    private companion object {
        /** The function every request here is one of. */
        const val HOUSE = "house"

        val BROWSE = buildJsonObject { put("ask", "browse") }
        val RECORD = buildJsonObject { put("ask", "record") }
        val PARTS = buildJsonObject { put("ask", "parts") }
        val OPEN = buildJsonObject { put("ask", "open") }

        const val CLOSED = "Closed"
        const val CHOSEN = "Chosen"
        const val EVERYONE = "Everyone"

        /** In a line of the record: where an account was deleted, and where the service itself gave the role. */
        const val GONE = "(deleted)"
        const val THE_SERVICE = "(server)"

        /** Whoever asks with no sign-in: nobody a role could be given to. */
        val NOBODY = PersonId("")
    }
}
