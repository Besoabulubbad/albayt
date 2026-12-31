package app.albayt.core.domain

import app.albayt.core.common.AppResult
import app.albayt.core.common.Cause
import app.albayt.core.common.Problems
import app.albayt.core.model.AyahKey
import app.albayt.core.model.NotePlace
import app.albayt.core.testing.runAppTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** A person's notes (docs/specs/screens.md, "Notes") over notes kept in memory and a small Quran. */
@OptIn(ExperimentalCoroutinesApi::class)
class NotesTest {

    private val quran = ShelfQuran()
    private val kept = ShelfNotes(Instant.fromEpochMilliseconds(1_800_000_000_000))
    private val kursi = NotePlace(2, 255, 255)
    private val opening = NotePlace(67, 1, 5)

    private fun test(body: suspend TestScope.(Notes) -> Unit) = runAppTest { dispatchers ->
        body(Notes(quran, kept, dispatchers))
    }

    private suspend fun Notes.opened(place: NotePlace): OpenNote =
        assertIs<AppResult.Success<OpenNote>>(open(place)).value

    private suspend fun Notes.did(place: NotePlace, text: String): NoteKept =
        assertIs<AppResult.Success<NoteKept>>(keep(place, text)).value

    @Test
    fun a_place_opens_with_its_ayahs_whole_and_no_note_until_one_is_written() = test { notes ->
        val one = notes.opened(kursi)
        assertEquals("البقرة", one.surahName)
        assertEquals(listOf(AyahKey(2, 255)), one.verses.map { it.ayah.key })
        assertEquals(listOf("كلمة", "من", "الآية"), one.verses.single().marked.words, "the whole verse")
        assertTrue(one.verses.single().highlighted.isEmpty(), "nothing lit")
        assertNull(one.words)

        val run = notes.opened(opening)
        assertEquals("الملك", run.surahName)
        assertEquals((1..5).map { AyahKey(67, it) }, run.verses.map { it.ayah.key }, "every ayah of the run, in order")

        notes.did(kursi, "ملاحظتي")
        assertEquals("ملاحظتي", notes.opened(kursi).words)
        assertNull(notes.opened(opening).words, "another place")
    }

    @Test
    fun a_place_the_quran_does_not_have_and_one_that_cannot_be_read_are_failures() = test { notes ->
        assertIs<AppResult.Failure>(notes.open(NotePlace(114, 1, 7)), "الناس has six ayahs")
        assertIs<AppResult.Failure>(notes.open(NotePlace(3, 1, 1)), "this small Quran has no third surah")
        kept.broken = true
        assertIs<AppResult.Failure>(notes.open(kursi), "the note cannot be read")
        kept.broken = false
        quran.broken = true
        assertIs<AppResult.Failure>(notes.open(opening), "the ayahs cannot be read")
    }

    @Test
    fun keeping_says_what_it_did() = test { notes ->
        assertEquals(NoteKept.Nothing, notes.did(kursi, "  \n "), "nothing shows and there was no note")
        assertEquals(NoteKept.Written, notes.did(kursi, "أولى"))
        assertEquals(NoteKept.Same, notes.did(kursi, "\nأولى\n\n"), "the same words, once the empty lines are gone")
        assertEquals(NoteKept.Changed, notes.did(kursi, "أولى ثم زيادة"))
        assertEquals("أولى ثم زيادة", kept.note(kursi).first()?.words)
        assertEquals(NoteKept.Removed, notes.did(kursi, ""), "an emptied note is deleted")
        assertNull(kept.note(kursi).first())
        assertEquals(NoteKept.Nothing, notes.did(kursi, ""))
    }

    @Test
    fun a_note_is_kept_as_it_may_be_kept() = test { notes ->
        notes.did(kursi, "\n\n  سطر  \n\nوآخر \n\n")
        assertEquals("  سطر  \n\nوآخر", kept.note(kursi).first()?.words)
        notes.did(opening, "م".repeat(3_000))
        assertEquals(NoteWords.MAX_LENGTH, kept.note(opening).first()?.words?.length)
    }

    @Test
    fun what_cannot_be_written_is_said_and_what_was_kept_stays() = test { notes ->
        notes.did(kursi, "ما كُتب قبل")
        kept.failing = true
        assertIs<AppResult.Failure>(notes.keep(kursi, "لا يُكتب"))
        assertIs<AppResult.Failure>(notes.delete(kursi))
        assertEquals("ما كُتب قبل", kept.note(kursi).first()?.words)
        kept.failing = false
        assertEquals(NoteKept.Changed, notes.did(kursi, "يُكتب الآن"))
    }

    @Test
    fun a_keeping_that_has_begun_is_done_though_the_page_that_asked_is_gone() = test { notes ->
        val gate = CompletableDeferred<Unit>()
        kept.gate = gate
        val page = launch { notes.keep(kursi, "ما كان في الحقل") }
        advanceUntilIdle()
        assertEquals(listOf<String?>("ما كان في الحقل"), kept.asked, "the writing has begun and waits")

        page.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals("ما كان في الحقل", kept.note(kursi).first()?.words)
    }

    @Test
    fun what_a_closed_page_held_is_kept_after_whatever_was_being_kept() = test { notes ->
        val gate = CompletableDeferred<Unit>()
        kept.gate = gate
        // The page was keeping an earlier form when it was closed with a later one in its field.
        val page = launch { notes.keep(kursi, "أول ما كُتب") }
        advanceUntilIdle()
        page.cancel()
        notes.keepAfterLeaving(kursi, "أول ما كُتب ، وما كُتب بعده")
        advanceUntilIdle()
        assertNull(kept.note(kursi).first(), "nothing is written while the first writing waits")

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf<String?>("أول ما كُتب", "أول ما كُتب ، وما كُتب بعده"), kept.asked, "in the order asked")
        assertEquals("أول ما كُتب ، وما كُتب بعده", kept.note(kursi).first()?.words)
    }

    @Test
    fun what_a_closed_page_held_and_could_not_be_kept_is_said_by_the_shell() = test { notes ->
        val said = mutableListOf<Cause>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { Problems.unanswered.collect { said += it } }
        advanceUntilIdle()
        kept.failing = true
        notes.keepAfterLeaving(kursi, "ما كان في الحقل")
        advanceUntilIdle()
        assertEquals(listOf(Cause.Unexpected), said)
        kept.failing = false
        notes.keepAfterLeaving(kursi, "ما كان في الحقل")
        advanceUntilIdle()
        assertEquals(1, said.size, "what was kept is not spoken of")
    }

    @Test
    fun a_page_closed_with_an_empty_field_leaves_no_note() = test { notes ->
        notes.did(kursi, "تُمحى")
        notes.keepAfterLeaving(kursi, "")
        notes.keepAfterLeaving(opening, "  ")
        advanceUntilIdle()
        assertNull(kept.note(kursi).first())
        assertNull(kept.note(opening).first())
    }

    @Test
    fun the_line_under_the_note_s_row_follows_the_note() = test { notes ->
        assertNull(notes.firstLine(kursi).first())
        notes.did(kursi, "السطر الأول\nوالثاني")
        assertEquals("السطر الأول", notes.firstLine(kursi).first())
        assertNull(notes.firstLine(opening).first(), "another place")
        notes.delete(kursi)
        assertNull(notes.firstLine(kursi).first())
    }

    @Test
    fun a_deleted_note_is_gone_and_deleting_what_is_not_there_is_no_failure() = test { notes ->
        notes.did(kursi, "تُحذف")
        assertIs<AppResult.Success<Unit>>(notes.delete(kursi))
        assertNull(notes.opened(kursi).words)
        assertIs<AppResult.Success<Unit>>(notes.delete(kursi))
    }
}
