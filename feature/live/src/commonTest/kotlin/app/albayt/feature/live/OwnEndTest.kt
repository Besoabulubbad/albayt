package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.common.Problem
import app.albayt.core.live.EndReason
import app.albayt.core.live.Phase
import app.albayt.core.live.Refusal
import app.albayt.core.live.StateAsk
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.testing.runAppTest
import app.albayt.feature.live.LiveSaid.Pressed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * What whoever runs the live holds while its reciter is away (design v10 M8; docs/specs/screens/live.md, "The reciter
 * is away"): the end and the chat's switch, over the stand-in for the service, which runs the real rules.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OwnEndTest : ModeratorCheck() {

    private val LiveViewModel.away get() = tools.away

    /** His connection is lost, and has not come back when the rules say that he is away. */
    private suspend fun TestScope.heGoesAway() {
        reciter.dropConnection()
        pass(11.seconds)
    }

    private suspend fun TestScope.heReturns() {
        reciter.comeBack()
        runCurrent()
    }

    @Test
    fun the_end_is_theirs_only_while_he_is_away_and_is_asked_once_more() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val listener = comes(Cast.layla)
        assertNull(page.away)
        does(page, EndIntent.Ask)
        does(page, EndIntent.End)
        assertNull(page.away, "while he recites it is his alone")
        does(reciter, StateAsk.StartBreak)
        assertNull(page.away, "and in a break")

        heGoesAway()
        assertEquals(AwayIs(), page.away)
        does(page, EndIntent.End)
        assertEquals(Phase.ReciterAway, listener.sees().phase, "nothing ends that was not asked once more")
        does(page, EndIntent.Ask)
        assertEquals(AwayIs(ending = true), page.away)
        assertTrue(page.state.value.isCovered)
        does(page, EndIntent.DoNot)
        assertEquals(AwayIs(), page.away)
        does(page, EndIntent.Ask)
        does(page, EndIntent.End)
        assertEquals<LivePage>(LivePage.Ended(EndReason.ByAModerator), page.state.value.page)
        assertNull(page.state.value.tools)
        assertNull(page.said, "the page says it")
        assertEquals(EndReason.ByAModerator, listener.sees().endReason)
    }

    @Test
    fun he_returns_and_it_goes_with_the_question_that_was_open() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        heGoesAway()
        does(page, EndIntent.Ask)
        heReturns()
        assertNull(page.away)
        assertEquals<LiveSaid?>(LiveSaid.ReciterIsBack, page.said)
        // Away once more, nothing opens by itself.
        heGoesAway()
        assertEquals(AwayIs(), page.away)
    }

    @Test
    fun an_end_that_was_on_its_way_as_he_returned_ends_nothing_and_says_nothing() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        heGoesAway()
        does(page, EndIntent.Ask)
        house.slow = 1.seconds
        does(page, EndIntent.End)
        assertEquals(AwayIs(ending = true, busy = true), page.away)
        does(page, EndIntent.End)
        house.slow = Duration.ZERO
        heReturns()
        pass(1.seconds)
        assertEquals(Phase.Break, page.on.phase)
        assertEquals<LiveSaid?>(LiveSaid.ReciterIsBack, page.said, "and only that he is back")
    }

    @Test
    fun what_did_not_come_through_is_said_and_the_question_stays() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        heGoesAway()
        does(page, EndIntent.Ask)
        for (cause in Cause.entries) {
            house.failWith(cause)
            does(page, EndIntent.End)
            val problem = Problem.of(cause)
            assertEquals<LiveSaid?>(LiveSaid.NotDone(Pressed.EndTheLive, problem), page.said, "$cause")
            assertEquals(AwayIs(ending = true), page.away, "$cause")
        }
        house.failWith(null)
        does(page, EndIntent.End)
        assertEquals<LivePage>(LivePage.Ended(EndReason.ByAModerator), page.state.value.page)
    }

    /** "While he is away the moderators hold it": the chat's switch, which is his at every other time. */
    @Test
    fun the_chat_is_opened_and_closed_by_whoever_runs_it_while_he_is_away() = runAppTest { dispatchers ->
        val page = page(dispatchers)
        val listener = comes(Cast.layla)
        heGoesAway()
        does(page, LiveIntent.InChat(ChatIntent.Turn(true)))
        assertTrue(listener.sees().chatOpen && page.state.value.chat.isTurnedOn)
        does(page, LiveIntent.InChat(ChatIntent.Turn(false)))
        assertFalse(listener.sees().chatOpen || page.state.value.chat.isTurnedOn)
        assertNull(page.said)
        // Pressed as he came back: it is his again, and what is said is that he is here.
        house.slow = 1.seconds
        does(page, LiveIntent.InChat(ChatIntent.Turn(true)))
        house.slow = Duration.ZERO
        heReturns()
        pass(1.seconds)
        assertFalse(listener.sees().chatOpen || page.state.value.chat.isTurnedOn)
        assertEquals<LiveSaid?>(LiveSaid.ReciterIsBack, page.said)
    }

    /** Every refusal the service has for it, in a request that was on its way as it became so. */
    @Test
    fun what_the_live_says_by_itself_is_not_said_again_and_the_rest_is() = runAppTest { dispatchers ->
        page(dispatchers)
        heGoesAway()
        val seen = assertIs<LiveLink.In>(phone.lives.state.value).seen
        fun saidOf(why: Refusal): LiveSaid? {
            var heard: LiveSaid? = null
            val page = object : OwnEnd.Page {
                override fun launch(work: suspend () -> Unit) = backgroundScope.launch { work() }
                override fun changed() = Unit
                override fun say(said: LiveSaid) {
                    heard = said
                }
            }
            val end = OwnEnd(live, refusing(why), page)
            end.seen(seen)
            end.does(EndIntent.Ask)
            end.does(EndIntent.End)
            runCurrent()
            assertEquals(false, end.away?.busy, "$why: it can be pressed again")
            return heard
        }
        val silent = listOf(
            Refusal.ReciterIsHere,
            Refusal.LiveEnded,
            Refusal.Removed,
            Refusal.NotInTheLive,
            Refusal.NotAModerator,
        )
        for (why in Refusal.entries) {
            val said = LiveSaid.NotDone(Pressed.EndTheLive, Problem.of(Cause.Unexpected)).takeIf { why !in silent }
            assertEquals<LiveSaid?>(said, saidOf(why), "$why")
        }
    }
}
