package app.albayt.feature.account

import app.albayt.core.analytics.Analytics
import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.AccountRefusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.OwnAccount
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.realtime.valueOrNull
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * حسابي's two newest parts (docs/specs/screens/account.md): the line that says the way in is on trial, and «احذف
 * حسابي» with its question, over the stand-in for the service: asked and answered, failed by each of the nine causes,
 * not offered to an owner, refused for one, already deleted elsewhere, and the same person signing in again to a new
 * account. The rest of the page is `AccountViewModelTest`'s.
 */
class AccountDeleteViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone(PHONE)
    private val sent = RecordingSink()

    private fun viewModel(session: Session = phone.session, account: OwnAccount = phone.account) =
        AccountViewModel(false, session, account, Analytics(sent), NoService.requests)

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    private fun AccountViewModel.who() = state.value.who

    private fun AccountViewModel.member() = assertIs<AccountWho.Member>(who())

    // ---- Who is offered the way in

    @Test
    fun a_way_in_that_is_being_tried_says_so_and_one_that_is_not_does_not() = runAppTest {
        val trial = object : Session by NoService.session {
            override val state = MutableStateFlow<SessionState>(
                SessionState.SignedOut(setOf(SignInProvider.Google), onTrial = true),
            )
        }
        val page = viewModel(session = trial, account = NoService.account)
        assertEquals(AccountWho.Visitor(listOf(SignInProvider.Google), onTrial = true), page.who())
        // The switch «النسخ المبكرة» is turned off while the page is open: the way in goes, and its line with it.
        trial.state.value = SessionState.SignedOut(emptySet())
        settle()
        assertEquals(AccountUiState(AccountWho.Visitor()), page.state.value)
        trial.state.value = SessionState.SignedOut(setOf(SignInProvider.Google), onTrial = true)
        settle()
        assertEquals(AccountWho.Visitor(listOf(SignInProvider.Google), onTrial = true), page.who())
        // The stand-in's ways in are not a trial.
        assertEquals(false, assertIs<AccountWho.Visitor>(viewModel().who()).onTrial)
    }

    // ---- «احذف حسابي»

    @Test
    fun deleting_asks_first_and_a_no_deletes_nothing() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        assertEquals(DeleteSheet(), page.state.value.deleting)
        // One question at a time.
        page.onIntent(AccountIntent.AskLeave)
        assertNull(page.state.value.leaving)
        page.onIntent(AccountIntent.AnswerDelete(delete = false))
        settle()
        assertNull(page.state.value.deleting)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
        assertNotNull(house.accountOf(Cast.sara))
        assertEquals(emptyList(), sent.events, "nothing of an account is counted")
    }

    @Test
    fun a_yes_deletes_the_account_and_signing_in_again_makes_a_new_one_with_a_new_number() = runAppTest {
        phone.holds(Cast.newcomer)
        val first = assertNotNull(phone.session.signIn(SignInProvider.Google).valueOrNull())
        phone.account.setName("ريم")
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertEquals(
            AccountUiState(AccountWho.Visitor(listOf(SignInProvider.Google, SignInProvider.Apple))),
            page.state.value,
        )
        assertIs<SessionState.SignedOut>(phone.session.state.value)
        assertNull(phone.account.state.value.account)

        // The same person signs in again: an account with no name yet, and another number.
        page.onIntent(AccountIntent.AskSignIn)
        page.onIntent(AccountIntent.SignIn(SignInProvider.Google))
        settle()
        val second = assertNotNull(phone.account.state.value.account)
        assertTrue(first.number != second.number && first.id != second.id)
        assertNull(second.name)
        assertEquals(NameSheet(first = true, text = "ريم"), page.state.value.naming, "the name is asked for anew")
    }

    @Test
    fun deleting_fails_by_each_cause_and_the_account_is_still_there() =
        Cause.entries.forEach { cause ->
            runAppTest {
                val house = StandInHouse()
                val phone = house.phone(PHONE)
                phone.signInAs(Cast.sara)
                val page =
                    AccountViewModel(false, phone.session, phone.account, Analytics(RecordingSink()), phone.requests)
                house.failWith(cause)
                page.onIntent(AccountIntent.AskDelete)
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertEquals(DeleteSheet(failed = Problem.of(cause)), page.state.value.deleting, "$cause")
                assertEquals("سارة", page.member().name, "$cause")
                assertNotNull(house.accountOf(Cast.sara), "$cause")
                // A second failure in a row says so.
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertEquals(DeleteSheet(failed = Problem.of(cause, again = true)), page.state.value.deleting, "$cause")

                house.failWith(null)
                page.onIntent(AccountIntent.AnswerDelete(delete = true))
                settle()
                assertIs<AccountWho.Visitor>(page.who(), "after $cause")
                assertNull(page.state.value.deleting)
                assertNull(house.accountOf(Cast.sara))
            }
        }

    @Test
    fun while_the_account_is_deleted_the_question_takes_no_second_answer() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        house.slow = 5.seconds
        page.onIntent(AccountIntent.AskDelete)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        testScheduler.advanceTimeBy(1.seconds)
        assertEquals(DeleteSheet(busy = true), page.state.value.deleting)
        page.onIntent(AccountIntent.AnswerDelete(delete = false))
        assertEquals(DeleteSheet(busy = true), page.state.value.deleting)
        settle()
        assertIs<AccountWho.Visitor>(page.who())
    }

    @Test
    fun an_owner_is_not_offered_the_deletion_and_everyone_else_who_is_signed_in_is() = runAppTest {
        for (member in listOf(Cast.owner, Cast.topOwner)) {
            val phone = house.phone("phone-of-${member.id.value}")
            phone.signInAs(member)
            val page = viewModel(session = phone.session, account = phone.account)
            page.onIntent(AccountIntent.AskDelete)
            assertNull(page.state.value.deleting, member.id.value)
        }
        for (member in listOf(Cast.sara, Cast.reciter, Cast.moderator, Cast.seniorModerator)) {
            val phone = house.phone("phone-of-${member.id.value}")
            phone.signInAs(member)
            val page = viewModel(session = phone.session, account = phone.account)
            page.onIntent(AccountIntent.AskDelete)
            assertEquals(DeleteSheet(), page.state.value.deleting, member.id.value)
        }
    }

    @Test
    fun a_person_made_an_owner_while_the_question_is_open_is_told_that_an_owners_account_stays() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        // The service's word, whatever the page believed when it asked.
        val refusing = object : Session by phone.session {
            override suspend fun deleteAccount() = Answer.Refused(AccountRefusal.AnOwnerStays)
        }
        val asked = viewModel(session = refusing)
        asked.onIntent(AccountIntent.AskDelete)
        asked.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertEquals(DeleteSheet(refused = true), asked.state.value.deleting)
        assertIs<SessionState.SignedIn>(phone.session.state.value)
        // Yes again asks nothing: the sheet closes.
        asked.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertNull(asked.state.value.deleting)
        assertNotNull(house.accountOf(Cast.sara))
    }

    @Test
    fun an_account_already_deleted_elsewhere_closes_the_question_and_the_page_is_a_visitors() = runAppTest {
        phone.signInAs(Cast.sara)
        val page = viewModel()
        page.onIntent(AccountIntent.AskDelete)
        house.phone("another-phone").apply { signInAs(Cast.sara) }.session.deleteAccount()
        settle()
        assertIs<AccountWho.Visitor>(page.who())
        assertNull(page.state.value.deleting)
        page.onIntent(AccountIntent.AnswerDelete(delete = true))
        settle()
        assertNull(page.state.value.deleting)
    }

    private companion object {
        const val PHONE = "this-phone"
    }
}
