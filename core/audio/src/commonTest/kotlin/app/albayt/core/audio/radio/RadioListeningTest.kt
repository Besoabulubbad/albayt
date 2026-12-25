package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.Source
import app.albayt.core.audio.TEN_S
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.Sound
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * A listening to the radio, for the counts and for its timer ([RadioPlayer]): when one begins and when it is over,
 * why, and how long it sounded; «مؤقت النوم»; the ayah on air; and the ayah that is heard, which the Mushaf page
 * lights.
 *
 * The station here is one long surah after another (an hour each, unless said), so nothing changes by itself while
 * a test listens; every surah's file has ayahs of ten seconds, as the source of the kit gives them.
 */
class RadioListeningTest {

    private fun longSurahs() = station(HOUR_S, HOUR_S, HOUR_S)

    private val first = RadioOnAir(surah = 1, next = 2)

    // When a listening begins, and when it is over

    @Test
    fun a_start_from_silence_begins_a_listening_and_a_start_while_it_plays_does_not() = runAppTest {
        val told = RadioTold()
        val player = radio(runningEngine(), longSurahs(), usage = told)
        assertTrue(player.start(ID), "from off")
        pass(SECOND)
        assertFalse(player.start(ID), "it is the same listening, joined at the present again")
        pass(SECOND)
        assertEquals(emptyList(), told.told, "and nothing is over yet")

        player.stop()
        runCurrent()
        assertEquals(listOf("stopped User 0m"), told.told)
        assertTrue(player.start(ID), "after a stop it is another")
    }

    @Test
    fun the_persons_stop_is_told_once_with_the_time_that_sounded() = runAppTest {
        val told = RadioTold()
        val player = radio(runningEngine(), longSurahs(), usage = told)
        player.start(ID)
        pass(3 * MINUTE + SECOND)
        player.stop()
        runCurrent()
        assertEquals(listOf("stopped User 3m"), told.told)
        assertTrue(told.listened in 3.minutes..3.minutes + 1.seconds, "${told.listened}")

        // Stopped again, there is nothing to tell.
        player.stop()
        runCurrent()
        assertEquals(1, told.told.size)
    }

    @Test
    fun only_sound_is_counted_not_the_wait_for_it_nor_a_silence() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine().apply { openMs = 30 * SECOND }
        val player = radio(engine, longSurahs(), usage = told)
        player.start(ID)
        // Half a minute until the file is open: no sound yet.
        pass(30 * SECOND)
        assertEquals(RadioState.Loading(ID, first), player.state.value)
        pass(MINUTE + TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        // A call silences the phone for two minutes: the wish stands, and nothing is heard.
        engine.silenced = true
        pass(2 * MINUTE)
        engine.silenced = false
        pass(MINUTE + SECOND)
        player.stop()
        runCurrent()
        assertEquals(listOf("stopped User 2m"), told.told, "a minute before the silence and one after it")
        assertTrue(told.listened < 2.minutes + 2.seconds, "${told.listened}")
    }

    @Test
    fun a_file_the_engine_gives_up_on_is_opened_anew_once_and_the_present_joined_with_nothing_ended() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), usage = told)
        player.start(ID)
        pass(2 * MINUTE + TICK)
        val loads = engine.loads

        // The engine gives up in the middle of the file; the file can be opened again.
        engine.broken = true
        pass(TICK)
        assertEquals(RadioState.Loading(ID, first), player.state.value, "it says it loads, not that it failed")
        assertEquals(loads + 1, engine.loads, "the file was opened anew")
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(FIVE_S + 2 * MINUTE + 3 * TICK, engine.ms, "at the present, not where it was lost")
        assertEquals(emptyList(), told.told, "the listening goes on: nothing is over")

        // Lost again a minute later, it is opened anew again: once for each loss after sound was heard.
        pass(MINUTE)
        engine.broken = true
        pass(2 * TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(loads + 2, engine.loads)
        assertEquals(emptyList(), told.told)
    }

    @Test
    fun a_file_that_gives_up_again_before_any_sound_is_heard_ends_the_listening_and_is_not_tried_a_third_time() =
        runAppTest {
            val told = RadioTold()
            val engine = runningEngine()
            val player = radio(engine, longSurahs(), usage = told)
            player.start(ID)
            pass(MINUTE + TICK)
            val loads = engine.loads
            // It gives up, is opened anew, and gives up again at once: no sound comes of it.
            engine.broken = true
            pass(TICK)
            engine.broken = true
            pass(TICK)
            assertEquals(RadioState.Failed(ID), player.state.value)
            assertEquals(loads + 1, engine.loads, "opened anew once, and no more")
            assertEquals(listOf("stopped Error 1m"), told.told)
        }

    @Test
    fun a_file_the_engine_gives_up_on_and_cannot_open_again_ends_the_listening_as_an_error() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), usage = told)
        player.start(ID)
        pass(2 * MINUTE + TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)

        // The connection is lost in the middle of the file, and the engine gives up: its wish to play stands. The
        // file cannot be opened again either.
        engine.broken = true
        engine.opens = false
        pass(TICK)
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertEquals(listOf("stopped Error 2m"), told.told)
        assertFalse(engine.playing, "the engine was emptied: nothing sounds by itself later")

        // Ten minutes of nothing add nothing, and nothing is tried again by itself.
        pass(10 * MINUTE)
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertEquals(1, told.told.size)

        // The person asks again: another listening, with the file fetched anew.
        engine.opens = true
        val loads = engine.loads
        assertTrue(player.start(ID))
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(loads + 1, engine.loads)
    }

    @Test
    fun a_file_that_cannot_be_opened_is_an_error_with_no_time_and_is_never_said_to_play() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine().apply { opens = false }
        val player = radio(engine, longSurahs(), usage = told)
        val states = mutableListOf<RadioState>()
        player.start(ID)
        repeat(50) {
            pass(TICK)
            states += player.state.value
        }
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertFalse(states.any { it is RadioState.Playing }, "it never said that it plays")
        assertEquals(listOf("stopped Error 0m"), told.told)
        assertEquals(Duration.ZERO, told.listened)
    }

    @Test
    fun a_surah_that_cannot_be_fetched_is_an_error_too_whether_or_not_a_connection_is_what_lacks() = runAppTest {
        for (why in listOf(AppError.Offline, AppError.Remote(503))) {
            val told = RadioTold()
            val source = Source(failing = true).apply { error = why }
            val player = radio(runningEngine(), longSurahs(), source, usage = told)
            player.start(ID)
            runCurrent()
            val expected = if (why == AppError.Offline) RadioState.NoConnection(ID) else RadioState.Failed(ID)
            assertEquals(expected, player.state.value)
            assertEquals(listOf("stopped Error 0m"), told.told)
            // «أعد المحاولة» is another listening.
            assertTrue(player.start(ID))
            runCurrent()
            assertEquals(listOf("stopped Error 0m", "stopped Error 0m"), told.told)
        }
    }

    @Test
    fun a_pause_from_outside_the_app_ends_the_listening_as_the_persons_stop() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), usage = told)
        player.start(ID)
        pass(MINUTE + TICK)
        engine.pause()
        pass(TICK)
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(listOf("stopped User 1m"), told.told)
    }

    @Test
    fun a_radio_that_gives_way_to_another_sound_is_told_once_as_such() = runAppTest {
        val told = RadioTold()
        val one = OneSound()
        val player = RadioPlayer(
            Stations(longSurahs()),
            Source(),
            runningEngine(),
            backgroundScope,
            tickMs = TICK,
            clock = Clock(testScheduler),
            sound = one,
            usage = told,
            steady = testScheduler.timeSource,
        )
        player.start(ID)
        pass(6 * MINUTE + SECOND)
        // A recitation is asked for.
        one.take(Sound.Recitation)
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(listOf("stopped OtherSound 6m"), told.told)
        player.stop()
        runCurrent()
        assertEquals(1, told.told.size, "its own stop afterwards tells nothing more")
    }

    @Test
    fun the_time_that_sounded_does_not_move_when_the_clock_is_corrected_in_the_middle() = runAppTest {
        val told = RadioTold()
        val clock = Clock(testScheduler)
        val player = radio(runningEngine(), longSurahs(), clock = clock, usage = told)
        player.start(ID)
        pass(MINUTE + TICK)
        // A server's answer says the phone's clock was half an hour behind.
        clock.ahead = 30.minutes
        pass(MINUTE + SECOND)
        player.stop()
        runCurrent()
        assertEquals(listOf("stopped User 2m"), told.told, "two minutes sounded, not thirty-two")
    }

    // «مؤقت النوم»

    @Test
    fun the_timer_stops_the_radio_at_the_end_of_the_ayah_on_air_and_is_told_as_such() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine()
        // Ayahs of ten seconds; the air is five seconds into the surah when the test begins.
        val timer = RadioTimer(SleepTimer.Fifteen)
        val player = radio(engine, longSurahs(), Source(ayahs = 400), usage = told, choices = timer)
        player.start(ID)
        runCurrent()
        assertEquals(15.minutes, player.sleepLeft.value)
        pass(15 * MINUTE - SECOND)
        assertEquals(1.seconds, player.sleepLeft.value)
        assertEquals(RadioState.Playing(ID, first), player.state.value)

        // The time is up 15:05 into the surah, in the middle of an ayah that ends at 15:10.
        pass(SECOND + TICK)
        assertEquals(Duration.ZERO, player.sleepLeft.value, "the ayah on air is heard to its end")
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        pass(5 * SECOND)
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(15 * MINUTE + TEN_S, engine.ms, "it stopped where the ayah ends, to the look")
        assertFalse(engine.playing)
        assertNull(player.sleepLeft.value)
        assertEquals(listOf("stopped SleepTimer 15m"), told.told)

        // Nothing starts it again but the person, and then the time counts anew.
        pass(HOUR)
        assertEquals(RadioState.Off, player.state.value)
        assertTrue(player.start(ID))
        runCurrent()
        assertEquals(15.minutes, player.sleepLeft.value)
    }

    @Test
    fun with_the_timer_off_nothing_counts_and_nothing_stops() = runAppTest {
        val player = radio(runningEngine(), longSurahs(), choices = RadioTimer(SleepTimer.Off))
        player.start(ID)
        runCurrent()
        assertNull(player.sleepLeft.value)
        pass(HOUR - MINUTE)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
    }

    @Test
    fun a_timer_chosen_while_it_plays_counts_from_the_choice_and_off_ends_the_count() = runAppTest {
        val timer = RadioTimer(SleepTimer.Off)
        val player = radio(runningEngine(), longSurahs(), choices = timer)
        player.start(ID)
        pass(10 * MINUTE)
        assertNull(player.sleepLeft.value)

        timer.timer = SleepTimer.Thirty
        player.sleepTimerChanged()
        runCurrent()
        assertEquals(30.minutes, player.sleepLeft.value)
        pass(20 * MINUTE)
        assertEquals(10.minutes, player.sleepLeft.value)

        // The same time chosen again starts it over; «off» ends it.
        player.sleepTimerChanged()
        runCurrent()
        assertEquals(30.minutes, player.sleepLeft.value)
        timer.timer = SleepTimer.Off
        player.sleepTimerChanged()
        runCurrent()
        assertNull(player.sleepLeft.value)
        pass(45 * MINUTE)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 2, next = 3)), player.state.value)
    }

    @Test
    fun a_timer_chosen_while_the_radio_is_off_starts_nothing() = runAppTest {
        val timer = RadioTimer(SleepTimer.Fifteen)
        val player = radio(runningEngine(), longSurahs(), choices = timer)
        player.sleepTimerChanged()
        runCurrent()
        assertNull(player.sleepLeft.value)
    }

    @Test
    fun the_persons_stop_ends_the_count_and_a_failure_does_too() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), choices = RadioTimer(SleepTimer.Sixty))
        player.start(ID)
        pass(MINUTE)
        assertEquals(59.minutes, player.sleepLeft.value)
        player.stop()
        runCurrent()
        assertNull(player.sleepLeft.value)

        player.start(ID)
        pass(MINUTE)
        engine.broken = true
        engine.opens = false
        pass(TICK)
        assertNull(player.sleepLeft.value)
    }

    @Test
    fun the_timer_does_not_move_when_the_clock_is_corrected_in_the_middle() = runAppTest {
        val clock = Clock(testScheduler)
        val player = radio(runningEngine(), longSurahs(), clock = clock, choices = RadioTimer(SleepTimer.Fifteen))
        player.start(ID)
        pass(5 * MINUTE)
        clock.ahead = 2.hours
        pass(TICK)
        assertEquals(10.minutes, player.sleepLeft.value, "ten minutes are left, as before the jump")
        assertTrue(player.state.value.active, "it was not stopped by the clock's jump")
    }

    @Test
    fun a_time_that_runs_out_at_a_surahs_end_stops_there_and_does_not_open_the_next() = runAppTest {
        val told = RadioTold()
        val engine = runningEngine()
        // Fifteen minutes and three seconds of the first surah are left when the test begins: the timer runs out in
        // its last ayah, which the surah's end cuts before the ayah's own end in the file.
        val station = station(15 * 60 + 8, HOUR_S)
        val source = Source(ayahs = 400)
        val player = radio(engine, station, source, usage = told, choices = RadioTimer(SleepTimer.Fifteen))
        player.start(ID)
        pass(15 * MINUTE + 4 * SECOND)
        assertEquals(RadioState.Off, player.state.value)
        assertEquals(listOf("stopped SleepTimer 15m"), told.told)
        assertEquals("https://audio/1.mp3", engine.loaded, "the next surah's file was not opened")
        pass(MINUTE)
        assertEquals(RadioState.Off, player.state.value)
    }

    // The ayah on air

    @Test
    fun the_ayah_on_air_is_the_one_the_schedules_place_falls_in_by_the_surahs_timings() = runAppTest {
        val player = radio(runningEngine(), station(30, 20, 40))
        // Five seconds into the first surah: its first ayah (0 to 10 s).
        assertEquals(AyahKey(1, 1), player.verseOnAir(ID), "also while the radio is off")
        pass(5 * SECOND)
        assertEquals(AyahKey(1, 2), player.verseOnAir(ID), "exactly on an ayah's start, it is that ayah")
        pass(TEN_S + 9_999)
        assertEquals(AyahKey(1, 3), player.verseOnAir(ID))
        pass(1)
        assertEquals(AyahKey(2, 1), player.verseOnAir(ID), "the next surah, at the schedule's change")
        pass(20 * SECOND + 35 * SECOND)
        // The third surah is on air for forty seconds and its timings end at thirty: the last ayah it has.
        assertEquals(AyahKey(3, 3), player.verseOnAir(ID))
        pass(5 * SECOND)
        assertEquals(AyahKey(1, 1), player.verseOnAir(ID), "round the loop")
    }

    @Test
    fun what_is_recited_before_the_first_ayah_counts_as_the_first_ayah_and_a_start_inside_the_file_is_added() =
        runAppTest {
            // Each surah is on air from twelve seconds into its file: five seconds in, the file is at 17 s.
            val inside = radio(runningEngine(), station(30, 20, 40, startMs = 12 * SECOND))
            assertEquals(AyahKey(1, 2), inside.verseOnAir(ID))
            // Ayahs that begin a minute into their file: until then the first ayah is the answer.
            val player = radio(runningEngine(), station(HOUR_S), LateAyahs())
            assertEquals(AyahKey(1, 1), player.verseOnAir(ID))
            pass(2 * MINUTE)
            assertEquals(AyahKey(1, 2), player.verseOnAir(ID))
        }

    @Test
    fun without_the_surahs_timings_it_is_the_first_ayah_of_the_surah_on_air() = runAppTest {
        val source = Source(failing = true)
        val player = radio(runningEngine(), station(30, 20, 40), source)
        pass(30 * SECOND)
        assertEquals(AyahKey(2, 1), player.verseOnAir(ID), "35 seconds into the loop the second surah is on air")
        source.error = AppError.Remote(500)
        assertEquals(AyahKey(2, 1), player.verseOnAir(ID))
        assertEquals(RadioState.Off, player.state.value, "asking does not start anything")
    }

    @Test
    fun the_ayah_on_air_follows_the_air_not_this_phones_sound() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine, station(30, 20, 40))
        player.start(ID)
        pass(4 * SECOND)
        // The sound stops to fetch more, and stays behind; the air goes on.
        engine.stalled = true
        pass(2 * SECOND)
        assertEquals(AyahKey(1, 2), player.verseOnAir(ID), "eleven seconds into the surah, whatever the phone sounds")
    }

    @Test
    fun a_station_that_is_not_known_has_no_ayah() = runAppTest {
        val stations = Stations(station()).apply { error = AppError.NotFound("x") }
        val player = RadioPlayer(stations, Source(), runningEngine(), backgroundScope, tickMs = TICK)
        assertNull(player.verseOnAir("x"))
    }

    // The ayah that is heard, for the Mushaf page

    /** What [RadioPlayer.ayahOnAir] said last. */
    private class Lit(var ayah: AyahKey? = null, var said: Int = 0)

    private fun TestScope.lit(player: RadioPlayer): Lit {
        val lit = Lit()
        backgroundScope.launch {
            player.ayahOnAir.collect {
                lit.ayah = it
                lit.said++
            }
        }
        runCurrent()
        return lit
    }

    @Test
    fun while_it_is_heard_the_ayah_on_air_is_said_and_it_moves_with_the_sound_into_the_next_surah() = runAppTest {
        val player = radio(runningEngine(), station(30, 20, 40))
        val lit = lit(player)
        assertNull(lit.ayah, "off: nothing is on this phone's air")

        // Five seconds into the first surah, whose ayahs are ten seconds each.
        player.start(ID)
        runCurrent()
        assertNull(lit.ayah, "its sound is on its way: no ayah is said for a sound that is not heard")
        pass(SECOND)
        assertEquals(AyahKey(1, 1), lit.ayah)
        pass(4 * SECOND)
        assertEquals(AyahKey(1, 2), lit.ayah, "ten seconds in: the second ayah")
        pass(TEN_S)
        assertEquals(AyahKey(1, 3), lit.ayah)
        // The schedule's change, 25 seconds after the start: the next surah, from its first ayah.
        pass(TEN_S + SECOND)
        assertEquals(AyahKey(2, 1), lit.ayah, "the next surah's first ayah")
        pass(TEN_S)
        assertEquals(AyahKey(2, 2), lit.ayah)

        player.stop()
        runCurrent()
        assertNull(lit.ayah, "stopped: nothing is lit for a radio that is off")
    }

    @Test
    fun what_is_recited_before_a_surahs_first_ayah_is_said_as_its_first_ayah() = runAppTest {
        val player = radio(runningEngine(), station(HOUR_S), LateAyahs())
        val lit = lit(player)
        player.start(ID)
        pass(SECOND)
        assertEquals(AyahKey(1, 1), lit.ayah, "six seconds into a file whose first ayah begins at a minute")
        pass(2 * MINUTE)
        assertEquals(AyahKey(1, 2), lit.ayah)
    }

    @Test
    fun while_the_sound_is_on_its_way_no_ayah_is_said_and_it_is_said_again_when_sound_is_back() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), Source(ayahs = 400))
        val lit = lit(player)
        player.start(ID)
        pass(SECOND)
        assertEquals(AyahKey(1, 1), lit.ayah)

        // The sound stops to fetch more, for less than the two seconds a phone is left alone for.
        engine.stalled = true
        pass(SECOND)
        assertTrue(player.state.value is RadioState.Loading)
        assertNull(lit.ayah, "no sound is heard: nothing is lit")
        engine.stalled = false
        pass(SECOND)
        assertEquals(RadioState.Playing(ID, first), player.state.value)
        assertEquals(AyahKey(1, 1), lit.ayah, "the sound is back, a second behind the air")

        // The sound is a second behind: its ayah changes a second after the air's, with what is heard.
        pass(2 * SECOND)
        assertEquals(AyahKey(1, 2), player.verseOnAir(ID), "ten seconds into the surah, the air is in its second ayah")
        assertEquals(AyahKey(1, 1), lit.ayah, "and this phone still hears the first one out")
        pass(SECOND + TICK)
        assertEquals(AyahKey(1, 2), lit.ayah)
    }

    @Test
    fun until_the_clock_is_corrected_no_ayah_is_said_though_the_radio_plays() = runAppTest {
        var corrected = false
        val player = radio(runningEngine(), longSurahs(), Source(ayahs = 400), timeKnown = { corrected })
        val lit = lit(player)
        player.start(ID)
        pass(TEN_S)
        assertEquals(RadioState.Playing(ID, first), player.state.value, "it plays, on the phone's own clock")
        assertNull(lit.ayah, "what this phone plays is not known to be what is on air")
        assertEquals(1, lit.said, "and nothing was said meanwhile")

        // An answer of the server corrects the clock: from the next look the ayah is said.
        corrected = true
        pass(TICK)
        assertEquals(AyahKey(1, 2), lit.ayah)
    }

    @Test
    fun a_phone_left_off_the_air_says_no_ayah_until_it_is_on_the_air_again() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine, station(40, 40, 40), Source(ayahs = 4))
        val lit = lit(player)
        player.start(ID)
        pass(SECOND)
        assertEquals(AyahKey(1, 1), lit.ayah)

        // The sound stops for six seconds, and the one try to bring it back lands five seconds short: it is left
        // where it is until the surah's end.
        engine.stalled = true
        pass(6 * SECOND)
        engine.seekShortMs = 5 * SECOND
        engine.stalled = false
        pass(5 * SECOND)
        assertEquals(RadioState.Playing(ID, first), player.state.value, "it is heard, five seconds behind the air")
        assertNull(lit.ayah, "another moment than the air's: no ayah is said to be on air")

        // At the surah's end it joins the air anyway, in the next surah.
        engine.seekShortMs = 0
        pass(30 * SECOND)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 2, next = 3)), player.state.value)
        assertEquals(2, lit.ayah?.surah)
    }

    @Test
    fun a_radio_that_failed_says_no_ayah() = runAppTest {
        val engine = runningEngine()
        val player = radio(engine, longSurahs(), Source(ayahs = 400))
        val lit = lit(player)
        player.start(ID)
        pass(SECOND)
        assertEquals(AyahKey(1, 1), lit.ayah)
        // The engine gives up on the file, and on the one that is opened anew.
        engine.opens = false
        engine.broken = true
        pass(SECOND)
        assertEquals(RadioState.Failed(ID), player.state.value)
        assertNull(lit.ayah)
    }

    /** A surah whose two ayahs begin a minute into its file, each a minute long. */
    private class LateAyahs : RecitationSource {
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> = AppResult.Success(
            SurahRecitation(
                surah,
                "https://audio/$surah.mp3",
                listOf(
                    AyahTiming(AyahKey(surah, 1), MINUTE, 2 * MINUTE),
                    AyahTiming(AyahKey(surah, 2), 2 * MINUTE, 3 * MINUTE),
                ),
            ),
        )
    }

    private companion object {
        const val HOUR_S = 3_600
    }
}
