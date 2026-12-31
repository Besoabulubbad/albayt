package app.albayt.core.accounts

import android.content.Context
import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.Ask
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LiveId
import app.albayt.core.live.Moment
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Refusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectDraft
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.House
import app.albayt.core.realtime.Lives
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.Realtime
import app.albayt.core.realtime.RecitingRequests
import app.albayt.core.realtime.Schedule
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.VoiceState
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
import java.util.concurrent.CopyOnWriteArrayList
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

    /** Every request that reached the functions, as it left the phone: the function, and what was asked of it. */
    val asked = CopyOnWriteArrayList<Pair<String, JsonObject>>()

    /**
     * Every request carries the house's moment, which the functions read in the emulator alone (`trial.now`), so
     * that a week or a month can pass in a test.
     */
    private fun JsonObject.atTheHousesMoment() =
        JsonObject(this + ("trial" to buildJsonObject { put("now", now()) }))

    override suspend fun ask(function: String, pass: String, asked: JsonObject): Asked = when (failing) {
        null -> there.ask(function, pass, asked.atTheHousesMoment()).also { this.asked += function to asked }
        Cause.Offline, Cause.Lost -> nowhere.ask(function, pass, asked)
        Cause.Service -> there.ask("noSuchFunction", pass, asked)
        Cause.Unexpected -> there.ask(function, pass, buildJsonObject { put("ask", "no-such-ask") })
        else -> error("this house cannot fail with $failing")
    }
}

/** The subject of the lives' schedule at the messaging service, made up: whether this phone listens to it now. */
internal class MadeUpSubject : LivesSubject {
    @Volatile
    var listens = false
        private set

    override fun listen() {
        listens = true
    }

    override fun stop() {
        listens = false
    }
}

/** One phone: Firebase's own library with a store of its own, the made-up sheet, and what the phone keeps. */
@Suppress("LongParameterList") // what a phone of the house is given, most of it by one test alone
internal class EmulatorPhone(
    private val house: EmulatorHouse,
    val name: String,
    val sheet: MadeUpSheet,
    private val scope: CoroutineScope,
    val early: MutableStateFlow<Boolean> = MutableStateFlow(true),
    /**
     * Whether this phone can be told of its person's account (docs/specs/realtime.md, "A phone is told"). Cloud
     * Messaging has no emulator and its library does not run here, so what stands in for the phone's side of it is
     * made up: an [address] of the shape an install's id has, and a board that keeps what would be shown. Everything
     * between them is the real thing: when the address is given and taken back, and what the functions keep of it.
     * Such a phone hears that the lives' schedule moved as well, while it listens ([EmulatorHouse.hear]).
     */
    private val told: Boolean = false,
    val address: String = "fid-$name",
    /** The room of the voice server this phone is in, as its own library would say it. In none, by itself. */
    private val sound: StateFlow<VoiceState> = MutableStateFlow(VoiceState.Left),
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

    /** The phone's notifications, as they would be shown. */
    val board = FakeBoard()

    /** Whether it listens for the word that the schedule moved. The app is in front on it. */
    val subject = MadeUpSubject()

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
            telling = if (told) Telling(FakeAddress(Reached.At(address)), board, house::now) else null,
            sound = sound,
            hearing = if (told) Hearing(subject) { true } else null,
        )
        return accounts
    }
}

/** The emulators as a house: its phones, and what only the administrator can do or see. */
internal class EmulatorHouse(parent: CoroutineScope) : ContractWorld {
    /** The house's own work, which ends with the next house: a phone in a live asks for as long as it is there. */
    private val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))
    private val http = HttpClient(OkHttp)

    /** How far the house's clock is ahead of this Mac's: time passes when a test says so ([pass]). */
    private var ahead = Duration.ZERO

    /** The moment it is in the house. */
    fun now(): Long = System.currentTimeMillis() + ahead.inWholeMilliseconds

    val wire = Wire(http, ::now)
    private val run = UUID.randomUUID().toString().take(RUN)
    private var phones = 0

    /** Every area has something real behind it. */
    override val areas: Set<Area> = Area.entries.toSet()

    /** The program beside the voice server, standing in for itself, and the rooms it makes. */
    val mac = MadeUpMac(http, scope)

    init {
        before?.invoke()
        before = {
            scope.cancel()
            http.close()
        }
        // A house begins with nothing in its database: what an earlier test left (a request that an owner of this
        // one would be given to answer) is taken away, by the emulator's own way of emptying itself.
        if (emulatorsAsked()) {
            runBlocking {
                val answer = http.delete("$EMULATOR/documents") { header(HttpHeaders.Authorization, ADMIN) }
                check(answer.status.isSuccess()) { "the database was not emptied: ${answer.status}" }
                mac.start()
            }
        }
    }

    /** Nothing is asked of the service for a person who has not signed in (ADR 0057). */
    override val tellsVisitors: Boolean = false

    /** The phones of this house, and the owners' list as this house wrote it. */
    private val started = CopyOnWriteArrayList<EmulatorPhone>()

    /** A [word] the functions sent to the subject reaches every phone that listens, as the service would bring it. */
    fun hear(word: Map<String, String>) =
        started.filter { it.subject.listens }.forEach { check(it.accounts.told(word)) { "$word is nobody's" } }

    private var top = "nobody-$run@example.com"
    private val others = ArrayList<String>()

    /** An owner of the house's own, who gives the cast the roles only an owner's page gives. */
    private var giver: EmulatorPhone? = null

    /**
     * No connection, a connection cut, a service that refuses, a request it calls wrong. The phone's own store
     * failing (the cause "storage") is a fake's to make: `AccountsOnFirebaseTest`.
     */
    override val causes: Set<Cause> = setOf(Cause.Offline, Cause.Lost, Cause.Service, Cause.Unexpected)

    /**
     * A phone nobody is signed in on, whose sheet answers as [person]. The way in is offered on it. [told]: it can
     * be told of its person's account; the other tests' phones cannot, so that what they count of the requests a
     * phone makes stays what they ask.
     */
    fun newPhone(
        person: Person?,
        told: Boolean = false,
        dead: Boolean = false,
        sound: StateFlow<VoiceState> = MutableStateFlow(VoiceState.Left),
    ): EmulatorPhone {
        phones += 1
        val name = "phone-$run-$phones"
        // An address that begins with `dead` is one the sender's stand-in answers "no longer registered" for.
        val address = if (dead) "dead-$name" else "fid-$name"
        val phone = EmulatorPhone(this, name, MadeUpSheet(person), scope, told = told, address = address, sound = sound)
        phone.kept.wayIn = true
        phone.start()
        started += phone
        return phone
    }

    /** A phone with a new person signed in on it, who is an owner when [owner] says so. */
    suspend fun signedIn(
        person: Person,
        owner: Role? = null,
        sound: StateFlow<VoiceState> = MutableStateFlow(VoiceState.Left),
    ): EmulatorPhone {
        val phone = newPhone(person, sound = sound)
        when (owner) {
            Role.TopOwner -> owners(top = person.email, others = others)
            Role.Owner -> owners(top = top, others = others + person.email)
            else -> Unit
        }
        val account = checkNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull()) {
            "${person.fullName} was not signed in"
        }
        check(owner == null || account.role == owner) { "the owners' list made a ${account.role}, not a $owner" }
        return phone
    }

    /**
     * [phone]'s person is given [role] as a role is given: by an owner, through the owner's page. Their own phone
     * learns of it as any phone does, at its next asking.
     */
    suspend fun give(phone: EmulatorPhone, role: Role): Account {
        val owner = giver ?: signedIn(Person("أمين", "أمين البيت"), Role.Owner).also { giver = it }
        val person = checkNotNull(phone.accounts.account.state.value.account) { "nobody is there to be given $role" }
        check(owner.accounts.house.setRole(person.id, role) is Answer.Done) { "$role was not given" }
        phone.accounts.refresh()
        return checkNotNull(phone.accounts.account.state.value.account?.takeIf { it.role == role }) {
            "$role did not reach its person's phone"
        }
    }

    override suspend fun phone(who: Who): Realtime {
        val person = Person("ريم", "ريم السعيد")
        if (who == Who.Visitor || who == Who.Newcomer) return Returning(newPhone(person.takeIf { who != Who.Visitor }))
        val phone = signedIn(person, owner = Role.entries.firstOrNull { it.isOwner && it.name == who.name })
        when (who) {
            Who.SeniorModerator -> give(phone, Role.SeniorModerator)
            Who.Moderator -> give(phone, Role.Moderator)
            Who.Reciter -> give(phone, Role.Reciter)
            // The first member has a name people see, which no other account of this run has.
            Who.Member -> check(phone.accounts.account.setName("سلمى $run $phones") is Answer.Done)
            else -> Unit
        }
        return Returning(phone)
    }

    /**
     * Every other phone of the house returns to the front, which is when a phone asks the service again: there is
     * no listener, so what one phone changed reaches another at its next asking and not before
     * (docs/specs/realtime.md, "The Android side").
     */
    private suspend fun othersReturn(but: EmulatorPhone) =
        started.filter { it !== but }.forEach { it.accounts.refresh() }

    /**
     * One phone as the contract is handed it. The contract says of a change that it is another person's "at
     * once"; this side of the seam promises it at that person's next return to the app. So after every request
     * that changed something, the house's other phones return to the front, and the contract then reads them.
     * Nothing else is added: each request is the real one, and its answer is passed on as it came.
     */
    private inner class Returning(private val phone: EmulatorPhone) : Realtime by phone.accounts {
        private val real = phone.accounts

        private suspend fun <T, W> Answer<T, W>.told(): Answer<T, W> =
            also { if (it is Answer.Done) othersReturn(phone) }

        override val session: Session = object : Session by real.session {
            override suspend fun deleteAccount(): Answer<Unit, AccountRefusal> = real.session.deleteAccount().told()
        }

        override val account: OwnAccount = object : OwnAccount by real.account {
            override suspend fun setName(name: String): Answer<Account, AccountRefusal> =
                real.account.setName(name).told()

            override suspend fun setPicture(picture: Int?): Answer<Account, AccountRefusal> =
                real.account.setPicture(picture).told()

            override suspend fun unblock(person: PersonId): Answer<Unit, AccountRefusal> =
                real.account.unblock(person).told()
        }

        /** What one phone did in a live is on every other phone in it once that phone asks again. */
        override val lives: Lives = object : Lives by real.lives {
            override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> = real.lives.ask(live, ask).told()
        }

        override val house: House = object : House by real.house {
            override suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal> =
                real.house.setRole(of, to).told()

            override suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal> =
                real.house.setPart(part, access).told()

            override suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean) =
                real.house.setPartFor(part, person, open).told()

            override suspend fun setSubjects(read: List<QuestionSubject>, to: List<SubjectDraft>) =
                real.house.setSubjects(read, to).told()

            override suspend fun setAnnouncement(text: String, shown: Boolean) =
                real.house.setAnnouncement(text, shown).told()

            override suspend fun tellLine(read: String) = real.house.tellLine(read).told()
        }

        /** A step of a request to recite changes what its other side reads, at that side's next asking. */
        override val requests: RecitingRequests = object : RecitingRequests by real.requests {
            override suspend fun send() = real.requests.send().told()
            override suspend fun takeBack() = real.requests.takeBack().told()
            override suspend fun say(of: PersonId, text: String) = real.requests.say(of, text).told()
            override suspend fun accept(of: PersonId) = real.requests.accept(of).told()
            override suspend fun decline(of: PersonId, with: String?) = real.requests.decline(of, with).told()
            override suspend fun openRoom(of: PersonId, open: Boolean) = real.requests.openRoom(of, open).told()
        }

        /** A live set, changed or cancelled is on every other phone's schedule at that phone's next asking. */
        override val schedule: Schedule = object : Schedule by real.schedule {
            override suspend fun set(plan: Plan, at: Moment?) = real.schedule.set(plan, at).told()
            override suspend fun change(live: LiveId, plan: Plan, at: Moment) =
                real.schedule.change(live, plan, at).told()

            override suspend fun cancel(live: LiveId) = real.schedule.cancel(live).told()
        }
    }

    /**
     * Time passes in the house: the tick runs at the moment it has come to, which moves what the clock moves for
     * the lives, and then the day's sweep. Every request carries the house's moment ([Wire]), which the functions
     * read in the emulator alone.
     */
    override suspend fun pass(time: Duration) {
        ahead += time
        clock("tick")
        clock("sweep")
        // What time brought (a live that is near its hour or over, a request swept thirty days after its answer)
        // reaches a phone at its next asking.
        started.forEach { it.accounts.refresh() }
    }

    /** Time passes, and nothing is run or asked for it: every later request carries the moment it has come to. */
    fun passQuietly(time: Duration) {
        ahead += time
    }

    /** The emulator's own way to run a tick or a sweep at the house's moment; what it answers, as it said it. */
    suspend fun clock(ask: String): JsonObject {
        val asked = buildJsonObject {
            putJsonObject("data") {
                put("ask", ask)
                put("now", now())
            }
        }
        val answer = http.post("$FUNCTIONS/trialClock") {
            contentType(ContentType.Application.Json)
            setBody(asked.toString())
        }
        check(answer.status.isSuccess()) { "the $ask did not run: ${answer.status}" }
        return Json.parseToJsonElement(answer.bodyAsText()).jsonObject["result"]?.jsonObject ?: JsonObject(emptyMap())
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
    suspend fun owners(top: String = this.top, others: List<String> = emptyList()) {
        val listed = others.toList()
        this.top = top
        this.others.clear()
        this.others.addAll(listed)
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

        /** Ends the house before this one, whose phones would go on asking the emulators. */
        var before: (() -> Unit)? = null
    }
}
