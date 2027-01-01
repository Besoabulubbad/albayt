package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
import app.albayt.core.live.ToldLine
import app.albayt.core.live.browsesAccounts
import app.albayt.core.live.changeRole
import app.albayt.core.live.findsAPerson
import app.albayt.core.live.houseRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.House
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.PartLine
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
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
 * [line] is the announcement everyone is shown, which may be none ([Said] of null), apart from not being told.
 */
internal data class Known(
    val record: List<RecordLine>? = null,
    val recordAsSaid: String? = null,
    val parts: List<PartRow>? = null,
    val open: Set<PartId>? = null,
    val opened: List<PartLine>? = null,
    val subjects: List<QuestionSubject>? = null,
    val announcement: Announcement? = null,
    val line: Said<String?>? = null,
)

/** What was asked of the house for one person: what is [known] of it now, and the first answer that was no answer. */
private class Answered(val known: Known, val failure: Asked?)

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
 *   record, the parts, the question subjects and the announcement line. It is asked with the role and arrives with
 *   it, at a sign-in, at each start and at each return to the app. The record is also asked again with the list of
 *   everyone and after every role this phone gave or took.
 * - **What was last known is kept on the phone,** for whoever is signed in: the record, and beside it what is open
 *   for them, the announcement line and, for an owner, the parts, the subjects and the line as it is kept. So an
 *   owner's pages say what was last known from a start's first moment and with no connection, and "offline, the
 *   app keeps the last answer it had" of what is open (ADR 0040). It goes with a sign-out, and with the role.
 * - **A no that shows the phone's role is out of date** (a role taken elsewhere) has the service asked who the
 *   person is now, before the answer is given: the pages that were theirs close with it.
 * - **There is no listener.** A role given or taken on another phone reaches this one's pages at its next asking.
 *
 * [show] is called by the session alone, one call at a time; a request of this class that changes what is shown
 * does so through [Signed.stillAs].
 */
@Suppress("TooManyFunctions", "LargeClass") // the house's requests, what each reads of an answer, and their state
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

    /**
     * What the phone kept of the house for [account]: the record as the service last gave it, and what else it
     * last said. What was kept for another person is nobody's now, and is not read.
     */
    fun asKept(account: Account): Known {
        val house = kept.house?.let(::parsedObject)?.takeIf { it.word("of") == account.id.value }
        return Known(
            record = kept.record?.let(::parsed)?.let(::linesOf),
            parts = (house?.get("parts") as? JsonObject)?.let(::partsOf),
            open = house?.let(::keptOpen),
            opened = (house?.get("partLines") as? JsonArray)?.let(::partLinesOf),
            subjects = (house?.get("subjects") as? JsonArray)?.let(::subjectsOf),
            announcement = (house?.get("announcement") as? JsonObject)?.let(::announcementOf),
            line = house?.let(::shownLineOf),
        )
    }

    /**
     * Shows the house as [account]'s role holds it, or as a phone nobody is signed in on has it. What [known]
     * holds takes the place of what was known; the rest stays, for the same person, and is forgotten for another.
     */
    fun show(account: Account?, known: Known? = null) {
        // Nothing of one person is shown to the next, nor to a phone nobody is signed in on.
        val was = if (account?.id == whose) shown.value else HouseState()
        whose = account?.id
        shown.value = account?.let { held(it, known ?: Known(), was) } ?: HouseState()
        keep(account, known?.recordAsSaid)
    }

    /** The house as [account]'s role holds it: what is [known] now, over what [was] known of it before. */
    private fun held(account: Account, known: Known, was: HouseState): HouseState {
        val role = account.role
        fun <T> theirs(ask: HouseAsk, what: () -> T): T? = if (houseRefusal(role, ask) == null) what() else null
        val announcement = theirs(HouseAsk.ReadAnnouncement) { known.announcement ?: was.announcement }
        return HouseState(
            open = known.open ?: was.open,
            finds = role.findsAPerson,
            browses = role.browsesAccounts,
            record = theirs(HouseAsk.ReadRecord) { known.record ?: was.record.orEmpty() },
            parts = theirs(HouseAsk.ReadParts) { known.parts ?: was.parts.orEmpty() },
            opened = theirs(HouseAsk.ReadRecord) { known.opened ?: was.opened.orEmpty() },
            subjects = theirs(HouseAsk.ReadSubjects) { known.subjects ?: was.subjects.orEmpty() },
            announcement = announcement,
            // One who reads the line as it is kept is shown it as everyone is: while it is on.
            line = if (announcement != null) announcement.line else (known.line ?: Said(was.line)).value,
        )
    }

    /** What is shown is what is kept, for whoever is signed in; a phone nobody is signed in on keeps nothing. */
    private fun keep(account: Account?, recordAsSaid: String?) {
        when {
            // The record is an owner's: it leaves the phone with the role.
            shown.value.record == null -> if (kept.record != null) kept.record = null
            recordAsSaid != null && recordAsSaid != kept.record -> kept.record = recordAsSaid
        }
        val house = account?.let { houseSaid(it, shown.value) }
        if (house != kept.house) kept.house = house
    }

    /** The house as it is shown to [account], in the service's own words, to be kept on the phone. */
    private fun houseSaid(account: Account, state: HouseState): String = buildJsonObject {
        put("of", account.id.value)
        state.open?.let { open ->
            putJsonArray("open") { open.forEach { add(JsonPrimitive(it.value)) } }
            put("openSaid", true)
        }
        put("line", state.line)
        state.parts?.let { put("parts", partsSaid(it)) }
        state.opened?.let { put("partLines", partLinesSaid(it)) }
        state.subjects?.let { put("subjects", subjectsSaid(it)) }
        state.announcement?.let { put("announcement", announcementSaid(it)) }
    }.toString()

    /**
     * Asks the service what [account]'s role holds of the house: for an owner, the record, the parts, and the
     * subjects with the announcement line; for everyone else, what is open for them and the line they are shown.
     * It changes nothing by itself: the session shows it with the role.
     */
    suspend fun known(account: Account): Known = asked(account).known

    private suspend fun asked(account: Account): Answered = coroutineScope {
        fun reads(ask: HouseAsk): Boolean = houseRefusal(account.role, ask) == null
        val readsParts = reads(HouseAsk.ReadParts)
        val record = async { if (reads(HouseAsk.ReadRecord)) signed.ask(HOUSE, RECORD) else null }
        val parts = async { if (readsParts) signed.ask(HOUSE, PARTS) else null }
        val settings = async { if (reads(HouseAsk.ReadSubjects)) signed.ask(HOUSE, SETTINGS) else null }
        // One who is given the parts whole needs no second asking of what is open for them.
        val open = async { if (readsParts) null else signed.ask(HOUSE, OPEN) }
        val answers = listOf(record.await(), parts.await(), settings.await(), open.await())
        val rows = (parts.await().given()?.get("parts") as? JsonObject)?.let(::partsOf)
        val set = settings.await().given()
        val opened = open.await().given()
        Answered(
            known = recorded(record.await().given()).let { read ->
                Known(
                    record = read.record,
                    recordAsSaid = read.recordAsSaid,
                    opened = read.opened,
                    parts = rows,
                    open = rows?.openFor(account.id) ?: (opened?.get("open") as? JsonArray)?.let(::openOf),
                    subjects = (set?.get("subjects") as? JsonArray)?.let(::subjectsOf),
                    announcement = (set?.get("announcement") as? JsonObject)?.let(::announcementOf),
                    line = opened?.let(::shownLineOf),
                )
            },
            failure = answers.firstOrNull { it != null && it !is Asked.Done },
        )
    }

    /**
     * What was open when it was kept. Before 0.41 a list that the service had not given yet was kept as an empty one,
     * so an empty one counts only where it is said that it was given.
     */
    private fun keptOpen(house: JsonObject): Set<PartId>? = (house["open"] as? JsonArray)?.let(::openOf)
        ?.takeIf { it.isNotEmpty() || (house["openSaid"] as? JsonPrimitive)?.booleanOrNull == true }

    private fun Asked?.given(): JsonObject? = (this as? Asked.Done)?.given

    /**
     * The record as the service just gave it: the lines of roles, kept in its own words, and the lines of parts
     * beside them. A record that cannot be read is not kept in the place of one that can. A service from before
     * the parts' lines says nothing of them, and what was known of them stays.
     */
    private fun recorded(given: JsonObject?): Known {
        val said = given?.get("lines") as? JsonArray
        val lines = said?.let(::linesOf)
        return Known(
            record = lines,
            recordAsSaid = said?.takeIf { lines != null }?.toString(),
            opened = (given?.get("parts") as? JsonArray)?.let(::partLinesOf),
        )
    }

    private fun List<PartRow>.openFor(person: PersonId): Set<PartId> =
        filter { it.access.opensFor(person) }.map { it.id }.toSet()

    private suspend fun recordAsked(): Known? = (signed.ask(HOUSE, RECORD) as? Asked.Done)?.let { recorded(it.given) }

    private suspend fun partsAsked(): List<PartRow>? =
        ((signed.ask(HOUSE, PARTS) as? Asked.Done)?.given?.get("parts") as? JsonObject)?.let(::partsOf)

    override suspend fun refresh(): Answer<Unit, HouseRefusal> {
        val me = signed.account ?: return asAVisitor(HouseAsk.ReadParts)
        val answered = asked(me)
        signed.stillAs(me) { show(it, answered.known) }
        return when (val failure = answered.failure) {
            null, is Asked.Done -> Answer.Done(Unit)
            is Asked.Refused -> refused(me, HouseAsk.ReadParts, failure.why)
            is Asked.Unknown -> ended(me)
            is Asked.Failed -> Answer.Failed(failure.cause)
        }
    }

    // The requests.

    override suspend fun everyone(): Answer<List<PersonRow>, HouseRefusal> = coroutineScope {
        val me = signed.account ?: return@coroutineScope asAVisitor(HouseAsk.Browse)
        // One who has the list reads the record: it is asked for beside the list, so that an owner who opens the
        // page has the lines others wrote since, without leaving the app.
        val record = async { if (houseRefusal(me.role, HouseAsk.ReadRecord) == null) recordAsked() else null }
        val people = people(me, HouseAsk.Browse, listOf(BROWSE))
        record.await()?.let { read -> recorded(me, read) }
        people
    }

    /** The record as the service just gave it is shown and kept; one that cannot be read changes nothing. */
    private suspend fun recorded(me: Account, read: Known) {
        if (read.record == null && read.opened == null) return
        signed.stillAs(me) { show(it, read) }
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
        recordAsked()?.let { read -> recorded(me, read) }
    }

    override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> {
        val me = signed.account ?: return Answer.Refused(aVisitorGives(of, to))
        return when (val asked = signed.ask(HOUSE, giving(of, to))) {
            is Asked.Done -> {
                val change = (asked.given["line"] as? JsonObject)?.let(::changeOf)
                    ?: return Answer.Failed(Cause.Unexpected)
                // The record gained this line: it is asked for again, so that the state has changed before the answer.
                recordAsked()?.let { read -> recorded(me, read) }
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

    override suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal> =
        partAsked(setting(part, access))

    override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean): Answer<Unit, HouseRefusal> =
        partAsked(switching(part, person, open))

    /**
     * A change of a part. Done, the parts and the record are asked for again, so that the state has changed before
     * the answer. A no that says the part is not as this phone believed (opened for everyone, a person who is no
     * more) has them asked for again too: the page then shows the part as it is.
     */
    private suspend fun partAsked(what: JsonObject): Answer<Unit, HouseRefusal> {
        val me = signed.account ?: return asAVisitor(HouseAsk.SetPart)
        return when (val asked = signed.ask(HOUSE, what)) {
            is Asked.Done -> {
                partsAgain(me)
                Answer.Done(Unit)
            }
            is Asked.Refused -> {
                if (asked.why in CHANGED_UNDER_THE_PAGE) partsAgain(me)
                refused(me, HouseAsk.SetPart, asked.why)
            }
            is Asked.Unknown -> ended(me)
            is Asked.Failed -> Answer.Failed(asked.cause)
        }
    }

    private suspend fun partsAgain(me: Account) = coroutineScope {
        val rows = async { partsAsked() }
        val read = async { recordAsked() }
        val parts = rows.await()
        val record = read.await()
        if (parts == null && record == null) return@coroutineScope
        signed.stillAs(me) {
            show(
                it,
                Known(
                    record = record?.record,
                    recordAsSaid = record?.recordAsSaid,
                    opened = record?.opened,
                    parts = parts,
                    open = parts?.openFor(it.id),
                ),
            )
        }
    }

    override suspend fun chosen(part: PartId): Answer<List<PersonRow>, HouseRefusal> {
        val me = signed.account ?: return asAVisitor(HouseAsk.ReadParts)
        return people(me, HouseAsk.ReadParts, listOf(choosing(part)))
    }

    override suspend fun setSubjects(
        read: List<QuestionSubject>,
        to: List<SubjectDraft>,
    ): Answer<List<QuestionSubject>, SubjectsRefusal> = settled(
        what = settingSubjects(read, to),
        visitors = SubjectsRefusal.NeedsAccount,
        read = { given -> (given["subjects"] as? JsonArray)?.let(::subjectsOf) },
        known = { Known(subjects = it) },
    ) { me, word ->
        val why = SubjectsRefusal.entries.firstOrNull { it.name == word }
        // Someone else changed them: the state has the subjects as they are now before the answer.
        if (why == SubjectsRefusal.ChangedElsewhere) settingsAgain(me)
        if (why == SubjectsRefusal.NotForYourRole && me.role.isOwner) signed.again()
        why
    }

    private suspend fun settingsAgain(me: Account) {
        val set = (signed.ask(HOUSE, SETTINGS) as? Asked.Done)?.given ?: return
        val subjects = (set["subjects"] as? JsonArray)?.let(::subjectsOf)
        val announcement = (set["announcement"] as? JsonObject)?.let(::announcementOf)
        signed.stillAs(me) { show(it, Known(subjects = subjects, announcement = announcement)) }
    }

    override suspend fun setAnnouncement(text: String, shown: Boolean): Answer<Announcement, AnnouncementRefusal> =
        settled(
            what = announcing(text, shown),
            visitors = AnnouncementRefusal.NeedsAccount,
            read = { given -> (given["announcement"] as? JsonObject)?.let(::announcementOf) },
            known = { Known(announcement = it) },
        ) { me, word ->
            val why = AnnouncementRefusal.entries.firstOrNull { it.name == word }
            if (why == AnnouncementRefusal.NotForYourRole && me.role.isOwner) signed.again()
            why
        }

    override suspend fun tellLine(read: String): Answer<Announcement, TellingRefusal> = settled(
        what = telling(read),
        visitors = TellingRefusal.NeedsAccount,
        read = { given -> (given["announcement"] as? JsonObject)?.let(::announcementOf) },
        known = { Known(announcement = it) },
    ) { me, word ->
        val why = TellingRefusal.entries.firstOrNull { it.name == word }
        // Someone else changed the line, hid it or sent it: the state has it as it is now before the answer.
        if (why in LINE_IS_NOT_AS_READ) settingsAgain(me)
        if (why == TellingRefusal.NotForYourRole && me.role.isOwner) signed.again()
        why
    }

    /**
     * The service's word came that the line was sent to the phones (ADR 0054, amended a fourth time): it is asked
     * for as whoever is signed in, and shown in ذِكر from now on. Null: there is no line now, it is no longer the
     * one that was sent, or it could not be asked.
     */
    suspend fun lineTold(): ToldLine? {
        val me = signed.account ?: return null
        val given = signed.ask(HOUSE, OPEN).given() ?: return null
        signed.stillAs(me) { show(it, Known(line = shownLineOf(given))) }
        return toldLineOf(given)
    }

    /**
     * What an owner sets, asked for and answered with as it is kept: [read] of the answer, and shown before it is
     * given. [visitors] is the rules' answer to a phone nobody is signed in on, and to one whose sign-in is no more;
     * [refused] reads the service's own word, null for one this app does not know.
     */
    private suspend fun <T : Any, W> settled(
        what: JsonObject,
        visitors: W,
        read: (JsonObject) -> T?,
        known: (T) -> Known,
        refused: suspend (Account, String) -> W?,
    ): Answer<T, W> {
        val me = signed.account ?: return Answer.Refused(visitors)
        val unread = Answer.Failed(Cause.Unexpected)
        return when (val asked = signed.ask(HOUSE, what)) {
            is Asked.Done -> read(asked.given)?.let { set ->
                signed.stillAs(me) { show(it, known(set)) }
                Answer.Done(set)
            } ?: unread
            is Asked.Refused -> refused(me, asked.why)?.let { Answer.Refused(it) } ?: unread
            is Asked.Unknown -> {
                signed.ended(me)
                Answer.Refused(visitors)
            }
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
        put("access", accessWord(access))
        putJsonArray("people") {
            (access as? PartAccess.Chosen)?.people?.forEach { add(JsonPrimitive(it.value)) }
        }
    }

    private fun switching(part: PartId, person: PersonId, open: Boolean) = buildJsonObject {
        put("ask", "partFor")
        put("part", part.value)
        put("person", person.value)
        put("open", open)
    }

    private fun choosing(part: PartId) = buildJsonObject {
        put("ask", "chosen")
        put("part", part.value)
    }

    private fun settingSubjects(read: List<QuestionSubject>, to: List<SubjectDraft>) = buildJsonObject {
        put("ask", "setSubjects")
        put("read", subjectsSaid(read))
        put("to", draftsSaid(to))
    }

    private fun announcing(text: String, shown: Boolean) = buildJsonObject {
        put("ask", "setAnnouncement")
        put("text", text)
        put("shown", shown)
    }

    private fun telling(read: String) = buildJsonObject {
        put("ask", "tellLine")
        put("read", read)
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

    private companion object {
        /** The function every request here is one of. */
        const val HOUSE = "house"

        val BROWSE = buildJsonObject { put("ask", "browse") }
        val RECORD = buildJsonObject { put("ask", "record") }
        val PARTS = buildJsonObject { put("ask", "parts") }
        val OPEN = buildJsonObject { put("ask", "open") }

        val SETTINGS = buildJsonObject { put("ask", "settings") }

        /** The service's no to sending the line that says the line is not as this phone believed. */
        val LINE_IS_NOT_AS_READ =
            setOf(TellingRefusal.ChangedElsewhere, TellingRefusal.NotShown, TellingRefusal.ToldAlready)

        /** The service's no to a change of a part that says the part is not as this phone believed. */
        val CHANGED_UNDER_THE_PAGE = setOf(
            HouseRefusal.OpenForEveryone.name,
            HouseRefusal.NoSuchPerson.name,
            HouseRefusal.NoSuchPart.name,
        )

        /** Whoever asks with no sign-in: nobody a role could be given to. */
        val NOBODY = PersonId("")
    }
}
