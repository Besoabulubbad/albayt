package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Announcement
import app.albayt.core.live.Holder
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartAsk
import app.albayt.core.live.PartChange
import app.albayt.core.live.PartId
import app.albayt.core.live.PartOutcome
import app.albayt.core.live.PersonId
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.RoleOutcome
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectId
import app.albayt.core.live.ToldLine
import app.albayt.core.live.announcementAsKept
import app.albayt.core.live.announcementRefusal
import app.albayt.core.live.changePart
import app.albayt.core.live.changeRole
import app.albayt.core.live.decideRequest
import app.albayt.core.live.houseRefusal
import app.albayt.core.live.nameAsKept
import app.albayt.core.live.nameRefusal
import app.albayt.core.live.pictureRefusal
import app.albayt.core.live.seesEmails
import app.albayt.core.live.seesFullNames
import app.albayt.core.live.subjectsMade
import app.albayt.core.live.subjectsRefusal
import app.albayt.core.live.tellingRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Face
import app.albayt.core.realtime.PartLine
import app.albayt.core.realtime.RequestForm
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** Google's sheet, as a test says it answers. */
internal class FakeSheet(var answer: SheetAnswer = SheetAnswer.Chosen("word-of-reem", "ريم")) : ProviderSheet {
    var asked = 0
    var forgotten = 0

    /** Run while the sheet is in front. */
    var whileOpen: suspend () -> Unit = {}

    override suspend fun ask(): SheetAnswer {
        asked += 1
        whileOpen()
        return answer
    }

    override suspend fun forget() {
        forgotten += 1
    }
}

/**
 * The sign-in one phone keeps, where several phones ask one [service]: each has its own person, and its own role in
 * the pass it holds. A test with one phone uses the service's own ([FakeService.kept]).
 */
internal class PhoneSignIns(private val service: FakeService) : SignIns {
    override var kept: String? = null
        private set
    private var renewals = 0
    private var claim: String? = null

    override suspend fun enter(idToken: String): Entered {
        val id = "id-of-$idToken"
        service.signIns += id
        kept = id
        return Entered.As(id)
    }

    override suspend fun pass(renew: Boolean): Pass {
        val id = kept
        if (id == null || (renew && id !in service.signIns)) return Pass.Ended
        if (renew) {
            renewals += 1
            claim = service.records[id]?.role
        }
        return Pass.Held("$id#$renewals", claim)
    }

    override fun leave() {
        kept = null
    }
}

/**
 * A service in memory that answers as the real one does (`firebase/functions/src/accounts/account.ts` and
 * `owners.ts`), with the sign-ins beside it: enough of them to hold this module's own rules. Who may ask what of
 * the house, and who may give which role, it asks of the shared rules, as the functions do. What the real ones do
 * is the emulator's to show (`EmulatorContractTest`, `EmulatorFlowTest`, `EmulatorHouseTest`).
 */
@Suppress("TooManyFunctions") // the two functions' asks, one each
internal class FakeService : SignIns, Functions {
    class Record(
        var name: String?,
        var picture: Int?,
        val number: String,
        var role: String,
        val since: Int,
        var fullName: String? = null,
        var email: String? = null,
    )

    /** A line of the record as the service keeps it; [by] and [of] are ids, or the service's two marks. */
    class Line(val by: String, val of: String, val from: String, val to: String, val at: Long)

    /** The record of changes, oldest first, and the service's clock. */
    val lines = ArrayList<Line>()
    var now = 1_798_000_000_000L

    /** The parts as an owner set them: null until one first did, and the function then says how they are at first. */
    var parts: MutableMap<String, Pair<String, List<String>>>? = null

    /** What the house's answers are made to hold or lack, for an answer that is not what it must be. */
    var spoil: (JsonObject) -> JsonObject = { it }

    /** The accounts, by the sign-in's id. */
    val records = HashMap<String, Record>()

    /** The sign-ins the service still has. */
    val signIns = HashSet<String>()
    private var numbers = FIRST_NUMBER

    /** The sign-in the library keeps on this phone, and how often it was asked for it. */
    var keptId: String? = null
    var keptReads = 0
    override val kept: String?
        get() {
            keptReads += 1
            return keptId
        }
    var entering: Entered? = null
    var passFails: Cause? = null
    var failing: Asked? = null
    var claim: String? = null

    /** The passes that were handed out, and the requests that reached the functions. */
    val passes = ArrayList<Boolean>()
    val asks = ArrayList<String>()

    /** What was asked of the functions, as it left the phone. */
    val asked = ArrayList<JsonObject>()

    /** The phones the service would tell, by their address: whose account each is under. */
    val phones = LinkedHashMap<String, String>()
    var left = 0

    /** The functions take no pass older than this many renewals, though its person is known. */
    var freshFrom = 0
    private var renewals = 0

    override suspend fun enter(idToken: String): Entered {
        entering?.let { return it }
        val id = "id-of-$idToken"
        signIns += id
        keptId = id
        return Entered.As(id)
    }

    override suspend fun pass(renew: Boolean): Pass {
        passes += renew
        val failed = passFails
        val id = keptId
        return when {
            failed != null -> Pass.Failed(failed)
            id == null || (renew && id !in signIns) -> Pass.Ended
            else -> {
                if (renew) {
                    renewals += 1
                    claim = records[id]?.role
                }
                Pass.Held("$id#$renewals", claim)
            }
        }
    }

    override fun leave() {
        left += 1
        keptId = null
    }

    @Suppress("CyclomaticComplexMethod", "ReturnCount") // the function's own asks, one line each
    override suspend fun ask(function: String, pass: String, asked: JsonObject): Asked {
        val ask = (asked["ask"] as JsonPrimitive).content
        // The requests to recite are listed apart ([houseAsks]), so that what the owner's page asks stays its own.
        if (function == "house" && (ask == "request" || ask == "requests")) return aRequest(pass, asked)
        // The lives' schedule is listed apart too ([lives]), for the same reason.
        if (function == "house" && ask in FakeLives.ASKS) return aLive(pass, asked)
        asks += "$function.$ask"
        this.asked += asked
        failing?.let { return it }
        if (pass.substringAfter('#').toInt() < freshFrom) return Asked.Unknown(noAccount = false)
        val id = pass.substringBefore('#')
        if (function == "house") return house(id, ask, asked)
        if (ask == "enter") {
            if (id !in signIns) return Asked.Unknown(noAccount = true)
            val record = records.getOrPut(id) { Record(null, null, (numbers++).toString(), "Member", SINCE) }
            return done(record, renew = record.role != (claim ?: "Member"), blocked = lives.blocked[id].orEmpty())
        }
        val record = records[id] ?: return Asked.Unknown(noAccount = true)
        return when (ask) {
            "name" -> {
                val name = (asked["name"] as JsonPrimitive).content
                nameRefusal(name)?.let { return Asked.Refused(it.name) }
                done(record.apply { this.name = nameAsKept(name) })
            }
            "picture" -> {
                val picture = (asked["picture"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.intOrNull
                pictureRefusal(picture)?.let { return Asked.Refused(it.name) }
                done(record.apply { this.picture = picture })
            }
            "unblock" -> {
                val person = (asked["person"] as JsonPrimitive).content
                val list = lives.blocked[id].orEmpty()
                if (person !in list) return Asked.Refused("AlreadySo")
                lives.blocked[id] = list - person
                Asked.Done(buildJsonObject { })
            }
            "delete" -> {
                if (record.role == "Owner" || record.role == "TopOwner") return Asked.Refused("AnOwnerStays")
                records -= id
                signIns -= id
                // "Its device addresses" go with the account.
                phones.values.removeAll { it == id }
                Asked.Done(buildJsonObject { })
            }
            // An address is one account's at a time: given by another person, it is theirs from then on.
            "phone" -> Asked.Done(buildJsonObject { }).also { phones[(asked["address"] as JsonPrimitive).content] = id }
            "leave" -> Asked.Done(buildJsonObject { }).also {
                val address = (asked["address"] as JsonPrimitive).content
                if (phones[address] == id) phones -= address
            }
            else -> Asked.Failed(Cause.Unexpected)
        }
    }

    // ---- `house`: the requests to recite, answered by the shared rules as the function answers them.

    /** A request as the service keeps it: where it stands, its words, and its conversation by its lines' names. */
    class KeptRequest(var state: ReciterRequest, var form: JsonObject?, var sentence: String? = null) {
        val said = LinkedHashMap<String, JsonObject>()
    }

    val requests = HashMap<String, KeptRequest>()

    /** The lives' schedule, as `house` answers it. */
    val lives = FakeLives()

    /** What happens between a live's answer being made and its phone having it: a slow way back, or nothing. */
    var onTheWay: suspend (JsonObject) -> Unit = {}

    private suspend fun aLive(pass: String, asked: JsonObject): Asked {
        if (pass.substringAfter('#').toInt() < freshFrom) return Asked.Unknown(noAccount = false)
        val by = pass.substringBefore('#')
        val asker = records[by] ?: return Asked.Unknown(noAccount = true)
        val answer = lives.ask(Holder(PersonId(by), Role.valueOf(asker.role)), asked, now) { id ->
            records[id]?.let { it.name to it.picture } ?: (null to null)
        }
        onTheWay(asked)
        return answer
    }

    /** What reached `house`, each as its ask, its step and whatever else it carried. */
    val houseAsks = ArrayList<JsonObject>()
    var houseFailing: Asked? = null

    /** How many answers of `house` are lost on the way, after the service did what was asked. */
    var answersLost = 0

    @Suppress("CyclomaticComplexMethod", "ReturnCount") // the function's own steps, one line each
    private fun aRequest(pass: String, asked: JsonObject): Asked {
        houseAsks += asked
        houseFailing?.let { return it }
        if (pass.substringAfter('#').toInt() < freshFrom) return Asked.Unknown(noAccount = false)
        val by = pass.substringBefore('#')
        val asker = records[by] ?: return Asked.Unknown(noAccount = true)
        val me = Holder(PersonId(by), Role.valueOf(asker.role))
        if ((asked["ask"] as JsonPrimitive).content == "requests") {
            val answers = me.role.givesTheRecitersRole
            return Asked.Done(
                buildJsonObject {
                    put("mine", requests[by]?.let { page(by, it) } ?: JsonNull)
                    if (answers) {
                        putJsonArray("toAnswer") {
                            requests.filter { it.key != by && it.value.state.state != RequestState.BeingWritten }
                                .entries.sortedByDescending { it.value.state.since }
                                .forEach { add(page(it.key, it.value)) }
                        }
                    } else {
                        put("toAnswer", JsonNull)
                    }
                },
            )
        }
        val step = (asked["step"] as JsonPrimitive).content
        val whose = (asked["person"] as? JsonPrimitive)?.content ?: by
        val person = Holder(PersonId(whose), Role.valueOf(records[whose]?.role ?: "Member"))
        val kept = requests[whose]
        val ask = REQUEST_ASKS.getValue(step)
        val outcome = decideRequest(kept?.state, person, me, ask, Moment(now))
        if (outcome is RequestOutcome.Refused) return Asked.Refused(outcome.why.name)
        outcome as RequestOutcome.Done
        val line = (asked["id"] as? JsonPrimitive)?.content
        // A line already written under the same name is one line: nothing is written a second time.
        if (line == null || kept?.said?.containsKey(line) != true) keep(whose, by == whose, ask, outcome, asked)
        if (answersLost > 0) {
            answersLost -= 1
            return Asked.Failed(Cause.Lost)
        }
        return Asked.Done(
            buildJsonObject {
                put("state", outcome.request.state.name)
                put("page", requests[whose]?.let { page(whose, it) } ?: JsonNull)
            },
        )
    }

    /** What the function writes once the rules granted a step. */
    private fun keep(whose: String, own: Boolean, ask: RequestAsk, outcome: RequestOutcome.Done, asked: JsonObject) {
        val next = when (ask) {
            RequestAsk.Start -> KeptRequest(outcome.request, asked["form"] as? JsonObject)
            else -> requests.getValue(whose).also { it.state = outcome.request }
        }
        if (ask == RequestAsk.Send) (asked["form"] as? JsonObject)?.let { next.form = it }
        if (ask == RequestAsk.Decline) next.sentence = (asked["text"] as? JsonPrimitive)?.content
        if (ask == RequestAsk.Write) {
            val line = (asked["id"] as? JsonPrimitive)?.content ?: "line-${next.said.size}"
            next.said[line] = buildJsonObject {
                put("side", if (own) "person" else "answer")
                put("text", (asked["text"] as JsonPrimitive).content)
                put("at", now)
            }
        }
        // "Accepting gives the role through the same function that gives any role, so it is written in the record."
        outcome.role?.let {
            records.getValue(whose).role = it.to.name
            lines += Line(it.by.value, it.of.value, it.from.name, it.to.name, now)
        }
        if (outcome.request.state == RequestState.TakenBack) requests -= whose else requests[whose] = next
    }

    private fun page(whose: String, kept: KeptRequest) = buildJsonObject {
        val person = records.getValue(whose)
        put("person", whose)
        put("name", person.name)
        put("picture", person.picture)
        put("memberSince", person.since)
        put("state", kept.state.state.name)
        put("since", kept.state.since.ms)
        put("roomOpen", kept.state.roomOpen)
        put("form", kept.form ?: buildJsonObject { })
        putJsonArray("said") { kept.said.values.forEach { add(it) } }
        put("sentence", kept.sentence)
    }

    private fun done(record: Record, renew: Boolean = false, blocked: Set<String> = emptySet()) = Asked.Done(
        buildJsonObject {
            putJsonObject("account") {
                put("name", record.name)
                put("picture", record.picture)
                put("number", record.number)
                put("role", record.role)
                put("since", record.since)
            }
            put("renew", renew)
            putJsonArray("blocked") {
                blocked.forEach { person ->
                    add(
                        buildJsonObject {
                            put("id", person)
                            put("name", records[person]?.name)
                            put("picture", records[person]?.picture)
                        },
                    )
                }
            }
        },
    )

    // The function `house`.

    private fun JsonObject.text(field: String): String = (getValue(field) as JsonPrimitive).content

    @Suppress("CyclomaticComplexMethod") // the function's own asks, one line each
    private fun house(id: String, ask: String, asked: JsonObject): Asked {
        val me = records[id] ?: return Asked.Unknown(noAccount = true)
        val role = Role.valueOf(me.role)
        fun refusal(what: HouseAsk) = houseRefusal(role, what)?.let { Asked.Refused(it.name) }
        return when (ask) {
            "browse" -> refusal(HouseAsk.Browse) ?: people(id, records.keys)
            "find" -> refusal(HouseAsk.Find) ?: people(id, found(asked.text("how"), asked.text("text")))
            "give" -> give(id, asked.text("of"), Role.valueOf(asked.text("to")))
            "record" -> refusal(HouseAsk.ReadRecord) ?: done {
                put("lines", JsonArray(lines.reversed().map(::line)))
                if (saysPartLines) put("parts", partLinesSaid(partLines.reversed().map(::faced)))
            }
            "parts" -> refusal(HouseAsk.ReadParts) ?: theParts()
            "setPart" -> part(id, asked.text("part"), PartAsk.To(accessAsked(asked)))
            "partFor" -> part(
                id,
                asked.text("part"),
                PartAsk.ForOne(PersonId(asked.text("person")), asked.text("open").toBooleanStrict()),
            )
            "chosen" -> refusal(HouseAsk.ReadParts) ?: chosen(id, asked.text("part"))
            "settings" -> refusal(HouseAsk.ReadSubjects) ?: done {
                put("subjects", subjectsSaid(subjects))
                put("announcement", announcementSaid(announcement))
            }
            "setSubjects" -> setSubjects(role, asked)
            "setAnnouncement" -> setAnnouncement(role, asked)
            "tellLine" -> tellLine(role, asked.text("read"))
            // Anyone signed in asks what is open for themselves: for everyone, or for them by name.
            "open" -> openFor(id)
            else -> Asked.Failed(Cause.Unexpected)
        }
    }

    /** The record's lines about a part, oldest first; [saysPartLines] is false for a service from before them. */
    val partLines = ArrayList<PartChange>()
    var saysPartLines = true

    /** The question subjects and the announcement line, as the function has them at first. */
    var subjects = listOf(
        QuestionSubject(SubjectId("words"), "شرح كلمات", "معنى كلمة في الآية"),
        QuestionSubject(SubjectId("related"), "آيات متصلة", "آيات أخرى في معناها"),
        QuestionSubject(SubjectId("recitation"), "التلاوة", "نطق أو وقف"),
    )
    var announcement = Announcement("", shown = false)
    private var subjectsMade = 0

    private fun faced(change: PartChange): PartLine {
        fun face(id: PersonId) = records[id.value]?.let { Face(id, it.name, it.picture) }
        return PartLine(change, face(change.by), change.of?.let(::face))
    }

    private fun theParts() = done {
        putJsonObject("parts") {
            for ((part, state) in parts ?: AT_FIRST) {
                putJsonObject(part) {
                    put("access", state.first)
                    putJsonArray("people") { state.second.forEach { add(JsonPrimitive(it)) } }
                }
            }
        }
    }

    private fun openFor(id: String) = done {
        val mine = (parts ?: AT_FIRST).filterValues { (access, people) ->
            access == "Everyone" || (access == "Chosen" && id in people)
        }
        putJsonArray("open") { mine.keys.forEach { add(JsonPrimitive(it)) } }
        if (saysTheLine) put("line", announcement.line)
        toldLine?.takeIf { it.text == announcement.line }?.let { put("told", it.at.ms) }
    }

    /** The line as it was last sent to the phones, and the hour the next is sent at. */
    var toldLine: ToldLine? = null
    var tellsAt = Moment(1_798_000_000_000)

    private fun tellLine(role: Role, read: String): Asked {
        tellingRefusal(role, announcement, read, toldLine, tellsAt)?.let { return Asked.Refused(it.name) }
        toldLine = ToldLine(announcement.text, tellsAt)
        announcement = announcement.copy(told = true, lastSent = tellsAt)
        return done { put("announcement", announcementSaid(announcement)) }
    }

    /** False for a service from before the announcement line: its `open` says nothing of one. */
    var saysTheLine = true

    private fun accessAsked(asked: JsonObject): PartAccess = when (asked.text("access")) {
        "Closed" -> PartAccess.Closed
        "Everyone" -> PartAccess.Everyone
        else -> PartAccess.Chosen(
            (asked["people"] as JsonArray).map { PersonId((it as JsonPrimitive).content) }.toSet(),
        )
    }

    private fun kept(state: Pair<String, List<String>>): PartAccess = when (state.first) {
        "Closed" -> PartAccess.Closed
        "Everyone" -> PartAccess.Everyone
        else -> PartAccess.Chosen(state.second.map(::PersonId).toSet())
    }

    /** A part is changed as the rules decide, as the function changes it. */
    private fun part(by: String, part: String, ask: PartAsk): Asked {
        val all = parts ?: AT_FIRST.toMutableMap()
        val me = Holder(PersonId(by), Role.valueOf(records.getValue(by).role))
        val outcome = changePart(me, PartId(part), all[part]?.let(::kept), ask, Moment(now)) { it.value in records }
        return when (outcome) {
            is PartOutcome.Refused -> Asked.Refused(outcome.why.name)
            PartOutcome.AsItWas -> done { }
            is PartOutcome.Changed -> {
                val people = (outcome.access as? PartAccess.Chosen)?.people.orEmpty().map { it.value }
                all[part] = accessWord(outcome.access) to people
                parts = all
                partLines += outcome.change
                now += A_MINUTE
                done { }
            }
        }
    }

    private fun chosen(by: String, part: String): Asked {
        val state = (parts ?: AT_FIRST)[part] ?: return Asked.Refused("NoSuchPart")
        return people(by, state.second.takeIf { state.first == "Chosen" }.orEmpty().filter { it in records })
    }

    private fun setSubjects(role: Role, asked: JsonObject): Asked {
        val read = subjectsOf(asked["read"] as JsonArray) ?: return Asked.Failed(Cause.Unexpected)
        val to = (asked["to"] as JsonArray).map {
            val one = it as JsonObject
            SubjectDraft(one.word("id")?.let(::SubjectId), one.text("name"), one.text("about"))
        }
        subjectsRefusal(role, subjects, read, to)?.let { return Asked.Refused(it.name) }
        subjects = subjectsMade(to) { SubjectId("made-${++subjectsMade}") }
        return done { put("subjects", subjectsSaid(subjects)) }
    }

    private fun setAnnouncement(role: Role, asked: JsonObject): Asked {
        val text = asked.text("text")
        val shown = asked.text("shown").toBooleanStrict()
        announcementRefusal(role, text, shown)?.let { return Asked.Refused(it.name) }
        val words = announcementAsKept(text)
        announcement = Announcement(words, shown, told = toldLine?.text == words, lastSent = toldLine?.at)
        return done { put("announcement", announcementSaid(announcement)) }
    }

    private fun done(given: JsonObjectBuilder.() -> Unit) = Asked.Done(spoil(buildJsonObject(given)))

    /** One thing at a time, each whole, as the function finds. */
    private fun found(how: String, text: String): Collection<String> = records.filterValues {
        when (how) {
            "number" -> it.number == text
            "email" -> it.email == text
            "name" -> it.name == nameAsKept(text)
            "fullName" -> it.fullName?.lowercase() == nameAsKept(text).lowercase()
            else -> error("no such way to find: $how")
        }
    }.keys

    /** Each person as [by]'s role may see them: the function leaves out what the rules do not give. */
    private fun people(by: String, ids: Collection<String>): Asked {
        val asker = Holder(PersonId(by), Role.valueOf(records.getValue(by).role))
        return done {
            putJsonArray("people") {
                for (id in ids) {
                    val kept = records.getValue(id)
                    val of = Holder(PersonId(id), Role.valueOf(kept.role))
                    add(
                        buildJsonObject {
                            put("id", id)
                            put("name", kept.name)
                            put("picture", kept.picture)
                            put("number", kept.number)
                            put("role", kept.role)
                            put("since", kept.since)
                            if (asker.role.seesFullNames) put("fullName", kept.fullName)
                            if (asker.role.seesEmails) put("email", kept.email)
                            putJsonArray("canBe") {
                                Role.entries.filter { changeRole(asker, of, it, Moment(now)) is RoleOutcome.Given }
                                    .forEach { add(JsonPrimitive(it.name)) }
                            }
                        },
                    )
                }
            }
        }
    }

    private fun give(by: String, of: String, to: Role): Asked {
        val asker = Holder(PersonId(by), Role.valueOf(records.getValue(by).role))
        val person = Holder(PersonId(of), records[of]?.let { Role.valueOf(it.role) } ?: Role.Visitor)
        return when (val outcome = changeRole(asker, person, to, Moment(now))) {
            is RoleOutcome.Refused -> Asked.Refused(outcome.why.name)
            is RoleOutcome.Given -> {
                records.getValue(of).role = to.name
                val line = Line(by, of, outcome.change.from.name, to.name, now)
                lines += line
                now += A_MINUTE
                done {
                    put("line", line(line))
                    put("quiet", outcome.quiet)
                }
            }
        }
    }

    private fun line(line: Line) = buildJsonObject {
        put("by", line.by)
        put("of", line.of)
        put("from", line.from)
        put("to", line.to)
        put("at", line.at)
        put("quiet", line.to == "Member")
        put("byName", records[line.by]?.name)
        put("ofName", records[line.of]?.name)
        put("byPicture", records[line.by]?.picture)
        put("ofPicture", records[line.of]?.picture)
    }

    companion object {
        const val FIRST_NUMBER = 48_217_730
        const val SINCE = 20_813

        /** The steps of a request, by the words the function takes (`rules.REQUEST_ASKS`). */
        val REQUEST_ASKS: Map<String, RequestAsk> = mapOf(
            "Start" to RequestAsk.Start,
            "Send" to RequestAsk.Send,
            "Write" to RequestAsk.Write,
            "OpenRoom" to RequestAsk.OpenRoom,
            "CloseRoom" to RequestAsk.CloseRoom,
            "EnterRoom" to RequestAsk.EnterRoom,
            "Accept" to RequestAsk.Accept,
            "Decline" to RequestAsk.Decline,
            "TakeBack" to RequestAsk.TakeBack,
        )

        const val A_MINUTE = 60_000L

        /** The parts as the function has them until an owner says otherwise. */
        val AT_FIRST = mapOf(
            "study" to ("Everyone" to emptyList<String>()),
            "diyaa" to ("Closed" to emptyList()),
            "furqan" to ("Closed" to emptyList()),
        )
    }
}

/** What the phone keeps, in memory; it can be made too full to write. */
internal class FakeKept(private var account: Account? = null, override var wayIn: Boolean = true) : KeptSession {
    var full = false
    var writes = 0

    /** What is being written on this phone, and by whom. */
    var draft: Pair<String, RequestForm>? = null

    override fun draft(person: String): RequestForm? = draft?.takeIf { it.first == person }?.second

    override fun keepDraft(person: String, form: RequestForm?): Boolean {
        if (form == null && draft?.first != person) return true
        if (full) return false
        draft = form?.let { person to it }
        return true
    }

    /** How often the record was written, apart from the account's own writes. */
    var recordWrites = 0
    override var record: String? = null
        set(value) {
            recordWrites += 1
            if (!full) field = value
        }

    /** What was last said of the house, kept for whoever is signed in. */
    override var house: String? = null
        set(value) {
            if (!full) field = value
        }

    override fun account(): Account? = account

    override fun keep(account: Account?): Boolean {
        writes += 1
        if (full) return false
        this.account = account
        if (account == null) {
            record = null
            house = null
            given = null
        }
        return true
    }

    override var noticesOff = false
    override var address: String? = null
    override var given: GivenAddress? = null
    override var lineShown = 0L
}

/** The messaging service, as a test says it answers, and how often it was asked. */
internal class FakeAddress(var answer: Reached = Reached.At("fid-of-this-phone")) : PhoneAddress {
    var asked = 0

    override suspend fun now(): Reached {
        asked += 1
        return answer
    }
}

/** The phone's notifications: what is showing in each place, and everything that was ever shown. */
internal class FakeBoard(var allowed: Boolean = true) : NoticeBoard {
    val showing = LinkedHashMap<NoticePlace, Notice>()
    val shown = ArrayList<Notice>()

    override fun allowed(): Boolean = allowed

    override fun show(notice: Notice) {
        shown += notice
        showing[notice.place] = notice
    }

    override fun clear(place: NoticePlace) {
        showing.remove(place)
    }
}
