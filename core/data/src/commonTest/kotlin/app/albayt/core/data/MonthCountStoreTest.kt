package app.albayt.core.data

import app.albayt.core.model.MonthCount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the person counts the month: the app's own way until they choose the other, kept on the device. */
class MonthCountStoreTest {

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
    fun the_apps_own_count_stands_until_the_other_is_chosen() = runTest {
        val store = MonthCountStore(Prefs())
        assertEquals(MonthCount.Crescent, store.current())
        assertEquals(MonthCount.Crescent, store.count.first())
    }

    @Test
    fun the_choice_is_kept_and_another_start_reads_it() = runTest {
        val prefs = Prefs()
        val store = MonthCountStore(prefs)
        store.choose(MonthCount.FullMoon)
        assertEquals(MonthCount.FullMoon, store.current(), "in hand at once, for the engine's next count")
        assertEquals(MonthCount.FullMoon, store.count.first())
        // Another start of the app: read from the device the first time it is asked for.
        assertEquals(MonthCount.FullMoon, MonthCountStore(prefs).current())
    }

    @Test
    fun going_back_to_the_apps_own_count_keeps_nothing() = runTest {
        val prefs = Prefs()
        val store = MonthCountStore(prefs)
        store.choose(MonthCount.FullMoon)
        store.choose(MonthCount.Crescent)
        assertEquals(MonthCount.Crescent, store.current())
        assertEquals(emptyMap(), prefs.kept.value)
        assertEquals(MonthCount.Crescent, MonthCountStore(prefs).current())
    }

    @Test
    fun a_kept_word_the_app_does_not_know_is_the_apps_own_count() = runTest {
        val prefs = Prefs()
        prefs.put("moon.count", "SomethingElse")
        assertEquals(MonthCount.Crescent, MonthCountStore(prefs).current())
    }
}
