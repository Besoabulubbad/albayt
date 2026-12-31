package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.model.AyahKey
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.SoundFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * A recitation whose connection fails is held and goes on by itself (docs/specs/errors.md, "Solve it first",
 * version 3): what is said meanwhile, where it goes on from, and when it does not.
 */
class HeldForAConnectionTest {
    private val connected = MutableStateFlow(true)
    private val source = Source()
    private val engine = Engine()
    private val usage = Usage()
    private val choices = Choices()
    private lateinit var clock: Clock

    private fun TestScope.player(): RecitationPlayer {
        clock = Clock(testScheduler)
        return RecitationPlayer(
            source,
            engine,
            backgroundScope,
            tickMs = TICK,
            choices = choices,
            clock = clock,
            usage = usage,
            connected = connected,
        )
    }

    private fun TestScope.wait(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    /** The connection goes in the middle of the surah's second ayah. */
    private fun TestScope.cut(player: RecitationPlayer) {
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 5_000)
        at(engine, 14_000)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        connected.value = false
        engine.why = SoundFailure.ConnectionLost
        engine.opens = false
        engine.broken = true
        wait(TICK + 1)
    }

    private fun TestScope.back() {
        engine.opens = true
        connected.value = true
        wait(TICK + 1)
    }

    @Test
    fun a_connection_lost_holds_the_recitation_and_it_goes_on_from_its_ayah() = runTest {
        val player = player()
        cut(player)
        val held = player.state.value
        assertEquals(SoundFailure.ConnectionLost, held.held)
        assertTrue(held.playing && held.loading && !held.failed, "still under way, and waiting")
        assertEquals(AyahKey(2, 2), held.current, "the page stays")
        assertEquals(listOf("started ayah"), usage.told, "one recitation")

        wait(60_000)
        val loads = engine.loads
        assertEquals(1, loads, "nothing is tried while there is no connection")
        back()
        val on = player.state.value
        assertNull(on.held)
        assertTrue(on.playing && !on.loading && !on.failed)
        assertEquals(AyahKey(2, 2), on.current)
        assertEquals(TEN_S, engine.seeks.last(), "from the ayah's beginning")
        assertEquals(listOf("started ayah"), usage.told)

        player.stop()
        runCurrent()
        assertTrue(usage.listened < 10.seconds, "the silence is not counted: ${usage.listened}")
    }

    @Test
    fun a_recitation_asked_for_with_no_connection_begins_when_there_is_one() = runTest {
        connected.value = false
        source.failing = true
        val player = player()
        player.playRange(AyahKey(2, 2), AyahKey(2, 3))
        runCurrent()
        assertEquals(SoundFailure.NoConnection, player.state.value.held)
        assertFalse(player.state.value.failed)
        source.failing = false
        back()
        assertNull(player.state.value.held)
        assertEquals(TEN_S, engine.seeks.last())
        assertTrue(engine.playing)
    }

    @Test
    fun after_a_few_minutes_it_is_over_and_says_so_and_a_late_connection_starts_nothing() = runTest {
        val player = player()
        cut(player)
        wait(4.minutes.inWholeMilliseconds)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.held)
        wait(1.minutes.inWholeMilliseconds)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
        assertNull(player.state.value.held)
        assertFalse(player.state.value.playing || player.state.value.loading)
        assertEquals("stopped Error 0m", usage.told.last())
        val plays = engine.plays
        back()
        wait(60_000)
        assertEquals(plays, engine.plays)
    }

    @Test
    fun a_phone_that_slept_through_the_wait_does_not_begin_to_recite() = runTest {
        val player = player()
        cut(player)
        clock.ahead = 1.hours
        val plays = engine.plays
        back()
        assertEquals(plays, engine.plays)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
    }

    @Test
    fun a_pause_ends_the_waiting_and_play_asks_again() = runTest {
        val player = player()
        cut(player)
        player.pause()
        runCurrent()
        assertEquals(SoundFailure.ConnectionLost, player.state.value.failure)
        val plays = engine.plays
        back()
        assertEquals(plays, engine.plays, "a pause is a pause")
        player.resume()
        wait(TICK + 1)
        assertTrue(player.state.value.playing && !player.state.value.failed)
        assertEquals(TEN_S, engine.seeks.last())
    }

    @Test
    fun a_stop_ends_the_waiting() = runTest {
        val player = player()
        cut(player)
        player.stop()
        back()
        assertFalse(player.state.value.active)
        assertFalse(engine.playing)
        assertEquals("stopped User 0m", usage.told.last())
    }

    @Test
    fun a_sleep_timer_that_runs_out_meanwhile_ends_it() = runTest {
        choices.timer = SleepTimer.entries.first { it.minutes > 0 }
        val player = player()
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        wait(choices.timer.minutes.minutes.inWholeMilliseconds - 60_000)
        connected.value = false
        engine.why = SoundFailure.ConnectionLost
        engine.broken = true
        wait(TICK + 1)
        assertEquals(SoundFailure.ConnectionLost, player.state.value.held)
        wait(61_000)
        assertNull(player.state.value.held)
        assertFalse(player.state.value.playing)
        val plays = engine.plays
        back()
        assertEquals(plays, engine.plays, "nothing begins in the night")
    }

    @Test
    fun with_a_connection_all_the_while_it_is_tried_twice_more_and_then_fails() = runTest {
        source.failing = true
        val player = player()
        player.playAyah(AyahKey(2, 1))
        runCurrent()
        assertEquals(1, source.asked.size)
        assertNull(player.state.value.held, "nothing is said of a short try")
        assertTrue(player.state.value.loading)
        wait(2_001)
        assertEquals(2, source.asked.size)
        wait(4_001)
        assertEquals(3, source.asked.size)
        assertEquals(SoundFailure.NoConnection, player.state.value.failure)
        wait(60_000)
        assertEquals(3, source.asked.size)
    }

    @Test
    fun a_second_try_that_works_says_nothing() = runTest {
        source.failing = true
        val player = player()
        player.playAyah(AyahKey(2, 1))
        runCurrent()
        source.failing = false
        wait(2_001 + TICK)
        assertTrue(player.state.value.playing && !player.state.value.loading)
        assertEquals(listOf("started ayah"), usage.told)
    }

    @Test
    fun only_a_connection_is_waited_for() = runTest {
        connected.value = false
        source.failing = true
        source.error = AppError.Remote(503)
        val player = player()
        player.playAyah(AyahKey(2, 1))
        runCurrent()
        assertEquals(SoundFailure.Service(503), player.state.value.failure)
        assertNull(player.state.value.held)
    }

    /** The kept file breaks in the middle of the surah's second ayah. */
    private fun TestScope.damage(player: RecitationPlayer, opens: Boolean = true) {
        source.onPhone = true
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 5_000)
        at(engine, 14_000)
        engine.why = SoundFailure.File
        engine.opens = opens
        engine.broken = true
        wait(TICK + 1)
    }

    @Test
    fun a_damaged_file_on_the_phone_gives_way_to_the_network_and_is_said_once() = runTest {
        val player = player()
        damage(player)
        wait(TICK)
        assertEquals(listOf(2), source.damaged)
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(TEN_S, engine.seeks.last(), "from the ayah's beginning")
        assertTrue(player.state.value.playing && !player.state.value.failed)
        assertEquals(listOf("started ayah"), usage.told)
    }

    @Test
    fun a_damaged_file_with_no_connection_is_said_and_not_waited_for() = runTest {
        connected.value = false
        val player = player()
        damage(player)
        assertEquals(listOf(2), source.damaged)
        assertEquals(SoundFailure.File, player.state.value.failure)
        assertNull(player.state.value.held)
    }

    @Test
    fun a_file_that_stays_damaged_is_not_tried_without_end() = runTest {
        source.another = false
        val player = player()
        damage(player, opens = false)
        wait(60_000)
        assertEquals(1, source.damaged.size)
        assertTrue(source.asked.size <= 2, "asked ${source.asked.size} times")
        assertEquals(SoundFailure.File, player.state.value.failure)
    }

    @Test
    fun play_from_the_lock_screen_after_a_failure_is_followed_and_begins_at_its_ayah() = runTest {
        val player = player()
        cut(player)
        wait(6.minutes.inWholeMilliseconds)
        assertTrue(player.state.value.failed)
        back()
        engine.play()
        wait(2 * TICK + 2)
        assertTrue(player.state.value.playing && !player.state.value.failed)
        assertEquals(TEN_S, engine.seeks.last(), "not from the file's beginning")
    }
}
