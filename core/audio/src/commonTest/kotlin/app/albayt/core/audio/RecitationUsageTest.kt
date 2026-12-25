package app.albayt.core.audio

import app.albayt.core.model.AyahKey
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * What the player tells for the usage counts (tracking plan, Q7): each recitation once at its start and once at its
 * end, with the time it sounded. The wish to play is not sound: an engine that a call silences, or that gave up on
 * its file, keeps the wish, and neither is counted as listening.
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

    @Test
    fun the_time_a_call_silences_the_sound_is_not_listened_and_the_recitation_goes_on() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        val player = player(Source(), engine, Choices { AyahKey(3, 3) }, usage)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 1_000)
        advanceTimeBy(3.minutes)

        // A call comes: the engine keeps the wish to play, and says that nothing is heard.
        engine.silenced = true
        advanceTimeBy(20.minutes)
        assertEquals(listOf("started ayah"), usage.told, "the recitation is still under way: nothing ends it here")
        assertTrue(player.state.value.playing, "the wish to play stands, so the button is still the pause")
        assertFalse(player.state.value.failed)
        assertEquals(1, engine.loads, "and nothing is fetched again")

        // The call is over, and the engine sounds again by itself.
        engine.silenced = false
        advanceTimeBy(2.minutes)
        player.stop()
        runCurrent()
        assertEquals("stopped User 5m", usage.told.last(), "three minutes before the call and two after it")
        assertTrue(usage.listened in 5.minutes..5.minutes + 2.seconds, "${usage.listened}")
    }

    @Test
    fun a_sound_the_engine_gives_up_on_ends_the_recitation_as_an_error_once_with_the_time_it_sounded() = runAppTest {
        val engine = Engine()
        val source = Source()
        val usage = Usage()
        val player = player(source, engine, Choices { AyahKey(3, 3) }, usage)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 1_000)
        advanceTimeBy(2.minutes)

        // The file is lost in its middle: the engine goes idle on its error, and keeps the wish to play.
        engine.broken = true
        advanceTimeBy(30.minutes)
        assertEquals(
            listOf("started ayah", "stopped Error 2m"),
            usage.told,
            "one end, an error, and none of the silent half hour in its time",
        )
        assertTrue(usage.listened in 2.minutes..2.minutes + 2.seconds, "${usage.listened}")
        assertFalse(engine.playing, "the wish to play ends with it: nothing sounds by itself later")
        assertEquals(listOf(2), source.asked, "and nothing is tried again by itself")
        assertEquals(1, engine.loads)

        player.stop()
        runCurrent()
        assertEquals(2, usage.told.size, "closing a player that had failed stops nothing")
    }

    @Test
    fun a_file_that_cannot_be_opened_is_an_error_with_no_time_and_asking_again_is_a_recitation_of_its_own() =
        runAppTest {
            val engine = Engine().apply { opens = false }
            val usage = Usage()
            val player = player(Source(), engine, usage = usage)
            player.playAyah(AyahKey(2, 1))
            advanceTimeBy(10.minutes)
            assertEquals(listOf("started ayah", "stopped Error 0m"), usage.told, "ten minutes of wishing are no sound")

            engine.opens = true
            player.resume()
            runCurrent()
            at(engine, 1_000)
            assertEquals(listOf("started ayah", "stopped Error 0m", "started ayah"), usage.told)
            assertEquals(2, engine.loads, "the file the engine gave up on is fetched anew")
            assertFalse(player.state.value.failed)
            assertTrue(engine.playing)
        }
}
