package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The sign-in from its first press to its end, as the Android app makes it, against the Firebase emulator suite
 * (docs/research/accounts-on-firebase.md, part 4, step 2, and part 5): Firebase's own Authentication library, the
 * app's own requests to the function `account`, and the phone's own file. One thing is replaced: Google's sheet,
 * by the emulator's made-up sign-in, which takes plain JSON in place of Google's signed word.
 *
 * What is looked at from outside is read as the administrator, never through the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorFlowTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val house = EmulatorHouse(quiet)

    @Before
    fun onlyWithTheEmulators() = assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())

    @AfterTest
    fun ended() = quiet.cancel()

    private fun flow(test: suspend TestScope.() -> Unit) = runTest(timeout = 5.minutes, testBody = test)

    private suspend fun EmulatorPhone.signIn(): Account =
        assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull(), "the sign-in was not made")

    private val offered = SessionState.SignedOut(setOf(SignInProvider.Google), onTrial = true)

    /** A text field of a document, as the database's own protocol writes one. */
    private fun JsonObject.text(field: String): String =
        getValue(field).jsonObject.getValue("stringValue").jsonPrimitive.content

    private fun EmulatorPhone.account(): Account =
        assertIs<SessionState.SignedIn>(accounts.session.state.value).account

    /** What a quiet asking of the service changes is waited for in real time: it is asked beside the test. */
    private suspend fun EmulatorPhone.awaitSession(what: (SessionState) -> Boolean): SessionState =
        withContext(Dispatchers.Default) { withTimeout(20.seconds) { accounts.session.state.first(what) } }

    @Test
    fun the_whole_flow_from_the_first_press_to_signing_in_again() = flow {
        val reem = Person(firstName = "ريم", fullName = "ريم السعيد")
        val phone = house.newPhone(reem)
        val states = ArrayList<SessionState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            phone.accounts.session.state.collect { states += it }
        }

        // The press: Google's sheet, its answer checked by Firebase, and the account made by the first request.
        val made = phone.signIn()
        assertEquals(listOf("SignedOut", "SigningIn", "SignedIn"), states.map { it::class.simpleName })
        assertTrue(made.number.wellFormed, "eight digits, not beginning with zero")
        assertNull(made.name)
        assertNull(made.picture)
        assertEquals(Role.Member, made.role)
        assertEquals("ريم", assertIs<SessionState.SignedIn>(phone.accounts.session.state.value).firstName)

        // What the service keeps, read from outside: the record with Google's own lasting id and the full name
        // (ADR 0056), and no email in any document; the sign-in, with the address of Google's photo emptied.
        val record = assertNotNull(house.document("accounts/${made.id.value}"))
        assertEquals(made.number.digits, record.text("number"))
        val subject = record.getValue("subject").jsonObject.getValue("mapValue").jsonObject.getValue("fields")
        assertEquals(reem.subject, subject.jsonObject.text("google.com"))
        assertEquals(reem.fullName, record.text("fullName"))
        assertTrue(reem.email !in record.toString(), "the email is in no document")
        val signIn = assertNotNull(house.signIn(made.id.value))
        assertEquals(reem.fullName, signIn.getValue("displayName").jsonPrimitive.content)
        assertTrue(signIn["photoUrl"]?.jsonPrimitive?.content.isNullOrEmpty(), "the photo's address is emptied")

        // The name people see (A4b), then a picture; a name and a picture the rules refuse change nothing.
        assertEquals("ريم", phone.accounts.account.setName("  ريم ").valueOrNull()?.name)
        assertNull(assertIs<SessionState.SignedIn>(phone.accounts.session.state.value).firstName)
        assertEquals(AccountRefusal.NameTooShort, phone.accounts.account.setName("ر").refusalOrNull())
        assertEquals(12, phone.accounts.account.setPicture(12).valueOrNull()?.picture)
        assertEquals(AccountRefusal.NoSuchPicture, phone.accounts.account.setPicture(37).refusalOrNull())
        val named = made.copy(name = "ريم", picture = 12)
        assertEquals(named, phone.account())
        assertEquals(named, phone.accounts.account.state.value.account)

        // The app is closed and opened: signed in from its first moment, before anything is asked.
        assertEquals(SessionState.SignedIn(named), phone.start().session.state.value)

        // «خروج», and in again with the same Google account: the same account, with its number.
        assertEquals(Answer.Done(Unit), phone.accounts.session.signOut())
        assertEquals(offered, phone.accounts.session.state.value)
        assertNull(phone.kept.account())
        assertNull(phone.auth.currentUser)
        assertEquals(1, phone.sheet.forgotten, "Google is told to forget its choice")
        assertIs<SessionState.SignedOut>(phone.start().session.state.value, "and signed out at the next start")
        assertEquals(named, phone.signIn())
    }

    @Test
    fun the_way_in_is_offered_only_to_a_person_who_asked_for_early_versions() = flow {
        val early = MutableStateFlow(false)
        val sheet = MadeUpSheet(Person("نور", "نور الهدى"))
        val phone = EmulatorPhone(house, "early-${System.nanoTime()}", sheet, quiet, early)
        val accounts = phone.start()
        // Everyone else: a build with no service, state for state, and Google's sheet is never shown.
        assertEquals(NoService.session.state.value, accounts.session.state.value)
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(SignInProvider.Google).refusalOrNull())
        assertEquals(0, phone.sheet.asked)

        early.value = true
        assertEquals(offered, phone.awaitSession { it == offered })
        val account = phone.signIn()

        // «النسخ المبكرة» turned off again: the person stays signed in, at once and at the next start.
        early.value = false
        withContext(Dispatchers.Default) {
            withTimeout(20.seconds) { while (phone.kept.wayIn) yield() }
        }
        assertEquals(account, phone.account())
        assertEquals(SessionState.SignedIn(account), phone.start().session.state.value)
        // Signed out, the way in is gone with the switch.
        phone.accounts.session.signOut()
        assertEquals(NoService.session.state.value, phone.awaitSession { it is SessionState.SignedOut })
    }

    @Test
    fun a_role_given_elsewhere_arrives_by_itself_and_is_on_the_pass() = flow {
        val person = Person("فاطمة", "فاطمة الزهراء")
        val phone = house.newPhone(person)
        assertEquals(Role.Member, phone.signIn().role)

        // The owner writes this person on the owners' list; the app is opened again.
        house.owners(others = listOf(person.email))
        phone.start()
        assertEquals(Role.Member, phone.account().role, "the role last known, until the service has answered")
        val owner = assertIs<SessionState.SignedIn>(
            phone.awaitSession { (it as? SessionState.SignedIn)?.account?.role == Role.Owner },
        )
        assertEquals(Role.Owner, phone.accounts.account.state.value.account?.role)
        assertEquals(owner.account, phone.kept.account(), "and it is kept for the next start")
        // The pass was renewed at once, so its claim is the record's role.
        val signIns = FirebaseSignIns({ phone.auth }, { true })
        assertEquals("Owner", assertIs<Pass.Held>(signIns.pass(renew = false)).role)

        // An owner's account is not deleted from the app: the service refuses, and nothing changes.
        assertEquals(AccountRefusal.AnOwnerStays, phone.accounts.session.deleteAccount().refusalOrNull())
        assertEquals(owner, phone.accounts.session.state.value)
    }

    @Test
    fun a_deleted_account_is_gone_and_signing_in_again_makes_a_new_one() = flow {
        val person = Person("عمر", "عمر الفاروق")
        val phone = house.newPhone(person)
        val first = phone.signIn()
        phone.accounts.account.setName("عمر")

        assertEquals(Answer.Done(Unit), phone.accounts.session.deleteAccount())
        assertEquals(offered, phone.accounts.session.state.value)
        assertNull(phone.accounts.account.state.value.account)
        assertNull(phone.kept.account())
        assertNull(phone.auth.currentUser)
        // From outside: no record and no sign-in.
        assertNull(house.document("accounts/${first.id.value}"))
        assertNull(house.signIn(first.id.value))
        assertIs<SessionState.SignedOut>(phone.start().session.state.value)

        // The same Google account signs in again: a new account, with a new number and no name.
        val second = phone.signIn()
        assertNotEquals(first.number, second.number)
        assertNotEquals(first.id, second.id)
        assertNull(second.name)
        assertEquals("عمر", assertIs<SessionState.SignedIn>(phone.accounts.session.state.value).firstName)
    }

    @Test
    fun an_account_deleted_from_another_phone_is_lost_cleanly_on_this_one() = flow {
        val person = Person("سارة", "سارة الأمين")
        val here = house.newPhone(person)
        val there = house.newPhone(person)
        val account = here.signIn()
        assertEquals(account, there.signIn(), "one account on two phones")
        assertEquals(Answer.Done(Unit), there.accounts.session.deleteAccount())

        // Its pass still reads as good for up to an hour; the service no longer knows its person.
        assertEquals(AccountRefusal.NeedsAccount, here.accounts.account.setName("سارة").refusalOrNull())
        assertIs<SessionState.SignedOut>(here.accounts.session.state.value)
        assertNull(here.accounts.account.state.value.account)
        assertNull(here.kept.account())
        assertNull(here.auth.currentUser)
        assertIs<SessionState.SignedOut>(here.start().session.state.value)
    }

    @Test
    fun a_sign_in_ended_by_the_service_is_lost_at_the_next_start() = flow {
        val phone = house.newPhone(Person("يوسف", "يوسف الصديق"))
        val account = phone.signIn()
        house.deleteSignIn(account.id.value)

        // The pass can no longer be renewed: Firebase's own library says the sign-in is no more.
        assertEquals(Pass.Ended, FirebaseSignIns({ phone.auth }, { true }).pass(renew = true))

        phone.kept.keep(account)
        phone.start()
        assertIs<SessionState.SignedOut>(phone.awaitSession { it is SessionState.SignedOut })
        assertNull(phone.kept.account())
    }

    @Test
    fun a_sign_in_a_backup_carried_to_another_phone_is_dropped() = flow {
        val phone = house.newPhone(Person("مريم", "مريم العذراء"))
        phone.signIn()
        // The account's file is left out of the backup: on the other phone Firebase's own file arrives alone.
        phone.kept.keep(null)
        phone.kept.wayIn = true
        val accounts = phone.start()
        assertIs<SessionState.SignedOut>(accounts.session.state.value)
        // The way in is pressed: whoever signs in is asked of Google anew.
        assertNotNull(accounts.session.signIn(SignInProvider.Google).valueOrNull())
    }

    @Test
    fun a_service_that_does_not_answer_signs_nobody_in_and_leaves_no_sign_in_on_the_phone() = flow {
        val phone = house.newPhone(Person("أحمد", "أحمد الأمين"))
        for (cause in house.causes) {
            house.failWith(cause)
            assertEquals(Answer.Failed(cause), phone.accounts.session.signIn(SignInProvider.Google), "$cause")
            assertIs<SessionState.SignedOut>(phone.accounts.session.state.value)
            assertNull(phone.auth.currentUser, "$cause: Firebase keeps no sign-in the app did not finish")
            assertNull(phone.kept.account())
        }
        // No connection is said before Google's sheet is shown; the others after it.
        assertEquals(house.causes.size - 1, phone.sheet.asked)
        house.failWith(null)
        val account = phone.signIn()

        // Signed in, a service that does not answer signs nobody out, at a request or at a start.
        house.failWith(Cause.Service)
        assertEquals(Answer.Failed(Cause.Service), phone.accounts.account.setPicture(3))
        phone.start()
        phone.accounts.refresh()
        assertEquals(SessionState.SignedIn(account), phone.accounts.session.state.value)
        // Signing out needs no service.
        assertEquals(Answer.Done(Unit), phone.accounts.session.signOut())
    }
}
