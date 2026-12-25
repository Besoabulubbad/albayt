package app.albayt.feature.dhikr

import app.albayt.core.common.AppError
import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The ذِكر page over the radio as the app wires it ([OnAir]): the card plays in place, says what is on air while it
 * does, and its two presses ask for two things. Nothing here makes a noise.
 */
class DhikrViewModelTest {

    private val firstOnAir = RadioAir.Playing(surah = "الفاتحة", next = "البقرة")

    @Test
    fun the_page_opens_with_the_radio_stopped_and_nothing_is_played_or_counted() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio)
        runCurrent()
        assertEquals(DhikrUiState(RadioAir.Stopped), page.state.value)
        assertEquals(false, air.engine.playing)
        assertEquals(emptyList(), air.sent.events, "opening the page starts nothing")
    }

    @Test
    fun the_dial_starts_the_radio_which_loads_and_then_says_the_surah_on_air() = runAppTest {
        val air = OnAir(this)
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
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
        val page = DhikrViewModel(air.radio)
        page.onIntent(DhikrIntent.PlayRadio)
        pass(SECOND_MS)
        page.effects.test {
            page.onIntent(DhikrIntent.Back)
            assertEquals(DhikrEffect.Back, awaitItem())
        }
        assertEquals(true, air.engine.playing)
    }
}
