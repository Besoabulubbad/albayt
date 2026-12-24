package app.albayt.core.data

import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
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
}
