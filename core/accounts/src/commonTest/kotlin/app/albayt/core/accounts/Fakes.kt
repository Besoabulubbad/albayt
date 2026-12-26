package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.nameAsKept
import app.albayt.core.live.nameRefusal
import app.albayt.core.live.pictureRefusal
import app.albayt.core.realtime.Account
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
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
    }
}

/** What the phone keeps, in memory; it can be made too full to write. */
internal class FakeKept(private var account: Account? = null, override var wayIn: Boolean = true) : KeptSession {
    var full = false
    var writes = 0

    override fun account(): Account? = account

    override fun keep(account: Account?): Boolean {
        writes += 1
        if (full) return false
        this.account = account
        return true
    }
}
