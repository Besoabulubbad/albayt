package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.Engine
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppError
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/**
 * A station as a phone plays it ([RadioPlayer]): joined where the air is, kept there through a surah's end and the
 * loop's, stopped and joined again at the present, and what it says meanwhile.
 *
 * Every test runs on the test's own time. The engine's sound runs with that time, as a real engine's does, and the
 * station is the small one of the kit: 30, 20 and 40 seconds, five seconds into its first surah when a test begins.
 * So the second surah begins 25 seconds into a test, the third at 45, and the loop starts over at 85.
 */
class RadioPlayerTest {

    private val first = RadioOnAir(surah = 1, next = 2)
    private val second = RadioOnAir(surah = 2, next = 3)

    private suspend fun Engine.nowMs() = position().ms

    // The same moment for everyone (ADR 0031's own confirmation)

    @Test
    fun what_the_net_takes_under_the_radio_ends_the_listening_as_failed_once() = runAppTest {
        val engine = runningEngine()
        val told = RadioTold()
        val player = radio(engine, usage = told)
        // Off: there is nothing to say.
        player.unexpected()
        assertEquals(RadioState.Off, player.state.value)

        player.start(ID)
        pass(2_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        val emptied = engine.stops
        // The net under the radio's scope calls this when work of the radio threw what nothing caught.
        player.unexpected()
        runCurrent()
        assertEquals(RadioState.Failed(ID), player.state.value, "not for lack of a connection, which nothing knows")
        assertEquals(listOf("stopped Error 0m"), told.told, "the listening is over, once")
        assertEquals(emptied + 1, engine.stops, "the engine is emptied, so nothing sounds with nobody following it")

        // Said once: a second failure while it stands failed changes nothing.
        player.unexpected()
        runCurrent()
        assertEquals(listOf("stopped Error 0m"), told.told)
        assertEquals(emptied + 1, engine.stops)
    }

    @Test
    fun two_players_started_at_different_moments_are_at_the_same_place_at_the_same_moment() = runAppTest {
        val one = runningEngine()
        val other = runningEngine()
        val early = radio(one)
        val late = radio(other)

        early.start(ID)
        pass(7_300)
        late.start(ID)
        pass(4_700)
        assertEquals(RadioState.Playing(ID, first), early.state.value)
        assertEquals(early.state.value, late.state.value)
        assertEquals(17_000L, one.nowMs(), "twelve seconds in, the air is seventeen seconds into the first surah")
        assertEquals(17_000L, other.nowMs(), "and so is the phone that joined seven seconds later")

        pass(18_000)
        assertEquals(RadioState.Playing(ID, second), early.state.value)
        assertEquals(early.state.value, late.state.value)
        assertEquals("https://audio/2.mp3", one.loaded)
        assertEquals("https://audio/2.mp3", other.loaded)
        assertEquals(FIVE_S, one.nowMs(), "both went into the second surah at the schedule's change")
        assertEquals(FIVE_S, other.nowMs())
    }

    // Joining

    @Test
    fun a_file_that_opens_late_is_joined_where_the_air_is_by_then() = runAppTest {
        val engine = runningEngine().apply { openMs = 4_000 }
        val source = Source().apply { held = CompletableDeferred() }
        val player = radio(engine, source = source)

        player.start(ID)
        pass(2_000)
        assertEquals(RadioState.Loading(ID, first), player.state.value, "it says it loads, and what is on air")
        assertEquals(null, engine.loaded, "the source has not answered yet")
        source.held?.complete(Unit)
        pass(3_999)
        assertEquals(false, engine.playing, "the file is still opening")
        pass(1)
        assertEquals(true, engine.playing)
        assertEquals(11_000L, engine.ms, "six seconds after the tap the air is at eleven seconds, not at five")
        assertEquals(RadioState.Loading(ID, first), player.state.value, "no sound was heard yet")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
    }

    @Test
    fun when_the_air_moves_to_the_next_surah_while_a_file_opens_that_surah_is_joined() = runAppTest {
        val engine = runningEngine().apply { openMs = 4_000 }
        val source = Source()
        // 28 seconds into the first surah of 30: it ends two seconds after the tap.
        val player = radio(engine, station(agoMs = 28_000), source)

        player.start(ID)
        pass(8_000)
        assertEquals(listOf(1, 2), source.asked, "the first surah's file was opened too late to be heard")
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(6_000L, engine.ms, "eight seconds after the tap the air is six seconds into the second surah")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
    }

    @Test
    fun a_seek_that_lands_late_is_aimed_ahead_so_the_sound_starts_on_the_air() = runAppTest {
        val engine = runningEngine().apply { lag = 3 }
        val player = radio(engine)

        player.start(ID)
        pass(2_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(7_000L, engine.nowMs(), "the time the seek took was not lost")
        assertEquals(2, engine.seeks.size, "one seek to find out how long it takes, one aimed that far ahead")
    }

    @Test
    fun a_surahs_time_on_air_can_begin_inside_its_file() = runAppTest {
        val engine = runningEngine()
        // Each surah is on air from the fourth second of its file.
        val player = radio(engine, station(startMs = 4_000))

        player.start(ID)
        runCurrent()
        assertEquals(9_000L, engine.ms, "five seconds into its time on air is nine seconds into the file")
        pass(25_000)
        assertEquals("https://audio/2.mp3", engine.loaded, "its time is over at 34 seconds of the file")
        assertEquals(4_000L, engine.ms, "and the next surah begins where its own time begins")
    }

    @Test
    fun before_the_station_is_known_it_says_it_loads_and_names_no_surah() = runAppTest {
        val engine = runningEngine()
        val stations = Stations(station()).apply { held = CompletableDeferred() }
        val player = RadioPlayer(stations, Source(), engine, backgroundScope, TICK, clock = Clock(testScheduler))

        assertEquals(RadioState.Off, player.state.value)
        player.start(ID)
        assertEquals(RadioState.Loading(ID), player.state.value, "from the tap")
        pass(3_000)
        assertEquals(RadioState.Loading(ID), player.state.value)
        stations.held?.complete(Unit)
        runCurrent()
        assertEquals(RadioState.Loading(ID, first), player.state.value)
        assertEquals(8_000L, engine.ms, "joined where the air is once the station answered")
        assertEquals(listOf(ID), stations.asked)
    }

    @Test
    fun a_station_plays_at_its_own_speed_whatever_the_engine_was_set_to() = runAppTest {
        val engine = runningEngine().apply { speed = 1.5f }
        val player = radio(engine)
        player.start(ID)
        runCurrent()
        assertEquals(1f, engine.speed)
    }

    // A surah's end, and the loop's

    @Test
    fun at_a_surahs_end_it_goes_on_into_the_next_and_joins_it_where_the_air_is() = runAppTest {
        val engine = runningEngine()
        val source = Source()
        val player = radio(engine, source = source)

        player.start(ID)
        pass(24_900)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals("https://audio/1.mp3", engine.loaded)
        assertEquals(listOf(1, 2), source.asked, "the next surah was asked for ahead of its time")

        engine.openMs = 600
        pass(100)
        assertEquals(RadioState.Loading(ID, second), player.state.value, "the next surah's file is on its way")
        assertEquals(false, engine.playing, "nothing past the surah's time is heard")
        assertEquals(30_000L, engine.ms)
        pass(599)
        assertEquals(false, engine.playing)
        pass(1)
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(true, engine.playing)
        assertEquals(600L, engine.ms, "the time the file took to open is taken off: the air is 0.6 s into it")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
        assertEquals(listOf(1, 2, 3), source.asked, "no surah was asked for twice; the third is already near")
    }

    @Test
    fun the_next_surah_is_asked_for_half_a_minute_before_its_time_and_not_sooner() = runAppTest {
        val source = Source()
        // The first surah is 100 seconds: it ends 95 seconds into the test.
        val player = radio(runningEngine(), station(100, 20, 40), source)

        player.start(ID)
        pass(64_900)
        assertEquals(listOf(1), source.asked)
        pass(200)
        assertEquals(listOf(1, 2), source.asked)
        pass(30_000)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
        assertEquals(listOf(1, 2, 3), source.asked, "a surah of 20 seconds has its next asked for at once")
    }

    @Test
    fun after_the_last_surah_the_loop_begins_again_with_the_first() = runAppTest {
        val engine = runningEngine()
        // 35 seconds into the third and last surah, of 40.
        val player = radio(engine, station(agoMs = 85_000))

        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 3, next = 1)), player.state.value)
        assertEquals(35_100L, engine.ms)
        pass(4_900)
        assertEquals("https://audio/1.mp3", engine.loaded)
        assertEquals(0L, engine.ms, "the loop's first surah, from its start")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        pass(84_900)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 3, next = 1)), player.state.value, "and round again")
        assertEquals(35_000L, engine.nowMs(), "ninety seconds on, where it was joined")
    }

    @Test
    fun a_loop_of_one_surah_starts_over_in_the_file_it_holds() = runAppTest {
        val engine = runningEngine()
        val source = Source()
        val player = radio(engine, station(10, agoMs = 4_000), source)

        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 1, next = 1)), player.state.value)
        pass(6_000)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 1, next = 1)), player.state.value)
        assertEquals(TICK, engine.nowMs(), "back at the start, on the air")
        assertEquals(1, engine.loads, "the file was not opened again")
        assertEquals(listOf(1), source.asked)
    }

    // The sound's own end against the schedule's change

    @Test
    fun a_sound_a_little_behind_the_air_is_heard_to_the_surahs_end_and_then_joins_the_air() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(20_000)
        engine.ms -= 850
        pass(5_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value, "the air has changed; 0.85 s is left here")
        assertEquals("https://audio/1.mp3", engine.loaded)
        assertEquals(true, engine.playing)
        pass(849)
        assertEquals("https://audio/1.mp3", engine.loaded, "heard to its last millisecond")
        assertEquals(29_999L, engine.nowMs())
        pass(1)
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(850L, engine.ms, "and the next surah is joined where the air is, not at its start")
        assertEquals(RadioState.Loading(ID, second), player.state.value)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
    }

    @Test
    fun a_sound_a_little_ahead_of_the_air_falls_silent_at_the_surahs_end_and_the_next_starts_on_the_change() =
        runAppTest {
            val engine = runningEngine()
            val player = radio(engine)

            player.start(ID)
            pass(20_000)
            engine.ms += 900
            engine.openMs = 500
            pass(4_100)
            assertEquals(false, engine.playing, "the surah's time in the file is over 0.9 s before the change")
            assertEquals(30_000L, engine.ms, "and nothing past it is heard")
            assertEquals(RadioState.Loading(ID, first), player.state.value, "the schedule still says the first surah")
            pass(899)
            assertEquals("https://audio/2.mp3", engine.loaded, "the next file was opened in the silence")
            assertEquals(false, engine.playing, "and waits for its moment")
            pass(1)
            assertEquals(true, engine.playing)
            assertEquals(0L, engine.ms, "it starts at the change, at its start: the opening cost nothing")
            pass(TICK)
            assertEquals(RadioState.Playing(ID, second), player.state.value)
            assertEquals(TICK, engine.nowMs())
        }

    @Test
    fun a_file_that_ends_before_its_time_is_silence_until_the_change() = runAppTest {
        // Every file is 28 seconds long; the table gives the first surah 30.
        val engine = runningEngine(fileMs = 28_000)
        val player = radio(engine)

        player.start(ID)
        pass(23_000)
        assertEquals(RadioState.Loading(ID, first), player.state.value, "no sound comes, and it does not say it plays")
        pass(1_999)
        assertEquals(false, engine.playing)
        pass(1)
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(true, engine.playing, "the next surah begins at the change all the same")
        assertEquals(0L, engine.ms)
    }

    @Test
    fun a_sound_too_far_behind_is_cut_at_the_change_because_the_schedule_wins() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(10_000)
        // Five seconds behind, on a phone whose seeks land five seconds short: the one try to come back fails.
        engine.seekShortMs = 5_000
        engine.ms -= 5_000
        pass(10_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(20_000L, engine.nowMs(), "still five seconds behind the air")
        assertEquals(2, engine.seeks.size, "it was brought back once and not again: no jumping for ever")

        engine.seekShortMs = 0
        pass(5_000)
        assertEquals("https://audio/2.mp3", engine.loaded, "at the change the second surah is on air, here too")
        assertEquals(0L, engine.ms)
    }

    // Staying on the air

    @Test
    fun a_sound_that_stopped_to_fetch_more_says_so_and_comes_back_at_the_present() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(5_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        engine.stalled = true
        pass(6_000)
        assertEquals(RadioState.Loading(ID, first), player.state.value, "no sound comes")
        assertEquals(10_000L, engine.ms, "the sound stands where it stopped")

        engine.stalled = false
        pass(TICK)
        assertEquals(16_100L, engine.ms, "six seconds behind is too far: it joins the present")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(16_200L, engine.nowMs())
    }

    @Test
    fun a_sound_within_two_seconds_of_the_air_is_left_alone() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(5_000)
        engine.stalled = true
        pass(1_900)
        engine.stalled = false
        pass(3_000)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(1, engine.seeks.size, "no jump for a hiccup")
        assertEquals(13_000L, engine.nowMs(), "1.9 s behind the air, which is at 14.9 s")
    }

    @Test
    fun when_the_clock_is_moved_the_phone_goes_where_the_air_is_on_the_new_clock() = runAppTest {
        val engine = runningEngine()
        val clock = Clock(testScheduler)
        val player = radio(engine, clock = clock)

        player.start(ID)
        pass(3_000)
        // Forty seconds on: the air is 18 seconds into the second surah.
        clock.ahead = 40.seconds
        pass(TICK)
        assertEquals("https://audio/2.mp3", engine.loaded)
        assertEquals(18_100L, engine.ms)

        // And back to where it was, less two seconds: inside the first surah again.
        clock.ahead = (-2).seconds
        pass(TICK)
        assertEquals("https://audio/1.mp3", engine.loaded)
        assertEquals(6_200L, engine.ms)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
    }

    // Stop means stop

    @Test
    fun stop_ends_the_sound_and_a_new_start_joins_the_present_not_the_old_place() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(10_000)
        assertEquals(15_000L, engine.nowMs())
        player.stop()
        runCurrent()
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(false, engine.playing)
        assertEquals(1, engine.stops, "the engine is emptied, not paused")

        pass(27_000)
        assertEquals(RadioState.Off, player.state.value, "nothing brings it back")
        assertEquals(false, engine.playing)

        player.start(ID)
        runCurrent()
        assertEquals("https://audio/2.mp3", engine.loaded, "37 seconds in, the air is in the second surah")
        assertEquals(12_000L, engine.ms)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
    }

    @Test
    fun a_new_start_in_the_same_surah_does_not_go_on_from_where_it_stopped() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(10_000)
        player.stop()
        pass(5_000)
        player.start(ID)
        runCurrent()
        assertEquals(20_000L, engine.ms, "the air went on for the five seconds it was off")
        assertEquals(2, engine.loads, "the emptied engine is given its file again")
    }

    @Test
    fun a_start_while_it_plays_joins_the_present_again_without_opening_the_file_again() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(3_000)
        engine.ms -= 1_000
        player.start(ID)
        runCurrent()
        assertEquals(8_000L, engine.ms)
        assertEquals(1, engine.loads)
        assertEquals(true, engine.playing)
    }

    @Test
    fun stopping_a_radio_that_is_off_touches_nothing() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)
        player.stop()
        runCurrent()
        assertEquals(0, engine.stops)
        assertEquals(RadioState.Off, player.state.value)
    }

    @Test
    fun a_pause_from_outside_the_app_is_a_stop() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine)

        player.start(ID)
        pass(3_000)
        // The notification, a headset, or another app's sound paused the engine.
        engine.pause()
        pass(TICK)
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(1, engine.stops)

        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(8_200L, engine.nowMs(), "started again, it is at the present")
    }

    // What cannot be had

    @Test
    fun a_source_that_fails_says_so_and_a_new_start_can_succeed() = runAppTest {
        val engine = runningEngine()
        val source = Source(failing = true).apply { error = AppError.Remote(503) }
        val player = radio(engine, source = source)

        player.start(ID)
        runCurrent()
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertEquals(false, engine.playing)
        assertEquals(false, player.state.value.active)

        source.failing = false
        pass(2_000)
        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(7_100L, engine.nowMs())
    }

    @Test
    fun a_next_surah_that_cannot_be_fetched_ends_the_sound_and_says_it_failed() = runAppTest {
        val engine = runningEngine()
        val source = Source().apply { error = AppError.Remote(503) }
        val player = radio(engine, source = source)

        player.start(ID)
        runCurrent()
        source.failing = true
        pass(24_900)
        assertEquals(RadioState.Playing(ID, first), player.state.value, "asking ahead and failing disturbs nothing")
        pass(100)
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertEquals(listOf(1, 2, 2), source.asked, "it was asked for again at the change before giving up")
        assertEquals(false, engine.playing)
        assertEquals(1, engine.stops)

        source.failing = false
        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, second), player.state.value)
    }

    @Test
    fun without_a_connection_it_says_there_is_none_whether_the_station_or_the_sound_is_what_lacks() = runAppTest {
        val engine = runningEngine()
        val stations = Stations(station()).apply { error = AppError.Offline }
        val source = Source()
        val player = RadioPlayer(stations, source, engine, backgroundScope, tickMs = TICK, clock = Clock(testScheduler))

        player.start(ID)
        runCurrent()
        assertEquals(RadioState.NoConnection(ID), player.state.value)
        assertEquals(emptyList(), source.asked, "a station that is not known has no surah to ask for")
        assertEquals(false, engine.playing)

        // The station is known, and its sound cannot be fetched.
        stations.error = null
        source.failing = true
        player.start(ID)
        runCurrent()
        assertEquals(RadioState.NoConnection(ID), player.state.value)
        assertEquals(false, engine.playing)

        // The connection is back.
        source.failing = false
        player.start(ID)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
    }

    @Test
    fun a_station_that_cannot_be_had_for_another_reason_says_it_failed() = runAppTest {
        val stations = Stations(station()).apply { error = AppError.NotFound(ID) }
        val player = RadioPlayer(stations, Source(), runningEngine(), backgroundScope, tickMs = TICK)
        player.start(ID)
        runCurrent()
        assertEquals(RadioState.Failed(ID), player.state.value)
    }
}
