package app.albayt.core.database

import android.content.Context
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A damaged file is never deleted unread (docs/specs/errors.md, row A2): over real files, damaged on purpose, with
 * Android's own SQLite. Android's own answer would be an empty shelf without a word.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DamagedFileTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val file: File get() = context.getDatabasePath(USER_DATABASE)

    /** The damaged files the phone keeps aside, by their dated names. */
    private fun aside(): List<File> =
        file.parentFile!!.listFiles { one -> ".damaged" in one.name && "word" !in one.name }.orEmpty().toList()

    @Test
    fun a_page_in_the_middle_that_does_not_read_costs_its_own_rows_and_no_other() {
        aPhoneWith(notes = NOTES)
        damage(pageOfNote(NOTES / 2))

        val phone = Phone()
        val back = phone.notes()
        assertTrue(back.size in NOTES * 9 / 10 until NOTES, "read back ${back.size} of $NOTES")
        assertTrue(1 in back && NOTES in back, "from both sides of the page")
        back.forEach { (ayah, words) -> assertEquals(wordsOf(ayah), words, "a note comes whole or not at all") }
        assertEquals("Dark", phone.database.preferencesQueries.get("reader.theme").executeAsOne())
        assertEquals(KeptNews.MendedInPart, phone.kept.news.value)
        assertEquals(1, aside().size, "it is kept aside")
        assertTrue(aside().single().name.startsWith("user.db.damaged-"), "under a dated name")
        phone.close()

        // Closed before it was said: the next start says it, and reads nothing twice.
        val again = Phone()
        assertEquals(KeptNews.MendedInPart, again.kept.news.value)
        again.database.notesQueries.deleteNote(1, 1, 1)
        again.close()
        val third = Phone()
        assertFalse(1 in third.notes(), "a note deleted since does not come back")
        third.kept.told()
        assertNull(third.kept.news.value)
        assertEquals(1, aside().size, "told, it is still not deleted")
        third.close()
        val fourth = Phone()
        assertTrue(fourth.notes().isNotEmpty())
        assertNull(fourth.kept.news.value, "told once")
        // The words of a note that is deleted leave the phone: also the file that may still hold them.
        fourth.kept.forgetSetAside()
        assertEquals(emptyList(), aside())
        fourth.close()
    }

    @Test
    fun a_file_that_is_no_database_any_more_is_said_to_be_lost() {
        aPhoneWith(notes = 3)
        RandomAccessFile(file, "rw").use { it.write(ByteArray(100) { 7 }) }
        val phone = Phone()
        assertEquals(emptyMap(), phone.notes())
        assertEquals(KeptNews.Lost, phone.kept.news.value)
        assertEquals(1, aside().size)
        phone.database.notesQueries.insertNote(1, 1, 1, "جديدة", 1, 1)
        assertEquals("جديدة", phone.notes().getValue(1), "the app goes on")
        phone.close()
    }

    @Test
    fun a_file_damaged_where_nothing_of_the_persons_lies_is_mended_without_a_word() {
        aPhoneWith(notes = NOTES)
        // The index of a collection's ayahs by verse: it repeats what its table holds.
        val index = file.read { db ->
            db.rows("SELECT rootpage FROM sqlite_master WHERE name = 'sqlite_autoindex_note_1'").single().single()
        }
        damage(index.toInt())
        val phone = Phone()
        // The damage is met by the first question that goes through it.
        phone.database.notesQueries.noteAt(1, 5, 5).executeAsOneOrNull()
        assertEquals(NOTES, phone.notes().size)
        assertNull(phone.kept.news.value)
        assertEquals(emptyList(), aside(), "nothing in it is missing from the new one")
        phone.close()
    }

    @Test
    fun a_file_damaged_while_the_app_runs_is_read_back_in_the_same_run() {
        aPhoneWith(notes = NOTES)
        val phone = Phone()
        assertEquals("Dark", phone.database.preferencesQueries.get("reader.theme").executeAsOne())
        damage(pageOfNote(NOTES / 2))
        val back = phone.notes()
        assertTrue(back.size in NOTES * 9 / 10 until NOTES, "read back ${back.size} of $NOTES")
        assertEquals(KeptNews.MendedInPart, phone.kept.news.value)
        phone.database.notesQueries.insertNote(2, 1, 1, "بعدها", 1, 1)
        assertEquals("بعدها", phone.database.notesQueries.noteAt(2, 1, 1).executeAsOne().words)
        phone.close()
    }

    private inner class Phone {
        val kept = UserDatabaseFile(context)
        private val driver = kept.driver()
        val database = UserDatabase(driver)
        fun notes(): Map<Int, String> =
            database.notesQueries.notes().executeAsList().associate { it.from_ayah.toInt() to it.words }
        fun close() = driver.close()
    }

    /** Fills the person's file and closes it. */
    private fun aPhoneWith(notes: Int) {
        context.deleteDatabase(USER_DATABASE)
        val phone = Phone()
        phone.database.transaction {
            phone.database.preferencesQueries.put("reader.theme", "Dark")
            for (ayah in 1..notes) {
                phone.database.notesQueries.insertNote(1, ayah.toLong(), ayah.toLong(), wordsOf(ayah), 1, 1)
            }
        }
        phone.close()
    }

    /** The page of the file that holds the words of the note on [ayah]. */
    private fun pageOfNote(ayah: Int): Int {
        val words = wordsOf(ayah).toByteArray()
        val bytes = file.readBytes()
        val at = (0..bytes.size - words.size).first { from -> words.indices.all { bytes[from + it] == words[it] } }
        return at / PAGE + 1
    }

    private fun wordsOf(ayah: Int) = "ملاحظة $ayah " + "كلمة ".repeat(20)

    /** Overwrites the page [number], counted from 1 as SQLite does, as a failing storage would. */
    private fun damage(number: Int) = RandomAccessFile(file, "rw").use {
        it.seek((number - 1L) * PAGE)
        it.write(ByteArray(PAGE) { byte -> (byte * 31 + 7).toByte() })
    }

    private companion object {
        const val PAGE = 4096
        const val NOTES = 1_000
    }
}
