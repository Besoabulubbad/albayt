package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.analytics.RadioFrom
import app.albayt.core.audio.OneSound
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.audio.SurahNames
import app.albayt.core.audio.radio.FIRST_STATION
import app.albayt.core.audio.radio.RadioPlayer
import app.albayt.core.audio.radio.RadioStation
import app.albayt.core.audio.radio.StationSurah
import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.RadioOnAir
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.Sound
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

/**
 * The radio for the screens ([Radio]) beside the recitation ([Listening]), wired as the app wires them: one engine,
 * one [OneSound], and both counted through the tracking plan's own events. Starting one stops the other; each
 * listening is counted once at its start and once at its end, with why; and the radio's timer is its own.
 *
 * The station has three surahs of 30, 20 and 40 seconds and is five seconds into the first when a test begins;
 * with [long], three surahs of an hour.
 */
class RadioTest {

    private val sent = RecordingSink()
    private val mushaf = SmallMushaf()
    private val kept = MemoryPreferences()
    private val first = RadioOnAir(surah = 1, next = 2)

    private class Sounds(val listening: Listening, val radio: Radio, val engine: RunningEngine, val one: OneSound)

    private fun TestScope.sounds(stationKnown: Boolean = true, long: Boolean = false): Sounds {
        val engine = RunningEngine(testScheduler)
        val one = OneSound()
        val clock = SchedulerClock(testScheduler)
        val analytics = Analytics(sent, AnalyticsConsent.Unknown)
        val began = clock.now().toEpochMilliseconds() - 5 * SECOND_MS
        fun stationOf(id: String) = RadioStation(
            id,
            (if (long) listOf(HOUR_S, HOUR_S, HOUR_S) else listOf(30, 20, 40)).map { StationSurah(it * SECOND_MS) },
            loopBeganMs = began,
        )
        val recitation = RecitationPlayer(
            TenSecondAyahs(),
            engine,
            backgroundScope,
            tickMs = LOOK_MS,
            choices = DeviceListeningChoices(kept, mushaf, mushaf),
            clock = clock,
            usage = ListeningCounts(analytics),
            sound = one,
        )
        val counts = RadioCounts(analytics)
        val choices = DeviceRadioChoices(kept)
        val radio = RadioPlayer(
            stations = { id ->
                if (stationKnown) AppResult.Success(stationOf(id)) else AppResult.Failure(AppError.Offline)
            },
            source = TenSecondAyahs(),
            engine = engine,
            scope = backgroundScope,
            tickMs = LOOK_MS,
            clock = clock,
            sound = one,
            usage = counts,
            choices = choices,
            steady = testScheduler.timeSource,
        )
        val names = SurahNames { surah ->
            (mushaf.surahs() as? AppResult.Success)?.value?.firstOrNull { it.number == surah }?.name
        }
        return Sounds(Listening(recitation, mushaf), Radio(radio, names, counts, choices), engine, one)
    }

    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun the_radio_joins_its_station_and_stop_ends_it_each_counted_once() = runAppTest {
        val sounds = sounds()
        assertEquals(RadioState.Off, sounds.radio.state.value)
        sounds.radio.play(RadioFrom.Dhikr)
        assertEquals(RadioState.Loading(FIRST_STATION), sounds.radio.state.value)
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events, "counted at the tap, with the control that asked")
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals("https://audio/1.mp3", sounds.engine.loaded)
        assertEquals(Sound.Radio, sounds.one.playing.value)

        sounds.radio.stop()
        runCurrent()
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(false, sounds.engine.playing)
        assertEquals(null, sounds.one.playing.value)
        val counted = listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}")
        assertEquals(counted, sent.events)

        // A stop when it is off already adds nothing.
        sounds.radio.stop()
        runCurrent()
        assertEquals(counted, sent.events)
    }

    @Test
    fun a_play_asked_for_while_it_plays_is_the_same_listening_and_is_not_counted_again() = runAppTest {
        val sounds = sounds()
        sounds.radio.play(RadioFrom.Dhikr)
        pass(SECOND_MS)
        sounds.radio.play(RadioFrom.Radio)
        pass(SECOND_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events)

        // After a stop the next play is another listening, counted from where it was asked.
        sounds.radio.stop()
        sounds.radio.play(RadioFrom.Radio)
        runCurrent()
        assertEquals(
            listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}", "radio_play{from=radio}"),
            sent.events,
        )
    }

    @Test
    fun the_minutes_of_a_stop_are_the_time_it_sounded_as_a_bucket() = runAppTest {
        val sounds = sounds(long = true)
        sounds.radio.play(RadioFrom.Radio)
        pass(7 * MINUTE_MS)
        sounds.radio.stop()
        runCurrent()
        assertEquals(listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=5-15, reason=user}"), sent.events)
    }

    @Test
    fun nothing_of_the_station_or_of_what_is_on_air_is_in_what_is_sent() = runAppTest {
        val sounds = sounds()
        sounds.radio.play(RadioFrom.Dhikr)
        // Through the first surah's end, into the second.
        pass(30 * SECOND_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, RadioOnAir(surah = 2, next = 3)), sounds.radio.state.value)
        sounds.radio.stop()
        runCurrent()
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}"), sent.events)
        sent.events.forEach { event ->
            listOf(FIRST_STATION, "surah", "ayah", "station").forEach { word ->
                assertEquals(false, word in event, "$word in $event")
            }
        }
    }

    @Test
    fun starting_the_radio_stops_the_recitation_which_is_counted_once_as_stopped_for_another_sound() = runAppTest {
        val sounds = sounds()
        sounds.listening.listenFrom(key(2, 1))
        pass(SECOND_MS)
        assertEquals(true, sounds.listening.state.value.active)

        sounds.radio.play(RadioFrom.Dhikr)
        assertEquals(false, sounds.listening.state.value.active, "the dock, which reads this, has nothing to show")
        assertEquals(false, sounds.listening.state.value.playing)
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        val counted = listOf(
            "audio_play{mode=ayah}",
            "audio_stop{minutes_bucket=0-1, reason=other_sound}",
            "radio_play{from=dhikr}",
        )
        assertEquals(counted, sent.events)

        // Closing the recitation afterwards adds nothing, and the radio plays on.
        sounds.listening.stop()
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals(counted, sent.events)
    }

    @Test
    fun listening_in_the_reader_stops_the_radio_which_is_counted_once_as_stopped_for_another_sound() = runAppTest {
        val sounds = sounds()
        sounds.radio.play(RadioFrom.Radio)
        pass(SECOND_MS)

        sounds.listening.listen(key(2, 2))
        assertEquals(RadioState.Off, sounds.radio.state.value)
        runCurrent()
        assertEquals(true, sounds.listening.state.value.playing)
        assertEquals("https://audio/2.mp3", sounds.engine.loaded)
        assertEquals(Sound.Recitation, sounds.one.playing.value)
        val counted = listOf(
            "radio_play{from=radio}",
            "radio_stop{minutes_bucket=0-1, reason=other_sound}",
            "audio_play{mode=ayah}",
        )
        assertEquals(counted, sent.events)

        // The radio's own stop afterwards tells nothing more.
        sounds.radio.stop()
        runCurrent()
        assertEquals(counted, sent.events)

        // The ayah ends by itself; the radio does not come back.
        pass(11 * SECOND_MS)
        assertEquals(counted + "audio_stop{minutes_bucket=0-1, reason=finished}", sent.events)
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

        sounds.radio.play(RadioFrom.Dhikr)
        pass(LOOK_MS)
        assertEquals(1f, sounds.engine.speed, "a station is never sped up")
        assertEquals(1.25f, sounds.listening.state.value.speed)

        sounds.listening.listenFrom(key(2, 1))
        runCurrent()
        assertEquals(1.25f, sounds.engine.speed, "the next recitation has the speed the person chose")
    }

    @Test
    fun without_a_connection_the_radio_says_so_is_counted_as_an_error_and_still_gives_way_to_a_recitation() =
        runAppTest {
            val sounds = sounds(stationKnown = false)
            sounds.radio.play(RadioFrom.Radio)
            runCurrent()
            assertEquals(RadioState.NoConnection(FIRST_STATION), sounds.radio.state.value)
            val counted = listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=0-1, reason=error}")
            assertEquals(counted, sent.events)

            sounds.listening.listen(key(2, 1))
            runCurrent()
            assertEquals(RadioState.Off, sounds.radio.state.value)
            assertEquals(true, sounds.listening.state.value.playing)
            assertEquals(counted + "audio_play{mode=ayah}", sent.events, "a radio that had failed is not stopped twice")
        }

    @Test
    fun it_names_the_surah_on_air_from_the_bundled_text() = runAppTest {
        val sounds = sounds()
        assertEquals("سورة", sounds.radio.surahName(2))
        assertEquals(null, sounds.radio.surahName(99))
    }

    @Test
    fun the_ayah_on_air_is_told_for_opening_the_mushaf_and_asking_starts_nothing_and_sends_nothing() = runAppTest {
        val sounds = sounds()
        assertEquals(key(1, 1), sounds.radio.verseOnAir(), "five seconds into the first surah")
        pass(8 * SECOND_MS)
        assertEquals(key(1, 2), sounds.radio.verseOnAir())
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(emptyList(), sent.events)
    }

    // «مؤقت النوم», the radio's own

    @Test
    fun the_radios_timer_is_off_until_chosen_is_kept_and_is_not_the_recitations() = runAppTest {
        val sounds = sounds(long = true)
        val reading = DeviceListeningChoices(kept, mushaf, mushaf)
        assertEquals(SleepTimer.Off, sounds.radio.sleepTimer.first())

        sounds.radio.setSleepTimer(SleepTimer.Thirty)
        assertEquals(SleepTimer.Thirty, sounds.radio.sleepTimer.first())
        assertEquals(SleepTimer.Off, reading.sleepTimer.first(), "the recitation's timer is another choice")
        reading.setSleepTimer(SleepTimer.Fifteen)
        assertEquals(SleepTimer.Thirty, sounds.radio.sleepTimer.first(), "and neither changes the other")

        sounds.radio.setSleepTimer(SleepTimer.Off)
        assertEquals(SleepTimer.Off, sounds.radio.sleepTimer.first())
        assertEquals(SleepTimer.Fifteen, reading.sleepTimer.first())
        assertEquals(emptyList(), sent.events, "choosing it sends nothing")
    }

    @Test
    fun the_timer_stops_the_radio_which_is_counted_with_its_reason() = runAppTest {
        val sounds = sounds(long = true)
        sounds.radio.setSleepTimer(SleepTimer.Thirty)
        sounds.radio.play(RadioFrom.Radio)
        runCurrent()
        assertEquals(30.minutes, sounds.radio.sleepLeft.value)
        pass(31 * MINUTE_MS)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertNull(sounds.radio.sleepLeft.value)
        assertEquals(
            listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=15-45, reason=sleep_timer}"),
            sent.events,
        )
    }

    @Test
    fun a_timer_chosen_while_the_radio_plays_counts_from_the_choice() = runAppTest {
        val sounds = sounds(long = true)
        sounds.radio.play(RadioFrom.Dhikr)
        pass(10 * MINUTE_MS)
        assertNull(sounds.radio.sleepLeft.value)
        sounds.radio.setSleepTimer(SleepTimer.Thirty)
        runCurrent()
        assertEquals(30.minutes, sounds.radio.sleepLeft.value)
        sounds.radio.setSleepTimer(SleepTimer.Off)
        runCurrent()
        assertNull(sounds.radio.sleepLeft.value)
    }

    @Test
    fun the_recitations_timer_never_stops_the_radio() = runAppTest {
        val sounds = sounds(long = true)
        DeviceListeningChoices(kept, mushaf, mushaf).setSleepTimer(SleepTimer.Fifteen)
        sounds.radio.play(RadioFrom.Dhikr)
        pass(20 * MINUTE_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertNull(sounds.radio.sleepLeft.value)
    }

    // «المحطات» (R2, ADR 0077)

    @Test
    fun the_station_is_ali_jabers_until_another_is_chosen_which_is_kept_and_is_not_the_mushafs_reciter() = runAppTest {
        val sounds = sounds()
        assertEquals(Reciter.AliJaber, sounds.radio.station.first())
        sounds.radio.setStation(Reciter.MuhammadAyyub, RadioFrom.Radio)
        runCurrent()
        assertEquals(RadioState.Off, sounds.radio.state.value, "a choice starts nothing")
        assertEquals(emptyList(), sent.events)
        assertEquals(Reciter.MuhammadAyyub, sounds().radio.station.first(), "kept on the phone")
        assertEquals(Reciter.AliJaber, DeviceListeningChoices(kept, mushaf, mushaf).reciter())
        sounds.radio.play(RadioFrom.Dhikr)
        pass(SECOND_MS)
        assertEquals(RadioState.Playing("muhammad-ayyub", first), sounds.radio.state.value)
        sounds.radio.setStation(Reciter.AliJaber, RadioFrom.Radio)
        assertNull(kept.observe("radio.station").first(), "the first is what holds unsaid")
    }

    @Test
    fun a_station_chosen_while_the_radio_plays_is_joined_at_once_and_it_is_one_listening() = runAppTest {
        val sounds = sounds()
        sounds.radio.play(RadioFrom.Dhikr)
        pass(SECOND_MS)
        sounds.radio.setStation(Reciter.MuhammadAyyub, RadioFrom.Radio)
        pass(SECOND_MS)
        assertEquals(RadioState.Playing("muhammad-ayyub", first), sounds.radio.state.value)
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events)
    }

    @Test
    fun the_stations_say_what_each_is_on() = runAppTest {
        val now = sounds().radio.stations.first()
        assertEquals(Reciter.entries, now.map { it.reciter })
        val name = sounds().radio.surahName(first.surah)
        assertEquals(List(Reciter.entries.size) { name }, now.map { it.surah })
    }

    // «شغّلها عند فتح ذِكر» (R3)

    @Test
    fun the_switch_is_off_until_turned_on_and_opening_dhikr_then_starts_nothing() = runAppTest {
        val sounds = sounds()
        assertEquals(false, sounds.radio.autoplay.first())
        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(emptyList(), sent.events)

        sounds.radio.setAutoplay(true)
        assertEquals(true, sounds.radio.autoplay.first())
        assertEquals(mapOf("radio.autoplay" to "on"), kept.kept.value, "kept on the phone")
        sounds.radio.setAutoplay(false)
        assertEquals(emptyMap(), kept.kept.value, "off is what holds with nothing kept")
    }

    @Test
    fun with_the_switch_on_opening_dhikr_joins_the_station_counted_once_as_a_start_from_dhikr() = runAppTest {
        val sounds = sounds()
        sounds.radio.setAutoplay(true)
        sounds.radio.openedDhikr()
        assertEquals(RadioState.Loading(FIRST_STATION), sounds.radio.state.value)
        pass(LOOK_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals(Sound.Radio, sounds.one.playing.value)
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events)

        // Opened again while it plays: the same listening.
        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals(listOf("radio_play{from=dhikr}"), sent.events)
    }

    @Test
    fun with_the_switch_on_a_recitation_that_plays_or_stands_paused_is_not_stopped_by_opening_dhikr() = runAppTest {
        val sounds = sounds()
        sounds.radio.setAutoplay(true)
        sounds.listening.listenFrom(key(2, 1))
        pass(SECOND_MS)

        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(true, sounds.listening.state.value.playing, "the recitation plays on")

        // Paused, it still has its bar and its place: a start nobody pressed does not take them.
        sounds.listening.playPause()
        pass(SECOND_MS)
        assertEquals(false, sounds.listening.state.value.playing)
        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertEquals(true, sounds.listening.state.value.active)
        assertEquals(0, sent.events.count { it.startsWith("radio_") || it.startsWith("audio_stop") })

        // Closed by the person, the player is free: the next opening starts the radio.
        sounds.listening.stop()
        pass(SECOND_MS)
        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Playing(FIRST_STATION, first), sounds.radio.state.value)
        assertEquals("radio_play{from=dhikr}", sent.events.last())
    }

    @Test
    fun with_the_switch_on_and_the_station_out_of_reach_nothing_starts_and_nothing_is_counted() = runAppTest {
        val sounds = sounds(stationKnown = false)
        sounds.radio.setAutoplay(true)
        sounds.radio.openedDhikr()
        pass(SECOND_MS)
        assertEquals(RadioState.Off, sounds.radio.state.value)
        assertNull(sounds.one.playing.value)
        assertEquals(emptyList(), sent.events)

        // A press says what it finds.
        sounds.radio.play(RadioFrom.Dhikr)
        pass(SECOND_MS)
        assertEquals(RadioState.NoConnection(FIRST_STATION), sounds.radio.state.value)
    }

    private companion object {
        const val SECOND_MS = 1_000L
        const val MINUTE_MS = 60_000L
        const val HOUR_S = 3_600
    }
}
