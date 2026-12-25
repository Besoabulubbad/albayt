package app.albayt.core.audio

import app.albayt.core.audio.radio.ID
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.Stations
import app.albayt.core.audio.radio.pass
import app.albayt.core.audio.radio.runningEngine
import app.albayt.core.audio.radio.station
import app.albayt.core.model.AyahKey
import app.albayt.core.model.PlaybackState
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.Sound
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/**
 * One sound ([OneSound]; ADR 0038: "the radio, the recitation and a live never play together"): the recitation's
 * player and the radio's over one engine, in each order. Starting one stops the other, stopped and not paused; the
 * recitation's speed, its timer and its counts stay its own; and nothing returns by itself.
 *
 * The station is the kit's small one: five seconds into its first surah of 30 when a test begins. The recitation's
 * surahs are three ayahs of ten seconds.
 */
class OneSoundTest {

    private val first = RadioOnAir(surah = 1, next = 2)

    /** The two players as the app holds them: one engine, one source, one clock, one [OneSound]. */
    private class Both(scope: TestScope) {
        val engine = scope.runningEngine()
        val sound = OneSound()
        val usage = Usage()
        val choices = Choices()
        val source = Source()
        val stations = Stations(station())
        private val clock = Clock(scope.testScheduler)
        val recitation = RecitationPlayer(
            source,
            engine,
            scope.backgroundScope,
            tickMs = TICK,
            choices = choices,
            clock = clock,
            usage = usage,
            sound = sound,
        )
        val radio = RadioPlayer(stations, source, engine, scope.backgroundScope, TICK, clock = clock, sound = sound)
    }

    @Test
    fun the_radio_started_over_a_recitation_stops_it_and_its_state_says_stopped_not_paused() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(3_000)
        assertEquals(true, both.recitation.state.value.playing)
        assertEquals(Sound.Recitation, both.sound.playing.value)

        both.radio.start(ID)
        assertEquals(PlaybackState(), both.recitation.state.value, "nothing of it is left: it was stopped")
        assertEquals(false, both.recitation.state.value.active)
        assertEquals(Sound.Radio, both.sound.playing.value)
        assertEquals(listOf("started ayah", "stopped OtherSound 0m"), both.usage.told)

        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
        assertEquals("https://audio/1.mp3", both.engine.loaded)
        assertEquals(8_100L, both.engine.position().ms, "the radio is where the air is")
        assertEquals(1, both.engine.stops, "the engine was emptied of the recitation once")

        // The ayah that was being recited would have ended here; nobody follows it any more.
        pass(10_000)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
        assertEquals(false, both.recitation.state.value.active)
        assertEquals(2, both.usage.told.size)
    }

    @Test
    fun the_recitation_falls_silent_at_the_tap_not_when_the_station_is_ready() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(3_000)
        both.stations.held = CompletableDeferred()

        both.radio.start(ID)
        runCurrent()
        assertEquals(RadioState.Loading(ID), both.radio.state.value, "the station is not known yet")
        assertEquals(false, both.engine.playing, "and the recitation is no longer heard")
        both.stations.held?.complete(Unit)
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
    }

    @Test
    fun a_recitation_started_over_the_radio_stops_it_and_the_radio_does_not_come_back() = runAppTest {
        val both = Both(this)
        both.radio.start(ID)
        pass(3_000)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
        assertEquals(Sound.Radio, both.sound.playing.value)

        both.source.held = CompletableDeferred()
        both.recitation.playAyah(AyahKey(2, 2))
        assertEquals(RadioState.Off, both.radio.state.value)
        assertEquals(Sound.Recitation, both.sound.playing.value)
        runCurrent()
        assertEquals(false, both.engine.playing, "the radio falls silent at the tap, before the ayah's sound is here")
        assertEquals(1, both.engine.stops)

        both.source.held?.complete(Unit)
        both.source.held = null
        runCurrent()
        assertEquals("https://audio/2.mp3", both.engine.loaded)
        assertEquals(TEN_S, both.engine.ms, "the ayah's own start")
        assertEquals(true, both.engine.playing)

        // Past the ayah's end, and past the moment the station went into its next surah.
        pass(30_000)
        assertEquals(RecitationEnd.Finished, both.recitation.state.value.ended)
        assertEquals(RadioState.Off, both.radio.state.value, "the radio does not return when the recitation ends")
        assertEquals("https://audio/2.mp3", both.engine.loaded, "and it did not go on following its schedule")
        assertEquals(false, both.engine.playing)
        assertEquals(listOf("started ayah", "stopped Finished 0m"), both.usage.told)

        both.recitation.stop()
        pass(30_000)
        assertEquals(RadioState.Off, both.radio.state.value, "nor when the recitation is closed")
        assertEquals(null, both.sound.playing.value)
    }

    @Test
    fun a_radio_that_gave_way_no_longer_follows_its_schedule_or_touches_the_recitation() = runAppTest {
        val both = Both(this)
        both.radio.start(ID)
        pass(3_000)

        // The whole third surah: 30 seconds, through the moment the station goes into its second surah.
        both.recitation.playFrom(AyahKey(3, 1))
        pass(TICK)
        assertEquals(RadioState.Off, both.radio.state.value)
        assertEquals(TICK, both.engine.position().ms, "the recitation is where it began, not where the air is")

        pass(23_000)
        assertEquals(RadioState.Off, both.radio.state.value)
        assertEquals("https://audio/3.mp3", both.engine.loaded, "the station's next surah was not opened over it")
        assertEquals(true, both.engine.playing)
        assertEquals(AyahKey(3, 3), both.recitation.state.value.current)
        assertEquals(23_100L, both.engine.position().ms)
        assertEquals(1, both.engine.stops)
    }

    @Test
    fun the_speed_chosen_for_the_recitation_survives_a_radio_and_a_radio_never_takes_it() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        runCurrent()
        both.recitation.setSpeed(1.5f)
        runCurrent()
        assertEquals(1.5f, both.engine.speed)

        both.radio.start(ID)
        pass(TICK)
        assertEquals(1f, both.engine.speed, "a station plays at the reciter's own speed")
        assertEquals(1.5f, both.recitation.state.value.speed, "the choice is kept while the recitation is stopped")

        // The speed is changed while the radio plays: it is kept for later, and the radio does not hear of it.
        both.recitation.setSpeed(1.25f)
        pass(TICK)
        assertEquals(1f, both.engine.speed)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)

        both.recitation.playFrom(AyahKey(2, 1))
        runCurrent()
        assertEquals(1.25f, both.engine.speed, "the next recitation has the speed the person chose")
        assertEquals(1.25f, both.recitation.state.value.speed)

        both.radio.start(ID)
        pass(TICK)
        assertEquals(1f, both.engine.speed)
        assertEquals(1.25f, both.recitation.state.value.speed)
    }

    @Test
    fun a_paused_recitation_is_stopped_too_and_its_controls_then_touch_nothing() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(1_000)
        both.recitation.pause()
        runCurrent()

        both.radio.start(ID)
        pass(TICK)
        assertEquals(false, both.recitation.state.value.active)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)

        both.recitation.resume()
        both.recitation.pause()
        both.recitation.skip(forward = true)
        both.recitation.stop()
        pass(TICK)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value, "the radio plays on")
        assertEquals(true, both.engine.playing)
        assertEquals(1, both.engine.stops, "closing a recitation that is not playing does not empty the radio's engine")
        assertEquals(Sound.Radio, both.sound.playing.value)
        assertEquals(listOf("started ayah", "stopped OtherSound 0m"), both.usage.told, "and nothing more is counted")
    }

    @Test
    fun a_recitation_that_had_ended_and_still_shows_is_cleared_and_not_counted_again() = runAppTest {
        val both = Both(this)
        both.recitation.playAyah(AyahKey(2, 1))
        pass(10_100)
        assertEquals(RecitationEnd.Finished, both.recitation.state.value.ended)
        assertEquals(true, both.recitation.state.value.active, "it still shows")

        both.radio.start(ID)
        assertEquals(false, both.recitation.state.value.active)
        pass(1_000)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
        assertEquals(true, both.engine.playing, "the radio's sound is not taken for a play of the recitation")
        assertEquals(listOf("started ayah", "stopped Finished 0m"), both.usage.told)
    }

    @Test
    fun the_recitations_sleep_timer_goes_with_it_and_never_stops_the_radio() = runAppTest {
        val both = Both(this)
        both.choices.timer = SleepTimer.Fifteen
        both.recitation.playFrom(AyahKey(2, 1))
        pass(1_000)
        assertEquals(true, both.recitation.sleepLeft.value != null, "the timer counts for the recitation")

        both.radio.start(ID)
        pass(TICK)
        assertEquals(null, both.recitation.sleepLeft.value, "it ended with the recitation")
        pass(16.minutes.inWholeMilliseconds)
        assertEquals(true, both.radio.state.value is RadioState.Playing, "${both.radio.state.value}")
        assertEquals(true, both.engine.playing)
    }

    @Test
    fun stopping_the_radio_leaves_silence_and_the_recitation_it_stopped_does_not_return() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(1_000)
        both.radio.start(ID)
        pass(1_000)

        both.radio.stop()
        runCurrent()
        assertEquals(null, both.sound.playing.value)
        assertEquals(false, both.engine.playing)
        pass(60_000)
        assertEquals(false, both.recitation.state.value.active)
        assertEquals(RadioState.Off, both.radio.state.value)
        assertEquals(false, both.engine.playing)
    }

    @Test
    fun a_radio_that_could_not_be_had_gives_way_like_any_other() = runAppTest {
        val both = Both(this)
        both.source.failing = true
        both.radio.start(ID)
        runCurrent()
        assertEquals(RadioState.NoConnection(ID), both.radio.state.value)
        assertEquals(Sound.Radio, both.sound.playing.value, "it still shows, so it still has the one place")

        both.source.failing = false
        both.recitation.playAyah(AyahKey(2, 1))
        assertEquals(RadioState.Off, both.radio.state.value)
        runCurrent()
        assertEquals(true, both.recitation.state.value.playing)
        assertEquals("https://audio/2.mp3", both.engine.loaded)
    }

    @Test
    fun stopping_the_radio_while_a_recitation_plays_touches_nothing() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(1_000)
        both.radio.stop()
        pass(TICK)
        assertEquals(true, both.engine.playing)
        assertEquals(0, both.engine.stops)
        assertEquals(Sound.Recitation, both.sound.playing.value)
        assertEquals(listOf("started ayah"), both.usage.told)
    }

    @Test
    fun a_sound_asked_for_again_while_it_plays_stops_nothing_else() = runAppTest {
        val both = Both(this)
        both.recitation.playFrom(AyahKey(2, 1))
        pass(1_000)
        both.recitation.playFrom(AyahKey(3, 1))
        pass(1_000)
        assertEquals(0, both.engine.stops, "one recitation in place of another is not a change of sound")
        assertEquals(listOf("started ayah", "stopped User 0m", "started ayah"), both.usage.told)

        both.radio.start(ID)
        pass(1_000)
        both.radio.start(ID)
        pass(1_000)
        assertEquals(1, both.engine.stops)
        assertEquals(RadioState.Playing(ID, first), both.radio.state.value)
    }
}
