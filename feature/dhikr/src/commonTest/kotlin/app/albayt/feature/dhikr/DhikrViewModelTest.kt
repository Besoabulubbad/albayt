package app.albayt.feature.dhikr

import app.albayt.core.common.AppError
import app.albayt.core.model.SleepTimer
import app.albayt.core.model.Sound
import app.albayt.core.realtime.NoService
import app.albayt.core.realtime.standin.Cast
import app.albayt.core.realtime.standin.StandInHouse
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The ذِكر page over the radio as the app wires it ([OnAir]): the card plays in place, says what is on air while it
 * does, and its two presses ask for two things; and with «شغّلها عند فتح ذِكر» on, opening the page starts the radio,
 * in each of the cases where it does and where it does not. Nothing here makes a noise.
 */
class DhikrViewModelTest {

    private val firstOnAir = RadioAir.Playing(surah = "الفاتحة", next = "البقرة")

    @Test
    fun the_page_opens_with_the_radio_stopped_and_nothing_is_played_or_counted() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        pass(MINUTE_MS)
        assertEquals(DhikrUiState(RadioAir.Stopped), page.state.value)
        assertEquals(false, air.engine.playing)
        assertEquals(emptyList(), air.source.asked, "the switch is off: nothing is asked of the source")
        assertEquals(emptyList(), air.sent.events, "opening the page starts nothing")
    }

    @Test
    fun the_line_an_owner_shows_is_there_from_the_first_frame_and_goes_with_its_switch() = runAppTest {
        val house = StandInHouse()
        val owner = house.phone("owner").also { it.signInAs(Cast.owner) }
        val sara = house.phone("sara").also { it.signInAs(Cast.sara) }
        owner.house.setAnnouncement("بث جديد غدًا بعد الفجر", shown = true)
        val page = DhikrViewModel(OnAir(this).radio, sara.house)
        assertEquals("بث جديد غدًا بعد الفجر", page.state.value.announcement)
        owner.house.setAnnouncement("بث جديد الليلة", shown = true)
        runCurrent()
        assertEquals("بث جديد الليلة", page.state.value.announcement)
        owner.house.setAnnouncement("بث جديد الليلة", shown = false)
        runCurrent()
        assertNull(page.state.value.announcement)
    }

    @Test
    fun the_dial_starts_the_radio_which_loads_and_then_says_the_surah_on_air() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        runCurrent()
        assertEquals(RadioAir.Loading, page.state.value.radio, "from the tap until the first sound")
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted)

        pass(LOOK_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        assertEquals(true, air.engine.playing)
        assertEquals("https://audio.invalid/1.mp3", air.engine.loaded)
        assertEquals(FIVE_SECONDS + LOOK_MS, air.engine.position().ms, "joined where the air is, not at the start")
    }

    @Test
    fun the_dial_while_it_plays_stops_it_and_the_next_press_joins_the_present_not_the_old_place() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(10 * SECOND_MS)
        assertEquals(firstOnAir, page.state.value.radio)

        page.onIntent(DhikrIntent.PlayRadio)
        runCurrent()
        assertEquals(RadioAir.Stopped, page.state.value.radio)
        assertEquals(false, air.engine.playing)
        assertEquals(1, air.engine.stops, "stopped, not paused: the engine is emptied")
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}"), air.counted)

        // Seven minutes of silence, then play: the air went on meanwhile.
        pass(7 * MINUTE_MS)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(LOOK_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        val present = FIVE_SECONDS + 10 * SECOND_MS + 7 * MINUTE_MS + LOOK_MS
        assertEquals(present, air.engine.position().ms, "the present, seven minutes on: not where it stopped")
        assertEquals(
            listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}", "radio_play{from=dhikr}"),
            air.counted,
        )
    }

    @Test
    fun the_dial_while_the_sound_is_on_its_way_stops_it_too() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        runCurrent()
        assertEquals(RadioAir.Loading, page.state.value.radio)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(RadioAir.Stopped, page.state.value.radio)
        assertEquals(false, air.engine.playing)
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}"), air.counted)
    }

    @Test
    fun the_cards_line_follows_the_air_into_the_next_surah() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(HOUR_MS)
        assertEquals(RadioAir.Playing(surah = "البقرة", next = "آل عمران"), page.state.value.radio)
        pass(2 * HOUR_MS)
        assertEquals(firstOnAir, page.state.value.radio, "after the last surah, the first")
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted, "a change of surah is not counted")
    }

    @Test
    fun a_press_on_the_cards_words_asks_for_the_radios_page_and_touches_no_sound() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.effects.test {
            page.onIntent(DhikrIntent.OpenRadio)
            assertEquals(DhikrEffect.OpenRadio, awaitItem())
            assertEquals(RadioAir.Stopped, page.state.value.radio, "opening the radio's page does not start it")

            // Nor does it stop a radio that plays.
            page.onIntent(DhikrIntent.PlayRadio)
            pass(SECOND_MS)
            page.onIntent(DhikrIntent.OpenRadio)
            assertEquals(DhikrEffect.OpenRadio, awaitItem())
            assertEquals(firstOnAir, page.state.value.radio)
        }
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted)
    }

    @Test
    fun without_a_connection_the_card_says_so_and_the_next_press_tries_again() = runAppTest {
        val air = OnAir(this)
        air.source.failing = true
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(RadioAir.NoConnection, page.state.value.radio)
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=error}"), air.counted)

        // The connection is back: the same dial starts it.
        air.source.failing = false
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        assertEquals("radio_play{from=dhikr}", air.counted.last())
    }

    @Test
    fun a_sound_that_fails_for_another_reason_says_it_failed_and_the_next_press_tries_again() = runAppTest {
        val air = OnAir(this)
        air.source.failing = true
        air.source.error = AppError.Remote(503)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(RadioAir.Failed, page.state.value.radio)

        // A file lost in its middle fails the same way, once.
        air.source.failing = false
        page.onIntent(DhikrIntent.PlayRadio)
        pass(2 * MINUTE_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        air.engine.broken = true
        pass(SECOND_MS)
        assertEquals(RadioAir.Failed, page.state.value.radio)
        assertEquals(
            listOf(
                "radio_play{from=dhikr}",
                "radio_stop{minutes_bucket=0-1, reason=error}",
                "radio_play{from=dhikr}",
                "radio_stop{minutes_bucket=1-5, reason=error}",
            ),
            air.counted,
        )
    }

    @Test
    fun back_leaves_the_page_and_the_radio_plays_on() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio, NoService.house)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        page.effects.test {
            page.onIntent(DhikrIntent.Back)
            assertEquals(DhikrEffect.Back, awaitItem())
        }
        assertEquals(true, air.engine.playing)
    }

    // «شغّلها عند فتح ذِكر» (the radio's settings, R3)

    /** The switch as the radio's own page keeps it. */
    private suspend fun OnAir.autoplay() = radio.setAutoplay(true)

    @Test
    fun with_the_switch_on_opening_the_page_starts_the_radio_at_the_present_counted_once_as_from_dhikr() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        val page = DhikrViewModel(air.radio, NoService.house)
        runCurrent()
        assertEquals(RadioAir.Loading, page.state.value.radio, "until the first sound, as after a press")
        pass(LOOK_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        assertEquals(true, air.engine.playing)
        assertEquals(FIVE_SECONDS + LOOK_MS, air.engine.position().ms, "joined where the air is")
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted)

        // The dial stops it, as it stops any listening, and it does not start again by itself on this page.
        page.onIntent(DhikrIntent.PlayRadio)
        pass(MINUTE_MS)
        assertEquals(RadioAir.Stopped, page.state.value.radio)
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=user}"), air.counted)
    }

    @Test
    fun with_the_switch_on_each_opening_starts_it_and_a_radio_already_on_air_is_left_as_it_is() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        DhikrViewModel(air.radio, NoService.house)
        pass(10 * MINUTE_MS)
        val asked = air.source.asked.size

        // Opened again while it plays: the same listening, not joined anew and not counted again.
        val again = DhikrViewModel(air.radio, NoService.house)
        runCurrent()
        assertEquals(firstOnAir, again.state.value.radio, "no loading: it was not started again")
        assertEquals(asked, air.source.asked.size, "nothing was asked of the source for it")
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted)

        // Stopped, and the page opened once more: it starts again.
        again.onIntent(DhikrIntent.PlayRadio)
        runCurrent()
        val third = DhikrViewModel(air.radio, NoService.house)
        pass(SECOND_MS)
        assertEquals(firstOnAir, third.state.value.radio)
        assertEquals(2, air.counted.count { it == "radio_play{from=dhikr}" })
    }

    @Test
    fun with_the_switch_on_and_another_sound_under_way_nothing_starts_and_that_sound_is_not_stopped() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        var stopped = 0
        air.one.seat(Sound.Recitation) { stopped++ }
        air.one.take(Sound.Recitation)

        val page = DhikrViewModel(air.radio, NoService.house)
        pass(MINUTE_MS)
        assertEquals(RadioAir.Stopped, page.state.value.radio)
        assertEquals(0, stopped, "a start nobody pressed stops nothing")
        assertEquals(Sound.Recitation, air.one.playing.value)
        assertEquals(emptyList(), air.source.asked, "nothing is fetched for a radio that will not start")
        assertEquals(emptyList(), air.sent.events)

        // A press is the person's own ask: it starts the radio over the other sound, as it always did.
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        assertEquals(1, stopped)
    }

    @Test
    fun with_the_switch_on_and_no_way_to_play_nothing_starts_nothing_is_said_and_nothing_is_counted() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        air.source.failing = true // no connection, and the surah on air is not on the phone
        val page = DhikrViewModel(air.radio, NoService.house)
        page.state.test {
            assertEquals(RadioAir.Stopped, awaitItem().radio)
            pass(MINUTE_MS)
            expectNoEvents() // not «يُحمَّل الصوت», not «تحتاج اتصالًا»: the card never changed
        }
        assertEquals(false, air.engine.playing)
        assertNull(air.engine.loaded)
        assertEquals(emptyList(), air.sent.events)

        // The person's own press says what it finds.
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(RadioAir.NoConnection, page.state.value.radio)
    }

    @Test
    fun with_the_switch_on_and_a_source_that_refuses_or_a_station_unknown_nothing_starts_either() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        air.source.failing = true
        air.source.error = AppError.Remote(503)
        val refused = DhikrViewModel(air.radio, NoService.house)
        pass(MINUTE_MS)
        assertEquals(RadioAir.Stopped, refused.state.value.radio)

        air.source.failing = false
        air.stationError = AppError.Offline
        val unknown = DhikrViewModel(air.radio, NoService.house)
        pass(MINUTE_MS)
        assertEquals(RadioAir.Stopped, unknown.state.value.radio)
        assertEquals(emptyList(), air.sent.events)
    }

    @Test
    fun a_start_by_the_switch_whose_file_cannot_be_opened_ends_off_and_says_nothing_of_a_failure() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        // The source answers, as it does from what it fetched earlier, but the file itself cannot be had.
        air.engine.broken = true
        val page = DhikrViewModel(air.radio, NoService.house)
        pass(MINUTE_MS)
        assertEquals(RadioAir.Stopped, page.state.value.radio, "not «تعذّر تشغيل الإذاعة»: nobody asked for it")
        assertEquals(false, air.engine.playing)
        assertNull(air.one.playing.value, "the radio does not keep the player")
        assertEquals(listOf("radio_play{from=dhikr}", "radio_stop{minutes_bucket=0-1, reason=error}"), air.counted)

        // The same failure after a press is said, as before.
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        assertEquals(RadioAir.Failed, page.state.value.radio)
    }

    @Test
    fun a_start_by_the_switch_that_was_heard_and_then_fails_says_so_like_any_listening() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        val page = DhikrViewModel(air.radio, NoService.house)
        pass(2 * MINUTE_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        air.engine.broken = true
        pass(SECOND_MS)
        assertEquals(RadioAir.Failed, page.state.value.radio)
    }

    @Test
    fun a_press_while_the_switchs_start_is_still_asking_the_source_is_the_one_listening() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        air.source.delayMs = SECOND_MS
        val page = DhikrViewModel(air.radio, NoService.house)
        runCurrent()
        assertEquals(RadioAir.Stopped, page.state.value.radio, "nothing is said while the source is asked")
        page.onIntent(DhikrIntent.PlayRadio)
        pass(MINUTE_MS)
        assertEquals(firstOnAir, page.state.value.radio)
        assertEquals(listOf("radio_play{from=dhikr}"), air.counted, "one listening, counted once")
    }

    @Test
    fun with_the_switch_on_the_radios_timer_counts_from_the_opening() = runAppTest {
        val air = OnAir(this)
        air.autoplay()
        air.radio.setSleepTimer(SleepTimer.Fifteen)
        val page = DhikrViewModel(air.radio, NoService.house)
        pass(16 * MINUTE_MS)
        assertEquals(RadioAir.Stopped, page.state.value.radio)
        assertEquals("radio_stop{minutes_bucket=15-45, reason=sleep_timer}", air.counted.last())
    }
}
