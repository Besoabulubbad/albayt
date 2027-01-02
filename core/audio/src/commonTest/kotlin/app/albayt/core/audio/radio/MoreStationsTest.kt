package app.albayt.core.audio.radio

import app.albayt.core.audio.Clock
import app.albayt.core.audio.Engine
import app.albayt.core.audio.RecitationSource
import app.albayt.core.audio.Source
import app.albayt.core.audio.TICK
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A station for each reciter (ADR 0077): each with its own sound, one heard at a time, and a second place asked. */
class MoreStationsTest {

    /** A reciter whose files have two places. */
    private class TwoPlaces(private val who: String) : RecitationSource {
        var atSecond = false

        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            val given = Source().surah(surah) as AppResult.Success
            return AppResult.Success(given.value.copy(audioUrl = "${if (atSecond) "second" else "first"}/$who/$surah"))
        }

        override suspend fun elsewhere(surah: Int): Boolean {
            atSecond = !atSecond
            return true
        }
    }

    private class Chosen(var code: String) : RadioChoices {
        override suspend fun sleepTimer() = RadioChoices.Default.sleepTimer()
        override suspend fun station() = code
    }

    private fun TestScope.two(
        engine: Engine,
        other: RecitationSource = TwoPlaces(OTHER),
        choices: RadioChoices = RadioChoices.Default,
        connected: MutableStateFlow<Boolean> = MutableStateFlow(true),
        usage: RadioUsage = RadioUsage.None,
    ): RadioPlayer = RadioPlayer(
        { id -> AppResult.Success(station().let { RadioStation(id, it.table, it.loopBeganMs) }) },
        TwoPlaces(ID),
        engine,
        backgroundScope,
        tickMs = TICK,
        clock = Clock(testScheduler),
        usage = usage,
        choices = choices,
        steady = testScheduler.timeSource,
        others = mapOf(OTHER to other),
        connected = connected,
    )

    @Test
    fun another_station_is_joined_where_it_is_with_its_own_sound_and_it_is_one_listening() = runAppTest {
        val engine = runningEngine()
        val told = RadioTold()
        val player = two(engine, usage = told)
        assertTrue(player.start(ID))
        pass(2 * TICK)
        assertEquals("first/$ID/1", engine.loaded)
        pass(FIVE_S)
        assertEquals(false, player.start(OTHER), "the listening goes on")
        pass(2 * TICK)
        assertEquals("first/$OTHER/1", engine.loaded, "the same surah of another station is another file")
        assertEquals(RadioState.Playing(OTHER, RadioOnAir(1, 2)), player.state.value)
        assertEquals(testScheduler.currentTime + FIVE_S, engine.position().ms, "where the air is")
        assertEquals(emptyList(), told.told)
        player.stop()
        assertEquals(1, told.told.size)
    }

    @Test
    fun the_chosen_station_is_the_one_that_starts() = runAppTest {
        val engine = runningEngine()
        val player = two(engine, choices = Chosen(OTHER))
        player.startChosen()
        pass(2 * TICK)
        assertEquals("first/$OTHER/1", engine.loaded)
        assertEquals(OTHER, assertIs<RadioState.Playing>(player.state.value).station)
    }

    @Test
    fun a_place_that_does_not_open_leaves_it_to_the_other_and_only_both_end_the_radio() = runAppTest {
        val engine = runningEngine().apply { refuses = { it.startsWith("first") } }
        val player = two(engine)
        player.start(OTHER)
        pass(2 * TICK)
        assertEquals("second/$OTHER/1", engine.loaded)
        assertIs<RadioState.Playing>(player.state.value)
        player.stop()
        engine.refuses = { true }
        player.start(OTHER)
        pass(2 * TICK)
        assertEquals(RadioState.Failed(OTHER), player.state.value)
    }

    @Test
    fun a_file_that_does_not_open_with_no_connection_is_said_to_need_one_and_a_press_always_tries() = runAppTest {
        val engine = runningEngine().apply { refuses = { true } }
        val connected = MutableStateFlow(false)
        val player = two(engine, connected = connected)
        player.start(OTHER)
        pass(2 * TICK)
        assertEquals(RadioState.NoConnection(OTHER), player.state.value)
        assertEquals(2, engine.loads, "each of its places was tried")
        assertEquals(false, player.startUnasked(OTHER), "a start nobody pressed does not try")
        engine.refuses = { false }
        player.start(OTHER)
        pass(2 * TICK)
        assertIs<RadioState.Playing>(player.state.value)
    }

    @Test
    fun what_a_station_is_on_is_followed_with_nobody_listening() = runAppTest {
        val player = two(runningEngine())
        assertEquals(listOf(1, 2, 3), player.onAir(OTHER).take(3).toList().map { it?.surah })
        val none = RadioPlayer(
            { AppResult.Failure(AppError.NotFound(it)) },
            Source(),
            runningEngine(),
            backgroundScope,
        )
        assertEquals(null, none.onAir("nobody").first())
    }

    private companion object {
        const val OTHER = "other"
    }
}
