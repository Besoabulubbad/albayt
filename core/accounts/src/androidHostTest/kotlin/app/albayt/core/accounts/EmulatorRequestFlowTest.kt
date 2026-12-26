package app.albayt.core.accounts

import app.albayt.core.live.RequestRefusal
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.RequestForm
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The request to become a reciter from its first press to its answer, as the Android app makes it, against the
 * Firebase emulator suite under the made-up project `demo-albayt` (ADR 0054; docs/specs/realtime.md, "The Android
 * side"): Firebase's own Authentication library, the app's own requests to the function `house`, and the phone's
 * own file. One thing is replaced: Google's sheet. Roles below an owner's are written as the administrator, since
 * the owner's page is not in this module yet.
 *
 * What is looked at from outside is read as the administrator, never through the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@LooperMode(LooperMode.Mode.INSTRUMENTATION_TEST)
class EmulatorRequestFlowTest {

    private val quiet = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val house = EmulatorHouse(quiet)
    private val form =
        RequestForm("جزء عمّ", "أن أتلو لمن يستمع", "في المسجد", "بعد الفجر", "Asia/Amman")

    @Before
    fun onlyWithTheEmulators() = assumeTrue("asked for with -PaccountsEmulator=true", emulatorsAsked())

    @AfterTest
    fun ended() = quiet.cancel()

    private fun flow(test: suspend TestScope.() -> Unit) = runTest(timeout = 5.minutes, testBody = test)

    /** Someone signs in on a phone of their own; with [role], the administrator writes it and the phone asks again. */
    private suspend fun signedIn(role: Role = Role.Member, owner: Boolean = false): EmulatorPhone {
        val person = Person("سلمى", "سلمى الأمل")
        val phone = house.newPhone(person)
        if (owner) house.owners(others = listOf(person.email))
        val made = assertNotNull(phone.accounts.session.signIn(SignInProvider.Google).valueOrNull())
        if (role != Role.Member) {
            house.role(made.id.value, role)
            phone.accounts.refresh()
        }
        return phone
    }

    private fun EmulatorPhone.id(): String =
        assertIs<SessionState.SignedIn>(accounts.session.state.value).account.id.value

    private fun EmulatorPhone.mine() = accounts.requests.state.value.mine

    @Test
    fun the_whole_flow_from_the_first_word_to_the_role() = flow {
        val asker = signedIn()
        val owner = signedIn(owner = true)
        val me = asker.id()
        assertEquals(Role.Owner, assertIs<SessionState.SignedIn>(owner.accounts.session.state.value).account.role)
        assertEquals(Answer.Done(Unit), asker.accounts.requests.refresh())
        assertEquals(RequestsState(served = true), asker.accounts.requests.state.value)

        // Begun: the service holds that there is one, and not a word of it. Written: the words are the phone's.
        assertEquals(RequestState.BeingWritten, asker.accounts.requests.begin().valueOrNull()?.request?.state)
        assertEquals(form, asker.accounts.requests.write(form).valueOrNull()?.form)
        val begun = assertNotNull(house.document("requests/$me")).toString()
        val none = form.wouldRecite !in begun && form.recitedBefore !in begun
        assertTrue(none, "no word leaves the phone before it is sent")
        assertEquals(Answer.Done(Unit), owner.accounts.requests.refresh())
        assertEquals(emptyList(), owner.accounts.requests.state.value.toAnswer, "being written, it is its person's")

        // The app is closed and opened: found as it was left.
        asker.start().refresh()
        assertEquals(form, asker.mine()?.form)

        // Sent: the database holds it now, and those who answer read it whole.
        assertEquals(RequestState.Sent, asker.accounts.requests.send().valueOrNull()?.request?.state)
        assertTrue(form.wouldRecite in assertNotNull(house.document("requests/$me")).toString())
        owner.accounts.refresh()
        val asked = assertNotNull(owner.accounts.requests.state.value.toAnswer).single { it.person.id.value == me }
        assertEquals(form, asked.form)
        assertEquals(asker.accounts.account.state.value.account?.since, asked.memberSince)

        // The conversation, both ways: a line is on the other phone when that phone asks.
        val person = asked.person.id
        val talked = owner.accounts.requests.say(person, "متى يناسبك؟").valueOrNull()
        assertEquals(RequestState.InConversation, talked?.request?.state)
        asker.accounts.refresh()
        assertEquals(listOf(false to "متى يناسبك؟"), asker.mine()?.conversation?.map { it.byThePerson to it.text })
        asker.accounts.requests.say(person, "مساء الجمعة")
        owner.accounts.refresh()
        val lines = owner.accounts.requests.state.value.toAnswer?.single { it.person.id == person }?.conversation
        assertEquals(listOf(false to "متى يناسبك؟", true to "مساء الجمعة"), lines?.map { it.byThePerson to it.text })

        // Accepted: the role is in the account's record, and is the person's when their phone asks again.
        assertEquals(RequestState.Accepted, owner.accounts.requests.accept(person).valueOrNull()?.request?.state)
        assertTrue("Reciter" in assertNotNull(house.document("accounts/$me")).getValue("role").toString())
        asker.accounts.refresh()
        assertEquals(Role.Reciter, assertIs<SessionState.SignedIn>(asker.accounts.session.state.value).account.role)
        assertEquals(RequestState.Accepted, asker.mine()?.request?.state)
        assertEquals(RequestRefusal.Over, asker.accounts.requests.say(person, "شكرًا").refusalOrNull())
        assertEquals(RequestRefusal.HoldsARole, asker.accounts.requests.begin().refusalOrNull())
    }

    @Test
    fun a_decline_carries_its_sentence_and_a_week_later_a_new_request_begins_with_nothing_of_the_old() = flow {
        val asker = signedIn()
        val senior = signedIn(Role.SeniorModerator)
        val me = asker.id()
        asker.accounts.requests.begin()
        asker.accounts.requests.write(form)
        asker.accounts.requests.send()
        senior.accounts.refresh()
        val asked = assertNotNull(senior.accounts.requests.state.value.toAnswer)
        val person = asked.single { it.person.id.value == me }.person.id
        senior.accounts.requests.say(person, "أهلًا")
        assertEquals("ليس الآن", senior.accounts.requests.decline(person, " ليس الآن ").valueOrNull()?.declinedWith)
        asker.accounts.refresh()
        assertEquals(RequestState.Declined, asker.mine()?.request?.state)
        assertEquals("ليس الآن", asker.mine()?.declinedWith)
        assertEquals(RequestRefusal.NotYet, asker.accounts.requests.begin().refusalOrNull())

        house.pass(7.days - 1.seconds)
        assertEquals(RequestRefusal.NotYet, asker.accounts.requests.begin().refusalOrNull(), "a second short of a week")
        house.pass(1.seconds)
        val again = assertNotNull(asker.accounts.requests.begin().valueOrNull())
        assertEquals(RequestState.BeingWritten, again.request.state)
        assertEquals(RequestForm(), again.form)
        assertTrue(again.conversation.isEmpty() && again.declinedWith == null)
        val kept = assertNotNull(house.document("requests/$me")).toString()
        assertTrue("ليس الآن" !in kept && form.wouldRecite !in kept, "nothing of the old request is kept")
        assertNull(house.document("requests/$me/said/any"), "nor a line of its conversation")
    }

    @Test
    fun a_request_taken_back_is_in_no_document_and_one_answered_is_swept_after_thirty_days() = flow {
        val asker = signedIn()
        val senior = signedIn(Role.SeniorModerator)
        val me = asker.id()
        asker.accounts.requests.begin()
        asker.accounts.requests.write(form)
        asker.accounts.requests.send()
        asker.accounts.requests.say(asker.accounts.account.state.value.account!!.id, "سطر يُحذف")
        assertEquals(Answer.Done(Unit), asker.accounts.requests.takeBack())
        assertNull(house.document("requests/$me"))
        assertNull(asker.mine())
        senior.accounts.refresh()
        assertTrue(senior.accounts.requests.state.value.toAnswer.orEmpty().none { it.person.id.value == me })

        // At once after taking one back, another: declined, kept thirty days so that its person can read why.
        asker.accounts.requests.begin()
        asker.accounts.requests.send()
        senior.accounts.refresh()
        senior.accounts.requests.decline(asker.accounts.account.state.value.account!!.id)
        house.pass(29.days)
        asker.accounts.refresh()
        assertEquals(RequestState.Declined, asker.mine()?.request?.state)
        house.pass(1.days)
        asker.accounts.refresh()
        assertNull(asker.mine())
        assertNull(house.document("requests/$me"))
    }

    @Test
    fun an_account_deleted_from_another_phone_is_lost_cleanly_by_the_request_that_learns_it() = flow {
        val person = Person("ريم", "ريم السعيد")
        val first = house.newPhone(person)
        val second = house.newPhone(person)
        first.accounts.session.signIn(SignInProvider.Google)
        second.accounts.session.signIn(SignInProvider.Google)
        first.accounts.requests.begin()
        assertEquals(Answer.Done(Unit), second.accounts.session.deleteAccount())
        assertEquals(RequestRefusal.NeedsAccount, first.accounts.requests.send().refusalOrNull())
        assertIs<SessionState.SignedOut>(first.accounts.session.state.value)
        assertEquals(RequestsState(), first.accounts.requests.state.value)
        assertNull(first.kept.account())
    }
}
