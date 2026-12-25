package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.audio.radio.StationSurah
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.Sound
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The radio for the screens ([Radio]) beside the recitation ([Listening]), wired as the app will wire them: one
 * engine, one [OneSound], and the recitation counted through the tracking plan's own events. Starting one stops the
 * other; a recitation that gave way is counted once, as stopped for another sound; and nothing is sent for the radio
 * itself, which no screen can start yet.
 *
 * The station has three surahs of 30, 20 and 40 seconds and is five seconds into the first when a test begins.
 */
class RadioTest {

    private val sent = RecordingSink()
    private val mushaf = SmallMushaf()
    private val first = RadioOnAir(surah = 1, next = 2)

    private class Sounds(val listening: Listening, val radio: Radio, val engine: RunningEngine, val one: OneSound)

    private fun TestScope.sounds(stationKnown: Boolean = true): Sounds {
        val engine = RunningEngine(testScheduler)
        val one = OneSound()
        val clock = SchedulerClock(testScheduler)
        val station = RadioStation(
            STATION,
            listOf(30, 20, 40).map { StationSurah(lengthMs = it * SECOND_MS) },
            loopBeganMs = clock.now().toEpochMilliseconds() - 5 * SECOND_MS,
        )
        val recitation = RecitationPlayer(
            TenSecondAyahs(),
            engine,
            backgroundScope,
            tickMs = LOOK_MS,
            choices = DeviceListeningChoices(MemoryPreferences(), mushaf, mushaf),
            clock = clock,
            usage = ListeningCounts(Analytics(sent, AnalyticsConsent.Unknown)),
            sound = one,
        )
        val radio = RadioPlayer(
            stations = { if (stationKnown) AppResult.Success(station) else AppResult.Failure(AppError.Offline) },
            source = TenSecondAyahs(),
            engine = engine,
            scope = backgroundScope,
            tickMs = LOOK_MS,
            clock = clock,
            sound = one,
        )
        val names = SurahNames { surah ->
            (mushaf.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name
        }
        return Sounds(Listening(recitation, mushaf), Radio(radio, names), engine, one)
    }

    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun the_radio_joins_its_station_and_stop_ends_it() = runAppTest {
        val sounds = sounds()
        assertEquals(RadioState.Off, sounds.radio.state.value)
        sounds.radio.play(STATION)
        assertEquals(RadioState.Loading(STATION), sounds.radio.state.value)
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(STATION, first), sounds.radio.state.value)
        assertEquals("https://audio/1.mp3", sounds.engine.loaded)
        assertEquals(Sound.Radio, sounds.one.playing.value)

        sounds.radio.stop()
        runCurrent()
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(false, sounds.engine.playing)
        assertEquals(null, sounds.one.playing.value)
        assertEquals(emptyList(), sent.events, "nothing is sent for the radio yet: no screen can start it")
    }

    @Test
    fun starting_the_radio_stops_the_recitation_which_is_counted_once_as_stopped_for_another_sound() = runAppTest {
        val sounds = sounds()
        sounds.listening.listenFrom(key(2, 1))
        pass(SECOND_MS)
        assertEquals(true, sounds.listening.state.value.active)

        sounds.radio.play(STATION)
        assertEquals(false, sounds.listening.state.value.active, "the dock, which reads this, has nothing to show")
        assertEquals(false, sounds.listening.state.value.playing)
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(STATION, first), sounds.radio.state.value)
        val counted = listOf("audio_play{mode=ayah}", "audio_stop{minutes_bucket=0-1, reason=other_sound}")
        assertEquals(counted, sent.events)

        // Closing the recitation afterwards, and stopping the radio, add nothing.
        sounds.listening.stop()
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(STATION, first), sounds.radio.state.value, "and the radio plays on")
        sounds.radio.stop()
        runCurrent()
        assertEquals(counted, sent.events)
    }

    @Test
    fun listening_in_the_reader_stops_the_radio_and_only_the_recitation_is_counted() = runAppTest {
        val sounds = sounds()
        sounds.radio.play(STATION)
        pass(SECOND_MS)

        sounds.listening.listen(key(2, 2))
        assertEquals(RadioState.Off, sounds.radio.state.value)
        runCurrent()
        assertEquals(true, sounds.listening.state.value.playing)
        assertEquals("https://audio/2.mp3", sounds.engine.loaded)
        assertEquals(Sound.Recitation, sounds.one.playing.value)
        assertEquals(listOf("audio_play{mode=ayah}"), sent.events)

        // The ayah ends by itself; the radio does not come back.
        pass(11 * SECOND_MS)
        assertEquals(listOf("audio_play{mode=ayah}", "audio_stop{minutes_bucket=0-1, reason=finished}"), sent.events)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(false, sounds.engine.playing)
    }

    @Test
    fun the_speed_chosen_in_the_reader_is_kept_through_a_radio() = runAppTest {
        val sounds = sounds()
        sounds.listening.listenFrom(key(2, 1))
        runCurrent()
        sounds.listening.nextSpeed()
        runCurrent()
        assertEquals(1.25f, sounds.engine.speed)

        sounds.radio.play(STATION)
        pass(LOOK_MS)
        assertEquals(1f, sounds.engine.speed, "a station is never sped up")
        assertEquals(1.25f, sounds.listening.state.value.speed)

        sounds.listening.listenFrom(key(2, 1))
        runCurrent()
        assertEquals(1.25f, sounds.engine.speed, "the next recitation has the speed the person chose")
    }

    @Test
    fun without_a_connection_the_radio_says_so_and_still_gives_way_to_a_recitation() = runAppTest {
        val sounds = sounds(stationKnown = false)
        sounds.radio.play(STATION)
        runCurrent()
        assertEquals(RadioState.NoConnection(STATION), sounds.radio.state.value)

        sounds.listening.listen(key(2, 1))
        runCurrent()
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(true, sounds.listening.state.value.playing)
    }

    @Test
    fun it_names_the_surah_on_air_from_the_bundled_text() = runAppTest {
        val sounds = sounds()
        assertEquals("سورة", sounds.radio.surahName(2))
        assertEquals(null, sounds.radio.surahName(99))
    }

    private companion object {
        const val STATION = "station"
        const val SECOND_MS = 1_000L
    }
}
