package app.albayt.core.audio

import app.albayt.core.common.net
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlayScope
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.testing.expectingFailure
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The recitation as it is played: one ayah, onwards, a selection, repeats, skips, and what is said while it loads. */
class RecitationPlayerTest {

    @Test
    fun listening_to_one_ayah_starts_at_it_and_stops_at_its_end() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playAyah(AyahKey(2, 2))
        runCurrent()
        assertEquals(TEN_S, engine.ms, "starts at the ayah's own time")
        assertEquals(true, player.state.value.playing)
        assertEquals(PlayScope.Ayah(AyahKey(2, 2)), player.state.value.scope)

        at(engine, 15_000)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing, "stops at the ayah's end")
        assertEquals(false, player.state.value.playing)
    }

    @Test
    fun from_here_follows_the_ayahs_and_goes_on_to_the_next_surah_when_its_limit_is_there() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(3, 3) })
        player.playFrom(AyahKey(2, 2))
        runCurrent()
        at(engine, 21_000)
        assertEquals(AyahKey(2, 3), player.state.value.current, "the ayah being recited")
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals(listOf(2, 3), source.asked, "the next surah is fetched")
        assertEquals("https://audio/3.mp3", engine.loaded)
        assertEquals(AyahKey(3, 1), player.state.value.current)
    }

    @Test
    fun a_repeated_ayah_starts_again_and_a_repeated_surah_starts_over() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.cycleRepeat()
        assertEquals(RecitationRepeat.Ayah, player.state.value.repeat)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, TEN_S)
        assertEquals(0L, engine.ms, "back to the ayah's start")

        player.cycleRepeat()
        assertEquals(RecitationRepeat.Surah, player.state.value.repeat)
        at(engine, THIRTY_S)
        assertEquals(0L, engine.ms, "the surah starts over")
        assertEquals(AyahKey(2, 1), player.state.value.current)
    }

    @Test
    fun pause_resume_speed_and_skip() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        player.setSpeed(1.5f)
        runCurrent()
        assertEquals(1.5f, engine.speed)
        player.pause()
        runCurrent()
        assertEquals(false, engine.playing)
        player.resume()
        runCurrent()
        assertEquals(true, engine.playing)
        player.skip(forward = true)
        runCurrent()
        assertEquals(TEN_S, engine.ms, "the next ayah")
        assertEquals(AyahKey(2, 2), player.state.value.current)
        player.stop()
        runCurrent()
        assertEquals(false, player.state.value.active)
    }

    @Test
    fun a_seek_that_lands_late_is_waited_for_so_the_play_does_not_end_at_once() = runAppTest {
        val engine = Engine().apply { ms = 25_000 } // the old place, inside the third ayah
        val player = player(Source(), engine)
        player.playAyah(AyahKey(2, 1))
        runCurrent()
        engine.ms = 25_000
        engine.lag = 3
        player.playAyah(AyahKey(2, 1))
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(true, engine.playing, "the stale position was not taken for the ayah's end")
        assertEquals(AyahKey(2, 1), player.state.value.current)
    }

    @Test
    fun after_stop_a_new_play_loads_its_surah_again() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        player.stop()
        runCurrent()
        player.playFrom(AyahKey(2, 2))
        runCurrent()
        assertEquals(2, engine.loads, "the stopped engine is loaded again")
        assertEquals(true, engine.playing)
        assertEquals(TEN_S, engine.ms)
    }

    @Test
    fun play_after_one_ayah_ended_plays_that_ayah_again_and_is_followed() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playAyah(AyahKey(2, 2))
        runCurrent()
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing)
        player.resume()
        runCurrent()
        assertEquals(TEN_S, engine.ms, "back to the ayah's start")
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing, "and it stops at its end again")
    }

    @Test
    fun next_after_a_surahs_last_ayah_goes_to_the_next_surah() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine)
        player.playFrom(AyahKey(2, 3))
        runCurrent()
        player.skip(forward = true)
        runCurrent()
        assertEquals(AyahKey(3, 1), player.state.value.current)
        assertEquals("https://audio/3.mp3", engine.loaded)
        player.skip(forward = false)
        runCurrent()
        assertEquals(AyahKey(3, 1), player.state.value.current, "before a surah's first ayah it stays")
    }

    @Test
    fun a_range_plays_exactly_its_ayahs_and_stops_after_the_last() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playRange(AyahKey(2, 1), AyahKey(2, 2))
        runCurrent()
        assertEquals(0L, engine.ms)
        at(engine, 12_000)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        assertEquals(true, engine.playing, "still inside the range")
        at(engine, TWENTY_S)
        assertEquals(false, engine.playing, "stops at the range's last ayah")
        player.skip(forward = true)
        runCurrent()
        assertEquals(AyahKey(2, 2), player.state.value.current, "nothing to skip to past the range")
    }

    @Test
    fun a_range_across_surahs_goes_on_into_the_next_surah_and_stops_inside_it() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine)
        player.playRange(AyahKey(2, 3), AyahKey(3, 1))
        runCurrent()
        at(engine, THIRTY_S)
        runCurrent()
        assertEquals("https://audio/3.mp3", engine.loaded)
        assertEquals(AyahKey(3, 1), player.state.value.current)
        at(engine, TEN_S)
        assertEquals(false, engine.playing, "stops at 3:1's end")
    }

    @Test
    fun what_the_net_takes_under_the_player_ends_the_recitation_as_failed_once() = runAppTest {
        val engine = Engine()
        val usage = Usage()
        // The scope as the app gives it: the net under it, which tells the player.
        lateinit var player: RecitationPlayer
        val net = net { player.unexpected() }
        val scope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + net)
        player = RecitationPlayer(Source(), engine, scope, tickMs = TICK, clock = Clock(testScheduler), usage = usage)
        player.playAyah(AyahKey(1, 1))
        runCurrent()
        assertTrue(player.state.value.playing)

        engine.unreachable = IllegalStateException("the media session cannot be reached")
        expectingFailure { failures ->
            player.pause()
            runCurrent()
            assertEquals(listOf("the media session cannot be reached"), failures.seen.map { it.message })
        }
        assertTrue(player.state.value.failed, "the player has no screen: its state says that it failed")
        assertEquals(false, player.state.value.playing)
        assertEquals(false, player.state.value.loading)
        assertEquals(listOf("started ayah", "stopped Error 0m"), usage.told, "the recitation is over, once")
        assertEquals(1, engine.stops, "the engine is emptied, so nothing sounds with nobody following it")

        // The scope lives on: the next recitation plays.
        engine.unreachable = null
        player.playAyah(AyahKey(1, 2))
        runCurrent()
        assertTrue(player.state.value.playing)
        assertEquals(false, player.state.value.failed)
        scope.cancel()
    }

    @Test
    fun a_recitation_that_cannot_be_fetched_says_so() = runAppTest {
        val player = player(Source(failing = true), Engine())
        player.playAyah(AyahKey(1, 1))
        runCurrent()
        assertTrue(player.state.value.failed)
        assertEquals(false, player.state.value.playing)
        assertEquals(false, player.state.value.loading, "it is not shown as still coming")
    }

    @Test
    fun a_sound_the_engine_gives_up_on_in_its_middle_says_it_failed_and_the_ring_goes() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine, Choices { AyahKey(3, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 11_000)
        assertEquals(AyahKey(2, 2), player.state.value.current)

        // It stops to fetch more, and what it fetches never comes: the engine gives up, keeping the wish to play.
        engine.stalled = true
        at(engine, 11_000)
        assertTrue(player.state.value.loading, "while it fetches, the ring turns")
        engine.broken = true
        at(engine, 11_000)
        val failed = player.state.value
        assertTrue(failed.failed, "it says so, as a recitation that cannot be fetched does")
        assertFalse(failed.playing, "the button is no longer the pause")
        assertFalse(failed.loading, "and the ring goes")
        assertNull(failed.ended, "it did not end by itself")
        assertEquals(AyahKey(2, 2), failed.current, "where it was")
        assertFalse(engine.playing, "the engine is not left wishing to play a file it gave up on")

        // It does not come back by itself, however long it is left.
        advanceTimeBy(600_000)
        assertTrue(player.state.value.failed)
        assertEquals(1, engine.loads)

        // Play, pressed by the person, goes on from that ayah with the file fetched anew.
        engine.stalled = false
        player.resume()
        runCurrent()
        assertEquals(2, engine.loads)
        assertEquals(TEN_S, engine.ms, "from the ayah it failed in")
        assertFalse(player.state.value.failed)
        assertTrue(player.state.value.playing)
    }

    @Test
    fun a_file_the_engine_gave_up_on_while_it_rested_is_fetched_anew_by_the_next_play() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playAyah(AyahKey(2, 2))
        runCurrent()
        at(engine, TWENTY_S)
        assertFalse(engine.playing, "the ayah ended, and the file stays in the engine")

        engine.broken = true
        player.resume()
        runCurrent()
        assertEquals(2, engine.loads, "the same surah, loaded again")
        assertFalse(player.state.value.failed)
        at(engine, 15_000)
        assertTrue(player.state.value.playing)
        assertEquals(AyahKey(2, 2), player.state.value.current)
    }

    @Test
    fun while_a_call_silences_the_sound_the_recitation_stays_as_it_was_and_goes_on_after_it() = runAppTest {
        val engine = Engine().apply { time = { testScheduler.currentTime } }
        val player = player(Source(), engine, Choices { AyahKey(2, 3) })
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        advanceTimeBy(5_000)

        engine.silenced = true
        advanceTimeBy(60_000)
        val during = player.state.value
        assertTrue(during.playing, "the wish to play stands: the button is the pause, as before the call")
        assertFalse(during.loading, "nothing is being fetched, so no ring")
        assertFalse(during.failed)
        assertNull(during.ended)
        assertEquals(AyahKey(2, 1), during.current, "the ayah it was silenced in")

        // What the engine does when the call is over is the platform's: here it sounds again, and is followed.
        engine.silenced = false
        advanceTimeBy(7_000)
        assertEquals(AyahKey(2, 2), player.state.value.current)
        assertTrue(player.state.value.playing)
    }

    // Loading: from the tap until the first sound (owner, 2026-12-23)

    @Test
    fun on_a_held_connection_the_player_says_it_is_loading_until_the_sound_starts() = runAppTest {
        val engine = Engine().apply { waiting = true }
        val source = Source().apply { held = CompletableDeferred() }
        val player = player(source, engine)
        player.playAyah(AyahKey(2, 2))
        runCurrent()
        assertEquals(true, player.state.value.loading, "from the tap")
        assertEquals(true, player.state.value.playing, "the wish to play holds from the tap")
        assertEquals(AyahKey(2, 2), player.state.value.current)
        assertEquals(false, engine.playing, "nothing plays while the timings are on their way")

        // However long the connection takes.
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(true, player.state.value.loading)

        // The timings arrive; the engine is asked to play and is still fetching the sound.
        source.held?.complete(Unit)
        at(engine, 10_200)
        assertEquals(true, engine.playing)
        assertEquals(true, player.state.value.loading, "asked to play is not yet sound")

        // The first sound.
        engine.waiting = false
        at(engine, 10_400)
        assertEquals(false, player.state.value.loading)
        assertEquals(true, player.state.value.playing)
    }

    @Test
    fun a_pause_while_it_loads_is_kept_and_nothing_starts_by_itself() = runAppTest {
        val engine = Engine()
        val source = Source().apply { held = CompletableDeferred() }
        val player = player(source, engine)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        player.pause()
        runCurrent()
        assertEquals(false, player.state.value.playing)
        assertEquals(false, player.state.value.loading, "a paused player is not shown as loading")

        source.held?.complete(Unit)
        at(engine, 0)
        assertEquals(false, engine.playing, "what arrived after the pause does not start by itself")
        assertEquals(false, player.state.value.playing)

        // It is ready: play starts it where it was asked for.
        player.resume()
        at(engine, 1_000)
        assertEquals(true, engine.playing)
        assertEquals(true, player.state.value.playing)
        assertEquals(AyahKey(2, 1), player.state.value.current)
    }

    @Test
    fun when_the_sound_stops_to_fetch_more_the_player_says_so_again() = runAppTest {
        val engine = Engine()
        val player = player(Source(), engine)
        player.playFrom(AyahKey(2, 1))
        runCurrent()
        at(engine, 1_000)
        assertEquals(false, player.state.value.loading)

        engine.waiting = true
        at(engine, 1_100)
        assertEquals(true, player.state.value.loading)
        assertEquals(true, player.state.value.playing, "the wish to play has not changed")

        engine.waiting = false
        at(engine, 1_300)
        assertEquals(false, player.state.value.loading)
    }

    @Test
    fun the_next_surahs_file_is_loading_until_it_sounds() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine, Choices { AyahKey(3, 3) })
        player.playFrom(AyahKey(2, 3))
        runCurrent()
        at(engine, 21_000)
        assertEquals(false, player.state.value.loading)

        // The surah ends, and the next one's file is slow to come.
        source.held = CompletableDeferred()
        at(engine, THIRTY_S)
        assertEquals(listOf(2, 3), source.asked)
        assertEquals(true, player.state.value.loading)

        source.held?.complete(Unit)
        at(engine, 500)
        assertEquals(AyahKey(3, 1), player.state.value.current)
        assertEquals(false, player.state.value.loading)
    }
}
