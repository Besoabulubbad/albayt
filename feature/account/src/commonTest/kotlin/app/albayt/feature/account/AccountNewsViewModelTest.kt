package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.Role
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.Notices
import app.albayt.core.realtime.NoticesState
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.Push
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * «أخبار حسابك» over the stand-in for the service: whom the page is for, the switch as the service answers it, the
 * phone's own leave, the requests one who answers is told of, and every cause said truthfully.
 */
class AccountNewsViewModelTest {

    private val house = StandInHouse()

    @Test
    fun with_no_service_and_for_a_visitor_the_page_is_closed_and_asks_for_nothing() = runAppTest {
        val closed = AccountNewsViewModel(NoService.notices, NoService.requests)
        assertTrue(closed.state.value.closed, "from its first frame")
        val visitor = house.phone("this-phone")
        val page = AccountNewsViewModel(visitor.notices, visitor.requests)
        testScheduler.runCurrent()
        assertTrue(page.state.value.closed)
        page.effects.test {
            page.onIntent(AccountNewsIntent.Allow)
            page.onIntent(AccountNewsIntent.Choose(false))
            page.onIntent(AccountNewsIntent.Back)
            assertEquals(AccountNewsEffect.Back, awaitItem())
        }
        testScheduler.runCurrent()
        assertTrue(page.state.value.closed && !page.state.value.working)
    }

    @Test
    fun a_signed_in_persons_page_is_theirs_from_its_first_frame_and_closes_when_they_sign_out() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val page = AccountNewsViewModel(phone.notices, phone.requests)
        assertEquals(AccountNewsUiState(closed = false, wanted = true, allowed = true), page.state.value)
        phone.session.signOut()
        testScheduler.runCurrent()
        assertTrue(page.state.value.closed)
    }

    @Test
    fun the_switch_is_off_once_the_service_has_said_so_and_the_phone_is_then_told_nothing() = runAppTest {
        val owner = house.phoneOf(Cast.owner)
        val phone = house.phoneOf(Cast.sara)
        val page = AccountNewsViewModel(phone.notices, phone.requests)
        page.onIntent(AccountNewsIntent.Choose(false))
        testScheduler.runCurrent()
        assertEquals(AccountNewsUiState(closed = false, wanted = false, allowed = true), page.state.value)
        owner.house.setRole(Cast.sara.id, Role.Reciter)
        assertTrue(house.pushed.isEmpty(), "nothing is sent to a phone that was turned off")

        page.onIntent(AccountNewsIntent.Choose(true))
        testScheduler.runCurrent()
        assertTrue(page.state.value.wanted)
        owner.house.setRole(Cast.sara.id, Role.Moderator)
        assertEquals(listOf(Push.RoleGiven(Role.Moderator)), house.pushed.map { it.what })
    }

    @Test
    fun while_the_service_is_told_the_switch_waits_and_a_second_press_asks_nothing() = runAppTest {
        val phone = house.phoneOf(Cast.sara)
        val gate = CompletableDeferred<Unit>()
        var asked = 0
        val slow = object : Notices by phone.notices {
            override suspend fun want(on: Boolean): Answer<Unit, Nothing> {
                asked++
                gate.await()
                return phone.notices.want(on)
            }
        }
        val page = AccountNewsViewModel(slow, phone.requests)
        page.onIntent(AccountNewsIntent.Choose(false))
        testScheduler.runCurrent()
        assertTrue(page.state.value.working && page.state.value.wanted, "nothing changes by the press itself")
        page.onIntent(AccountNewsIntent.Choose(false))
        testScheduler.runCurrent()
        assertEquals(1, asked)
        gate.complete(Unit)
        testScheduler.runCurrent()
        assertFalse(page.state.value.working || page.state.value.wanted)
    }

    @Test
    fun a_choice_the_service_could_not_be_told_stays_as_it_was_says_why_and_is_asked_again() = runAppTest {
        Cause.entries.forEach { cause ->
            val house = StandInHouse()
            val phone = house.phoneOf(Cast.sara)
            val page = AccountNewsViewModel(phone.notices, phone.requests)
            house.failWith(cause)
            page.onIntent(AccountNewsIntent.Choose(false))
            testScheduler.runCurrent()
            val failed = page.state.value
            assertTrue(failed.wanted && !failed.working, "$cause: still on")
            assertEquals(Problem.of(cause), failed.failed, "$cause")
            assertFalse(failed.failedOn, "it was turning off that failed")
            // A second failure in a row says so, as every failure does.
            page.onIntent(AccountNewsIntent.Retry)
            testScheduler.runCurrent()
            assertEquals(Problem.of(cause, again = true), page.state.value.failed, "$cause")
            house.failWith(null)
            page.onIntent(AccountNewsIntent.Retry)
            testScheduler.runCurrent()
            assertEquals(AccountNewsUiState(closed = false, wanted = false, allowed = true), page.state.value, "$cause")
        }
    }

    @Test
    fun a_phone_that_does_not_let_the_app_notify_is_said_and_allow_asks_the_phone() = runAppTest {
        val phone = house.phone("this-phone").apply { allowsNotices = false }
        phone.signInAs(Cast.sara)
        val page = AccountNewsViewModel(phone.notices, phone.requests)
        assertEquals(AccountNewsUiState(closed = false, wanted = true, allowed = false), page.state.value)
        page.effects.test {
            page.onIntent(AccountNewsIntent.Allow)
            assertEquals(AccountNewsEffect.AskLeave, awaitItem())
        }
        // The person answers the phone's own question: the page reads the leave again.
        phone.allowsNotices = true
        page.onIntent(AccountNewsIntent.LeaveAnswered)
        testScheduler.runCurrent()
        assertTrue(page.state.value.allowed)
        // The choice is the person's whatever the phone says: turned off while the phone refuses, it is kept.
        phone.allowsNotices = false
        page.onIntent(AccountNewsIntent.LeaveAnswered)
        page.onIntent(AccountNewsIntent.Choose(false))
        testScheduler.runCurrent()
        assertEquals(AccountNewsUiState(closed = false, wanted = false, allowed = false), page.state.value)
    }

    @Test
    fun a_phone_the_service_could_not_be_given_says_why_and_trying_again_turns_it_on() = runAppTest {
        val told = MutableStateFlow<NoticesState>(
            NoticesState.Here(wanted = true, allowed = true, failed = Cause.Offline),
        )
        var asked: Boolean? = null
        val notices = object : Notices {
            override val state: StateFlow<NoticesState> = told
            override suspend fun want(on: Boolean): Answer<Unit, Nothing> {
                asked = on
                told.value = NoticesState.Here(wanted = on, allowed = true)
                return Answer.Done(Unit)
            }
            override suspend fun leaveAnswered() = Unit
        }
        val page = AccountNewsViewModel(notices, NoService.requests)
        assertEquals(Problem.of(Cause.Offline), page.state.value.failed)
        assertTrue(page.state.value.failedOn, "it is being told that failed, not being silenced")
        page.onIntent(AccountNewsIntent.Retry)
        testScheduler.runCurrent()
        assertEquals(true, asked)
        assertNull(page.state.value.failed)
        // Given by itself at a later return to the app: the line goes with no press.
        told.value = NoticesState.Here(wanted = true, allowed = true, failed = Cause.Service)
        testScheduler.runCurrent()
        assertEquals(Problem.of(Cause.Service), page.state.value.failed)
        told.value = NoticesState.Here(wanted = true, allowed = true)
        testScheduler.runCurrent()
        assertNull(page.state.value.failed)
    }

    @Test
    fun one_who_answers_requests_is_shown_that_they_are_told_of_those_too_and_nobody_else_is() = runAppTest {
        val expected = mapOf(
            Cast.topOwner to true,
            Cast.owner to true,
            Cast.seniorModerator to true,
            Cast.moderator to false,
            Cast.reciter to false,
            Cast.sara to false,
        )
        for ((person, answers) in expected) {
            val phone = house.phoneOf(person)
            val page = AccountNewsViewModel(phone.notices, phone.requests)
            testScheduler.runCurrent()
            assertEquals(answers, page.state.value.answers, "${person.role}")
        }
    }
}
