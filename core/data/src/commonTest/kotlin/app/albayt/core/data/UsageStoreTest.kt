package app.albayt.core.data

import app.albayt.core.testing.FakeKeptApart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

    /** A database that cannot be read, as one made by a newer version, or one the phone can no longer open. */
    private class Unreadable : PreferencesRepository {
        override fun observe(key: String): Flow<String?> = flow { error("the database cannot be read") }
        override suspend fun put(key: String, value: String) = error("the database cannot be written")
        override suspend fun remove(key: String) = error("the database cannot be written")
    }

    @Test
    fun counting_is_on_until_it_is_turned_off_and_that_is_kept() = runTest {
        val prefs = Prefs()
        val apart = FakeKeptApart()
        assertFalse(UsageStore(prefs, apart).turnedOff())

        UsageStore(prefs, apart).setTurnedOff(true)
        assertTrue(UsageStore(prefs, apart).turnedOff(), "another start of the app finds it off")

        UsageStore(prefs, apart).setTurnedOff(false)
        assertFalse(UsageStore(prefs, apart).turnedOff())
        assertTrue(prefs.kept.value.isEmpty(), "turned on again, nothing is kept in the database: on is how it starts")
    }

    // The switch does not live only in the person's database (tracking plan, rule 1)

    @Test
    fun a_database_that_was_deleted_does_not_turn_counting_on_again() = runTest {
        val apart = FakeKeptApart()
        UsageStore(Prefs(), apart).setTurnedOff(true)
        // Android found the database damaged and deleted it: the next start meets an empty one.
        val emptied = Prefs()
        assertEquals(UsageSwitch(off = true, apart = true), UsageStore(emptied, apart).read())
        assertTrue(UsageStore(emptied, apart).turnedOff(), "and it stays off at every later start")
    }

    @Test
    fun a_database_that_lost_some_of_its_words_or_is_a_newer_version_s_says_nothing_by_its_silence() = runTest {
        // Mended in part, or an empty one standing in for a newer version's: its silence is not "on".
        val apart = FakeKeptApart()
        assertTrue(UsageStore(Prefs(), apart, whole = { false }).turnedOff())
        assertTrue(apart.kept.isEmpty(), "and nothing is written of it")
        // The place apart's own word that counting is on still holds.
        UsageStore(Prefs(), apart).setTurnedOff(false)
        assertFalse(UsageStore(Prefs(), apart, whole = { false }).turnedOff())
    }

    @Test
    fun off_is_written_apart_before_the_database_and_holds_when_the_database_cannot_be_written() = runTest {
        val apart = FakeKeptApart()
        assertFailsWith<IllegalStateException> { UsageStore(Unreadable(), apart).setTurnedOff(true) }
        assertEquals("off", apart.kept["switch"], "the place apart was told first")
        assertTrue(UsageStore(Prefs(), apart).turnedOff())
        assertTrue(UsageStore(Unreadable(), apart).turnedOff())
    }

    @Test
    fun a_place_apart_that_cannot_be_read_means_off() = runTest {
        val apart = FakeKeptApart("switch" to "on").apply { unreadable = true }
        assertEquals(UsageSwitch(off = true, apart = false), UsageStore(Prefs(), apart).read())
    }

    @Test
    fun a_database_that_cannot_be_read_means_off_unless_the_place_apart_says_on_in_so_many_words() = runTest {
        // Never told: an install from before the switch was kept apart, or a first start.
        assertEquals(UsageSwitch(off = true, apart = false), UsageStore(Unreadable(), FakeKeptApart()).read())
        // Told "on" at an earlier start, when the database could be read: the switch was read as on from another
        // place than the database that cannot be opened.
        val told = FakeKeptApart("switch" to "on")
        assertEquals(UsageSwitch(off = false, apart = true), UsageStore(Unreadable(), told).read())
    }

    @Test
    fun either_place_saying_off_is_off() = runTest {
        // The place apart could not be written when the switch was turned off, and still says "on".
        val stale = FakeKeptApart("switch" to "on").apply { full = true }
        val prefs = Prefs()
        UsageStore(prefs, stale).setTurnedOff(true)
        assertEquals("on", stale.kept["switch"])
        stale.full = false
        assertTrue(UsageStore(prefs, stale).turnedOff(), "the database is the second witness")
        assertEquals("off", stale.kept["switch"], "and the place apart is put right")
    }

    @Test
    fun an_install_from_before_is_carried_over_at_its_first_start() = runTest {
        // Off in the database only, as every version before this one kept it.
        val was = Prefs().apply { put("usage.off", "yes") }
        val apart = FakeKeptApart()
        assertEquals(UsageSwitch(off = true, apart = false), UsageStore(was, apart).read())
        assertEquals("off", apart.kept["switch"])
        // On, never told apart: it is told now, and read from there at the next start.
        val on = FakeKeptApart()
        assertEquals(UsageSwitch(off = false, apart = false), UsageStore(Prefs(), on).read())
        assertEquals(UsageSwitch(off = false, apart = true), UsageStore(Prefs(), on).read())
    }

    @Test
    fun the_switch_is_not_said_to_be_on_when_on_could_not_be_kept_apart() = runTest {
        val prefs = Prefs()
        val apart = FakeKeptApart()
        UsageStore(prefs, apart).setTurnedOff(true)
        apart.full = true
        assertFailsWith<IllegalStateException> { UsageStore(prefs, apart).setTurnedOff(false) }
        assertTrue(UsageStore(prefs, apart).turnedOff(), "it stays off, in both places")
        assertEquals(setOf("usage.off"), prefs.kept.value.keys)
    }

    @Test
    fun openings_are_counted_only_as_far_as_the_line_needs() = runTest {
        val store = UsageStore(Prefs(), FakeKeptApart())
        assertEquals(0, store.opens.first())
        repeat(5) { store.opened() }
        assertEquals(UsageStore.ENOUGH, store.opens.first(), "no count of how often the app is opened is kept")
    }

    @Test
    fun once_the_line_is_answered_nothing_more_is_counted() = runTest {
        val prefs = Prefs()
        val store = UsageStore(prefs, FakeKeptApart())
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
