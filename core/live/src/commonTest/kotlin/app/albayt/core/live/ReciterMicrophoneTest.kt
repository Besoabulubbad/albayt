package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * The reciter's own microphone (docs/specs/live-rules.md, "Ruled", 2; the owner, 27 December 2026: "stop microfon
 * option even when live is playing", "also allowin microhone in pause").
 */
class ReciterMicrophoneTest {

    private val reciter = Kind.Reciter.asker

    @Test
    fun `the reciter closes and opens his own microphone and it starts closed at every break`() {
        val listener = Kind.Listener.asker
        fun LiveState.isOpen() = seenBy(listener).stage.single { it.person == reciter }.micOpen
        val live = begun().go(listener, PresenceAsk.Enter())
        assertTrue(live.isOpen(), "it opens as he begins")
        // While he recites: closed and opened with no break, and whoever listens is shown it.
        val closed = live.ask(reciter, StageAsk.CloseMic)
        assertEquals(listOf(everyone(Notice.StageChanged)), (closed as Outcome.Done).tell)
        assertEquals(Phase.Reciting, closed.state.phase)
        assertFalse(closed.state.isOpen())
        assertTrue(closed.state.go(reciter, StageAsk.OpenMic).isOpen())
        // In a break: closed until he opens it, whatever it was; and closed again at the next.
        val onBreak = live.go(reciter, StateAsk.StartBreak)
        assertFalse(onBreak.isOpen(), "what he says at home is not sent by surprise")
        val speaking = onBreak.go(reciter, StageAsk.OpenMic)
        assertTrue(speaking.isOpen())
        assertFalse(speaking.go(reciter, StageAsk.CloseMic).isOpen())
        // Play opens it, also for one who had closed it before the break: he goes on to be heard.
        val again = closed.state.go(reciter, StateAsk.StartBreak).go(reciter, StateAsk.Resume)
        assertTrue(again.isOpen())
        assertFalse(speaking.go(reciter, StateAsk.Resume).go(reciter, StateAsk.StartBreak).isOpen())
    }

    @Test
    fun `a reciter who drops and returns finds his microphone as he left it and in a break closed`() {
        val closed = begun().go(Kind.Moderator.asker, PresenceAsk.Enter()).go(reciter, StageAsk.CloseMic)
        fun LiveState.isOpen() = seatOf(reciter)!!.micOpen
        assertFalse(closed.drop(reciter).wait(9.seconds).go(reciter, PresenceAsk.Enter()).isOpen())
        val opened = closed.go(reciter, StageAsk.OpenMic)
        assertTrue(opened.drop(reciter).wait(9.seconds).go(reciter, PresenceAsk.Enter()).isOpen())
        val late = opened.drop(reciter).wait(11.seconds).go(reciter, PresenceAsk.Enter())
        assertEquals(Phase.Break, late.phase)
        assertFalse(late.isOpen())
    }
}
