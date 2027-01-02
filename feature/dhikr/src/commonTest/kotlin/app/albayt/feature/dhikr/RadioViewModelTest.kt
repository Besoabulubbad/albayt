package app.albayt.feature.dhikr

import app.albayt.core.common.AppError
import app.albayt.core.domain.StationNow
import app.albayt.core.model.RadioState
import app.albayt.core.model.Reciter
import app.albayt.core.model.SleepTimer
import app.albayt.core.realtime.NoService
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * «إذاعة القرآن» (R1) over the radio as the app wires it ([OnAir]): every state of its head, its timer, and the
 * Mushaf opened at the ayah on air. Nothing here makes a noise.
 */
class RadioViewModelTest {

    private val firstOnAir = RadioAir.Playing(surah = "الفاتحة", next = "البقرة")

    private fun TestScope.page(air: OnAir) = RadioViewModel(air.radio, air.analytics).also { runCurrent() }

    // The head, state by state

    @Test
    fun the_page_opens_with_the_radio_stopped_its_timer_off_and_nothing_counted() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        assertEquals(RadioUiState(RadioAir.Stopped, sleepTimer = SleepTimer.Off, autoplay = false), page.state.value)
        assertEquals(emptyList(), air.sent.events)
    }

    @Test
    fun the_dial_starts_it_loading_from_the_tap_to_the_first_sound_then_on_air_with_what_comes_next() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        runCurrent()
        assertEquals(RadioAir.Loading, page.state.value.air)
        assertEquals(listOf("radio_play{from=radio}"), air.counted)
        pass(LOOK_MS)
        assertEquals(firstOnAir, page.state.value.air)

        // Into the next surah: the line and the one after it both move.
        pass(HOUR_MS)
        assertEquals(RadioAir.Playing(surah = "البقرة", next = "آل عمران"), page.state.value.air)
    }

    @Test
    fun the_dial_while_it_plays_stops_it_once_and_a_new_start_joins_the_present() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(6 * MINUTE_MS)
        page.onIntent(RadioIntent.Dial)
        runCurrent()
        assertEquals(RadioAir.Stopped, page.state.value.air)
        assertEquals(false, air.engine.playing)
        assertEquals(listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=5-15, reason=user}"), air.counted)

        pass(20 * MINUTE_MS)
        page.onIntent(RadioIntent.Dial)
        pass(LOOK_MS)
        assertEquals(firstOnAir, page.state.value.air)
        val present = FIVE_SECONDS + 26 * MINUTE_MS + LOOK_MS
        assertEquals(present, air.engine.position().ms, "the present, not where it stopped")
        assertEquals(1, air.counted.count { it.startsWith("radio_stop") }, "the stop was counted once")
    }

    @Test
    fun the_page_opened_while_the_radio_plays_shows_it_on_air_at_once() = runAppTest {
        val air = OnAir(this)
        // Started from the ذِكر page's card.
        DhikrViewModel(air.radio, NoService.house).onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        val page = page(air)
        assertEquals(firstOnAir, page.state.value.air)
        // Its dial stops what the card started; the stop is the listening's one stop.
        page.onIntent(RadioIntent.Dial)
        runCurrent()
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}"), air.counted)
    }

    @Test
    fun without_a_connection_for_the_surah_on_air_it_says_so_and_retry_tries_again() = runAppTest {
        val air = OnAir(this)
        air.source.failing = true
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(SECOND_MS)
        assertEquals(RadioAir.NoConnection, page.state.value.air)
        assertEquals(false, air.engine.playing)

        // Still none: it says so again, and each try is its own listening.
        page.onIntent(RadioIntent.Retry)
        pass(SECOND_MS)
        assertEquals(RadioAir.NoConnection, page.state.value.air)

        air.source.failing = false
        page.onIntent(RadioIntent.Retry)
        pass(SECOND_MS)
        assertEquals(firstOnAir, page.state.value.air)
        assertEquals(
            listOf(
                "radio_play{from=radio}",
                "radio_stop{minutes_bucket=0-1, reason=error}",
                "radio_play{from=radio}",
                "radio_stop{minutes_bucket=0-1, reason=error}",
                "radio_play{from=radio}",
            ),
            air.counted,
        )
    }

    @Test
    fun a_failure_that_is_not_the_connection_says_it_failed_and_retry_tries_again() = runAppTest {
        val air = OnAir(this)
        air.stationError = AppError.NotFound("station")
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(SECOND_MS)
        assertEquals(RadioAir.Failed, page.state.value.air)
        air.stationError = null
        page.onIntent(RadioIntent.Retry)
        pass(SECOND_MS)
        assertEquals(firstOnAir, page.state.value.air)
    }

    @Test
    fun a_file_lost_in_its_middle_ends_the_radio_once_and_says_it_failed() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(MINUTE_MS + SECOND_MS)
        air.engine.broken = true
        pass(MINUTE_MS)
        assertEquals(RadioAir.Failed, page.state.value.air)
        assertEquals(listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=1-5, reason=error}"), air.counted)
    }

    // «مؤقت النوم»

    @Test
    fun the_settings_open_and_a_timer_chosen_in_them_is_kept_and_leaves_them_open() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Settings(open = true))
        assertTrue(page.state.value.settingsOpen)
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Thirty))
        runCurrent()
        assertTrue(page.state.value.settingsOpen, "a choice does not close the settings")
        assertEquals(SleepTimer.Thirty, page.state.value.sleepTimer)
        assertNull(page.state.value.sleepMinutesLeft, "nothing counts while the radio is off")
        assertEquals(mapOf("radio.sleepTimer" to "30"), air.kept.kept.value, "kept on the phone, as the radio's own")

        // Closed, the choice stays as it was made.
        page.onIntent(RadioIntent.Settings(open = false))
        assertEquals(false, page.state.value.settingsOpen)
        assertEquals(SleepTimer.Thirty, page.state.value.sleepTimer)
        assertEquals(emptyList(), air.sent.events, "choosing the radio's timer sends nothing")
    }

    @Test
    fun a_kept_choice_is_shown_by_a_page_opened_later() = runAppTest {
        val air = OnAir(this)
        page(air).onIntent(RadioIntent.ChooseTimer(SleepTimer.Sixty))
        runCurrent()
        assertEquals(SleepTimer.Sixty, page(air).state.value.sleepTimer)
    }

    @Test
    fun while_the_radio_plays_the_row_says_the_minutes_left_and_the_timer_stops_it() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Fifteen))
        runCurrent()
        page.onIntent(RadioIntent.Dial)
        pass(SECOND_MS)
        assertEquals(15, page.state.value.sleepMinutesLeft, "the minute under way is counted")
        pass(3 * MINUTE_MS)
        assertEquals(12, page.state.value.sleepMinutesLeft)
        pass(11 * MINUTE_MS + 30 * SECOND_MS)
        assertEquals(1, page.state.value.sleepMinutesLeft)

        // The time is up 15:05 into the surah; the ayah on air ends at 15:10.
        pass(31 * SECOND_MS)
        assertEquals(0, page.state.value.sleepMinutesLeft, "the ayah on air is heard to its end")
        assertEquals(firstOnAir, page.state.value.air)
        pass(10 * SECOND_MS)
        assertEquals(RadioAir.Stopped, page.state.value.air)
        assertNull(page.state.value.sleepMinutesLeft)
        assertEquals(SleepTimer.Fifteen, page.state.value.sleepTimer, "the choice stays for the next listening")
        val counted = listOf("radio_play{from=radio}", "radio_stop{minutes_bucket=15-45, reason=sleep_timer}")
        assertEquals(counted, air.counted)
    }

    @Test
    fun a_timer_chosen_while_it_plays_counts_from_the_choice_and_the_same_time_again_starts_it_over() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(10 * MINUTE_MS)
        assertNull(page.state.value.sleepMinutesLeft)
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Thirty))
        runCurrent()
        assertEquals(30, page.state.value.sleepMinutesLeft)
        pass(28 * MINUTE_MS)
        assertEquals(2, page.state.value.sleepMinutesLeft)
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Thirty))
        runCurrent()
        assertEquals(30, page.state.value.sleepMinutesLeft)

        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Off))
        runCurrent()
        assertNull(page.state.value.sleepMinutesLeft)
        assertEquals(SleepTimer.Off, page.state.value.sleepTimer)
        pass(HOUR_MS)
        assertTrue(page.state.value.air is RadioAir.Playing, "with the timer off nothing stops it")
    }

    // «شغّلها عند فتح ذِكر»

    @Test
    fun the_switch_is_off_until_turned_on_then_kept_and_counted_once_for_each_change() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        assertEquals(false, page.state.value.autoplay, "off until the person turns it on")

        page.onIntent(RadioIntent.Autoplay(on = true))
        assertEquals(true, page.state.value.autoplay, "shown at once")
        runCurrent()
        assertEquals(mapOf("radio.autoplay" to "on"), air.kept.kept.value)
        assertEquals(listOf("setting_change{setting=radio_autoplay, value=on}"), air.sent.events)
        assertEquals(RadioAir.Stopped, page.state.value.air, "turning it on starts nothing on this page")

        // The value it already has is not counted again.
        page.onIntent(RadioIntent.Autoplay(on = true))
        runCurrent()
        assertEquals(1, air.sent.events.size)

        page.onIntent(RadioIntent.Autoplay(on = false))
        runCurrent()
        assertEquals(false, page.state.value.autoplay)
        assertEquals(emptyMap(), air.kept.kept.value, "off is what holds with nothing kept")
        assertEquals("setting_change{setting=radio_autoplay, value=off}", air.sent.events.last())
        assertEquals(2, air.sent.events.size)
    }

    @Test
    fun the_switch_turned_on_is_on_for_a_page_opened_later_and_what_is_kept_wrongly_is_off() = runAppTest {
        val air = OnAir(this)
        page(air).onIntent(RadioIntent.Autoplay(on = true))
        runCurrent()
        assertEquals(true, page(air).state.value.autoplay)

        air.kept.put("radio.autoplay", "yes")
        assertEquals(false, page(air).state.value.autoplay, "only «on» is on")
        assertEquals(1, air.sent.events.size, "reading what is kept counts nothing")
    }

    @Test
    fun the_switch_and_the_timer_are_two_choices_and_neither_changes_the_other() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Autoplay(on = true))
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Fifteen))
        runCurrent()
        assertEquals(mapOf("radio.autoplay" to "on", "radio.sleepTimer" to "15"), air.kept.kept.value)
        page.onIntent(RadioIntent.ChooseTimer(SleepTimer.Off))
        runCurrent()
        assertEquals(true, page.state.value.autoplay)
        assertEquals(SleepTimer.Off, page.state.value.sleepTimer)
    }

    // «افتح السورة التي تُتلى»

    @Test
    fun open_the_surah_opens_the_mushaf_at_the_ayah_on_air_and_is_counted_once() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        // 25 seconds into the test the air is thirty seconds into the first surah: its fourth ayah has just begun.
        pass(25 * SECOND_MS)
        page.effects.test {
            page.onIntent(RadioIntent.OpenSurah)
            assertEquals(RadioEffect.OpenMushaf("1:4"), awaitItem())
        }
        assertEquals(firstOnAir, page.state.value.air, "the radio plays on")
        assertEquals(true, air.engine.playing)
        assertEquals(listOf("radio_play{from=radio}", "radio_open_surah{}"), air.counted)
    }

    @Test
    fun it_opens_the_surah_on_air_while_the_radio_is_stopped_too_and_starts_nothing() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        pass(HOUR_MS + 12 * SECOND_MS)
        page.effects.test {
            page.onIntent(RadioIntent.OpenSurah)
            assertEquals(RadioEffect.OpenMushaf("2:2"), awaitItem(), "seventeen seconds into the second surah")
        }
        assertEquals(RadioAir.Stopped, page.state.value.air)
        assertEquals(false, air.engine.playing)
        assertEquals(listOf("radio_open_surah{}"), air.counted)
    }

    @Test
    fun without_the_surahs_timings_it_opens_the_surah_at_its_first_ayah() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        pass(HOUR_MS + 12 * MINUTE_MS)
        air.source.failing = true
        page.effects.test {
            page.onIntent(RadioIntent.OpenSurah)
            assertEquals(RadioEffect.OpenMushaf("2:1"), awaitItem())
        }
    }

    @Test
    fun each_opening_is_counted_and_nothing_of_the_surah_or_the_ayah_is_sent() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.effects.test {
            page.onIntent(RadioIntent.OpenSurah)
            awaitItem()
            pass(MINUTE_MS)
            page.onIntent(RadioIntent.OpenSurah)
            assertEquals(RadioEffect.OpenMushaf("1:7"), awaitItem())
        }
        assertEquals(listOf("radio_open_surah{}", "radio_open_surah{}"), air.sent.events)
    }

    @Test
    fun the_stations_open_with_what_each_is_on_and_a_choice_closes_them_and_is_heard_from_then_on() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(1_000)
        page.onIntent(RadioIntent.Stations(open = true))
        runCurrent()
        assertEquals(true, page.state.value.stationsOpen)
        assertEquals(Reciter.entries.map { StationNow(it, "الفاتحة") }, page.state.value.stations)
        page.onIntent(RadioIntent.ChooseStation(Reciter.MuhammadAyyub))
        pass(1_000)
        assertEquals(false, page.state.value.stationsOpen)
        assertEquals(Reciter.MuhammadAyyub, page.state.value.station)
        assertEquals("muhammad-ayyub", assertIs<RadioState.Playing>(air.radio.state.value).station)
        assertEquals(listOf("radio_play{from=radio}"), air.counted, "one listening, and nothing of the station")
        assertEquals(Reciter.MuhammadAyyub, page(air).state.value.station, "a page opened later says it too")
    }

    @Test
    fun back_leaves_the_page_and_the_radio_plays_on() = runAppTest {
        val air = OnAir(this)
        val page = page(air)
        page.onIntent(RadioIntent.Dial)
        pass(SECOND_MS)
        page.effects.test {
            page.onIntent(RadioIntent.Back)
            assertEquals(RadioEffect.Back, awaitItem())
        }
        assertEquals(true, air.engine.playing)
    }
}
