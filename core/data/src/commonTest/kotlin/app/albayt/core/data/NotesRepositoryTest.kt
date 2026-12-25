package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.database.Erasing
import app.albayt.core.model.Note
import app.albayt.core.model.NotePlace
import app.albayt.core.testing.TestDispatcherProvider
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The notes as they are kept, on a database in memory: one note for a place, the last changed first, and a deleted
 * note gone. That a deleted note's words leave the file itself is tested over a real file (`NoteLeavesTheFileTest`).
 */
class NotesRepositoryTest : PlatformTest() {

    private class FakeClock(var millis: Long = 1_000) : AppClock {
        override val timeZone: TimeZone = TimeZone.UTC
        override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
    }

    /** What was asked of the erasing, in order. */
    private class Recorded : Erasing {
        val asked = mutableListOf<String>()
        override fun overwriteWhatIsRemoved() {
            asked += "overwrite"
        }

        override fun emptyTheLog() {
            asked += "empty the log"
        }
    }

    private val clock = FakeClock()
    private val erasing = Recorded()
    private val repository by lazy {
        LocalNotesRepository(inMemoryUserDatabase(), erasing, clock, TestDispatcherProvider())
    }
    private val kursi = NotePlace(2, 255, 255)
    private val opening = NotePlace(2, 1, 5)

    @Test
    fun a_place_has_one_note_which_is_written_once_and_changed_after() = runAppTest {
        assertNull(repository.note(kursi).first())
        assertFalse(repository.put(kursi, "أول ما كتبت"))
        assertEquals(Note(kursi, "أول ما كتبت", at(1_000), at(1_000)), repository.note(kursi).first())

        clock.millis = 5_000
        assertTrue(repository.put(kursi, "ثم غيّرتها"), "the place had a note")
        assertEquals(Note(kursi, "ثم غيّرتها", at(1_000), at(5_000)), repository.note(kursi).first())
        assertEquals(1, repository.notes().first().size)
    }

    @Test
    fun the_same_words_kept_again_change_nothing_not_even_the_time() = runAppTest {
        repository.put(kursi, "كما هي")
        clock.millis = 9_000
        assertTrue(repository.put(kursi, "كما هي"))
        assertEquals(Note(kursi, "كما هي", at(1_000), at(1_000)), repository.note(kursi).first())
        assertEquals(emptyList(), erasing.asked, "nothing was removed, so nothing is overwritten")
    }

    @Test
    fun a_run_and_an_ayah_inside_it_are_two_places() = runAppTest {
        val inside = NotePlace(2, 3, 3)
        repository.put(opening, "على الآيات الخمس")
        clock.millis = 2_000
        repository.put(inside, "على الثالثة وحدها")
        assertEquals("على الآيات الخمس", repository.note(opening).first()?.words)
        assertEquals("على الثالثة وحدها", repository.note(inside).first()?.words)
        assertNull(repository.note(NotePlace(2, 1, 4)).first(), "another run of the same ayahs is another place")
        assertEquals(listOf(inside, opening), repository.notes().first().map { it.place })
    }

    @Test
    fun the_last_changed_comes_first_and_notes_of_one_moment_follow_the_mushaf() = runAppTest {
        repository.put(kursi, "أ")
        repository.put(opening, "ب")
        clock.millis = 3_000
        repository.put(NotePlace(114, 1, 1), "ج")
        assertEquals(listOf(NotePlace(114, 1, 1), opening, kursi), repository.notes().first().map { it.place })
        // A note changed later moves to the front.
        clock.millis = 4_000
        repository.put(kursi, "أ ثم زيادة")
        assertEquals(listOf(kursi, NotePlace(114, 1, 1), opening), repository.notes().first().map { it.place })
    }

    @Test
    fun a_deleted_note_is_gone_and_its_place_can_be_written_anew() = runAppTest {
        repository.put(kursi, "تُحذف")
        repository.put(opening, "تبقى")
        assertTrue(repository.delete(kursi))
        assertNull(repository.note(kursi).first())
        assertEquals(listOf(opening), repository.notes().first().map { it.place })
        assertFalse(repository.delete(kursi), "there is no note to delete a second time")

        clock.millis = 7_000
        assertFalse(repository.put(kursi, "جديدة"), "the place had no note any more")
        assertEquals(Note(kursi, "جديدة", at(7_000), at(7_000)), repository.note(kursi).first())
    }

    @Test
    fun what_a_change_or_a_delete_removes_is_overwritten_and_a_delete_empties_the_log_after() = runAppTest {
        repository.put(kursi, "أولى")
        assertEquals(emptyList(), erasing.asked, "a new note removes nothing")
        repository.put(kursi, "ثانية")
        assertEquals(listOf("overwrite"), erasing.asked)
        repository.delete(kursi)
        assertEquals(listOf("overwrite", "overwrite", "empty the log"), erasing.asked)
        // Deleting what is not there touches nothing.
        repository.delete(kursi)
        assertEquals(listOf("overwrite", "overwrite", "empty the log"), erasing.asked)
    }

    @Test
    fun a_note_is_followed_as_it_changes() = runAppTest {
        val seen = mutableListOf<String?>()
        repository.put(kursi, "أولى")
        seen += repository.note(kursi).first()?.words
        repository.put(kursi, "ثانية")
        seen += repository.note(kursi).first()?.words
        repository.delete(kursi)
        seen += repository.note(kursi).first()?.words
        assertEquals(listOf("أولى", "ثانية", null), seen)
    }

    private fun at(millis: Long) = Instant.fromEpochMilliseconds(millis)
}
