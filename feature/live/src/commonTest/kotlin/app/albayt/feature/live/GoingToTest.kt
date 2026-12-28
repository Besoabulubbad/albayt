package app.albayt.feature.live

import app.albayt.core.common.Cause
import app.albayt.core.live.Ask
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveId
import app.albayt.core.live.Notice
import app.albayt.core.live.PlaceAsk
import app.albayt.core.live.Refusal
import app.albayt.core.realtime.Answer
import app.albayt.core.realtime.LiveLink
import app.albayt.core.realtime.Lives
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The reciter's press while the Mac hears him and the place moves by itself (docs/specs/realtime.md). */
@OptIn(ExperimentalCoroutinesApi::class)
class GoingToTest {
    /** The service, answering each asking when the test says so. */
    private class Asked : Lives {
        val asks = mutableListOf<Pair<Ask, CompletableDeferred<Answer<Unit, Refusal>>>>()
        override val state = MutableStateFlow<LiveLink>(LiveLink.Out)
        override val told: Flow<Notice> = emptyFlow()
        override suspend fun ask(live: LiveId, ask: Ask): Answer<Unit, Refusal> =
            CompletableDeferred<Answer<Unit, Refusal>>().also { asks += ask to it }.await()
    }

    private val lives = Asked()
    private var failures = 0

    private fun TestScope.going() =
        GoingTo(LiveId("a-live"), lives, { backgroundScope.launch { it() } }, {}, { failures += 1 })

    private fun TestScope.answers(answer: Answer<Unit, Refusal>) {
        lives.asks.last().second.complete(answer)
        runCurrent()
    }

    private val wentTo get() = lives.asks.map { (ask, _) -> (ask as PlaceAsk.MovePlace).ayah }

    @Test
    fun the_ayah_the_live_says_already_is_told_all_the_same_while_the_mac_moves_the_place() = runTest {
        val going = going()
        going.to(FIFTH, from = FIFTH, followed = true)
        runCurrent()
        assertEquals(listOf(FIFTH), wentTo)
        // The Mac goes on in that very second, and back: his press stands until the service has it.
        listOf(SIXTH, FIFTH).forEach { heard ->
            going.isAt(heard)
            assertEquals(FIFTH, going.ayah)
        }
        answers(Answer.Done(Unit))
        going.isAt(FIFTH)
        assertNull(going.ayah)
    }

    @Test
    fun once_the_service_has_his_press_the_mac_goes_on_from_it() = runTest {
        val going = going()
        going.to(FIFTH, from = TENTH, followed = true)
        runCurrent()
        going.isAt(ELEVENTH)
        assertEquals(FIFTH, going.ayah, "what the Mac heard before does not undo it")
        answers(Answer.Done(Unit))
        // The Mac had it from the room before this phone was shown his own ayah.
        going.isAt(SIXTH)
        assertNull(going.ayah)
        assertEquals(0, failures)
    }

    @Test
    fun a_press_that_does_not_come_through_is_let_go_of_and_said() = runTest {
        val going = going()
        going.to(FIFTH, from = TENTH, followed = true)
        runCurrent()
        answers(Answer.Failed(Cause.Service))
        assertNull(going.ayah)
        assertEquals(1, failures)
    }

    @Test
    fun with_nobody_hearing_him_the_ayah_he_is_at_is_not_told_twice() = runTest {
        val going = going()
        going.to(FIFTH, from = FIFTH)
        runCurrent()
        assertNull(going.ayah)
        assertEquals(emptyList(), wentTo)
    }

    private companion object {
        val FIFTH = Ayah(67, 5)
        val SIXTH = Ayah(67, 6)
        val TENTH = Ayah(67, 10)
        val ELEVENTH = Ayah(67, 11)
    }
}
