package app.albayt.feature.dhikr

import app.albayt.core.testing.runAppTest
import app.cash.turbine.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The ذِكر page before the radio can play: it says «قريبًا» to a press, and goes nowhere but back. */
class DhikrViewModelTest {

    @Test
    fun the_page_opens_with_nothing_said() = runAppTest {
        assertEquals(DhikrUiState(soon = false), DhikrViewModel().state.value)
    }

    @Test
    fun a_press_on_the_radios_card_says_soon_until_the_line_has_been_shown_and_goes_nowhere() = runAppTest {
        val page = DhikrViewModel()
        page.effects.test {
            page.onIntent(DhikrIntent.OpenRadio)
            assertTrue(page.state.value.soon)
            page.onIntent(DhikrIntent.SoonShown)
            assertFalse(page.state.value.soon)
            expectNoEvents()
        }
    }

    @Test
    fun a_press_on_the_dial_says_soon_too_since_the_radio_cannot_play_yet() = runAppTest {
        val page = DhikrViewModel()
        page.effects.test {
            page.onIntent(DhikrIntent.PlayRadio)
            assertTrue(page.state.value.soon)
            // A second press while the line shows leaves it showing.
            page.onIntent(DhikrIntent.OpenRadio)
            assertTrue(page.state.value.soon)
            page.onIntent(DhikrIntent.SoonShown)
            assertFalse(page.state.value.soon)
            expectNoEvents()
        }
    }

    @Test
    fun back_leaves_the_page() = runAppTest {
        val page = DhikrViewModel()
        page.effects.test {
            page.onIntent(DhikrIntent.Back)
            assertEquals(DhikrEffect.Back, awaitItem())
        }
    }
}
