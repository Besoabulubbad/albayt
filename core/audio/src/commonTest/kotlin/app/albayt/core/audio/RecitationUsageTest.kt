package app.albayt.core.audio

import app.albayt.core.model.AyahKey
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * What the player tells for the usage counts (tracking plan, Q7): each recitation once at its start and once at its
 * end.
 */
class RecitationUsageTest {

    @Test
    fun a_recitation_is_told_once_when_it_starts_and_once_when_it_is_over_with_why() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        val choices = Choices().apply { timer = SleepTimer.Fifteen }
        val player = player(Source(), engine, choices, usage)

        player.playFrom(AyahKey(2, 3))
        runCurrent()
        player.pause()
        player.resume()
        player.skip(forward = false)
        runCurrent()
        assertEquals(listOf("started ayah"), usage.told, "pausing, playing on and skipping are inside it")
        at(engine, TWENTY_S)
        at(engine, THIRTY_S)
        assertEquals(listOf("started ayah", "stopped Finished 0m"), usage.told)
        player.stop()
        runCurrent()
        assertEquals(2, usage.told.size, "closing a player that had finished stops nothing")

        usage.told.clear()
        player.playRange(AyahKey(2, 1), AyahKey(2, 2))
        runCurrent()
        player.stop()
        runCurrent()
        player.stop()
        assertEquals(listOf("started selection", "stopped User 0m"), usage.told)

        usage.told.clear()
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        player.playFrom(AyahKey(3, 1))
        runCurrent()
        assertEquals(listOf("started ayah", "stopped User 0m", "started ayah"), usage.told, "one in place of another")
        advanceTimeBy(15.minutes)
        at(engine, TEN_S)
        assertTrue(usage.told.last().startsWith("stopped SleepTimer"), usage.told.last())

        usage.told.clear()
        player.resume()
        runCurrent()
        assertEquals(listOf("started ayah"), usage.told, "play after an end is a recitation of its own")
    }

    @Test
    fun a_recitation_that_cannot_be_fetched_is_told_as_an_error_and_stopping_it_adds_nothing() = runAppTest {
        val usage = Usage()
        val player = player(Source(failing = true), Engine(), usage = usage)
        player.playAyah(AyahKey(1, 1))
        runCurrent()
        player.stop()
        runCurrent()
        assertEquals(listOf("started ayah", "stopped Error 0m"), usage.told)
    }

    @Test
    fun the_time_listened_is_the_time_it_sounded() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        val player = player(Source(), engine, Choices { AyahKey(3, 3) }, usage)
        player.playFrom(AyahKey(2, 1))
        runCurrent()

        // Two minutes of waiting for the sound, six of sound, half an hour paused, one more of sound.
        engine.waiting = true
        advanceTimeBy(2.minutes)
        engine.waiting = false
        at(engine, 1_000)
        advanceTimeBy(6.minutes)
        player.pause()
        advanceTimeBy(30.minutes)
        player.resume()
        at(engine, 2_000)
        advanceTimeBy(1.minutes)
        player.stop()
        runCurrent()
        assertEquals("stopped User 7m", usage.told.last())
        assertTrue(usage.listened in 7.minutes..7.minutes + 2.seconds, "${usage.listened}")
    }
}
