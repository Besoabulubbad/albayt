package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Who runs a live, as everyone in it is told ([LiveView.moderators]): whose word it is that they read and hear, and
 * nothing more. And that nobody blocks them.
 */
class WhoRunsTheLiveTest {

    private val onBreak = Worlds.onBreak

    @Test
    fun `everyone is told it of those they are shown and of nobody else`() {
        for (phase in Phase.entries) {
            for (kind in Kind.entries) {
                val live = Worlds.of(phase, kind)
                val view = live.seenBy(kind.asker)
                val run = view.named.filter { it != live.reciter && live.moderates(it) }.toSet()
                assertEquals(run, view.moderators, "$kind in $phase")
            }
        }
        // One who sits on the stage is seen there, and one who wrote is seen by their words.
        val seen = whereAModeratorWrote().seenBy(Kind.Listener.asker)
        assertEquals(setOf(Kind.ModeratorOnStage.id, Kind.Moderator.id), seen.moderators)
    }

    @Test
    fun `one who runs it and only listens is not given away and nobody's rank is told`() {
        val live = whereAModeratorWrote()
        val sent = live.seenBy(Kind.Listener.asker).toString()
        for (kind in listOf(Kind.SeniorModerator, Kind.Owner, Kind.TopOwner)) {
            assertTrue(live.moderates(kind.id), "$kind runs it")
            assertFalse(kind.id.value in sent, "$kind is given away")
        }
        // The one role a view names is its own person's.
        assertEquals(1, Regex("role=").findAll(sent).count())
    }

    @Test
    fun `whoever leaves runs it no more and their words stay`() {
        val left = whereAModeratorWrote().go(Kind.Moderator.asker, PresenceAsk.Leave).seenBy(Kind.Listener.asker)
        assertEquals(setOf(Kind.ModeratorOnStage.id), left.moderators)
        assertTrue(left.messages.any { it.by == Kind.Moderator.id })
    }

    @Test
    fun `nobody blocks the reciter or one who runs the live`() {
        val reciter = Kind.Reciter.id
        val another = Kind.SeniorModerator
        for (by in listOf(Kind.Listener.asker, Kind.Moderator.asker)) {
            assertEquals(Refusal.NotTheReciterEver, onBreak.ask(by, ChatAsk.Block(reciter)).refusal(), "$by")
            assertEquals(Refusal.RunsTheLive, onBreak.ask(by, ChatAsk.Block(another.id)).refusal(), "$by")
        }
        assertEquals(Refusal.RunsTheLive, onBreak.ask(Kind.Reciter.asker, ChatAsk.Block(another.id)).refusal())
        // One who holds the role and is not in this live runs nothing in it.
        val without = onBreak.go(another.asker, PresenceAsk.Leave)
        assertEquals(without, without.ask(Kind.Listener.asker, ChatAsk.Block(another.id)).done())
    }

    private fun whereAModeratorWrote(): LiveState =
        onBreak.go(Kind.Moderator.asker, ChatAsk.Write(MessageId("of-one-who-runs-it"), "بدأت الاستراحة"))
}
