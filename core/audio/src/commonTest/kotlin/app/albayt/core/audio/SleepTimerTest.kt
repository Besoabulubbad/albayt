package app.albayt.core.audio

import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * «مؤقت النوم» (design v10 Q5): a time on the clock after which the recitation stops at the end of the ayah being
 * recited, counted with the test's own time.
 */
class SleepTimerTest {

    @Test
    fun the_sleep_timer_stops_at_the_end_of_the_ayah_being_recited_and_says_why() = runAppTest {
        val engine = Engine()
        val choices = Choices { AyahKey(3, 3) }.apply { timer = SleepTimer.Fifteen }
        val player = player(Source(), engine, choices)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        assertEquals(15.minutes, player.sleepLeft.value)

        at(engine, 5_000)
        advanceTimeBy(15.minutes)
        runCurrent()
        assertEquals(true, engine.playing, "the time is up inside an ayah: it is heard to its end")
        assertNull(player.state.value.ended)
        assertEquals(Duration.ZERO, player.sleepLeft.value)

        at(engine, TEN_S)
        assertEquals(false, engine.playing)
        val state = player.state.value
        assertEquals(RecitationEnd.SleepTimer, state.ended)
        assertEquals(false, state.playing)
        assertEquals(false, state.failed)
        assertEquals(AyahKey(2, 1), state.current)
        assertNull(player.sleepLeft.value, "the count is over")
    }

    @Test
    fun play_after_the_timer_goes_on_from_the_next_ayah_and_counts_again() = runAppTest {
        val engine = Engine()
        val choices = Choices { AyahKey(3, 3) }.apply { timer = SleepTimer.Fifteen }
        val player = player(Source(), engine, choices)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        advanceTimeBy(15.minutes)
        at(engine, TEN_S)
        assertEquals(RecitationEnd.SleepTimer, player.state.value.ended)

        // Nothing starts it again but the person.
        advanceTimeBy(60.minutes)
        runCurrent()
        assertEquals(false, engine.playing)
        assertNull(player.sleepLeft.value)

        player.resume()
        runCurrent()
        assertEquals(TEN_S, engine.ms, "the next ayah, not the one that was heard")
        assertEquals(AyahKey(2, 2), player.state.value.current)
        assertNull(player.state.value.ended)
        assertEquals(15.minutes, player.sleepLeft.value)
    }

    @Test
    fun the_time_left_is_said_second_by_second_and_goes_when_the_person_stops() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine, Choices().apply { timer = SleepTimer.Thirty })
        assertNull(player.sleepLeft.value, "nothing counts before a recitation")
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        assertEquals(30.minutes, player.sleepLeft.value)
        advanceTimeBy(61.seconds)
        runCurrent()
        assertEquals(29.minutes - 1.seconds, player.sleepLeft.value)
        advanceTimeBy(500)
        runCurrent()
        assertEquals(29.minutes - 1.seconds, player.sleepLeft.value, "whole seconds, rounded up")

        player.stop()
        runCurrent()
        assertNull(player.sleepLeft.value, "stopping the recitation ends the count")
        advanceTimeBy(30.minutes)
        runCurrent()
        assertEquals(false, player.state.value.active)

        player.playFrom(AyahKey(2, 1))
        runCurrent()
        assertEquals(30.minutes, player.sleepLeft.value, "and it counts anew with the next recitation")
    }

    @Test
    fun the_timer_is_a_time_on_the_clock_and_holds_while_the_app_is_held() = runAppTest {
        val engine = Engine()
        val clock = Clock(testScheduler)
        val choices = Choices { AyahKey(3, 3) }.apply { timer = SleepTimer.Sixty }
        val player = player(Source(), engine, choices, clock = clock)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 1_000)

        // An hour passes on the clock while the app's own work stood still.
        clock.ahead = 60.minutes
        at(engine, 9_000)
        assertEquals(true, engine.playing, "still inside the ayah")
        at(engine, TEN_S)
        assertEquals(false, engine.playing)
        assertEquals(RecitationEnd.SleepTimer, player.state.value.ended)
    }

    @Test
    fun skipping_and_pausing_do_not_start_the_count_again() = runAppTest {
        val engine = Engine()
        val choices = Choices { AyahKey(3, 3) }.apply { timer = SleepTimer.Thirty }
        val player = player(Source(), engine, choices)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        advanceTimeBy(1.minutes)
        player.skip(forward = true)
        runCurrent()
        player.pause()
        advanceTimeBy(1.minutes)
        player.resume()
        runCurrent()
        assertEquals(28.minutes, player.sleepLeft.value, "the clock went on, also over the pause")
    }

    @Test
    fun a_timer_that_runs_out_over_a_pause_ends_quietly_and_counts_again_at_play() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        val choices = Choices { AyahKey(3, 3) }.apply { timer = SleepTimer.Fifteen }
        val player = player(Source(), engine, choices, usage)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 5_000)
        player.pause()
        advanceTimeBy(16.minutes)
        runCurrent()
        assertNull(player.sleepLeft.value)
        assertNull(player.state.value.ended, "it was silent already: it is paused, not ended")

        player.resume()
        at(engine, 6_000)
        assertEquals(15.minutes, player.sleepLeft.value, "a new count, from this play")
        at(engine, TEN_S)
        assertEquals(true, engine.playing, "the play is not cut at its first ayah's end")
        assertEquals(listOf("started ayah"), usage.told)
    }

    @Test
    fun the_timer_ends_a_repeated_ayah_and_a_selection_before_its_end() = runAppTest {
        val engine = Engine()
        val choices = Choices().apply { timer = SleepTimer.Fifteen }
        val player = player(Source(), engine, choices)
        player.cycleRepeat()
        player.playAyah(AyahKey(2, 2))
        runCurrent()
        at(engine, TWENTY_S)
        assertEquals(TEN_S, engine.ms, "repeated until the time is up")
        advanceTimeBy(15.minutes)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing)
        assertEquals(TWENTY_S, engine.ms, "not sent back to the ayah's start")
        assertEquals(RecitationEnd.SleepTimer, player.state.value.ended)
        player.cycleRepeat()
        player.cycleRepeat()

        player.playRange(AyahKey(2, 1), AyahKey(2, 3))
        runCurrent()
        advanceTimeBy(15.minutes)
        at(engine, TEN_S)
        assertEquals(RecitationEnd.SleepTimer, player.state.value.ended)
        player.resume()
        runCurrent()
        assertEquals(PlayScope.Range(AyahKey(2, 2), AyahKey(2, 3)), player.state.value.scope, "the rest of it")

        // Its own end, reached after the time ran out inside its last ayah, is its end.
        at(engine, 21_000)
        advanceTimeBy(15.minutes)
        at(engine, THIRTY_S)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
    }

    @Test
    fun a_timer_changed_while_reciting_counts_from_then_and_off_ends_the_count() = runAppTest {
        val engine = Engine()
        val choices = Choices { AyahKey(3, 3) }
        val player = player(Source(), engine, choices)
        player.sleepTimerChanged()
        runCurrent()
        assertNull(player.sleepLeft.value, "nothing is recited: nothing counts")

        player.playFrom(AyahKey(2, 1))
        runCurrent()
        assertNull(player.sleepLeft.value, "off")
        choices.timer = SleepTimer.Thirty
        player.sleepTimerChanged()
        runCurrent()
        assertEquals(30.minutes, player.sleepLeft.value)
        advanceTimeBy(5.minutes)
        choices.timer = SleepTimer.Fifteen
        player.sleepTimerChanged()
        runCurrent()
        assertEquals(15.minutes, player.sleepLeft.value, "from the moment of the choice")
        choices.timer = SleepTimer.Off
        player.sleepTimerChanged()
        runCurrent()
        assertNull(player.sleepLeft.value)
        advanceTimeBy(60.minutes)
        at(engine, TEN_S)
        assertEquals(true, engine.playing, "a timer turned off stops nothing")
    }
}
