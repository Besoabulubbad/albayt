package app.albayt.core.accounts

import app.albayt.core.common.Cause
import app.albayt.core.live.AccountNumber
import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.OwnAccountState
import app.albayt.core.realtime.SessionRefusal
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.refusalOrNull
import app.albayt.core.realtime.valueOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The session and the account on Firebase, held to this module's own rules over a service kept in memory: every
 * state, every refusal and every failure, among them the ones no emulator can be made to give (a phone too full, a
 * sheet that fails, a page left in the middle). What Firebase's own library and the real functions do is shown
 * against the emulator suite (`EmulatorContractTest`, `EmulatorFlowTest`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountsOnFirebaseTest {

    private val google = SignInProvider.Google
    private val offered = SessionState.SignedOut(setOf(google), onTrial = true)

    /** One phone. [start] is the app starting on it, over what the phone and the service's library kept. */
    private class Phone(
        private val scope: CoroutineScope,
        val service: FakeService = FakeService(),
        val sheet: FakeSheet = FakeSheet(),
        val kept: FakeKept = FakeKept(),
        var early: Flow<Boolean> = MutableStateFlow(true),
    ) {
        var connected = true

        fun start() = AccountsOnFirebase(sheet, service, service, kept, { connected }, early, scope)
    }

    private fun TestScope.phone() =
        Phone(CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

    private fun AccountsOnFirebase.me(): Account = assertIs<SessionState.SignedIn>(session.state.value).account

    private fun TestScope.watch(accounts: AccountsOnFirebase): List<SessionState> {
        val seen = ArrayList<SessionState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            accounts.session.state.collect { seen += it }
        }
        return seen
    }

    // Who is offered the way in.

    @Test
    fun without_early_versions_the_session_is_a_build_with_no_service_and_nothing_of_firebase_is_asked() = runTest {
        val phone = phone().apply {
            early = MutableStateFlow(false)
            kept.wayIn = false
        }
        val accounts = phone.start()
        assertEquals(NoService.session.state.value, accounts.session.state.value)
        assertEquals(NoService.account.state.value, accounts.account.state.value)
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(google).refusalOrNull())
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(SignInProvider.Apple).refusalOrNull())
        assertEquals(0, phone.sheet.asked)
        assertEquals(0, phone.service.keptReads, "the sign-in's library is not touched for a visitor")
        assertTrue(phone.service.asks.isEmpty() && phone.service.passes.isEmpty())
    }

    @Test
    fun the_way_in_follows_the_switch_and_says_that_it_is_a_trial() = runTest {
        val early = MutableStateFlow(false)
        val phone = phone().apply {
            this.early = early
            kept.wayIn = false
        }
        val accounts = phone.start()
        val seen = watch(accounts)
        early.value = true
        assertEquals(offered, accounts.session.state.value)
        assertTrue(phone.kept.wayIn, "kept, so that the next start is right from its first frame")
        early.value = false
        assertEquals(listOf(SessionState.SignedOut(emptySet()), offered, SessionState.SignedOut(emptySet())), seen)
        assertEquals(false, phone.kept.wayIn)
        // Apple is not built: it is never offered.
        early.value = true
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(SignInProvider.Apple).refusalOrNull())
    }

    @Test
    fun the_first_frame_of_a_start_is_what_was_last_known_before_the_setting_is_read() = runTest {
        val on = phone().apply { early = emptyFlow() }
        assertEquals(offered, on.start().session.state.value)
        val off = phone().apply {
            early = emptyFlow()
            kept.wayIn = false
        }
        assertEquals(SessionState.SignedOut(emptySet()), off.start().session.state.value)
    }

    @Test
    fun a_signed_in_person_stays_signed_in_when_the_switch_is_turned_off() = runTest {
        val early = MutableStateFlow(true)
        val phone = phone().apply { this.early = early }
        val accounts = phone.start()
        val account = accounts.session.signIn(google).valueOrNull()
        early.value = false
        assertEquals(account, accounts.me())
        assertEquals(account, phone.start().me(), "and at the next start")
        // Signed out, the way in went with the switch.
        accounts.session.signOut()
        assertEquals(SessionState.SignedOut(emptySet()), accounts.session.state.value)
    }

    // The sign-in.

    @Test
    fun a_first_sign_in_goes_through_signing_in_to_an_account_with_no_name_and_the_providers_first_name() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val seen = watch(accounts)
        var stateAtAnswer: SessionState? = null
        val answer = accounts.session.signIn(google)
        stateAtAnswer = accounts.session.state.value
        val account = assertNotNull(answer.valueOrNull())
        assertEquals(listOf(offered, SessionState.SigningIn(google), SessionState.SignedIn(account, "ريم")), seen)
        assertEquals(seen.last(), stateAtAnswer, "the state has changed before the answer arrives")
        val made = Account(account.id, AccountNumber("48217730"), null, null, Role.Member, LocalDay(FakeService.SINCE))
        assertEquals(made, account)
        assertEquals(OwnAccountState(account), accounts.account.state.value)
        assertEquals(account, phone.kept.account())
        // The account is made by the first request; what is open for its person is asked with it.
        assertEquals(listOf("account.enter", "house.open"), phone.service.asks)
    }

    @Test
    fun a_provider_that_gives_no_name_gives_none() = runTest {
        val phone = phone().apply { sheet.answer = SheetAnswer.Chosen("word-of-nobody", null) }
        val accounts = phone.start()
        accounts.session.signIn(google)
        assertNull(assertIs<SessionState.SignedIn>(accounts.session.state.value).firstName)
    }

    @Test
    fun a_closed_sheet_says_so_and_asks_the_service_nothing() = runTest {
        val phone = phone().apply { sheet.answer = SheetAnswer.Closed }
        val accounts = phone.start()
        val seen = watch(accounts)
        assertEquals(SessionRefusal.Cancelled, accounts.session.signIn(google).refusalOrNull())
        assertEquals(listOf(offered, SessionState.SigningIn(google), offered), seen)
        assertTrue(phone.service.asks.isEmpty())
        assertNull(phone.kept.account())
    }

    @Test
    fun a_phone_that_cannot_show_the_sheet_has_no_way_in_from_then_on() = runTest {
        val phone = phone().apply { sheet.answer = SheetAnswer.NoneHere }
        val accounts = phone.start()
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(google).refusalOrNull())
        assertEquals(SessionState.SignedOut(emptySet()), accounts.session.state.value)
        assertEquals(SessionRefusal.NotOffered, accounts.session.signIn(google).refusalOrNull())
        assertEquals(1, phone.sheet.asked, "the sheet is not tried again in this run of the app")
        // It is this run's knowledge: the phone's Google services may be mended by the next start.
        phone.sheet.answer = SheetAnswer.Chosen("word-of-reem", "ريم")
        assertNotNull(phone.start().session.signIn(google).valueOrNull())
    }

    @Test
    fun with_no_connection_a_sign_in_fails_at_once_and_no_sheet_is_shown() = runTest {
        val phone = phone().apply { connected = false }
        val accounts = phone.start()
        val seen = watch(accounts)
        assertEquals(Answer.Failed(Cause.Offline), accounts.session.signIn(google))
        assertEquals(listOf<SessionState>(offered), seen)
        assertEquals(0, phone.sheet.asked)
    }

    @Test
    fun a_failure_at_any_step_of_a_sign_in_is_its_cause_and_leaves_the_phone_signed_out_with_nothing_kept() = runTest {
        for (cause in Cause.entries) {
            val steps = listOf<Phone.() -> Unit>(
                { sheet.answer = SheetAnswer.Failed(cause) },
                { service.entering = Entered.Failed(cause) },
                { service.passFails = cause },
                { service.failing = Asked.Failed(cause) },
            )
            for ((step, breaks) in steps.withIndex()) {
                val phone = phone().apply(breaks)
                val accounts = phone.start()
                assertEquals(Answer.Failed(cause), accounts.session.signIn(google), "$cause at step $step")
                assertEquals(offered, accounts.session.state.value)
                assertNull(accounts.account.state.value.account)
                assertNull(phone.kept.account())
                assertNull(phone.service.keptId, "$cause at step $step: no sign-in the app did not finish is kept")
            }
        }
    }

    @Test
    fun a_service_that_took_the_sign_in_and_then_does_not_know_it_is_the_services_failure() = runTest {
        val phone = phone().apply { service.failing = Asked.Unknown(noAccount = true) }
        val accounts = phone.start()
        assertEquals(Answer.Failed(Cause.Service), accounts.session.signIn(google))
        assertEquals(offered, accounts.session.state.value)
        assertNull(phone.service.keptId)
    }

    @Test
    fun an_answer_that_is_no_account_is_a_fault_of_the_app_and_signs_nobody_in() = runTest {
        val broken = listOf(
            buildJsonObject { },
            buildJsonObject { putJsonObject("account") { put("number", "123") } },
            buildJsonObject {
                putJsonObject("account") {
                    put("number", "48217730")
                    put("role", "King")
                    put("since", 1)
                }
            },
            buildJsonObject {
                putJsonObject("account") {
                    put("number", "48217730")
                    put("role", "Visitor")
                    put("since", 1)
                }
            },
        )
        for (answer in broken) {
            val phone = phone().apply { service.failing = Asked.Done(answer) }
            val accounts = phone.start()
            assertEquals(Answer.Failed(Cause.Unexpected), accounts.session.signIn(google), "$answer")
            assertEquals(offered, accounts.session.state.value)
            assertNull(phone.service.keptId)
        }
    }

    @Test
    fun a_phone_too_full_to_keep_the_account_is_not_signed_in() = runTest {
        val phone = phone().apply { kept.full = true }
        val accounts = phone.start()
        assertEquals(Answer.Failed(Cause.Storage), accounts.session.signIn(google))
        assertEquals(offered, accounts.session.state.value)
        assertNull(accounts.account.state.value.account)
        assertNull(phone.service.keptId)
    }

    @Test
    fun a_second_press_while_a_sign_in_is_under_way_is_a_fault_of_the_app_and_changes_nothing() = runTest {
        val phone = phone()
        val accounts = phone.start()
        var second: Answer<Account, SessionRefusal>? = null
        phone.sheet.whileOpen = {
            phone.sheet.whileOpen = {}
            second = accounts.session.signIn(google)
        }
        assertNotNull(accounts.session.signIn(google).valueOrNull())
        assertEquals(Answer.Failed(Cause.Unexpected), second)
        assertEquals(1, phone.sheet.asked)
    }

    @Test
    fun a_page_left_while_the_sheet_is_in_front_leaves_the_phone_signed_out() = runTest {
        val phone = phone().apply { sheet.whileOpen = { awaitCancellation() } }
        val accounts = phone.start()
        val asking = launch(UnconfinedTestDispatcher(testScheduler)) { accounts.session.signIn(google) }
        assertEquals(SessionState.SigningIn(google), accounts.session.state.value)
        asking.cancel()
        asking.join()
        assertEquals(offered, accounts.session.state.value)
        // And the way in works again.
        phone.sheet.whileOpen = {}
        assertNotNull(accounts.session.signIn(google).valueOrNull())
    }

    @Test
    fun signing_in_twice_and_out_twice_are_refused() = runTest {
        val accounts = phone().start()
        accounts.session.signIn(google)
        assertEquals(SessionRefusal.AlreadySignedIn, accounts.session.signIn(google).refusalOrNull())
        assertEquals(Answer.Done(Unit), accounts.session.signOut())
        assertEquals(SessionRefusal.NotSignedIn, accounts.session.signOut().refusalOrNull())
    }

    // A start.

    @Test
    fun a_start_begins_signed_in_with_the_account_last_known_and_then_asks_who_the_person_is_now() = runTest {
        val phone = phone()
        val account = assertNotNull(phone.start().session.signIn(google).valueOrNull())
        phone.service.records.getValue(account.id.value).apply {
            role = "Moderator"
            picture = 7
        }
        // A service that cannot be asked: the phone says what it last knew, role and all.
        phone.service.failing = Asked.Failed(Cause.Offline)
        assertEquals(SessionState.SignedIn(account), phone.start().session.state.value)

        // The service answers: the role given elsewhere and the picture chosen elsewhere arrive by themselves.
        phone.service.failing = null
        phone.service.passes.clear()
        val accounts = phone.start()
        val now = account.copy(role = Role.Moderator, picture = 7)
        assertEquals(SessionState.SignedIn(now), accounts.session.state.value)
        assertEquals(OwnAccountState(now), accounts.account.state.value)
        assertEquals(now, phone.kept.account())
        assertEquals(
            listOf(false, true),
            phone.service.passes.take(2),
            "the pass is renewed at once when its claim changed, before anything else is asked",
        )
        assertEquals("Moderator", phone.service.claim)
    }

    @Test
    fun asking_again_keeps_the_first_name_until_a_name_is_chosen_and_writes_nothing_when_nothing_changed() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = accounts.session.signIn(google).valueOrNull()
        val writes = phone.kept.writes
        accounts.refresh()
        assertEquals(SessionState.SignedIn(assertNotNull(account), "ريم"), accounts.session.state.value)
        assertEquals(writes, phone.kept.writes)
    }

    @Test
    fun a_kept_account_with_no_sign_in_beside_it_or_another_persons_is_dropped() = runTest {
        val someone = Account(PersonId("id-of-someone"), AccountNumber("48217730"), "سارة", 3, Role.Owner, LocalDay(1))
        for (beside in listOf(null, "id-of-another")) {
            val phone = phone().apply {
                kept.keep(someone)
                service.keptId = beside
            }
            val accounts = phone.start()
            assertEquals(offered, accounts.session.state.value)
            assertNull(accounts.account.state.value.account)
            assertNull(phone.kept.account())
            assertNull(phone.service.keptId)
            assertTrue(phone.service.asks.isEmpty())
        }
    }

    @Test
    fun a_sign_in_with_no_kept_account_is_not_this_phones_and_is_not_used() = runTest {
        // What a backup carries to another phone: the library's own file, without the account's.
        val phone = phone().apply { service.keptId = "id-of-someone" }
        val accounts = phone.start()
        assertEquals(offered, accounts.session.state.value)
        assertTrue(phone.service.asks.isEmpty() && phone.service.passes.isEmpty(), "nothing is asked as that person")
    }

    @Test
    fun an_account_deleted_elsewhere_is_lost_cleanly_at_the_next_asking() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        phone.service.signIns -= account.id.value
        phone.service.records -= account.id.value
        accounts.refresh()
        assertEquals(offered, accounts.session.state.value)
        assertNull(accounts.account.state.value.account)
        assertNull(phone.kept.account())
        assertNull(phone.service.keptId)
        assertEquals(1, phone.sheet.forgotten)
    }

    @Test
    fun a_service_that_cannot_be_asked_quietly_changes_nothing_and_says_nothing() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = accounts.session.signIn(google).valueOrNull()
        for (cause in Cause.entries) {
            phone.service.failing = Asked.Failed(cause)
            accounts.refresh()
            assertEquals(account, accounts.me(), "$cause")
            phone.service.failing = null
            phone.service.passFails = cause
            accounts.refresh()
            assertEquals(account, accounts.me(), "$cause")
            phone.service.passFails = null
        }
        assertEquals(account, phone.kept.account())
    }

    // The account's own requests.

    @Test
    fun a_name_and_a_picture_are_the_services_to_keep_or_refuse() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        assertEquals("ريم", accounts.account.setName("  ريم  ").valueOrNull()?.name)
        // No first name once a name is chosen.
        assertEquals(SessionState.SignedIn(account.copy(name = "ريم")), accounts.session.state.value)
        assertEquals(AccountRefusal.NameTooShort, accounts.account.setName(" ر ").refusalOrNull())
        assertEquals(AccountRefusal.NameTooLong, accounts.account.setName("ر".repeat(31)).refusalOrNull())
        assertEquals(36, accounts.account.setPicture(36).valueOrNull()?.picture)
        assertEquals(AccountRefusal.NoSuchPicture, accounts.account.setPicture(37).refusalOrNull())
        assertEquals(account.copy(name = "ريم", picture = 36), accounts.me())
        assertNull(accounts.account.setPicture(null).valueOrNull()?.picture)
        assertEquals(account.copy(name = "ريم"), accounts.account.state.value.account)
        assertEquals(account.copy(name = "ريم"), phone.kept.account())
    }

    @Test
    fun a_refusal_this_app_does_not_know_is_a_fault_of_the_app() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        phone.service.failing = Asked.Refused("SomethingNew")
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.account.setName("ريم"))
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.session.deleteAccount())
    }

    @Test
    fun every_cause_a_request_fails_with_is_passed_on_and_signs_nobody_out() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = accounts.session.signIn(google).valueOrNull()
        for (cause in Cause.entries) {
            val ways: List<FakeService.(Cause?) -> Unit> = listOf(
                { failing = it?.let(Asked::Failed) },
                { passFails = it },
            )
            for (breaks in ways) {
                phone.service.breaks(cause)
                assertEquals(Answer.Failed(cause), accounts.account.setName("سلمى"), "$cause")
                assertEquals(Answer.Failed(cause), accounts.account.setPicture(1), "$cause")
                assertEquals(Answer.Failed(cause), accounts.session.deleteAccount(), "$cause")
                assertEquals(account, accounts.me())
                phone.service.breaks(null)
            }
        }
    }

    @Test
    fun signed_out_everything_asked_of_an_account_needs_one_and_asks_nobody() = runTest {
        val phone = phone()
        val accounts = phone.start()
        assertEquals(AccountRefusal.NeedsAccount, accounts.account.setName("سلمى").refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, accounts.account.setPicture(1).refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, accounts.account.unblock(PersonId("x")).refusalOrNull())
        assertEquals(AccountRefusal.NeedsAccount, accounts.session.deleteAccount().refusalOrNull())
        assertTrue(phone.service.asks.isEmpty() && phone.service.passes.isEmpty())
        // The blocked list comes with the live: signed in, asking for it is a fault of the app.
        accounts.session.signIn(google)
        assertEquals(Answer.Failed(Cause.Unexpected), accounts.account.unblock(PersonId("x")))
    }

    @Test
    fun a_pass_the_functions_do_not_take_is_renewed_once_and_only_then_is_the_sign_in_over() = runTest {
        val phone = phone()
        val accounts = phone.start()
        accounts.session.signIn(google)
        // Its pass ran out between two requests: renewed, and asked again, and nobody notices.
        phone.service.freshFrom = 1
        phone.service.passes.clear()
        assertEquals("سلمى", accounts.account.setName("سلمى").valueOrNull()?.name)
        assertEquals(listOf(false, true), phone.service.passes)
        // A pass that is refused new as well: the sign-in is no more.
        phone.service.freshFrom = 99
        assertEquals(AccountRefusal.NeedsAccount, accounts.account.setPicture(2).refusalOrNull())
        assertEquals(offered, accounts.session.state.value)
        assertNull(phone.kept.account())
        assertNull(phone.service.keptId)
    }

    @Test
    fun a_sign_in_the_library_says_is_over_signs_the_phone_out_at_the_request_that_learns_it() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        // Deleted from another phone; this one's pass still reads as good, and the service no longer has its person.
        phone.service.signIns -= account.id.value
        phone.service.records -= account.id.value
        assertEquals(AccountRefusal.NeedsAccount, accounts.account.setName("سلمى").refusalOrNull())
        assertEquals(offered, accounts.session.state.value)
        assertNull(accounts.account.state.value.account)
        assertNull(phone.kept.account())
    }

    // «خروج» and «احذف حسابي».

    @Test
    fun signing_out_needs_no_service_and_leaves_nothing_of_the_account_on_the_phone() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = accounts.session.signIn(google).valueOrNull()
        phone.connected = false
        phone.service.failing = Asked.Failed(Cause.Offline)
        val asked = phone.service.asks.size
        assertEquals(Answer.Done(Unit), accounts.session.signOut())
        assertEquals(offered, accounts.session.state.value)
        assertNull(accounts.account.state.value.account)
        assertNull(phone.kept.account())
        assertNull(phone.service.keptId)
        assertEquals(1, phone.sheet.forgotten, "Google is told to forget which account it gave")
        assertEquals(asked, phone.service.asks.size, "the service is asked nothing")
        // Nothing was deleted: signing in again finds the account, with its number.
        phone.connected = true
        phone.service.failing = null
        assertEquals(account, accounts.session.signIn(google).valueOrNull())
    }

    @Test
    fun a_deleted_account_is_gone_at_once_and_signing_in_again_makes_a_new_one() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val first = assertNotNull(accounts.session.signIn(google).valueOrNull())
        accounts.account.setName("ريم")
        val seen = watch(accounts)
        assertEquals(Answer.Done(Unit), accounts.session.deleteAccount())
        assertEquals(offered, seen.last())
        assertNull(accounts.account.state.value.account)
        assertNull(phone.kept.account())
        assertNull(phone.service.keptId)
        assertTrue(phone.service.records.isEmpty() && phone.service.signIns.isEmpty())
        assertEquals(offered, phone.start().session.state.value, "and at the next start")

        val second = assertNotNull(accounts.session.signIn(google).valueOrNull())
        assertNotEquals(first.number, second.number)
        assertNull(second.name)
    }

    @Test
    fun an_owners_account_is_not_deleted_and_the_refusal_is_the_services() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        phone.service.records.getValue(account.id.value).role = "TopOwner"
        // The phone still believes "member": it asks all the same, and the service refuses.
        assertEquals(AccountRefusal.AnOwnerStays, accounts.session.deleteAccount().refusalOrNull())
        assertEquals(account, accounts.me())
        assertEquals(account, phone.kept.account())
    }

    @Test
    fun an_account_already_deleted_elsewhere_leaves_the_phone_a_visitors() = runTest {
        val phone = phone()
        val accounts = phone.start()
        val account = assertNotNull(accounts.session.signIn(google).valueOrNull())
        phone.service.signIns -= account.id.value
        phone.service.records -= account.id.value
        assertEquals(AccountRefusal.NeedsAccount, accounts.session.deleteAccount().refusalOrNull())
        assertEquals(offered, accounts.session.state.value)
    }

    // The rest of the seam.

    @Test
    fun everything_else_of_the_seam_is_a_build_with_no_services() = runTest {
        val accounts = phone().start()
        accounts.session.signIn(google)
        assertSame(NoService.schedule, accounts.schedule)
        assertSame(NoService.requests, accounts.requests)
        assertSame(NoService.lives, accounts.lives)
        assertSame(NoService.voice, accounts.voice)
    }
}
