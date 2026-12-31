package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A message that answers another, and one that names people (docs/specs/live-rules.md, "The chat"): what the rules
 * keep of them, what they let go, and what a phone is sent.
 */
class RepliesTest {

    private val live = Worlds.onBreak
    private val listener = Kind.Listener.asker
    private val speaker = Others.speaker
    private val reciter = Kind.Reciter.asker
    private val first = MessageId("first")
    private val answer = MessageId("answer")

    private fun LiveState.said(id: MessageId) = chat.messages.first { it.id == id }

    private fun LiveState.writes(text: String, vararg mentions: Mention, replyTo: MessageId? = null) =
        go(listener, ChatAsk.Write(answer, text, replyTo, mentions.toList())).said(answer)

    @Test
    fun `a message keeps what it answers and whom it names and everybody is sent both`() {
        val omar = Mention(reciter.id, start = 0, length = 5)
        val now = live.go(speaker, ChatAsk.Write(first, "ما معنى الآية"))
            .go(listener, ChatAsk.Write(answer, "@عمر نعم", first, listOf(omar)))
        assertEquals(first, now.said(answer).replyTo)
        assertEquals(listOf(omar), now.said(answer).mentions)
        for (viewer in listOf(reciter, speaker, listener, Kind.Visitor.asker, Kind.Moderator.asker)) {
            val cut = now.seenBy(viewer)
            assertTrue(cut.replies, "the service says it knows them")
            val sent = cut.messages.first { it.id == answer }
            assertEquals(first to listOf(omar), sent.replyTo to sent.mentions, viewer.id.value)
        }
        assertNull(now.said(first).replyTo)
    }

    @Test
    fun `an answer to a message that is gone is written all the same`() {
        val now = live.go(listener, ChatAsk.Write(answer, "نعم", replyTo = MessageId("nowhere")))
        assertEquals(MessageId("nowhere"), now.said(answer).replyTo)
        val gone = live.go(speaker, ChatAsk.Write(first, "سؤال"))
            .go(listener, ChatAsk.Write(answer, "جواب", first))
            .go(speaker, ChatAsk.DeleteMessage(first))
        assertEquals(first, gone.said(answer).replyTo, "its answer stays, and a phone says the message is gone")
    }

    @Test
    fun `a name that does not stand in the words is let go and the message is written`() {
        val me = speaker.id
        assertEquals(emptyList(), live.writes("عمر نعم", Mention(me, 0, 3)).mentions, "no sign before it")
        assertEquals(emptyList(), live.writes("@عمر", Mention(me, 0, 5)).mentions, "longer than the words")
        assertEquals(emptyList(), live.writes("@عمر", Mention(me, -1, 2)).mentions)
        assertEquals(emptyList(), live.writes("@عمر", Mention(me, 0, 1)).mentions, "the sign alone names nobody")
        assertEquals(emptyList(), live.writes("@عمر", Mention(me, 0, Int.MAX_VALUE)).mentions)
        // One over another: the first stands.
        val two = live.writes("@عمر @سارة", Mention(me, 5, 5), Mention(me, 0, 6), Mention(me, 0, 4))
        assertEquals(listOf(Mention(me, 0, 6)), two.mentions)
        assertEquals("@عمر @سارة", two.text)
    }

    @Test
    fun `they are counted in the words after a line break has become a space`() {
        val said = live.writes("سطر\r\n@عمر", Mention(speaker.id, 5, 4), Mention(speaker.id, 4, 4))
        assertEquals("سطر @عمر", said.text)
        assertEquals(listOf(Mention(speaker.id, 4, 4)), said.mentions)
    }

    @Test
    fun `a message names five people at most and in the order of its words`() {
        val text = (1..7).joinToString(" ") { "@a$it" }
        val all = (0 until 7).map { Mention(PersonId("p$it"), it * 4, 3) }
        val kept = live.writes(text, *all.reversed().toTypedArray()).mentions
        assertEquals(all.take(LiveNumbers().mentionsInAMessage), kept)
    }

    @Test
    fun `one whose account is deleted is named by nobody and their name stays as words`() {
        val named = Mention(speaker.id, 0, 5)
        val now = live.go(speaker, ChatAsk.Write(first, "سؤال"))
            .go(listener, ChatAsk.Write(answer, "@سارة نعم", first, listOf(named, Mention(reciter.id, 6, 3))))
        val left = now.forget(speaker.id, now.asOf).state
        assertEquals("@سارة نعم", left.said(answer).text)
        assertFalse(left.said(answer).mentions.any { it.person == speaker.id })
        assertEquals(first, left.said(answer).replyTo)
        assertTrue(left.chat.messages.none { it.id == first })
    }
}
