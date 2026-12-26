package app.albayt.core.accounts

import android.content.Context
import app.albayt.core.realtime.RequestForm
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the phone keeps of a request being written (ADR 0054), in the session's own small file: found again by whose
 * it is, by nobody else, and read from a file that an earlier version wrote. That version asked which reading a
 * person recites in; the app names no riwayah since 26 December 2026, so its answer is not read, and goes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhoneKeptSessionTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val form = RequestForm("جزء عمّ", "أن أتلو لمن يستمع", "في المسجد", "بعد الفجر", "Asia/Amman")

    @Test
    fun what_is_being_written_is_found_again_by_its_person_and_by_nobody_else() {
        val kept = PhoneKeptSession(context, "session-draft")
        assertNull(kept.draft("reem"))
        assertTrue(kept.keepDraft("reem", form))
        // The app is closed and opened: the file is read anew.
        val again = PhoneKeptSession(context, "session-draft")
        assertEquals(form, again.draft("reem"))
        assertNull(again.draft("salma"), "another person on this phone is not given it")
        // Forgetting another person's words is not this person's to ask, and forgetting one's own leaves nothing.
        assertTrue(again.keepDraft("salma", null))
        assertEquals(form, again.draft("reem"))
        assertTrue(again.keepDraft("reem", null))
        assertNull(PhoneKeptSession(context, "session-draft").draft("reem"))
    }

    @Test
    fun a_file_an_earlier_version_wrote_is_read_without_the_struck_answer_which_goes_at_the_next_writing() {
        // As the version before the ruling wrote it: six answers, one of them to the question about the reading.
        val file = context.getSharedPreferences("session-old", Context.MODE_PRIVATE)
        file.edit()
            .putString("draft.of", "reem")
            .putString("draft.what", form.wouldRecite)
            .putString("draft.seeking", form.lookingFor)
            .putString("draft.riwayah", "an answer to the struck question")
            .putString("draft.before", form.recitedBefore)
            .putString("draft.times", form.suitableTimes)
            .putString("draft.zone", form.timeZone)
            .commit()
        val kept = PhoneKeptSession(context, "session-old")
        assertEquals(form, kept.draft("reem"), "every other answer is as it was left, each in its own field")
        assertFalse("struck question" in kept.draft("reem").toString())
        // The next key writes the file, and the old answer is no longer in it.
        assertTrue(kept.keepDraft("reem", form.copy(wouldRecite = "سورة الكهف")))
        assertFalse(file.contains("draft.riwayah"))
        assertEquals("سورة الكهف", PhoneKeptSession(context, "session-old").draft("reem")?.wouldRecite)
        // Forgotten, nothing of it stays either.
        file.edit().putString("draft.riwayah", "again").commit()
        assertTrue(kept.keepDraft("reem", null))
        assertFalse(file.contains("draft.riwayah"))
    }
}
