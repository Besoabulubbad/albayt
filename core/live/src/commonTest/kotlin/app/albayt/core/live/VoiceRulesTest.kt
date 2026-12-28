package app.albayt.core.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/** The rules of the service's orders to the voice server (ADR 0059; docs/specs/realtime.md). */
class VoiceRulesTest {

    private val numbers = VoiceNumbers()

    @Test
    fun `an order is about the room or about one person and two carry a number and one the place`() {
        val people = setOf(
            VoiceOrderKind.GiveLeave,
            VoiceOrderKind.TakeLeave,
            VoiceOrderKind.Mute,
            VoiceOrderKind.Remove,
            VoiceOrderKind.SetPlace,
        )
        assertEquals(people, VoiceOrderKind.entries.filter { it.namesAPerson }.toSet())
        assertEquals(
            setOf(VoiceOrderKind.MakeRoom, VoiceOrderKind.SetWord),
            VoiceOrderKind.entries.filter { it.carriesANumber }.toSet(),
        )
        assertEquals(listOf(VoiceOrderKind.SetPlace), VoiceOrderKind.entries.filter { it.carriesAPlace })
        assertTrue(VoiceOrderKind.entries.none { it.namesAPerson && it.carriesANumber })
    }

    @Test
    fun `what opens something is undone when it got no answer and what closes something is not`() {
        val undone = VoiceOrderKind.entries.associateWith { it.undoneBy }.filterValues { it != null }
        assertEquals(
            mapOf(
                VoiceOrderKind.MakeRoom to VoiceOrderKind.CloseRoom,
                VoiceOrderKind.GiveLeave to VoiceOrderKind.TakeLeave,
            ),
            undone.mapValues { it.value!! },
        )
        // What undoes another is about the same thing, and needs no undoing of its own.
        for ((kind, undoing) in undone) {
            assertEquals(kind.namesAPerson, undoing!!.namesAPerson)
            assertNull(undoing.undoneBy)
        }
    }

    @Test
    fun `an order is too old from the moment after its age and never carried out past the service's patience`() {
        assertFalse(numbers.tooOld(START, START))
        assertFalse(numbers.tooOld(START, START + numbers.carriedOutWithin))
        assertTrue(numbers.tooOld(START, START + numbers.carriedOutWithin + 1.milliseconds))
        // Written on a clock a little ahead of the reader's: it is not old.
        assertFalse(numbers.tooOld(START + 1.milliseconds, START))
        assertTrue(numbers.carriedOutWithin < numbers.answeredWithin, "nothing is carried out after it was given up")
    }

    @Test
    fun `the program is there while its last word is recent and not when it never spoke`() {
        assertFalse(numbers.isThere(null, START))
        assertTrue(numbers.isThere(START, START))
        assertTrue(numbers.isThere(START, START + numbers.silentAfter))
        assertFalse(numbers.isThere(START, START + numbers.silentAfter + 1.milliseconds))
        assertTrue(numbers.silentAfter > numbers.aliveEvery * 2, "one word missed is not silence")
        assertTrue(numbers.orderKeptFor > numbers.answeredWithin, "no order goes while it is waited for")
    }
}
