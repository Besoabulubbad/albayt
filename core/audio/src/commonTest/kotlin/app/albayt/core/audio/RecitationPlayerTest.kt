package app.albayt.core.audio

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.AyahTiming
import app.albayt.core.model.PlayScope
import app.albayt.core.model.RecitationRepeat
import app.albayt.core.model.SurahRecitation
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecitationPlayerTest {

    /** Each surah has three ayahs of ten seconds: 0–10 s, 10–20 s, 20–30 s. */
    private class Source(private val failing: Boolean = false) : RecitationSource {
        val asked = mutableListOf<Int>()
        override suspend fun surah(surah: Int): AppResult<SurahRecitation> {
            asked += surah
            if (failing) return AppResult.Failure(AppError.Offline)
            val ayahs = (1..3).map { AyahTiming(AyahKey(surah, it), (it - 1) * TEN_S, it * TEN_S) }
            return AppResult.Success(SurahRecitation(surah, "https://audio/$surah.mp3", ayahs))
        }
    }

    /** An engine whose position the test moves; it plays to the end of a 30 s file. */
    private class Engine : AudioEngine {
        var loaded: String? = null
        var loads = 0

        /** A seek that lands only after [lag] position reads, as a real engine may report the old place first. */
        var lag = 0
        private var pendingSeek: Long? = null
        private var reads = 0
        var ms = 0L
        var playing = false
        var speed = 1f
        override suspend fun load(url: String, title: String) {
            loaded = url
            loads++
            ms = 0
        }
        override suspend fun play() {
            playing = true
        }
        override suspend fun pause() {
            playing = false
        }
        override suspend fun seekTo(ms: Long) {
            if (lag == 0) this.ms = ms else pendingSeek = ms.also { reads = 0 }
        }
        override suspend fun setSpeed(speed: Float) {
            this.speed = speed
        }
        override suspend fun position(): EnginePosition {
            pendingSeek?.let { target -> if (++reads > lag) ms = target.also { pendingSeek = null } }
            return EnginePosition(ms, playing, ended = ms >= THIRTY_S)
        }
        override suspend fun stop() {
            playing = false
        }
    }

    private fun TestScope.player(source: RecitationSource, engine: Engine) =
        RecitationPlayer(source, engine, backgroundScope, tickMs = TICK)

    /** Moves the engine to [ms] and lets the player look. */
    private fun TestScope.at(engine: Engine, ms: Long) {
        engine.ms = ms
        advanceTimeBy(TICK + 1)
        runCurrent()
    }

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
    fun from_here_follows_the_ayahs_and_goes_on_to_the_next_surah() = runAppTest {
        val engine = Engine()
        val source = Source()
        val player = player(source, engine)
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
    fun a_recitation_that_cannot_be_fetched_says_so() = runAppTest {
        val player = player(Source(failing = true), Engine())
        player.playAyah(AyahKey(1, 1))
        runCurrent()
        assertTrue(player.state.value.failed)
        assertEquals(false, player.state.value.playing)
    }

    private companion object {
        const val TICK = 100L
        const val TEN_S = 10_000L
        const val TWENTY_S = 20_000L
        const val THIRTY_S = 30_000L
    }
}
