package app.qurancommunity.core.ui

import app.cash.turbine.test
import app.qurancommunity.core.common.AppError
import app.qurancommunity.core.testing.runAppTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScreenViewModelTest {

    private data class CounterState(val count: Int = 0) : UiState
    private sealed interface CounterIntent : UiIntent {
        data object Increment : CounterIntent
        data object Done : CounterIntent
    }
    private sealed interface CounterEffect : UiEffect {
        data class Finished(val total: Int) : CounterEffect
    }

    private class CounterViewModel : ScreenViewModel<CounterState, CounterIntent, CounterEffect>(CounterState()) {
        override fun handle(intent: CounterIntent) = when (intent) {
            CounterIntent.Increment -> setState { copy(count = count + 1) }
            CounterIntent.Done -> sendEffect(CounterEffect.Finished(currentState.count))
        }
    }

    @Test
    fun `intents_reduce_state`() = runAppTest {
        val vm = CounterViewModel()
        vm.state.test {
            assertEquals(0, awaitItem().count)
            vm.onIntent(CounterIntent.Increment)
            assertEquals(1, awaitItem().count)
        }
    }

    @Test
    fun `effects_are_delivered_once`() = runAppTest {
        val vm = CounterViewModel()
        vm.onIntent(CounterIntent.Increment)
        vm.onIntent(CounterIntent.Done)
        vm.effects.test {
            assertEquals(CounterEffect.Finished(1), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `offline_errors_keep_cached_data_and_other_errors_do_not`() {
        val offline = ScreenState.fromError(AppError.Offline, cached = listOf(1))
        assertEquals(ScreenState.Offline(listOf(1)), offline)
        assertEquals(listOf(1), offline.dataOrNull)
        val error = ScreenState.fromError<List<Int>>(AppError.Remote(500))
        assertEquals(ScreenState.Error(AppError.Remote(500)), error)
        assertNull(error.dataOrNull)
        assertEquals(ScreenState.Empty, ScreenState.fromData(emptyList<Int>()) { it.isEmpty() })
    }
}
