package app.albayt.core.data

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesTest : PlatformTest() {

    private val database by lazy { inMemoryUserDatabase() }
    private val preferences by lazy { LocalPreferencesRepository(database, TestDispatcherProvider()) }

    @Test
    fun a_preference_is_kept_replaced_and_removed() = runAppTest {
        assertNull(preferences.get("k"))
        preferences.put("k", "1")
        preferences.put("k", "2")
        assertEquals("2", preferences.get("k"))
        preferences.remove("k")
        assertNull(preferences.get("k"))
    }

    /**
     * A setting is written from its page's own scope, on another thread. The page can close before that thread has
     * begun: a press on Back straight after the choice did win that race on a loaded machine (26 December 2026,
     * `NavigationJourneyTest`), and the choice was lost. Here the asker is gone before the write begins.
     */
    @Test
    fun a_preference_is_kept_and_removed_though_its_asker_is_gone_before_the_write_began() = runAppTest { main ->
        val preferences = LocalPreferencesRepository(database, OwnThreadForWrites(main.dispatcher, testScheduler))

        val kept = launch(start = CoroutineStart.UNDISPATCHED) { preferences.put("k", "1") }
        kept.cancel()
        advanceUntilIdle()
        assertEquals("1", preferences.get("k"))

        val removed = launch(start = CoroutineStart.UNDISPATCHED) { preferences.remove("k") }
        removed.cancel()
        advanceUntilIdle()
        assertNull(preferences.get("k"))
    }

    /** The app's shape: writes go to a dispatcher of their own, so one asked for has not begun when its asker goes. */
    private class OwnThreadForWrites(
        override val main: CoroutineDispatcher,
        scheduler: TestCoroutineScheduler,
    ) : DispatcherProvider {
        override val io: CoroutineDispatcher = StandardTestDispatcher(scheduler)
        override val default: CoroutineDispatcher get() = io
    }
}
