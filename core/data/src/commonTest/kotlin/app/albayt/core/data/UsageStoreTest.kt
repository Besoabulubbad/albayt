package app.albayt.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the phone remembers about usage counts: the switch turned off, and the line that tells of them. */
class UsageStoreTest {

    private class Prefs : PreferencesRepository {
        val kept = MutableStateFlow(emptyMap<String, String>())

        override fun observe(key: String): Flow<String?> = kept.map { it[key] }

        override suspend fun put(key: String, value: String) {
            kept.value += key to value
        }

        override suspend fun remove(key: String) {
            kept.value -= key
        }
    }

    @Test
    fun counting_is_on_until_it_is_turned_off_and_that_is_kept() = runTest {
        val prefs = Prefs()
        assertFalse(UsageStore(prefs).turnedOff())

        UsageStore(prefs).setTurnedOff(true)
        assertTrue(UsageStore(prefs).turnedOff(), "another start of the app finds it off")

        UsageStore(prefs).setTurnedOff(false)
        assertFalse(UsageStore(prefs).turnedOff())
        assertTrue(prefs.kept.value.isEmpty(), "turned on again, nothing is kept: on is how it starts")
    }

    @Test
    fun openings_are_counted_only_as_far_as_the_line_needs() = runTest {
        val store = UsageStore(Prefs())
        assertEquals(0, store.opens.first())
        repeat(5) { store.opened() }
        assertEquals(UsageStore.ENOUGH, store.opens.first(), "no count of how often the app is opened is kept")
    }

    @Test
    fun once_the_line_is_answered_nothing_more_is_counted() = runTest {
        val prefs = Prefs()
        val store = UsageStore(prefs)
        store.opened()
        store.opened()
        assertFalse(store.told.first())

        store.setTold()
        store.opened()
        assertTrue(store.told.first())
        assertEquals(0, store.opens.first())
        assertEquals(setOf("usage.told"), prefs.kept.value.keys)
    }
}
