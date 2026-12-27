package app.albayt.core.domain

import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.RecitationStop
import app.albayt.core.audio.RecitationUsage
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.audio.radio.RadioStop
import app.albayt.core.audio.radio.StationSurah
import app.albayt.core.common.AppResult
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.RadioState
import app.albayt.core.model.Sound
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration

/**
 * The live as the app's third sound ([LiveTurn]; ADR 0038: "the radio, the recitation and a live never play
 * together"), beside the recitation's player and the radio's as the app holds them: each order in which one of the
 * three is started over another, all six of them, and each sound started over nothing.
 */
class LiveTurnTest {

    private val told = mutableListOf<String>()

    private inner class Three(private val scope: TestScope) {
        val engine = RunningEngine(scope.testScheduler)
        val one = OneSound()
        private val clock = SchedulerClock(scope.testScheduler)
        private val station = RadioStation(
            FIRST_STATION,
            listOf(300, 200, 400).map { StationSurah(it * SECOND_MS) },
            loopBeganMs = clock.now().toEpochMilliseconds() - 5 * SECOND_MS,
        )
        val recitation = RecitationPlayer(
            TenSecondAyahs(),
            engine,
            scope.backgroundScope,
            tickMs = LOOK_MS,
            clock = clock,
            usage = object : RecitationUsage {
                override fun started(selection: Boolean) = Unit
                override fun stopped(why: RecitationStop, listened: Duration) {
                    told += "recitation $why"
                }
            },
            sound = one,
        )
        val radio = RadioPlayer(
            stations = { AppResult.Success(station) },
            source = TenSecondAyahs(),
            engine = engine,
            scope = scope.backgroundScope,
            tickMs = LOOK_MS,
            clock = clock,
            sound = one,
            usage = { why: RadioStop, _ -> told += "radio $why" },
            steady = scope.testScheduler.timeSource,
        )
        val turn = LiveTurn(one, engine)

        /** Whether the live is heard, as whatever plays it holds: it is told only that it gives way. */
        var live = false

        suspend fun startLive() {
            turn.take { live = false }
            live = true
        }

        fun startRecitation() = recitation.playFrom(AyahKey(2, 1))
        fun startRadio() = radio.start(FIRST_STATION)

        /** What is heard, by name; more than one is what must never be. */
        val heard: List<String>
            get() = listOfNotNull(
                "live".takeIf { live },
                "recitation".takeIf { recitation.state.value.playing },
                "radio".takeIf { radio.state.value.active },
            )

        fun pass() {
            scope.advanceTimeBy(3 * SECOND_MS)
            scope.runCurrent()
        }
    }

    @Test
    fun a_live_started_over_a_recitation_stops_it_and_the_phones_player_is_silent() = runAppTest {
        val three = Three(this)
        three.startRecitation()
        three.pass()
        assertEquals(listOf("recitation"), three.heard)
        assertTrue(three.engine.playing)

        three.startLive()
        assertFalse(three.engine.playing, "silent before the live's sound is asked for")
        assertEquals(listOf("live"), three.heard)
        assertEquals(PlaybackState(), three.recitation.state.value, "stopped, not paused: nothing of it is left")
        assertEquals(Sound.Live, three.one.playing.value)
        assertEquals(listOf("recitation OtherSound"), told)
        three.pass()
        assertFalse(three.engine.playing, "and nothing starts it again")
    }

    @Test
    fun a_live_started_over_the_radio_stops_it_and_the_phones_player_is_silent() = runAppTest {
        val three = Three(this)
        three.startRadio()
        three.pass()
        assertEquals(listOf("radio"), three.heard)

        three.startLive()
        assertFalse(three.engine.playing)
        assertEquals(listOf("live"), three.heard)
        assertEquals(RadioState.Off, three.radio.state.value)
        assertEquals(listOf("radio OtherSound"), told)
        three.pass()
        assertFalse(three.engine.playing)
        assertEquals(Sound.Live, three.one.playing.value)
    }

    @Test
    fun a_recitation_or_the_radio_started_over_a_live_ends_the_lives_sound_at_the_press() = runAppTest {
        val three = Three(this)
        three.startLive()
        three.startRecitation()
        assertFalse(three.live, "told at the press, before the recitation's file is here")
        three.pass()
        assertEquals(listOf("recitation"), three.heard)
        assertTrue(three.engine.playing)
        assertEquals(Sound.Recitation, three.one.playing.value)

        three.startLive()
        three.startRadio()
        assertFalse(three.live)
        three.pass()
        assertEquals(listOf("radio"), three.heard)
        assertIs<RadioState.Playing>(three.radio.state.value)
        assertEquals(Sound.Radio, three.one.playing.value)
    }

    @Test
    fun between_the_two_players_nothing_changed_and_a_live_that_was_left_is_not_told_of_them() = runAppTest {
        val three = Three(this)
        three.startLive()
        three.turn.leave()
        three.live = false
        assertNull(three.one.playing.value)
        // Nothing the live stopped or outlived comes back, and nothing tells it anything any more.
        three.startRadio()
        three.pass()
        assertEquals(listOf("radio"), three.heard)
        three.startRecitation()
        three.pass()
        assertEquals(listOf("recitation"), three.heard)
        three.startRadio()
        three.pass()
        assertEquals(listOf("radio"), three.heard)
        // Leaving a live that gave way touches nothing of what plays.
        three.turn.leave()
        three.pass()
        assertEquals(listOf("radio"), three.heard)
        assertTrue(three.engine.playing)
    }

    @Test
    fun a_radio_that_starts_by_itself_does_not_start_over_a_live() = runAppTest {
        val three = Three(this)
        three.startLive()
        assertFalse(three.radio.startUnasked(FIRST_STATION), "a start nobody pressed stops nothing")
        three.pass()
        assertEquals(listOf("live"), three.heard)
    }

    @Test
    fun a_live_over_nothing_leaves_the_phones_player_alone_and_is_joined_again_without_a_change() = runAppTest {
        val three = Three(this)
        three.startLive()
        three.startLive()
        assertEquals(0, three.engine.stops)
        assertEquals(Sound.Live, three.one.playing.value)
    }

    private companion object {
        const val SECOND_MS = 1_000L
    }
}
