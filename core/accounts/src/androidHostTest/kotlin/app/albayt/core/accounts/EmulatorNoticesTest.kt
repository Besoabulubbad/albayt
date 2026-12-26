package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.valueOrNull
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * A phone is told of its person's account, as the Android app does it, against the Firebase emulator suite under
 * the made-up project `demo-albayt` (ADR 0054; docs/specs/realtime.md, "A phone is told"): Firebase's own
 * Authentication library, the app's own requests to the functions `account` and `house`, the phone's own file, and
 * the real functions deciding who is told of what.
 *
 * **Nothing is sent, and nothing can be:** Cloud Messaging has no emulator. The functions hand each message they
 * would send to a listener of this test's, which keeps it and answers as Cloud Messaging would (an address that
 * begins with `dead` is "no longer registered"). So this shows what WOULD be sent, to which address; a word is
 * then handed to the phone's side as its messaging service would hand it. That a message arrives at a phone at
 * all is seen on a real phone only.
 *
 * Three things are replaced: Google's sheet; the phone's address at the messaging service, which is made up in the
 * shape of an install's id; and Android's notifications, by a board that keeps what would be shown.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorNoticesTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val house = EmulatorHouse(quiet)
    private val form = RequestForm("جزء عمّ", "أن أتلو لمن يستمع", "في المسجد", "بعد الفجر", "Asia/Amman")

    /** What the functions would have sent, in order: each as Cloud Messaging would be handed it. */
    private val sent = CopyOnWriteArrayList<JsonObject>()
    private var sink: HttpServer? = null

    @Before
    fun onlyWithTheEmulators() {
        assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())
        // Where the functions in the emulator hand what they would send (`firebase/emulator.sh`, `TRIAL_SINK`).
        val port = System.getenv("TRIAL_SINK")?.substringAfterLast(':')?.toIntOrNull() ?: SINK_PORT
        sink = HttpServer.create(InetSocketAddress("127.0.0.1", port), 0).apply {
            createContext("/") { exchange ->
                val message = Json.parseToJsonElement(exchange.requestBody.readBytes().decodeToString()).jsonObject
                sent += message
                val answer = if (message.address()?.startsWith("dead") == true) "gone" else "sent"
                exchange.sendResponseHeaders(OK, answer.length.toLong())
                exchange.responseBody.use { it.write(answer.toByteArray()) }
            }
            start()
        }
    }

    @AfterTest
    fun ended() {
        sink?.stop(0)
        quiet.cancel()
    }

    private fun flow(test: suspend TestScope.() -> Unit) = runTest(timeout = 5.minutes, testBody = test)

    private fun JsonObject.address(): String? = this["to"]?.jsonObject?.get("fid")?.jsonPrimitive?.content

    private fun JsonObject.data(): Map<String, String> =
        getValue("data").jsonObject.mapValues { it.value.jsonPrimitive.content }

    /** What was sent since the last look, as `address:kind`, and forgets it. */
    private fun taken(): List<JsonObject> = sent.toList().also { sent.clear() }

    private fun List<JsonObject>.toWhom(): List<String> = map { "${it.address()}:${it.data()["kind"]}" }.sorted()

    /** Someone signs in on a phone that can be told, and the phone has settled what it is told of. */
    private suspend fun signedIn(person: Person = Person("سلمى", "سلمى الأمل"), owner: Role? = null): EmulatorPhone {
        val phone = house.newPhone(person, told = true)
        if (owner != null) house.owners(others = listOf(person.email))
        assertNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull())
        // The sign-in gives the address quietly, beside its answer; a return to the app settles it for certain.
        phone.accounts.refresh()
        return phone
    }

    /**
     * «خروج», in real time. A sign-out waits five seconds at most for the service to take the address back; a test's
     * own clock does not wait, and would end those five seconds before the request had left.
     */
    private suspend fun EmulatorPhone.signsOut() = withContext(Dispatchers.Default) { accounts.session.signOut() }

    private fun EmulatorPhone.id(): String =
        assertIs<SessionState.SignedIn>(accounts.session.state.value).account.id.value

    /** Waits, in real time, for something the phone does quietly after a word arrived. */
    private suspend fun until(what: String, so: () -> Boolean) = withContext(Dispatchers.Default) {
        withTimeout(20.seconds) {
            while (!so()) delay(STEP_MS)
        }
        assertTrue(so(), what)
    }

    @Test
    fun the_address_reaches_the_service_after_a_sign_in_and_nothing_of_it_is_left_after_signing_out() = flow {
        val phone = signedIn()
        val id = phone.id()
        assertEquals(NoticesState.Here(wanted = true, allowed = true), phone.accounts.notices.state.value)
        // Read from outside: the address under the account with the moment it was given, and the note of whose.
        val kept = assertNotNull(house.document("accounts/$id/phones/${phone.address}"))
        assertEquals(setOf("seen"), kept.keys, "nothing else of the phone is kept")
        assertEquals(
            id,
            house.document(
                "addresses/${phone.address}",
            )?.get("account")?.jsonObject?.get("stringValue")?.jsonPrimitive?.content,
        )
        assertEquals(GivenAddress(id, phone.address, phone.kept.given?.at ?: 0), phone.kept.given)

        assertEquals(Answer.Done(Unit), phone.signsOut())
        assertNull(house.document("accounts/$id/phones/${phone.address}"), "nothing of it is left under the account")
        assertNull(house.document("addresses/${phone.address}"), "nor the note of whose it was")
        assertNull(phone.kept.given)
        assertNotNull(house.document("accounts/$id"), "the account itself is there: signing out deletes nothing else")
    }

    @Test
    fun a_deleted_account_leaves_no_address_of_any_of_its_phones() = flow {
        val person = Person("سلمى", "سلمى الأمل")
        val first = signedIn(person)
        val second = signedIn(person)
        val id = first.id()
        assertEquals(id, second.id())
        for (phone in listOf(first, second)) assertNotNull(house.document("accounts/$id/phones/${phone.address}"))

        assertEquals(Answer.Done(Unit), first.accounts.session.deleteAccount())
        for (phone in listOf(first, second)) {
            assertNull(house.document("accounts/$id/phones/${phone.address}"))
            assertNull(house.document("addresses/${phone.address}"))
        }
        assertNull(house.document("accounts/$id"))
        assertNull(first.kept.given)
    }

    @Test
    fun turned_off_on_one_phone_its_address_is_taken_back_at_once_and_only_the_other_is_told() = flow {
        val owner = signedIn(Person("أمين", "أمين البيت"), owner = Role.Owner)
        val person = Person("سلمى", "سلمى الأمل")
        val first = signedIn(person)
        val second = signedIn(person)
        val id = first.id()
        assertEquals(Answer.Done(Unit), first.accounts.notices.want(false))
        assertNull(house.document("accounts/$id/phones/${first.address}"))
        assertNull(house.document("addresses/${first.address}"))
        taken()
        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(first.accounts.session.me().id, Role.Moderator))
        val given = taken()
        assertEquals(listOf("${second.address}:role-given"), given.toWhom())
        assertEquals(mapOf("kind" to "role-given", "role" to "Moderator"), given.single().data())

        // The word, handed to each phone as its messaging service would: the one that is told shows it, and both
        // learn of the role, since a phone asks who its person is whenever it returns.
        for (phone in listOf(first, second)) phone.accounts.told(given.single().data())
        assertTrue(first.board.shown.isEmpty(), "a phone that was turned off shows nothing")
        assertEquals(listOf<Notice>(Notice.RoleGiven(Role.Moderator)), second.board.shown)
        until("the role is the phone's once it was told") { second.accounts.session.me().role == Role.Moderator }

        // Taken: told quietly, and what was shown of the role goes.
        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(first.accounts.session.me().id, Role.Member))
        val taken = taken()
        assertEquals(listOf("${second.address}:role-taken"), taken.toWhom())
        assertEquals("true", taken.single()["quiet"]?.jsonPrimitive?.content)
        second.accounts.told(taken.single().data())
        assertTrue(second.board.showing.isEmpty())
        assertEquals(1, second.board.shown.size, "nothing is shown for a role lost")
        until("the role is gone from the phone") { second.accounts.session.me().role == Role.Member }
    }

    @Test
    fun a_request_answered_is_one_message_for_each_of_the_askers_phones_and_for_nobody_else() = flow {
        val owner = signedIn(Person("أمين", "أمين البيت"), owner = Role.Owner)
        val person = Person("سلمى", "سلمى الأمل")
        val phone = signedIn(person)
        val tablet = signedIn(person)
        val bystander = signedIn(Person("نور", "نور الهدى"))
        taken()

        // Sent: those who answer are told that a request arrived, and nobody else is.
        assertNotNull(phone.accounts.requests.begin().valueOrNull())
        assertNotNull(phone.accounts.requests.write(form).valueOrNull())
        assertTrue(taken().isEmpty(), "a request being written is told to nobody")
        assertNotNull(phone.accounts.requests.send().valueOrNull())
        val arrived = taken()
        assertEquals(listOf("${owner.address}:requests-new"), arrived.toWhom())
        owner.accounts.told(arrived.single().data())
        assertEquals(listOf<Notice>(Notice.NewRequest), owner.board.shown)
        until("the request is on the owner's phone once it was told") {
            owner.accounts.requests.state.value.toAnswer?.size == 1
        }

        // The conversation, both ways: each side is told that there is a message, and the writer is not.
        val asker = phone.accounts.session.me().id
        assertNotNull(owner.accounts.requests.say(asker, "متى يناسبك أن نسمعك؟").valueOrNull())
        val toAsker = taken()
        assertEquals(
            listOf("${phone.address}:request-message", "${tablet.address}:request-message").sorted(),
            toAsker.toWhom(),
        )
        assertNotNull(phone.accounts.requests.say(asker, "مساء الجمعة").valueOrNull())
        assertEquals(listOf("${owner.address}:requests-message"), taken().toWhom())
        for (message in toAsker) {
            assertEquals(setOf("data", "to", "ttlMs"), message.keys)
            assertEquals(mapOf("kind" to "request-message"), message.data(), "the kind, and no word of the message")
        }

        // Accepted: exactly one message for each of the asker's phones, and it is the answer, not the role too.
        assertNotNull(owner.accounts.requests.accept(asker).valueOrNull())
        val answered = taken()
        assertEquals(
            listOf("${phone.address}:request-accepted", "${tablet.address}:request-accepted").sorted(),
            answered.toWhom(),
        )
        tablet.accounts.told(answered.first { it.address() == tablet.address }.data())
        assertEquals(Notice.Accepted, tablet.board.showing[NoticePlace.OwnRequest])
        until("the tablet has the role and the answer once it was told") {
            tablet.accounts.session.me().role == Role.Reciter &&
                tablet.accounts.requests.state.value.mine?.request?.state?.name == "Accepted"
        }
        // The page of the request is opened: what was said of it has been seen.
        assertEquals(Answer.Done(Unit), tablet.accounts.requests.refresh())
        assertNull(tablet.board.showing[NoticePlace.OwnRequest])
        assertTrue(bystander.board.shown.isEmpty() && sent.none { it.address() == bystander.address })
    }

    @Test
    fun an_address_the_sender_says_is_dead_is_taken_off_the_account() = flow {
        val owner = signedIn(Person("أمين", "أمين البيت"), owner = Role.Owner)
        val person = Person("سلمى", "سلمى الأمل")
        val alive = signedIn(person)
        val dead = house.newPhone(person, told = true, dead = true)
        assertNotNull(dead.accounts.session.signIn(SignInProvider.Google).valueOrNull())
        dead.accounts.refresh()
        val id = alive.id()
        assertNotNull(house.document("accounts/$id/phones/${dead.address}"))
        taken()

        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(alive.accounts.session.me().id, Role.Reciter))
        assertEquals(listOf("${dead.address}:role-given", "${alive.address}:role-given").sorted(), taken().toWhom())
        assertNull(house.document("accounts/$id/phones/${dead.address}"), "an address that is gone is not kept")
        assertNull(house.document("addresses/${dead.address}"))
        assertNotNull(house.document("accounts/$id/phones/${alive.address}"))
        // It is sent nothing more.
        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(alive.accounts.session.me().id, Role.Moderator))
        assertEquals(listOf("${alive.address}:role-given"), taken().toWhom())
    }

    @Test
    fun another_person_who_signs_in_on_the_phone_takes_its_address_with_them() = flow {
        val owner = signedIn(Person("أمين", "أمين البيت"), owner = Role.Owner)
        val first = Person("سلمى", "سلمى الأمل")
        val phone = signedIn(first)
        val before = phone.accounts.session.me().id
        // Signed out with no connection: the address could not be taken back, and the sign-out did not wait.
        house.wire.failing = Cause.Offline
        assertEquals(Answer.Done(Unit), phone.signsOut())
        house.wire.failing = null
        assertNotNull(house.document("accounts/${before.value}/phones/${phone.address}"), "it is still there")
        // A role given to the first person is sent to the phone, which shows it to nobody: nobody is signed in.
        taken()
        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(before, Role.Reciter))
        val stale = taken().single()
        assertTrue(phone.accounts.told(stale.data()))
        assertTrue(phone.board.shown.isEmpty())

        // Someone else signs in on it: the address is theirs alone, and the first person's word no longer comes.
        phone.sheet.person = Person("نور", "نور الهدى")
        assertNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull())
        phone.accounts.refresh()
        assertNull(house.document("accounts/${before.value}/phones/${phone.address}"))
        assertNotNull(house.document("accounts/${phone.id()}/phones/${phone.address}"))
        assertIs<Answer.Done<*>>(owner.accounts.house.setRole(before, Role.Moderator))
        assertTrue(taken().isEmpty(), "the first person has no phone left to tell")
    }

    private companion object {
        /** The port `firebase/emulator.sh` names as the sink, when the environment does not say. */
        const val SINK_PORT = 9311
        const val OK = 200
        const val STEP_MS = 50L
    }
}

private fun Session.me() = (state.value as SessionState.SignedIn).account
