package app.albayt.app.shared

import android.content.Context
import app.albayt.core.common.Problems
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The net under the app's work is spread by the app's own start and by nothing else (docs/specs/errors.md,
 * version 1): a running app does not close for an exception that nothing caught, and a test, which starts Koin by
 * itself, still fails for one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppStartTest {

    @Test
    fun the_app_spreads_the_net_as_it_starts_and_nothing_spreads_it_before() {
        assertFalse(Problems.spread, "no test spreads the net by itself")
        try {
            initKoin(extra = listOf(module { single<Context> { RuntimeEnvironment.getApplication() } }))
            assertTrue(Problems.spread)
        } finally {
            stopKoin()
            Problems.spread(null)
        }
    }
}
