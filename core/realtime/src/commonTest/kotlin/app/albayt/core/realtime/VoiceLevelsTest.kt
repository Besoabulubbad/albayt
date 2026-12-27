package app.albayt.core.realtime

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals

/** How loud a voice is said to be (docs/specs/realtime.md, "How loud each voice is"), by numbers and with no sound. */
class VoiceLevelsTest {

    private fun decibels(down: Int) = 10.0.pow(-down / 20.0)

    @Test
    fun `loudness goes by decibels, from a quiet room to a voice raised close to the microphone`() {
        assertEquals(0f, loudnessOf(0.0), "no sound at all")
        assertEquals(0f, loudnessOf(decibels(60)))
        assertEquals(0f, loudnessOf(decibels(50)), 0.001f)
        assertEquals(0.5f, loudnessOf(decibels(30)), 0.001f)
        assertEquals(1f, loudnessOf(decibels(10)), 0.001f)
        assertEquals(1f, loudnessOf(1.0), "never more than 1")
    }
}
