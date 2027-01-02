package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.analytics.AnalyticsConsent
import app.albayt.core.audio.RecitationPlayer
import app.albayt.core.model.ListenUntil
import app.albayt.core.model.RecitationEnd
import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.RecordingSink
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

/**
 * Listening as it is counted (tracking plan, Q7): one `audio_play` and one `audio_stop` for every recitation, with
 * why it stopped and for how long it sounded, and nothing of what was recited.
 */
class ListeningCountsTest {

    private val sent = RecordingSink()
    private val mushaf = SmallMushaf()
    private val choices = DeviceListeningChoices(MemoryPreferences(), mushaf, mushaf)
    private val engine = PlacedEngine()

    private fun TestScope.player(
        failing: Boolean = false,
        consent: AnalyticsConsent = AnalyticsConsent.Unknown,
    ) = RecitationPlayer(
        TenSecondAyahs(failing),
        engine,
        backgroundScope,
        tickMs = LOOK_MS,
        choices = choices,
        clock = SchedulerClock(testScheduler),
        usage = ListeningCounts(Analytics(sent, consent)),
    )

    private fun TestScope.at(ms: Long) {
        engine.ms = ms
        advanceTimeBy(LOOK_MS + 1)
        runCurrent()
    }

    @Test
    fun a_recitation_that_reaches_its_end_is_counted_as_finished() = runAppTest {
        choices.setUntil(ListenUntil.SurahEnd)
        val player = player()
        player.playFrom(key(2, 3))
        runCurrent()
        assertEquals(listOf("audio_play{mode=ayah}"), sent.events)
        at(3 * TEN_SECONDS)
        assertEquals(RecitationEnd.Finished, player.state.value.ended)
        assertEquals(listOf("audio_play{mode=ayah}", "audio_stop{minutes_bucket=0-1, reason=finished}"), sent.events)

        // Closing the player afterwards stops no sound, and is not counted.
        player.stop()
        runCurrent()
        assertEquals(2, sent.events.size)
    }

    @Test
    fun a_selection_stopped_by_the_person_is_counted_with_the_time_it_sounded() = runAppTest {
        val player = player()
        player.playRange(key(2, 1), key(2, 3))
        runCurrent()
        at(1_000)
        advanceTimeBy(6.minutes)
        player.stop()
        runCurrent()
        assertEquals(listOf("audio_play{mode=selection}", "audio_stop{minutes_bucket=5-15, reason=user}"), sent.events)
    }

    @Test
    fun the_sleep_timer_s_stop_is_counted_as_its_own() = runAppTest {
        choices.setSleepTimer(SleepTimer.Thirty)
        val player = player()
        player.playFrom(key(2, 1))
        runCurrent()
        at(1_000)
        advanceTimeBy(30.minutes)
        at(TEN_SECONDS)
        assertEquals(RecitationEnd.SleepTimer, player.state.value.ended)
        assertEquals("audio_stop{minutes_bucket=15-45, reason=sleep_timer}", sent.events.last())
        assertEquals(2, sent.events.size)
    }

    @Test
    fun a_recitation_that_cannot_be_fetched_is_counted_as_an_error_once() = runAppTest {
        val player = player(failing = true)
        player.playFrom(key(2, 1))
        runCurrent()
        // The reader clears a failed player.
        player.stop()
        runCurrent()
        assertEquals(listOf("audio_play{mode=ayah}", "audio_stop{minutes_bucket=0-1, reason=error}"), sent.events)
    }

    @Test
    fun another_ayah_played_in_its_place_ends_the_first_and_starts_a_second() = runAppTest {
        val player = player()
        player.playFrom(key(2, 1))
        runCurrent()
        player.playFrom(key(3, 1))
        runCurrent()
        assertEquals(
            listOf("audio_play{mode=ayah}", "audio_stop{minutes_bucket=0-1, reason=user}", "audio_play{mode=ayah}"),
            sent.events,
        )
    }

    @Test
    fun nothing_is_sent_once_the_person_turned_counting_off() = runAppTest {
        val player = player(consent = AnalyticsConsent.Denied)
        player.playFrom(key(2, 3))
        runCurrent()
        at(3 * TEN_SECONDS)
        assertEquals(emptyList(), sent.events)
    }
}
