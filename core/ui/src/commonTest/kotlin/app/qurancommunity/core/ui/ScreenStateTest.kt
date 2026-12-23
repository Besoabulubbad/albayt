package app.qurancommunity.core.ui

import app.qurancommunity.core.common.AppError
import app.qurancommunity.core.common.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals

/** The offline-first rule every data screen follows. */
class ScreenStateTest {

    private fun state(loadable: Loadable<List<Int>>) = ScreenState.from(loadable) { it.isEmpty() }

    @Test
    fun `nothing_cached_is_loading_while_fetching_and_offline_or_error_after_a_failure`() {
        assertEquals(ScreenState.Loading, state(Loadable.Loading))
        assertEquals(ScreenState.Offline(null), state(Loadable(null, error = AppError.Offline)))
        assertEquals(ScreenState.Error(AppError.Remote(503)), state(Loadable(null, error = AppError.Remote(503))))
    }

    @Test
    fun `cached_content_stays_on_screen_whatever_the_refresh_did`() {
        assertEquals(ScreenState.Content(listOf(1)), state(Loadable(listOf(1), refreshing = true)))
        assertEquals(ScreenState.Offline(listOf(1)), state(Loadable(listOf(1), error = AppError.Offline)))
        assertEquals(ScreenState.Content(listOf(1)), state(Loadable(listOf(1), error = AppError.Remote(503))))
    }

    @Test
    fun `an_empty_result_is_empty_unless_the_fetch_that_should_fill_it_failed`() {
        assertEquals(ScreenState.Empty, state(Loadable(emptyList())))
        assertEquals(ScreenState.Offline(null), state(Loadable(emptyList(), error = AppError.Offline)))
    }
}
