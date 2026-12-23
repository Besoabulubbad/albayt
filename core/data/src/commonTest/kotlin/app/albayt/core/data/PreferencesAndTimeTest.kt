package app.albayt.core.data

import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PreferencesAndTimeTest : PlatformTest() {

    private val database by lazy { inMemoryUserDatabase() }
    private val preferences by lazy { LocalPreferencesRepository(database, TestDispatcherProvider()) }
    private val time by lazy { LocalReadingTimeRepository(database, TestDispatcherProvider()) }

    @Test
    fun a_preference_is_kept_replaced_and_removed() = runAppTest {
        assertNull(preferences.get("k"))
        preferences.put("k", "1")
        preferences.put("k", "2")
        assertEquals("2", preferences.get("k"))
        preferences.remove("k")
        assertNull(preferences.get("k"))
    }

    @Test
    fun time_adds_up_per_day_and_reads_back_by_range() = runAppTest {
        val sunday = LocalDate(2026, 11, 29)
        time.add(sunday, 60)
        time.add(sunday, 90)
        time.add(LocalDate(2026, 12, 1), 30)
        time.add(LocalDate(2026, 12, 9), 10) // outside the week
        assertEquals(
            mapOf(sunday to 150L, LocalDate(2026, 12, 1) to 30L),
            time.days(sunday, LocalDate(2026, 12, 5)).first(),
        )
    }
}
