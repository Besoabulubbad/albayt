package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The guard against one person who floods the chat (docs/specs/live-rules.md, "The chat"). */
class ChatGuardTest {

    private val reciter = Kind.Reciter.asker
    private val listener = Kind.Listener.asker
    private val speaker = Kind.Speaker.asker

    private fun LiveState.with(vararg who: Asker): LiveState =
        who.fold(this) { live, one -> live.go(one, PresenceAsk.Enter()) }

    @Test
    fun `one who floods the chat is told to slow down after ten messages in fifteen seconds and nobody else is`() {
        fun LiveState.writes(by: Asker, id: String, after: Duration = Duration.ZERO) =
            ask(by, ChatAsk.Write(MessageId(id), "x"), after)
        var live = begun().with(listener).with(speaker).go(reciter, ChatAsk.OpenChat)
        val numbers = live.numbers
        assertEquals(10 to 15.seconds, numbers.messagesAtOnce to numbers.messagesWithin)
        // A second between them: the tenth is written nine seconds after the first, and the eleventh is too many.
        repeat(10) { live = live.writes(listener, "m$it", after = if (it == 0) Duration.ZERO else 1.seconds).done() }
        assertEquals(Refusal.TooSoon, live.writes(listener, "one more").refusal())
        assertEquals(Refusal.TooSoon, live.writes(listener, "one more", after = 5.9.seconds).refusal())
        // Everybody else writes on, meanwhile.
        assertNull(live.writes(speaker, "theirs").refusal())
        assertNull(live.writes(reciter, "his").refusal())
        // One of the ten that is sent again, its answer lost, is there already and is no flood.
        assertEquals(Refusal.AlreadySo, live.writes(listener, "m3").refusal())
        // Deleting is no way round it, whoever deletes.
        val less = live
            .go(listener, ChatAsk.DeleteMessage(MessageId("m9")))
            .go(reciter, ChatAsk.DeleteMessage(MessageId("m8")))
        assertEquals(Refusal.TooSoon, less.writes(listener, "one more").refusal())
        // Fifteen seconds after the first of the ten there is room for one, and for no second.
        val later = live.writes(listener, "one more", after = 6.seconds).done()
        assertEquals(Refusal.TooSoon, later.writes(listener, "and one").refusal())
        assertNull(later.writes(listener, "and one", after = 1.seconds).refusal())
        // Nothing older than that is kept of anybody.
        val quiet = later.writes(speaker, "much later", after = 60.seconds).done()
        assertEquals(setOf(speaker.id), quiet.chat.lately.keys)
        assertTrue(later.go(reciter, StateAsk.End()).chat.lately.isEmpty())
    }

    @Test
    fun `whoever simply talks is never told to slow down`() {
        // Five short answers in five seconds, a breath, and so on for ten minutes: faster than anybody talks.
        var live = begun().with(listener).go(reciter, ChatAsk.OpenChat)
        repeat(60) { round ->
            repeat(5) { n ->
                val after = if (n == 0) 6.seconds else 1.seconds
                live = live.ask(listener, ChatAsk.Write(MessageId("r$round-$n"), "آمين"), after).done()
            }
        }
        assertEquals(300, live.chat.messages.size)
    }
}
