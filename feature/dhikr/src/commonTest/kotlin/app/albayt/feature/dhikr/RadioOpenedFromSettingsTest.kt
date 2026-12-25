package app.albayt.feature.dhikr

import app.albayt.core.model.SleepTimer
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * «إذاعة القرآن» as the row «الإذاعة» of الإعدادات opens it (docs/specs/screens/dhikr.md, "The radio's settings (R3)"):
 * the radio's own page, with the sheet of its settings open over it from the first moment. Over the radio as the app
 * wires it ([OnAir]).
 */
class RadioOpenedFromSettingsTest {

    private val firstOnAir = RadioAir.Playing(surah = "الفاتحة", next = "البقرة")

    @Test
    fun opened_from_the_settings_of_the_app_the_page_arrives_with_its_settings_open_and_closes_them_once() =
        runAppTest {
            val air = OnAir(this)
            val page = RadioViewModel(air.radio, air.analytics, settingsOpen = true)
            assertTrue(page.state.value.settingsOpen, "from the first moment, before the kept choices are read")
            runCurrent()
            assertEquals(
                RadioUiState(RadioAir.Stopped, SleepTimer.Off, autoplay = false, settingsOpen = true),
                page.state.value,
            )
            assertEquals(RadioAir.Stopped, page.state.value.air, "opening the settings starts nothing")

            // Closed, the page is the radio's own, and nothing opens them again by itself.
            page.onIntent(RadioIntent.Settings(open = false))
            page.onIntent(RadioIntent.Dial)
            pass(MINUTE_MS)
            assertEquals(false, page.state.value.settingsOpen)
            assertEquals(firstOnAir, page.state.value.air)
            assertEquals(listOf("radio_play{from=radio}"), air.sent.events)
        }

    @Test
    fun opened_any_other_way_the_page_arrives_with_its_settings_closed() = runAppTest {
        val air = OnAir(this)
        val page = RadioViewModel(air.radio, air.analytics)
        runCurrent()
        assertEquals(false, page.state.value.settingsOpen)
    }
}
