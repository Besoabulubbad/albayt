package app.albayt.core.data

import app.albayt.core.model.RootNote
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** What a person wrote on a root, as it is kept, on a database in memory. */
class RootNotesRepositoryTest : PlatformTest() {

    private val clock = SetClock()
    private val erasing = RecordedErasing()
    private val database by lazy { inMemoryUserDatabase() }
    private val notes by lazy { LocalRootNotesRepository(database, erasing, clock, TestDispatcherProvider()) }

    private fun at(millis: Long) = Instant.fromEpochMilliseconds(millis)

    @Test
    fun a_root_has_one_note_which_is_written_changed_and_deleted() = runAppTest {
        assertNull(notes.note("صلو").first())
        assertFalse(notes.put("صلو", "أول ما وجدت"))
        clock.millis = 2_000
        assertTrue(notes.put("صلو", "أول ما وجدت"), "the same words change nothing")
        assertEquals(RootNote("صلو", "أول ما وجدت", at(1_000), at(1_000)), notes.note("صلو").first())
        assertTrue(notes.put("صلو", "ثم زدت"))
        notes.put("صبر", "على جذر آخر")
        assertEquals(RootNote("صلو", "ثم زدت", at(1_000), at(2_000)), notes.note("صلو").first())
        assertTrue(notes.delete("صلو"))
        assertFalse(notes.delete("صلو"))
        assertNull(notes.note("صلو").first())
        assertEquals("على جذر آخر", notes.note("صبر").first()?.words)
        assertEquals(listOf("overwrite", "overwrite", "empty the log"), erasing.asked)
    }

    @Test
    fun it_is_of_no_study_and_stays_when_one_is_deleted() = runAppTest {
        val studies = LocalCollectionsRepository(database, erasing, clock, TestDispatcherProvider())
        val study = studies.create("الصلاة")
        notes.put("صلو", "ما وجدت")
        studies.delete(study)
        assertEquals("ما وجدت", notes.note("صلو").first()?.words)
    }
}
