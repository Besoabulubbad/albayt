package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.Asker
import app.albayt.core.live.Ayah
import app.albayt.core.live.DeviceId
import app.albayt.core.live.LiveId
import app.albayt.core.live.LocalDay
import app.albayt.core.live.Moment
import app.albayt.core.live.Opening
import app.albayt.core.live.PersonId
import app.albayt.core.live.Plan
import app.albayt.core.live.Portion
import app.albayt.core.live.Role
import app.albayt.core.live.openLive
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/**
 * A phone is told of its person's account (docs/specs/realtime.md, "A phone is told"), held to this module's own
 * rules over a service kept in memory: when the phone's address is given and taken back, what is kept of it, and
 * what a word that arrives becomes. What the real functions keep and would send is the emulator's to show
 * (`EmulatorNoticesTest`); that a word arrives at all is seen on a real phone.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NoticesOnFirebaseTest {

    private val google = SignInProvider.Google

    /** One phone, with its address at the messaging service, its notifications, and its clock. */
    private class Phone(private val test: TestScope, private val scope: CoroutineScope) {
        val service = FakeService()
        val sheet = FakeSheet()
        val kept = FakeKept()
        val address = FakeAddress()
        val board = FakeBoard()
        var connected = true

        fun start() = AccountsOnFirebase(
            sheet,
            service,
            service,
            kept,
            { connected },
            MutableStateFlow(true),
            scope,
            Telling(address, board) { START + test.currentTime },
        )

        /** What the phone asked of `account` about its address, as `ask:address`. */
        fun addressAsks(): List<String> = service.asked.mapNotNull { asked ->
            val ask = (asked["ask"] as JsonPrimitive).content
            (asked["address"] as? JsonPrimitive)?.content?.let { "$ask:$it" }
        }
    }

    private fun TestScope.phone() =
        Phone(this, CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

    private fun AccountsOnFirebase.here() = assertIs<NoticesState.Here>(notices.state.value)

    private fun AccountsOnFirebase.id() = assertIs<SessionState.SignedIn>(session.state.value).account.id.value

    // Whether anything tells this phone.

    @Test
    fun a_side_of_the_seam_that_tells_no_phone_says_so_and_nobody_signed_in_is_told_nothing() = runTest {
        val silent = FakeService()
        val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        val without = AccountsOnFirebase(
            FakeSheet(),
            silent,
            silent,
            FakeKept(),
            { true },
            MutableStateFlow(true),
            scope,
        )
        without.session.signIn(google)
        assertEquals(NoService.notices.state.value, without.notices.state.value)
        assertFalse(without.told(mapOf("kind" to "role-given", "role" to "Reciter")))
        assertTrue(silent.phones.isEmpty() && silent.asks.none { it.endsWith("phone") })

        val phone = phone()
        val accounts = phone.start()
        assertEquals(NoticesState.NotHere, accounts.notices.state.value)
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.notices.want(true), "no page offers it to a visitor")
        accounts.registered("fid-of-this-phone")
        assertTrue(accounts.told(mapOf("kind" to "request-accepted")), "the account's word, and nobody's to see")
        assertTrue(phone.board.shown.isEmpty())
        assertTrue(phone.service.asks.isEmpty(), "a phone nobody is signed in on asks the service nothing")
    }

    // The address: given, given again, taken back.

    @Test
    fun the_address_is_given_at_a_sign_in_to_a_person_who_lets_the_app_notify() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(NoticesState.Here(wanted = true, allowed = true), accounts.here())
        assertTrue(accounts.here().arrive)
        assertEquals(mapOf("fid-of-this-phone" to accounts.id()), phone.service.phones)
        assertEquals(GivenAddress(accounts.id(), "fid-of-this-phone", START), phone.kept.given)
        // What leaves the phone for it: the ask and the address, and nothing else.
        val asked = phone.service.asked.single { (it["ask"] as JsonPrimitive).content == "phone" }
        assertEquals(setOf("ask", "address"), asked.keys)
    }

    @Test
    fun a_phone_that_does_not_let_the_app_notify_gives_nothing_until_it_does() = runTest {
        val phone = phone().apply { board.allowed = false }
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(NoticesState.Here(wanted = true, allowed = false), accounts.here())
        assertFalse(accounts.here().arrive)
        assertTrue(phone.service.phones.isEmpty() && phone.addressAsks().isEmpty())
        assertEquals(0, phone.address.asked, "the messaging service is not asked for an address nobody is given")

        // The person answers the phone's own question, and the page says so.
        phone.board.allowed = true
        accounts.notices.leaveAnswered()
        assertEquals(NoticesState.Here(wanted = true, allowed = true), accounts.here())
        assertEquals(listOf("phone:fid-of-this-phone"), phone.addressAsks())

        // Taken away in the phone's own settings: learned when the app returns, and the address is taken back.
        phone.board.allowed = false
        accounts.refresh()
        assertEquals(NoticesState.Here(wanted = true, allowed = false), accounts.here())
        assertTrue(phone.service.phones.isEmpty())
        assertNull(phone.kept.given)
    }

    @Test
    fun it_is_given_again_after_a_day_and_not_at_every_return_to_the_app() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        repeat(3) { accounts.refresh() }
        advanceTimeBy(23.hours)
        accounts.refresh()
        assertEquals(listOf("phone:fid-of-this-phone"), phone.addressAsks())
        advanceTimeBy(1.hours + 1.seconds)
        accounts.refresh()
        assertEquals(List(2) { "phone:fid-of-this-phone" }, phone.addressAsks())
        assertEquals(START + currentTime, phone.kept.given?.at)
        // The app closed and opened: what the phone kept says the service has it, and nothing is asked again.
        phone.start()
        runCurrent()
        assertEquals(2, phone.addressAsks().size)
        assertEquals(1, phone.address.asked, "the address is asked of the messaging service once, and kept")
    }

    @Test
    fun a_new_address_from_the_messaging_service_takes_the_place_of_the_old_one() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        accounts.registered("fid-of-this-phone")
        assertEquals(listOf("phone:fid-of-this-phone"), phone.addressAsks(), "the same address is not given twice")
        accounts.registered("fid-given-anew")
        assertEquals(mapOf("fid-given-anew" to accounts.id()), phone.service.phones)
        assertEquals("fid-given-anew", phone.kept.address)
        assertEquals(
            listOf("phone:fid-of-this-phone", "leave:fid-of-this-phone", "phone:fid-given-anew"),
            phone.addressAsks(),
        )
    }

    @Test
    fun turned_off_the_address_is_taken_back_at_once_and_the_choice_is_this_phones() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(Answer.Done(Unit), accounts.notices.want(false))
        assertEquals(NoticesState.Here(wanted = false, allowed = true), accounts.here())
        assertTrue(phone.service.phones.isEmpty(), "nothing of the phone is left at the service")
        assertNull(phone.kept.given)
        // Off stays off: at a return, at a start, and through a sign-out, for whoever signs in next.
        accounts.refresh()
        val again = phone.start()
        runCurrent()
        assertFalse(again.here().wanted)
        again.session.signOut()
        again.session.signIn(google)
        assertFalse(again.here().wanted)
        assertTrue(phone.service.phones.isEmpty())
        // Turned on, it is given at once.
        assertEquals(Answer.Done(Unit), again.notices.want(true))
        assertEquals(mapOf("fid-of-this-phone" to again.id()), phone.service.phones)
        assertEquals(NoticesState.Here(wanted = true, allowed = true), again.here())
    }

    @Test
    fun a_choice_the_service_could_not_be_told_stays_as_it_was_and_says_why() = runTest {
        for (cause in Cause.entries) {
            val phone = phone()
            val accounts = phone.start()
            accounts.session.signIn(google)
            phone.service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), accounts.notices.want(false), cause.name)
            assertTrue(accounts.here().wanted, "still on: the service still holds the address")
            assertEquals(1, phone.service.phones.size)
            phone.service.failing = null
            assertEquals(Answer.Done(Unit), accounts.notices.want(false))

            phone.service.failing = Asked.Failed(cause)
            assertEquals(Answer.Failed(cause), accounts.notices.want(true), cause.name)
            assertEquals(NoticesState.Here(wanted = false, allowed = true, failed = cause), accounts.here())
            phone.service.failing = null
            assertEquals(Answer.Done(Unit), accounts.notices.want(true))
            assertEquals(NoticesState.Here(wanted = true, allowed = true), accounts.here())
        }
    }

    @Test
    fun an_address_that_could_not_be_given_is_said_and_given_at_the_next_return() = runTest {
        val phone = phone().apply { address.answer = Reached.Failed(Cause.Service) }
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertEquals(NoticesState.Here(wanted = true, allowed = true, failed = Cause.Service), accounts.here())
        assertFalse(accounts.here().arrive, "no page says a notice comes to a phone the service does not have")
        assertTrue(phone.addressAsks().isEmpty())
        // Turning it on by hand says the same, and changes nothing.
        assertEquals(Answer.Failed(Cause.Service), accounts.notices.want(true))
        phone.address.answer = Reached.At("fid-at-last")
        accounts.refresh()
        assertEquals(NoticesState.Here(wanted = true, allowed = true), accounts.here())
        assertEquals(mapOf("fid-at-last" to accounts.id()), phone.service.phones)

        // The service itself could not be asked: the same, by its cause.
        val other = phone().apply { board.allowed = false }
        val theirs = other.start()
        theirs.session.signIn(google)
        other.board.allowed = true
        other.service.failing = Asked.Failed(Cause.Offline)
        theirs.notices.leaveAnswered()
        assertEquals(NoticesState.Here(wanted = true, allowed = true, failed = Cause.Offline), theirs.here())
        other.service.failing = null
        theirs.refresh()
        assertNull(theirs.here().failed)
        assertEquals(1, other.service.phones.size)

        // Given before, and only not given again today: the service still has it, and nothing is said to fail.
        advanceTimeBy(2.days)
        other.service.failing = Asked.Failed(Cause.Offline)
        theirs.refresh()
        assertTrue(theirs.here().arrive)
        other.service.failing = null
    }

    // Signing out, and an account deleted.

    @Test
    fun signing_out_takes_the_address_back_before_the_sign_in_is_forgotten() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        phone.board.show(Notice.Accepted)
        assertEquals(Answer.Done(Unit), accounts.session.signOut())
        assertTrue(phone.service.phones.isEmpty(), "nothing of the phone is left at the service")
        assertNull(phone.kept.given)
        assertEquals("leave", phone.service.asks.last().substringAfter('.'), "asked while the pass was still held")
        assertEquals(NoticesState.NotHere, accounts.notices.state.value)
        assertTrue(phone.board.showing.isEmpty(), "nothing of the account is left among the phone's notifications")
        assertEquals("fid-of-this-phone", phone.kept.address, "the phone's own address is the phone's")
    }

    @Test
    fun a_sign_out_never_fails_or_waits_long_for_the_address() = runTest {
        for (cause in Cause.entries) {
            val phone = phone()
            val accounts = phone.start()
            accounts.session.signIn(google)
            phone.service.failing = Asked.Failed(cause)
            assertEquals(Answer.Done(Unit), accounts.session.signOut(), cause.name)
            assertNull(phone.kept.given)
            // The service still holds it. Whatever is sent there is shown to nobody: nobody is signed in.
            assertEquals(1, phone.service.phones.size)
            assertTrue(accounts.told(mapOf("kind" to "request-accepted")))
            assertTrue(phone.board.shown.isEmpty())
            // The next person to sign in on this phone takes the address with them: it is theirs alone.
            phone.service.failing = null
            phone.sheet.answer = SheetAnswer.Chosen("word-of-noor", "نور")
            accounts.session.signIn(google)
            assertEquals(mapOf("fid-of-this-phone" to accounts.id()), phone.service.phones)
        }
    }

    @Test
    fun a_service_that_does_not_answer_is_waited_for_five_seconds_at_a_sign_out_and_no_more() = runTest {
        val scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        val service = FakeService()
        val kept = FakeKept()
        var hangs = false
        val slow = Functions { function, pass, asked ->
            if (hangs) awaitCancellation() else service.ask(function, pass, asked)
        }
        val accounts = AccountsOnFirebase(
            FakeSheet(),
            service,
            slow,
            kept,
            { true },
            MutableStateFlow(true),
            scope,
            Telling(FakeAddress(), FakeBoard()) { START },
        )
        accounts.session.signIn(google)
        hangs = true
        var answer: Any? = null
        val out = launch { answer = accounts.session.signOut() }
        advanceTimeBy(4.seconds)
        assertNull(answer)
        advanceTimeBy(2.seconds)
        assertEquals(Answer.Done(Unit), answer)
        out.join()
        assertIs<SessionState.SignedOut>(accounts.session.state.value)
    }

    @Test
    fun a_deleted_account_and_a_sign_in_that_is_no_more_leave_nothing_of_the_address() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        phone.board.show(Notice.Message)
        assertEquals(Answer.Done(Unit), accounts.session.deleteAccount())
        assertTrue(phone.service.phones.isEmpty())
        assertNull(phone.kept.given)
        assertTrue(phone.board.showing.isEmpty())

        // Deleted from another phone: learned at the next asking, and lost cleanly here too.
        accounts.session.signIn(google)
        assertEquals(1, phone.service.phones.size)
        val id = accounts.id()
        phone.service.records -= id
        phone.service.signIns -= id
        phone.service.phones.clear()
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.notices.want(false))
        assertIs<SessionState.SignedOut>(accounts.session.state.value)
        assertEquals(NoticesState.NotHere, accounts.notices.state.value)
        assertNull(phone.kept.given)
    }

    // A word arrives.

    @Test
    fun each_word_becomes_its_notice_in_its_place_and_asks_the_service_what_is_so() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        val words = listOf(
            mapOf("kind" to "role-given", "role" to "Reciter") to Notice.RoleGiven(Role.Reciter),
            mapOf("kind" to "role-given", "role" to "SeniorModerator") to Notice.RoleGiven(Role.SeniorModerator),
            mapOf("kind" to "request-accepted") to Notice.Accepted,
            mapOf("kind" to "request-declined") to Notice.Declined,
            mapOf("kind" to "request-message") to Notice.Message,
            mapOf("kind" to "requests-new") to Notice.NewRequest,
            mapOf("kind" to "requests-message") to Notice.MessageToAnswer,
        )
        for ((word, notice) in words) {
            val before = phone.service.asks.count { it == "account.enter" }
            assertTrue(accounts.told(word))
            assertEquals(notice, phone.board.shown.last())
            assertEquals(before + 1, phone.service.asks.count { it == "account.enter" }, "who the person is now")
        }
        assertEquals(
            mapOf(
                NoticePlace.Account to Notice.RoleGiven(Role.SeniorModerator),
                NoticePlace.OwnRequest to Notice.Message,
                NoticePlace.RequestsToAnswer to Notice.MessageToAnswer,
            ),
            phone.board.showing,
            "one notice for each page, the newest over the one before",
        )
    }

    @Test
    fun a_role_given_arrives_with_its_word_and_a_role_taken_is_quiet() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        phone.service.records.getValue(accounts.id()).role = "Moderator"
        assertTrue(accounts.told(mapOf("kind" to "role-given", "role" to "Moderator")))
        assertEquals(Role.Moderator, assertIs<SessionState.SignedIn>(accounts.session.state.value).account.role)
        assertEquals(Notice.RoleGiven(Role.Moderator), phone.board.showing[NoticePlace.Account])
        // "Losing a role is one quiet line and no notification": the role goes from the app at once, nothing is
        // shown, and what was said of the role given goes.
        phone.service.records.getValue(accounts.id()).role = "Member"
        val shown = phone.board.shown.size
        assertTrue(accounts.told(mapOf("kind" to "role-taken")))
        assertEquals(Role.Member, assertIs<SessionState.SignedIn>(accounts.session.state.value).account.role)
        assertEquals(shown, phone.board.shown.size)
        assertNull(phone.board.showing[NoticePlace.Account])
    }

    @Test
    fun a_word_this_app_does_not_know_shows_nothing_and_one_that_is_not_the_accounts_is_left_to_its_reader() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        // The word that a version was published (ADR 0049) has no kind, or another: not the account's.
        assertFalse(accounts.told(mapOf("version" to "4001")))
        assertFalse(accounts.told(mapOf("kind" to "live-paused", "live" to "one")))
        assertFalse(accounts.told(emptyMap()))
        // A role this app cannot name, a role that is none, and no role at all: nothing is shown.
        for (role in listOf("Caliph", "Member", "Visitor", null)) {
            assertTrue(accounts.told(listOfNotNull("kind" to "role-given", role?.let { "role" to it }).toMap()))
        }
        assertTrue(phone.board.shown.isEmpty())
    }

    // A live the person asked to be reminded of.

    /** A live set for three hours on by a reciter with a name, as the service keeps it. */
    private fun Phone.aLive(title: String = "تلاوة المساء"): String {
        service.records["ahmad"] = FakeService.Record("أحمد", 12, "33091248", "Reciter", FakeService.SINCE)
        val reciter = Asker(PersonId("ahmad"), Role.Reciter, DeviceId(""))
        val plan = Plan(title, Portion.Range(Ayah(2, 255), Ayah(2, 257)), LocalDay(0), minute = 0)
        val opened =
            openLive(
                LiveId("live-1"),
                reciter,
                plan,
                Moment(service.now + 3 * HOUR_MS),
                Moment(service.now),
                emptySet(),
            )
        service.lives.lives["live-1"] = assertIs<Opening.Opened>(opened).state
        return "live-1"
    }

    @Test
    fun a_word_of_a_live_is_shown_in_the_apps_words_with_who_recites_and_what_was_announced_and_no_verse() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        val live = phone.aLive()
        val before = phone.service.lives.asks.size
        assertTrue(accounts.told(mapOf("kind" to "live-soon", "live" to live)))
        // The word held its kind and the live: the schedule was asked, and the words are from its answer.
        assertTrue(phone.service.lives.asks.size > before)
        assertEquals(Notice.LiveSoon("تلاوة المساء", "أحمد"), phone.board.showing[NoticePlace.Live])
        assertTrue(accounts.told(mapOf("kind" to "live-began", "live" to live)))
        assertEquals(Notice.LiveBegan("تلاوة المساء", "أحمد"), phone.board.showing[NoticePlace.Live])
        assertEquals(2, phone.board.shown.size, "one notice for a word, in the live's own place")
        // Nothing of a notice can say where the recitation is: it has what was announced and a name, and no more.
        assertTrue(phone.board.shown.none { "255" in it.toString() })
        // It is off: what was shown is taken down, and nothing is shown in its place.
        assertTrue(accounts.told(mapOf("kind" to "live-off", "live" to live)))
        assertNull(phone.board.showing[NoticePlace.Live])
        assertEquals(2, phone.board.shown.size)
    }

    @Test
    fun a_live_that_is_gone_is_told_of_no_more_and_one_that_cannot_be_asked_about_is_told_of_without_its_words() =
        runTest {
            val phone = phone()
            val accounts = phone.start()
            accounts.session.signIn(google)
            // The word of a live that was cancelled since arrives late: the schedule no longer has it.
            assertTrue(accounts.told(mapOf("kind" to "live-soon", "live" to "live-9")))
            assertTrue(phone.board.shown.isEmpty())
            // A word with no live in it says nothing.
            assertTrue(accounts.told(mapOf("kind" to "live-soon")))
            assertTrue(phone.board.shown.isEmpty())
            // The schedule cannot be asked when the word arrives: the reminder is still owed. With what was last known
            // of the live it has its words; of a live this phone never knew, it is said without them.
            val live = phone.aLive()
            accounts.schedule.refresh()
            phone.service.lives.failing = Asked.Failed(Cause.Offline)
            assertTrue(accounts.told(mapOf("kind" to "live-soon", "live" to live)))
            assertEquals(Notice.LiveSoon("تلاوة المساء", "أحمد"), phone.board.showing[NoticePlace.Live])
            assertTrue(accounts.told(mapOf("kind" to "live-began", "live" to "live-7")))
            assertEquals(Notice.LiveBegan(null, null), phone.board.showing[NoticePlace.Live])
        }

    @Test
    fun a_word_of_a_live_is_shown_to_nobody_but_the_person_it_was_sent_for() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        val live = phone.aLive()
        accounts.notices.want(false)
        assertTrue(accounts.told(mapOf("kind" to "live-soon", "live" to live)))
        accounts.notices.want(true)
        accounts.session.signOut()
        assertTrue(accounts.told(mapOf("kind" to "live-began", "live" to live)))
        assertTrue(phone.board.shown.isEmpty())
    }

    @Test
    fun nothing_is_shown_that_was_not_meant_for_whoever_is_signed_in() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        // Turned off: the address is taken back; a word already on its way is shown to nobody.
        accounts.notices.want(false)
        assertTrue(accounts.told(mapOf("kind" to "request-message")))
        // The service was given this phone for someone else, and not yet for this person.
        accounts.notices.want(true)
        phone.kept.given = GivenAddress("someone-else", "fid-of-this-phone", START)
        assertTrue(accounts.told(mapOf("kind" to "request-accepted")))
        // The phone no longer lets the app notify, and the service has not been told yet.
        phone.kept.given = null
        assertTrue(accounts.told(mapOf("kind" to "requests-new")))
        assertTrue(phone.board.shown.isEmpty())
    }

    @Test
    fun a_notice_of_a_request_goes_when_its_page_is_opened_and_when_no_request_waits_any_more() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        accounts.told(mapOf("kind" to "request-message"))
        accounts.told(mapOf("kind" to "role-given", "role" to "Reciter"))
        // The app returning to the front asks the service quietly, and takes no notice away.
        accounts.refresh()
        assertEquals(setOf(NoticePlace.OwnRequest, NoticePlace.Account), phone.board.showing.keys)
        // A page of a request asks, and is answered: what was said of the requests has been seen.
        accounts.requests.refresh()
        assertEquals(setOf(NoticePlace.Account), phone.board.showing.keys)
        // A page that could not ask has shown nothing new.
        accounts.told(mapOf("kind" to "request-declined"))
        phone.service.houseFailing = Asked.Failed(Cause.Offline)
        accounts.requests.refresh()
        assertEquals(Notice.Declined, phone.board.showing[NoticePlace.OwnRequest])
        phone.service.houseFailing = null

        // For one who answers: a request was taken back, and none waits now.
        phone.board.showing.clear()
        accounts.told(mapOf("kind" to "requests-new"))
        val shown = phone.board.shown.size
        assertTrue(accounts.told(mapOf("kind" to "requests-taken-back")))
        assertEquals(shown, phone.board.shown.size, "nothing is shown for it")
        assertNull(phone.board.showing[NoticePlace.RequestsToAnswer])
    }

    private companion object {
        /** The phone's clock as the tests begin. */
        const val START = 1_800_000_000_000L
        const val HOUR_MS = 3_600_000L
    }
}
