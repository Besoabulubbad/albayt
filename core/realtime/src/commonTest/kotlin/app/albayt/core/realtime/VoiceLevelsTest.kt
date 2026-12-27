package app.albayt.core.realtime

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * How loud a voice is and how an eye is shown it (docs/specs/realtime.md, "How loud each voice is"), by numbers and
 * with no sound: the scale, the easing step by step, and that what is drawn from it stops when nothing changes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VoiceLevelsTest {

    private val reciter = VoiceName("reciter")
    private val other = VoiceName("other")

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

    @Test
    fun `it rises with a voice at once and falls after it slowly`() {
        val ease = VoiceEase()
        val up = List(4) { ease.next(mapOf(reciter to 1f)).getValue(reciter) }
        assertTrue(up[0] >= 0.5f, "half of the way in the first step: $up")
        assertTrue(up[2] >= 0.9f, "nine tenths of it in three steps, 120 ms: $up")

        val down = List(60) { ease.next(emptyMap())[reciter] ?: 0f }
        assertTrue(down[5] >= 0.4f, "a breath of a quarter of a second leaves it up: ${down[5]}")
        assertTrue(down.zipWithNext().all { (a, b) -> b <= a }, "it only goes down: $down")
        assertEquals(0f, down.last(), "and is gone in the end")
        assertTrue(ease.isAt(emptyMap()))
    }

    @Test
    fun `a long note holds although its loudness trembles`() {
        val ease = VoiceEase()
        repeat(20) { ease.next(mapOf(reciter to 0.8f)) }
        // A recitation's held note: its measure swings by a third from one step to the next.
        val note = List(50) { step -> if (step % 3 == 0) 0.5f else 0.8f }
        val drawn = note.map { ease.next(mapOf(reciter to it)).getValue(reciter) }
        assertTrue(drawn.max() - drawn.min() <= 0.05f, "it stays within a twentieth: ${drawn.min()} to ${drawn.max()}")
    }

    @Test
    fun `each voice is eased by itself, and one that is silent is not there`() {
        val ease = VoiceEase()
        repeat(20) { ease.next(mapOf(reciter to 0.6f, other to 0.2f)) }
        assertEquals(mapOf(reciter to 0.6f, other to 0.2f), ease.next(mapOf(reciter to 0.6f, other to 0.2f)))
        repeat(80) { ease.next(mapOf(other to 0.2f)) }
        assertEquals(mapOf(other to 0.2f), ease.next(mapOf(other to 0.2f)))
    }

    @Test
    fun `a page is given a change at most twenty-five times a second, and none while nothing changes`() = runTest {
        val levels = MutableStateFlow(emptyMap<VoiceName, Float>())
        val drawn = mutableListOf<Pair<Long, Map<VoiceName, Float>>>()
        backgroundScope.launch { levels.eased().collect { drawn += currentTime to it } }
        runCurrent()
        assertEquals(listOf(0L to emptyMap()), drawn, "a page has its rest to draw at once")
        advanceTimeBy(60.seconds)
        assertEquals(1, drawn.size, "a silent minute draws nothing")

        levels.value = mapOf(reciter to 0.7f)
        advanceTimeBy(10.seconds)
        val rising = drawn.drop(1)
        assertEquals(mapOf(reciter to 0.7f), rising.last().second)
        assertTrue(rising.size <= 8, "a voice that holds its level is drawn no more once it is there: ${rising.size}")
        assertTrue(rising.zipWithNext().all { (a, b) -> b.first - a.first >= 40 })

        val before = drawn.size
        levels.value = emptyMap()
        advanceTimeBy(10.seconds)
        assertEquals(emptyMap(), drawn.last().second)
        assertTrue(drawn.size - before in 5..40, "it goes down by steps and rests: ${drawn.size - before}")
    }
}
