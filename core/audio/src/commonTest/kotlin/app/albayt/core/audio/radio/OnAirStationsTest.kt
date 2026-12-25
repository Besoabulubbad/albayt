package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.Engine
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppClock
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.common.CorrectedClock
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The station as the app holds it (ADR 0052): its table, made at build time, and the one moment its loop began; and
 * the radio's player over it with a corrected clock, which is how the app wires it.
 */
class OnAirStationsTest {

    private suspend fun station(): RadioStation =
        assertIs<AppResult.Success<RadioStation>>(OnAirStations().station(FIRST_STATION)).value

    @Test
    fun the_one_station_is_known_with_nothing_asked_of_anyone_and_holds_the_114_surahs() = runAppTest {
        val station = station()
        assertEquals("ali_jaber", station.id)
        assertEquals(SURAHS, station.table.size)
        assertEquals(SURAHS, station.schedule.surahs)
        assertTrue(station.table.all { it.startMs == 0L }, "every surah is on air from its file's beginning")
    }

    @Test
    fun one_whole_loop_is_25_hours_24_minutes_57_seconds_and_314_milliseconds() = runAppTest {
        val loop = station().schedule.loopMs
        assertEquals(91_497_314L, loop)
        assertEquals(((25 * 60 + 24) * 60 + 57) * 1000L + 314, loop)
    }

    @Test
    fun every_loop_began_on_the_first_of_january_2026_at_midnight_world_time() = runAppTest {
        assertEquals(Instant.parse("2026-01-01T00:00:00Z").toEpochMilliseconds(), LOOP_BEGAN_MS)
        val station = station()
        assertEquals(LOOP_BEGAN_MS, station.loopBeganMs)
        val began = station.schedule.at(station.loopBeganMs, LOOP_BEGAN_MS)
        assertEquals(1, began.surah)
        assertEquals(0L, began.intoMs, "at that moment the first surah began")
    }

    @Test
    fun the_surah_on_air_at_a_given_moment_is_the_one_reached_by_walking_the_table_from_the_loops_start() =
        runAppTest {
            val station = station()
            // 25 December 2026, 12:00:00 UTC: 358 days and 12 hours after the loop began.
            val moment = Instant.parse("2026-12-25T12:00:00Z").toEpochMilliseconds()
            var left = moment - LOOP_BEGAN_MS
            var index = 0
            while (left >= station.table[index].lengthMs) {
                left -= station.table[index].lengthMs
                index = (index + 1) % station.table.size
            }
            val place = station.schedule.at(station.loopBeganMs, moment)
            assertEquals(index + 1, place.surah)
            assertEquals(left, place.intoMs)
        }

    @Test
    fun a_code_that_is_no_station_is_a_failure_and_not_a_lack_of_connection() = runAppTest {
        val answer = assertIs<AppResult.Failure>(OnAirStations().station("someone_else"))
        assertEquals(AppError.NotFound("someone_else"), answer.error)
    }

    // The corrected clock under the player (ADR 0052, "Confirmation")

    private fun TestScope.phone(ahead: Duration): Clock = Clock(testScheduler).apply { this.ahead = ahead }

    /** A small station whose loop, 97 seconds, does not divide an hour: phones an hour apart are in other places. */

    private fun TestScope.player(clock: AppClock, engine: Engine) =
        RadioPlayer(Stations(station(30, 20, 47)), Source(), engine, backgroundScope, tickMs = TICK, clock = clock)

    @Test
    fun two_phones_whose_clocks_are_an_hour_apart_each_corrected_by_the_same_answer_are_at_the_same_place() =
        runAppTest {
            val behind = phone((-37).seconds)
            val ahead = phone(1.hours - 37.seconds)
            val first = CorrectedClock(behind, testScheduler.timeSource)
            val second = CorrectedClock(ahead, testScheduler.timeSource)
            val one = runningEngine()
            val other = runningEngine()
            val early = player(first, one)
            val late = player(second, other)

            // Before any answer each plays by its own clock: they are not on the same air.
            early.start(ID)
            late.start(ID)
            pass(SECOND)
            assertIs<RadioState.Playing>(early.state.value)
            assertIs<RadioState.Playing>(late.state.value)
            assertTrue(one.position().ms != other.position().ms, "an hour apart, they are in different places")

            // The same answer reaches both: its time is the true time, which here is the test's own.
            val answer = Clock(testScheduler).now()
            first.learn(answer)
            second.learn(answer)
            // Each finds itself off the air at its next look and joins the present.
            pass(SECOND)
            pass(2 * SECOND)
            assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 1, next = 2)), early.state.value)
            assertEquals(early.state.value, late.state.value)
            assertEquals(9_000L, one.position().ms, "four seconds into the test, nine seconds into the first surah")
            assertEquals(one.position().ms, other.position().ms)
        }

    @Test
    fun a_phone_clock_changed_while_the_app_runs_does_not_move_a_radio_whose_clock_was_corrected() = runAppTest {
        val phone = phone(0.milliseconds)
        val clock = CorrectedClock(phone, testScheduler.timeSource)
        clock.learn(phone.now())
        val engine = runningEngine()
        val player = player(clock, engine)
        player.start(ID)
        pass(3 * SECOND)
        val seeks = engine.seeks.size

        // The person sets the phone's clock an hour ahead, then back.
        phone.ahead = 1.hours
        pass(3 * SECOND)
        phone.ahead = (-1).hours
        pass(3 * SECOND)
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 1, next = 2)), player.state.value)
        assertEquals(14_000L, engine.position().ms, "nine seconds into the test, fourteen into the surah")
        assertEquals(seeks, engine.seeks.size, "the sound was never moved")
    }

    @Test
    fun without_an_answer_a_changed_phone_clock_moves_the_radio_which_is_what_the_correction_is_for() = runAppTest {
        val phone = phone(0.milliseconds)
        val engine = runningEngine()
        val player = player(CorrectedClock(phone, testScheduler.timeSource), engine)
        player.start(ID)
        pass(3 * SECOND)
        phone.ahead = 30.seconds
        pass(SECOND)
        pass(SECOND)
        // 35 seconds into the loop by the phone's clock: the second surah, ten seconds in.
        assertEquals(RadioState.Playing(ID, RadioOnAir(surah = 2, next = 3)), player.state.value)
    }

    private companion object {
        const val SURAHS = 114
    }
}
