package app.albayt.core.live

import app.albayt.core.live.crossing.asTree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** An account deleted while a live runs leaves nothing of its person in it ([forget]). */
class ForgettingTest {

    private fun LiveState.names(person: PersonId): Boolean = names(asTree(), person.value)

    /** Whether [id] stands anywhere in what is kept, as a key or as a value: a role has a kind's name, and is none. */
    private fun names(kept: Any?, id: String): Boolean = when (kept) {
        is Map<*, *> -> id in kept.keys || (kept - "role").values.any { names(it, id) }
        is Collection<*> -> kept.any { names(it, id) }
        else -> kept == id
    }

    @Test
    fun `nothing of any person stays in any phase but the live of its own reciter`() {
        val people = Kind.entries.map { it.id } + Others.speaker.id + Others.writer.id + Others.reporter.id
        for (phase in listOf(Phase.Reciting, Phase.Break, Phase.ReciterAway, Phase.AfterChat)) {
            val live = Worlds.of(phase)
            for (person in people - Kind.Reciter.id) {
                val left = live.forget(person, live.asOf)
                assertFalse(left.state.names(person), "$person in $phase")
                if (live.names(person)) assertTrue(left.state.revision > live.revision, "$person in $phase")
            }
        }
    }

    @Test
    fun `their messages and seat are told gone with no word of whose and a place they set stays`() {
        val live = Worlds.onBreak
        val writer = live.forget(Others.writer.id, live.asOf)
        assertEquals(
            listOf(everyone(Notice.MessageGone(Others.plain)), everyone(Notice.MessageGone(Others.reported))),
            writer.tell,
        )
        assertTrue(writer.state.chat.messages.isEmpty())
        val speaker = live.forget(Others.speaker.id, live.asOf)
        assertEquals(listOf(everyone(Notice.StageChanged)), speaker.tell)
        assertNull(speaker.state.seatOf(Others.speaker.id))
        val handUp = live.forget(Kind.HandUp.id, live.asOf)
        assertNull(handUp.state.handOf(Kind.HandUp.id))
        assertEquals(emptyList(), handUp.tell)
        val moved = Worlds.reciting.go(Kind.Moderator.asker, PlaceAsk.MovePlace(OTHER_AYAH))
        assertEquals(OTHER_AYAH, moved.forget(Kind.Moderator.id, moved.asOf).state.shownToListeners)
        // A report of theirs is taken back with them: at two of three, a hidden message would show again.
        val reporter = live.forget(Others.reporter.id, live.asOf).state
        assertTrue(reporter.chat.messages.all { it.reports.isEmpty() } && reporter.chat.reportedPeople.isEmpty())
    }

    @Test
    fun `a live whose reciter deleted his account ends and one that has not begun is not this rule's`() {
        val live = Worlds.reciting
        val left = live.forget(Kind.Reciter.id, live.asOf)
        assertEquals(Phase.Ended, left.state.phase)
        assertEquals(EndReason.ReciterAway, left.state.endReason)
        assertEquals(everyone(Notice.Ended(EndReason.ReciterAway, chatKept = false)), left.tell.first())
        val scheduled = Worlds.of(Phase.Scheduled)
        assertEquals(scheduled, scheduled.forget(Kind.Reciter.id, scheduled.asOf).state)
    }
}
