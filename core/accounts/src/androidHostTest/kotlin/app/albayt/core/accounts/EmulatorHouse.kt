package app.albayt.core.accounts

import android.content.Context
import app.albayt.core.common.Cause
import app.albayt.core.live.Role
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.valueOrNull
import app.albayt.core.testing.Area
import app.albayt.core.testing.ContractWorld
import app.albayt.core.testing.Who
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.robolectric.RuntimeEnvironment
import java.util.UUID
import kotlin.time.Duration

// The Firebase emulator suite as a house for this module's tests (docs/specs/realtime.md, "The Android side").
//
// NOTHING REAL IS REACHED. The project is the made-up `demo-albayt`, which has no resources at Google; every address
// is this Mac's own (`firebase/emulator.json`); every person is made up, on `example.com`. Firebase's own library
// is pointed at the Authentication emulator before it is used, and the functions are asked at the emulator's
// address. The tests run only when they are asked for by name, inside `firebase/emulator.sh`.

internal const val PROJECT = "demo-albayt"
private const val HOST = "127.0.0.1"
private const val AUTH_PORT = 9109
private const val STORE = "http://$HOST:8180/v1/projects/$PROJECT/databases/(default)/documents"
private const val EMULATOR = "http://$HOST:8180/emulator/v1/projects/$PROJECT/databases/(default)"
private const val AUTH = "http://$HOST:$AUTH_PORT/identitytoolkit.googleapis.com/v1/projects/$PROJECT"
internal const val FUNCTIONS = "http://$HOST:5101/$PROJECT/${HttpFunctions.REGION}"

/** Nothing listens here: a request to it never leaves. */
private const val NOWHERE = "http://$HOST:9/$PROJECT/${HttpFunctions.REGION}"

/** The emulators' own word for "as the administrator". */
private const val ADMIN = "Bearer owner"

internal fun emulatorsAsked(): Boolean = System.getProperty("albayt.accountsEmulator") == "true"

/** A made-up person as Google would name them. */
internal class Person(val firstName: String?, val fullName: String, tag: String = UUID.randomUUID().toString()) {
    val subject = "google-$tag"
    val email = "$tag@example.com"

    /** What the Authentication emulator takes in place of Google's signed word: plain JSON. */
    val googleAnswer: String = buildJsonObject {
        put("sub", subject)
        put("email", email)
        put("email_verified", true)
        put("name", fullName)
        put("picture", "https://example.com/$tag.png")
    }.toString()
}

/** Google's sheet, replaced: it answers as [person], or is closed when there is none. */
internal class MadeUpSheet(var person: Person?) : ProviderSheet {
    var forgotten = 0
    var asked = 0

    override suspend fun ask(): SheetAnswer {
        asked += 1
        return person?.let { SheetAnswer.Chosen(it.googleAnswer, it.firstName) } ?: SheetAnswer.Closed
    }

    override suspend fun forget() {
        forgotten += 1
    }
}

/**
 * The functions, with a service that can be made not to answer, each time by a real exchange: a request to an
 * address nothing listens at, a function the emulator does not have, a request the function itself calls wrong.
 */
internal class Wire(client: HttpClient, private val now: () -> Long) : Functions {
    var failing: Cause? = null
    val connected: suspend () -> Boolean = { failing != Cause.Offline }
    private val there = HttpFunctions(client, FUNCTIONS, connected)
    private val nowhere = HttpFunctions(client, NOWHERE, connected)

    /**
     * Every request carries the house's moment, which the functions read in the emulator alone (`trial.now`), so
     * that a week or a month can pass in a test.
     */
    private fun JsonObject.atTheHousesMoment() =
        JsonObject(this + ("trial" to buildJsonObject { put("now", now()) }))

    override suspend fun ask(function: String, pass: String, asked: JsonObject): Asked = when (failing) {
        null -> there.ask(function, pass, asked.atTheHousesMoment())
        Cause.Offline, Cause.Lost -> nowhere.ask(function, pass, asked)
        Cause.Service -> there.ask("noSuchFunction", pass, asked)
        Cause.Unexpected -> there.ask(function, pass, buildJsonObject { put("ask", "no-such-ask") })
        else -> error("this house cannot fail with $failing")
    }
}

/** One phone: Firebase's own library with a store of its own, the made-up sheet, and what the phone keeps. */
internal class EmulatorPhone(
    private val house: EmulatorHouse,
    val name: String,
    val sheet: MadeUpSheet,
    private val scope: CoroutineScope,
    val early: MutableStateFlow<Boolean> = MutableStateFlow(true),
) {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    val kept = PhoneKeptSession(context, "session-$name")

    /**
     * Firebase's own library for this phone, pointed at the emulator before it is used. It is made once: the
     * library cannot be ended and made again inside one process, so a "start" below is the app's side made anew
     * over the sign-in the library holds. That the library reads its sign-in back from the phone after the process
     * has ended is its own promise ("persists the user's state"), and is seen on a real phone.
     */
    val auth: FirebaseAuth by lazy {
        val options = FirebaseOptions.Builder()
            .setProjectId(PROJECT).setApplicationId("1:1:android:$name").setApiKey("made-up").build()
        val firebase = FirebaseApp.initializeApp(context, options, name)
        FirebaseAuth.getInstance(firebase).apply { useEmulator(HOST, AUTH_PORT) }
    }

    lateinit var accounts: AccountsOnFirebase
        private set

    /** The app starts on this phone: the seam's side is made anew over what the phone and the library kept. */
    fun start(early: Flow<Boolean> = this.early): AccountsOnFirebase {
        accounts = AccountsOnFirebase(
            sheet = sheet,
            signIns = FirebaseSignIns({ auth }, house.wire.connected),
            functions = house.wire,
            kept = kept,
            connected = house.wire.connected,
            early = early,
            scope = scope,
        )
        return accounts
    }
}

/** The emulators as a house: its phones, and what only the administrator can do or see. */
internal class EmulatorHouse(private val scope: CoroutineScope) : ContractWorld {
    private val http = HttpClient(OkHttp)

    /** How far the house's clock is ahead of this Mac's: time passes when a test says so ([pass]). */
    private var ahead = Duration.ZERO

    /** The moment it is in the house. */
    fun now(): Long = System.currentTimeMillis() + ahead.inWholeMilliseconds

    val wire = Wire(http, ::now)
    private val run = UUID.randomUUID().toString().take(RUN)
    private var phones = 0

    /** The session, the account and the requests to recite have something real behind them. */
    override val areas: Set<Area> = setOf(Area.Session, Area.Account, Area.Requests)

    init {
        // A house begins with nothing in its database: what an earlier test left (a request that an owner of this
        // one would be given to answer) is taken away, by the emulator's own way of emptying itself.
        if (emulatorsAsked()) {
            runBlocking {
                val answer = http.delete("$EMULATOR/documents") { header(HttpHeaders.Authorization, ADMIN) }
                check(answer.status.isSuccess()) { "the database was not emptied: ${answer.status}" }
            }
        }
    }

    /**
     * No connection, a connection cut, a service that refuses, a request it calls wrong. The phone's own store
     * failing (the cause "storage") is a fake's to make: `AccountsOnFirebaseTest`.
     */
    override val causes: Set<Cause> = setOf(Cause.Offline, Cause.Lost, Cause.Service, Cause.Unexpected)

    /** A phone nobody is signed in on, whose sheet answers as [person]. The way in is offered on it. */
    fun newPhone(person: Person?): EmulatorPhone {
        phones += 1
        val phone = EmulatorPhone(this, "phone-$run-$phones", MadeUpSheet(person), scope)
        phone.kept.wayIn = true
        phone.start()
        return phone
    }

    override suspend fun phone(who: Who): Realtime {
        val person = Person("ريم", "ريم السعيد")
        val phone = newPhone(person.takeIf { who != Who.Visitor })
        when (who) {
            Who.Visitor, Who.Newcomer -> return phone.accounts
            Who.TopOwner -> owners(top = person.email)
            Who.Owner -> owners(others = listOf(person.email))
            Who.Member, Who.OtherMember, Who.ThirdMember, Who.SeniorModerator, Who.Moderator, Who.Reciter -> Unit
        }
        val account = checkNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull()) {
            "$who was not signed in"
        }
        // A role below an owner's is given through the owner's page, which this module does not have yet: the
        // administrator writes it in the account's record, where a role's truth is, and the phone asks again.
        val role = when (who) {
            Who.SeniorModerator -> Role.SeniorModerator
            Who.Moderator -> Role.Moderator
            Who.Reciter -> Role.Reciter
            else -> null
        }
        if (role != null) {
            role(account.id.value, role)
            phone.accounts.refresh()
            check(phone.accounts.account.state.value.account?.role == role) { "$who was not given the role" }
        }
        return phone.accounts
    }

    /** Time passes in the house, and the day's sweep runs at the moment it has come to. */
    override suspend fun pass(time: Duration) {
        ahead += time
        val asked = buildJsonObject {
            putJsonObject("data") {
                put("ask", "sweep")
                put("now", now())
            }
        }
        val answer = http.post("$FUNCTIONS/trialClock") {
            contentType(ContentType.Application.Json)
            setBody(asked.toString())
        }
        check(answer.status.isSuccess()) { "the sweep did not run: ${answer.status}" }
    }

    /** The app comes back to the front on [phone]: the service is asked again, as `FrontActivity` has it asked. */
    override suspend fun comesBack(phone: Realtime) {
        (phone as AccountsOnFirebase).refresh()
    }

    /** The role of the account [id], written in its record as the administrator. */
    suspend fun role(id: String, role: Role) {
        val fields = buildJsonObject {
            putJsonObject("fields") { putJsonObject("role") { put("stringValue", role.name) } }
        }
        val answer = http.patch("$STORE/accounts/$id?updateMask.fieldPaths=role") {
            header(HttpHeaders.Authorization, ADMIN)
            contentType(ContentType.Application.Json)
            setBody(fields.toString())
        }
        check(answer.status.isSuccess()) { "the role was not written: ${answer.status}" }
    }

    override suspend fun failWith(cause: Cause?) {
        wire.failing = cause
    }

    // As the administrator: what sets a scene, and what is looked at from outside.

    /** The owners' list, as the owner writes it in the console: `private/owners` (ADR 0054). */
    suspend fun owners(top: String = "nobody-$run@example.com", others: List<String> = emptyList()) {
        val fields = buildJsonObject {
            putJsonObject("fields") {
                putJsonObject("top") { put("stringValue", top) }
                putJsonObject("others") {
                    putJsonObject("arrayValue") {
                        putJsonArray("values") { others.forEach { add(buildJsonObject { put("stringValue", it) }) } }
                    }
                }
            }
        }
        val answer = http.patch("$STORE/private/owners") {
            header(HttpHeaders.Authorization, ADMIN)
            contentType(ContentType.Application.Json)
            setBody(fields.toString())
        }
        check(answer.status.isSuccess()) { "the owners' list was not written: ${answer.status}" }
    }

    /** A document's fields as the database holds them, or null when it is not there. */
    suspend fun document(path: String): JsonObject? {
        val answer = http.get("$STORE/$path") { header(HttpHeaders.Authorization, ADMIN) }
        if (!answer.status.isSuccess()) return null
        return Json.parseToJsonElement(answer.bodyAsText()).jsonObject["fields"]?.jsonObject
    }

    /** The sign-in as Authentication holds it, or null when it has none by that id. */
    suspend fun signIn(id: String): JsonObject? {
        val answer = http.post("$AUTH/accounts:lookup") {
            header(HttpHeaders.Authorization, ADMIN)
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { putJsonArray("localId") { add(JsonPrimitive(id)) } }.toString())
        }
        check(answer.status.isSuccess()) { "the sign-in was not read: ${answer.status}" }
        return Json.parseToJsonElement(answer.bodyAsText()).jsonObject["users"]?.jsonArray?.firstOrNull()?.jsonObject
    }

    /** Authentication's own record of a person is deleted, as the console's holder can; the account's stays. */
    suspend fun deleteSignIn(id: String) {
        val answer = http.post("$AUTH/accounts:delete") {
            header(HttpHeaders.Authorization, ADMIN)
            contentType(ContentType.Application.Json)
            setBody(buildJsonObject { put("localId", id) }.toString())
        }
        check(answer.status.isSuccess()) { "the sign-in was not deleted: ${answer.status}" }
    }

    private companion object {
        const val RUN = 8
    }
}
