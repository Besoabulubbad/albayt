package app.albayt.firebase.rules

import app.albayt.core.live.VoiceAnswer
import app.albayt.core.live.VoiceNumbers
import app.albayt.core.live.VoiceOrderKind
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The edge says of the service's orders what the rules say, and nothing of its own (ADR 0059). */
class OrdersEdgeTest {

    @Test
    fun `every kind of order crosses by its name with what the rules say of it`() {
        val said = read(voiceOrderKinds())
        assertContentEquals(VoiceOrderKind.entries.map { it.name }.toTypedArray(), names(said))
        for (kind in VoiceOrderKind.entries) {
            val one = said[kind.name]
            assertEquals(kind.namesAPerson, one.person.unsafeCast<Boolean>(), kind.name)
            assertEquals(kind.carriesANumber, one.number.unsafeCast<Boolean>(), kind.name)
            assertEquals(kind.carriesAPlace, one.place.unsafeCast<Boolean>(), kind.name)
            assertEquals(kind.undoneBy?.name, one.undoneBy.unsafeCast<String?>(), kind.name)
        }
        assertContentEquals(VoiceAnswer.entries.map { it.name }.toTypedArray(), voiceAnswers())
    }

    @Test
    fun `the numbers cross in milliseconds and the two questions are the rules' own`() {
        val numbers = VoiceNumbers()
        val said = read(voiceNumbers())
        assertEquals(6, names(said).size)
        assertEquals(numbers.answeredWithin.inWholeMilliseconds.toDouble(), said.answeredWithin.unsafeCast<Double>())
        assertEquals(numbers.signInFor.inWholeMilliseconds.toDouble(), said.signInFor.unsafeCast<Double>())
        val age = said.carriedOutWithin.unsafeCast<Double>()
        assertFalse(orderTooOld(AT, AT + age))
        assertTrue(orderTooOld(AT, AT + age + 1))
        val silent = said.silentAfter.unsafeCast<Double>()
        assertTrue(voiceIsThere(AT, AT + silent))
        assertFalse(voiceIsThere(AT, AT + silent + 1))
        assertFalse(voiceIsThere(null, AT))
    }

    private companion object {
        const val AT = 1_800_000_000_000.0
    }
}
