package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * «أعجبني» and «لم يعجبني» of a message (docs/specs/live-rules.md, "The chat"; 30 December 2026): who may say them,
 * that a person holds one of the two at most, and what each phone is sent of them. Over the table's live, in which
 * one person liked the first message and another did not.
 */
class ReactionsTest {

    private val live = Worlds.onBreak
    private val listener = Kind.Listener.asker
    private val plain = Others.plain

    private fun LiveState.message(id: MessageId = plain): Message = chat.messages.first { it.id == id }
    private fun LiveState.sent(to: Asker, id: MessageId = plain): SeenMessage =
        seenBy(to).messages.first { it.id == id }

    @Test
    fun `a person holds one of the two at most and takes it back with nothing`() {
        val liked = live.go(listener, ChatAsk.React(plain, Reaction.Like))
        assertTrue(listener.id in liked.message().likes)
        assertEquals(live.message().likes.size + 1, liked.message().likes.size)

        // The other takes the first away.
        val disliked = liked.go(listener, ChatAsk.React(plain, Reaction.Dislike))
        assertFalse(listener.id in disliked.message().likes)
        assertTrue(listener.id in disliked.message().dislikes)

        val neither = disliked.go(listener, ChatAsk.React(plain, null))
        assertEquals(live.message(), neither.message(), "as it was before they pressed")
        assertTrue(neither.revision > live.revision, "and each step is a change phones are sent")
    }

    @Test
    fun `the same press twice is so already and never counts twice`() {
        val liked = live.go(listener, ChatAsk.React(plain, Reaction.Like))
        assertEquals(Refusal.AlreadySo, liked.ask(listener, ChatAsk.React(plain, Reaction.Like)).refusal())
        assertEquals(Refusal.AlreadySo, live.ask(listener, ChatAsk.React(plain, null)).refusal())
        assertEquals(Refusal.AlreadySo, live.ask(Others.reporter, ChatAsk.React(plain, Reaction.Like)).refusal())
    }

    @Test
    fun `nobody says it of their own message or of one that is not there or while the chat is off`() {
        val like = ChatAsk.React(plain, Reaction.Like)
        assertEquals(Refusal.NotYourOwn, live.ask(Others.writer, like).refusal())
        assertEquals(Refusal.NotYourOwn, live.ask(Others.writer, ChatAsk.React(plain, Reaction.Dislike)).refusal())
        val none = ChatAsk.React(MessageId("none"), Reaction.Like)
        assertEquals(Refusal.NoSuchMessage, live.ask(listener, none).refusal())
        val off = live.go(Kind.Reciter.asker, ChatAsk.CloseChat)
        assertEquals(Refusal.ChatClosed, off.ask(listener, like).refusal())
        // What was said of it stays while the chat is off, as the messages do.
        assertEquals(live.message(), off.message())
        val gone = live.go(Others.writer, ChatAsk.DeleteMessage(plain))
        assertEquals(Refusal.NoSuchMessage, gone.ask(listener, like).refusal())
    }

    @Test
    fun `everyone is sent how many liked and their own and only those who run the live how many did not`() {
        val liked = live.go(listener, ChatAsk.React(plain, Reaction.Like))
        for (kind in Kind.entries) {
            val view = Worlds.of(Phase.Break, kind).go(listener, ChatAsk.React(plain, Reaction.Like)).seenBy(kind.asker)
            val message = view.messages.firstOrNull { it.id == plain } ?: continue
            assertTrue(view.reactions)
            assertEquals(2, message.likes, "$kind")
            assertEquals(Reaction.Like.takeIf { kind == Kind.Listener }, message.mine, "$kind")
            assertEquals(1.takeIf { view.running != null }, message.dislikes, "$kind")
        }
        // The writer is sent how many liked, and never a count against them.
        assertEquals(2, liked.sent(Others.writer).likes)
        assertNull(liked.sent(Others.writer).dislikes)
        assertEquals(Reaction.Dislike, liked.sent(Others.speaker).mine)
        assertNull(liked.sent(Others.speaker).dislikes, "nor is one who did not like it sent how many did not")
    }

    @Test
    fun `nothing a phone is sent names who liked or who did not`() {
        val liker = Others.reporter.id.value
        val other = Others.speaker.id
        // The one who did not like it sits on the stage, and is named there: taken down, they are named nowhere.
        val moved = live.go(Kind.Moderator.asker, StageAsk.TakeDown(other))
        for (kind in Kind.entries) {
            val view = moved.seenBy(kind.asker)
            assertFalse(liker in view.toString(), "$kind is sent who liked")
            assertFalse(view.messages.any { other.value in it.toString() }, "$kind is sent who did not")
        }
    }

    @Test
    fun `one who leaves the live keeps what they said and one whose account is deleted does not`() {
        val left = live.go(Others.reporter, PresenceAsk.Leave)
        assertTrue(Others.reporter.id in left.message().likes)
        val forgotten = live.forget(Others.reporter.id, live.asOf).state
        assertFalse(Others.reporter.id in forgotten.message().likes)
        assertTrue(Others.speaker.id in forgotten.message().dislikes, "and nobody else's goes with it")
    }

    @Test
    fun `it hides nothing and tells nobody`() {
        val outcome = live.ask(listener, ChatAsk.React(plain, Reaction.Dislike))
        val done = outcome as Outcome.Done
        assertTrue(done.tell.isEmpty(), "each phone is sent its own cut of the message: ${done.tell}")
        assertFalse(done.state.isHidden(done.state.message()))
        // However many do not like it, it is read by all: only reports hide.
        val many = Kind.entries.filter { it.role.signedIn && it != Kind.Stopped && it != Kind.Removed }
            .filter { live.ask(it.asker, ChatAsk.React(plain, Reaction.Dislike)).refusal() == null }
            .fold(live) { now, kind -> now.go(kind.asker, ChatAsk.React(plain, Reaction.Dislike)) }
        assertTrue(many.message().dislikes.size >= LiveNumbers().reportsThatHide)
        assertTrue(many.seenBy(listener).messages.any { it.id == plain })
    }
}
