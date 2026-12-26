package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Holder
import app.albayt.core.live.Moment
import app.albayt.core.live.PersonId
import app.albayt.core.live.ReciterRequest
import app.albayt.core.live.RequestAsk
import app.albayt.core.live.RequestOutcome
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.live.decideRequest
import app.albayt.core.live.nameAsKept
import app.albayt.core.live.nameRefusal
import app.albayt.core.live.pictureRefusal
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.RequestForm
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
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
 * A service in memory that answers as the real one does (`firebase/functions/src/accounts/account.ts`), with the
 * sign-ins beside it: enough of both to hold this module's own rules. What the real ones do is the emulator's to
 * show (`EmulatorContractTest`, `EmulatorFlowTest`).
 */
internal class FakeService : SignIns, Functions {
    class Record(var name: String?, var picture: Int?, val number: String, var role: String, val since: Int)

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
        // The requests to recite are asked of another function, and are listed apart ([houseAsks]).
        if (function == "house") return house(pass, asked)
        asks += "$function.$ask"
        failing?.let { return it }
        if (pass.substringAfter('#').toInt() < freshFrom) return Asked.Unknown(noAccount = false)
        val id = pass.substringBefore('#')
        if (ask == "enter") {
            if (id !in signIns) return Asked.Unknown(noAccount = true)
            val record = records.getOrPut(id) { Record(null, null, (numbers++).toString(), "Member", SINCE) }
            return done(record, renew = record.role != (claim ?: "Member"))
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
            "delete" -> {
                if (record.role == "Owner" || record.role == "TopOwner") return Asked.Refused("AnOwnerStays")
                records -= id
                signIns -= id
                Asked.Done(buildJsonObject { })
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

    /** What reached `house`, each as its ask, its step and whatever else it carried. */
    val houseAsks = ArrayList<JsonObject>()
    var houseFailing: Asked? = null

    /** The service's clock. */
    var now = 1_000_000L

    /** How many answers of `house` are lost on the way, after the service did what was asked. */
    var answersLost = 0

    @Suppress("CyclomaticComplexMethod", "ReturnCount") // the function's own steps, one line each
    private fun house(pass: String, asked: JsonObject): Asked {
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
        outcome.role?.let { records.getValue(whose).role = it.to.name }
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

    private fun done(record: Record, renew: Boolean = false) = Asked.Done(
        buildJsonObject {
            putJsonObject("account") {
                put("name", record.name)
                put("picture", record.picture)
                put("number", record.number)
                put("role", record.role)
                put("since", record.since)
            }
            put("renew", renew)
        },
    )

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

    override fun account(): Account? = account

    override fun keep(account: Account?): Boolean {
        writes += 1
        if (full) return false
        this.account = account
        return true
    }
}
