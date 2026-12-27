package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** What the voice server is told so that it lets be heard whom the live lets be heard ([voiceFollows]). */
class VoiceFollowsTest {

    private val reciter = Kind.Reciter.asker
    private val moderator = Kind.Moderator.asker
    private val speaker = Kind.Speaker.asker
    private val other = Others.speaker

    /** The orders between two moments of a live, and who holds the leave after them. */
    private fun Pair<LiveState, LiveState>.with(holders: Set<PersonId> = emptySet()): VoiceFollowing =
        second.voiceFollows(first, holders)

    private fun of(kind: VoiceOrderKind, person: PersonId) = VoiceNeed(kind, person)

    /** Two people sit on the stage of a break; [other]'s microphone is open. */
    private val onBreak = Worlds.onBreak

    @Test
    fun `the reciter who begins speaks by his pass and nothing is ordered`() {
        val said = (opened() to begun()).with()
        assertEquals(emptyList(), said.needs)
        assertEquals(setOf(reciter.id), said.holders)
    }

    @Test
    fun `a microphone that opens is given leave each time it does and never while it stays open`() {
        val opened = onBreak.go(speaker, StageAsk.OpenMic)
        val said = (onBreak to opened).with(setOf(reciter.id, other.id))
        assertEquals(listOf(of(VoiceOrderKind.GiveLeave, speaker.id)), said.needs)
        assertEquals(setOf(reciter.id, other.id, speaker.id), said.holders)
        val all = setOf(reciter.id, other.id, speaker.id)
        assertEquals(emptyList(), (opened to opened.wait(10.seconds)).with(all).needs)
        // Closed and opened again: it is asked for again, so that one whose leave was lost on the way can speak.
        val closed = opened.go(speaker, StageAsk.CloseMic)
        assertEquals(emptyList(), (opened to closed).with(all).needs)
        assertEquals(said.needs, (closed to closed.go(speaker, StageAsk.OpenMic)).with(all).needs)
    }

    @Test
    fun `at play leave is taken from everyone who holds it but the reciter and from one who is muted too`() {
        val muted = onBreak.go(speaker, StageAsk.OpenMic).go(moderator, StageAsk.Mute(speaker.id))
        assertEquals(emptyList(), (onBreak to muted).with(setOf(reciter.id, other.id, speaker.id)).needs)
        val playing = muted.go(reciter, StateAsk.Resume)
        val said = (muted to playing).with(setOf(reciter.id, other.id, speaker.id))
        assertEquals(
            setOf(of(VoiceOrderKind.TakeLeave, other.id), of(VoiceOrderKind.TakeLeave, speaker.id)),
            said.needs.toSet(),
        )
        assertEquals(setOf(reciter.id), said.holders)
    }

    @Test
    fun `leave goes with the seat and with the person`() {
        val held = setOf(reciter.id, other.id)
        val taken = listOf(of(VoiceOrderKind.TakeLeave, other.id))
        assertEquals(taken, (onBreak to onBreak.go(other, StageAsk.ComeDown)).with(held).needs)
        assertEquals(taken, (onBreak to onBreak.go(moderator, StageAsk.TakeDown(other.id))).with(held).needs)
        assertEquals(taken, (onBreak to onBreak.go(other, PresenceAsk.Leave)).with(held).needs)
        // A dropped speaker keeps the seat for as long as the phone tries, and loses it after.
        val dropped = onBreak.drop(other)
        assertEquals(emptyList(), (onBreak to dropped).with(held).needs)
        assertEquals(taken, (dropped to dropped.wait(31.seconds)).with(held).needs)
    }

    @Test
    fun `a person removed from the live is put out of its room whether or not they spoke`() {
        val listener = Kind.Listener.asker
        val out = onBreak.go(moderator, StageAsk.Remove(listener.id))
        assertEquals(
            listOf(of(VoiceOrderKind.Remove, listener.id)),
            (onBreak to out).with(setOf(reciter.id, other.id)).needs,
        )
        val both = onBreak.go(moderator, StageAsk.Remove(other.id))
        val said = (onBreak to both).with(setOf(reciter.id, other.id))
        assertEquals(listOf(of(VoiceOrderKind.Remove, other.id)), said.needs)
        assertEquals(setOf(reciter.id), said.holders)
    }

    @Test
    fun `a reciter who is away is not heard and speaks by a new pass when he returns`() {
        val away = Worlds.reciterAway
        val said = (onBreak to away).with(setOf(reciter.id, other.id))
        assertEquals(listOf(of(VoiceOrderKind.TakeLeave, reciter.id)), said.needs)
        assertEquals(setOf(other.id), said.holders)
        val back = (away to away.go(reciter, PresenceAsk.Enter())).with(setOf(other.id))
        assertEquals(emptyList(), back.needs)
        assertEquals(setOf(reciter.id, other.id), back.holders)
    }

    @Test
    fun `the reciter who closes his microphone keeps his leave and loses it when he is away`() {
        // It came with his pass: he opens again with nothing asked of the voice server.
        val live = begun().go(moderator, PresenceAsk.Enter())
        val closed = live.go(reciter, StageAsk.CloseMic)
        val said = (live to closed).with(setOf(reciter.id))
        assertEquals(VoiceFollowing(emptyList(), setOf(reciter.id)), said)
        assertEquals(emptyList(), (closed to closed.go(reciter, StageAsk.OpenMic)).with(said.holders).needs)
        // A break closes it and takes nothing; he is known to hold it also when he never opened it there.
        val back = closed.drop(reciter).wait(11.seconds).go(reciter, PresenceAsk.Enter())
        val inBreak = (closed to back).with(emptySet())
        assertEquals(VoiceFollowing(emptyList(), setOf(reciter.id)), inBreak)
        val away = back.drop(reciter).wait(11.seconds)
        assertEquals(listOf(of(VoiceOrderKind.TakeLeave, reciter.id)), (back to away).with(inBreak.holders).needs)
    }

    @Test
    fun `what was not carried out is owed again and a live that does not run owes nothing`() {
        val playing = onBreak.go(reciter, StateAsk.Resume)
        // The state did not change, and the leave is still held: it is asked for again.
        assertEquals(
            listOf(of(VoiceOrderKind.TakeLeave, other.id)),
            (playing to playing).with(setOf(reciter.id, other.id)).needs,
        )
        for (over in listOf(Worlds.afterChat, Worlds.ended)) {
            assertEquals(VoiceFollowing(emptyList(), emptySet()), (onBreak to over).with(setOf(reciter.id, other.id)))
        }
    }

    @Test
    fun `whatever is asked nobody but the reciter holds leave while he recites`() {
        val everyone = Worlds.onBreak.people.keys + Kind.Outsider.id
        val playing = Worlds.reciting
        val said = playing.voiceFollows(Worlds.onBreak, everyone)
        assertEquals(setOf(reciter.id), said.holders)
        assertTrue(said.needs.all { it.kind == VoiceOrderKind.TakeLeave })
        assertEquals(everyone - reciter.id, said.needs.map { it.person }.toSet())
    }
}
