package app.albayt.feature.account

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.ChatAsk
import app.albayt.core.live.PresenceAsk
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.CastMember
import app.albayt.core.realtime.standin.LiveScript
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/**
 * «المحجوبون» over the stand-in for the service, with people blocked where they are blocked: in a live, over its real
 * rules. The list is the account's, one is let go at a time, and a failure by each cause is said and mended.
 */
class BlockedViewModelTest {

    private val house = StandInHouse()
    private val phone = house.phone("this-phone")

    private fun TestScope.settle() = testScheduler.advanceUntilIdle()

    /** Layla blocked [people] in a live that runs. */
    private suspend fun TestScope.blocked(vararg people: CastMember) {
        val reciter = house.phone("his-phone").apply { signInAs(Cast.reciter) }
        phone.signInAs(Cast.layla)
        house.script.stepTo(LiveScript.ABOUT_TO_BEGIN)
        reciter.lives.ask(house.scriptedLive, StateAsk.Begin)
        phone.lives.ask(house.scriptedLive, PresenceAsk.Enter())
        people.forEach {
            assertIs<Answer.Done<*>>(phone.lives.ask(house.scriptedLive, ChatAsk.Block(it.id)), it.id.value)
        }
        settle()
    }

    private val BlockedViewModel.names get() = state.value.people.map { it.id }

    @Test
    fun it_has_whom_the_account_blocked_and_a_press_lets_one_go() = runAppTest {
        blocked(Cast.omar, Cast.sara)
        val page = BlockedViewModel(phone.account)
        assertEquals(setOf(Cast.omar.id, Cast.sara.id), page.names.toSet(), "the first frame")
        page.onIntent(BlockedIntent.Unblock(Cast.omar.id))
        settle()
        assertEquals(BlockedUiState(phone.account.state.value.blocked), page.state.value)
        assertEquals(listOf(Cast.sara.id), page.names)
    }

    @Test
    fun a_person_is_on_the_page_until_the_service_let_them_go_and_one_is_asked_at_a_time() = runAppTest {
        blocked(Cast.omar, Cast.sara)
        val page = BlockedViewModel(phone.account)
        house.slow = 5.seconds
        page.onIntent(BlockedIntent.Unblock(Cast.omar.id))
        page.onIntent(BlockedIntent.Unblock(Cast.sara.id))
        testScheduler.runCurrent()
        assertEquals(Cast.omar.id, page.state.value.asked)
        assertEquals(2, page.names.size)
        settle()
        assertEquals(listOf(Cast.sara.id), page.names, "the second press asked nothing")
    }

    @Test
    fun a_failure_by_each_cause_is_said_and_the_same_person_is_asked_for_again() = runAppTest {
        Cause.entries.forEach { cause ->
            val world = BlockedViewModelTest()
            with(world) {
                blocked(Cast.omar)
                val page = BlockedViewModel(phone.account)
                house.failWith(cause)
                page.onIntent(BlockedIntent.Unblock(Cast.omar.id))
                settle()
                assertEquals(Problem.of(cause), page.state.value.failed, "$cause")
                assertEquals(listOf(Cast.omar.id), page.names)
                house.failWith(null)
                page.onIntent(BlockedIntent.Retry)
                settle()
                assertNull(page.state.value.failed)
                assertEquals(emptyList(), page.names)
            }
        }
    }

    @Test
    fun with_nobody_signed_in_the_page_leaves() = runAppTest {
        blocked(Cast.omar)
        val page = BlockedViewModel(phone.account)
        settle()
        phone.session.signOut()
        settle()
        assertEquals(BlockedEffect.Back, page.effects.first())
        assertEquals(emptyList(), page.names)
    }
}
