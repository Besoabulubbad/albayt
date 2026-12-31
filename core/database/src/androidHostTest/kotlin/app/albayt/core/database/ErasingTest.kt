package app.albayt.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A note a person deleted leaves the database's files, and not only its table (docs/testing/README.md, "Changing what
 * the app keeps"; the stage-3 map, point 15). Read from the bytes of every file SQLite keeps for the database, over a
 * real file with Android's own SQLite, in every way SQLite can keep its journal, since a phone's maker chooses it:
 * as the app's driver opens it here, each journal beside the file (deleted, cut or kept after a commit), none, in
 * memory, and as a log of writes (`-wal`).
 *
 * The same reading is first shown to find the words where nothing erases them, so that finding none means something.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ErasingTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun a_deleted_note_s_words_are_in_no_file_of_the_database() = inEachJournal { opened ->
        opened.asASqliteThatOverwritesNothingByItself()
        opened.write(FIRST)
        opened.change(LONGER)
        assertTrue(opened.found(LONGER).size > MOST, "The note is kept, and the reading does not find it.")

        opened.delete()

        assertEquals(emptyList(), opened.found(FIRST), "${opened.told}: words of the note's first form are left")
        assertEquals(emptyList(), opened.found(LONGER), "${opened.told}: words of the deleted note are left")
        assertEquals(0L, opened.count("SELECT count(*) FROM note"))
    }

    @Test
    fun the_words_a_note_had_before_it_was_changed_leave_the_files_once_the_log_is_emptied() = inEachJournal { opened ->
        opened.asASqliteThatOverwritesNothingByItself()
        opened.write(FIRST)
        opened.emptyTheLog()
        assertTrue(found(FIRST, listOf(opened.file)).size == FIRST.size, "${opened.told}: the note is not in the file")

        opened.change(LONGER)
        if (opened.keepsALog) {
            // Where a log of writes is kept, the page as it was stays in the log until the log is next emptied. A
            // change does not empty it (a delete does): SQLite does, by itself, as the log grows.
            assertTrue(opened.found(FIRST).isNotEmpty(), "the log no longer holds the earlier page")
            opened.emptyTheLog()
        }

        assertEquals(emptyList(), opened.found(FIRST), "${opened.told}: the words it had are left")
        assertTrue(opened.found(LONGER).size > MOST)
    }

    @Test
    fun without_the_erasing_a_deleted_note_s_words_stay_in_the_files() = inEachJournal { opened ->
        // What SQLite does when it is not asked: the row leaves its table, and its bytes stay.
        opened.ask("PRAGMA secure_delete = OFF")
        opened.database.notesQueries.insertNote(2, 255, 255, LONGER.joinToString(" "), 1_000, 1_000)
        opened.database.notesQueries.deleteNote(2, 255, 255)

        assertEquals(0L, opened.count("SELECT count(*) FROM note"))
        assertTrue(
            opened.found(LONGER).size > MOST,
            "${opened.told}: the control found ${opened.found(LONGER).size} of ${LONGER.size} words. If SQLite " +
                "leaves nothing by itself here, this test no longer shows that the erasing is what removes them.",
        )
    }

    @Test
    fun the_other_tables_rows_are_as_they_were_after_a_note_is_erased() = inEachJournal { opened ->
        opened.database.preferencesQueries.put("reader.theme", "Dark")
        opened.database.collectionsQueries.insertCollection("a", "دراسة", 0, 1, 1_000, 1_000)
        opened.database.notesQueries.insertNote(1, 1, 3, "ملاحظة تبقى", 1_000, 1_000)
        opened.write(FIRST)
        opened.delete()

        assertEquals("Dark", opened.database.preferencesQueries.get("reader.theme").executeAsOne())
        assertEquals(listOf("a"), opened.database.collectionsQueries.collections().executeAsList().map { it.id })
        assertEquals("ملاحظة تبقى", opened.database.notesQueries.noteAt(1, 1, 3).executeAsOne().words)
        assertEquals("ok", opened.text("PRAGMA integrity_check"))
    }

    @Test
    fun what_the_test_s_own_sqlite_does_when_nothing_is_asked_of_it() {
        // Written down so that a change of it is seen: the erasing asks for what it needs each time, and does not
        // rest on these.
        val opened = opened("default.db") { name -> UserDatabaseFile(context, name).driver() }
        try {
            assertEquals(
                "secure_delete=1, default.db, journal_mode=memory, auto_vacuum=1, page_size=4096",
                "secure_delete=${opened.text("PRAGMA secure_delete")}, ${opened.told}, " +
                    "auto_vacuum=${opened.text("PRAGMA auto_vacuum")}, page_size=${opened.text("PRAGMA page_size")}",
            )
        } finally {
            opened.close()
        }
    }

    // ---- A database opened over a real file, and what its files hold

    private inner class Opened(private val name: String, private val driver: SqlDriver, val file: File) {
        val database = UserDatabase(driver)
        private val erasing = SqliteErasing(driver, NothingToSay)

        /** Which database this is and the journal SQLite reports for it, for a failure's words. */
        val told: String get() = "$name, journal_mode=${text("PRAGMA journal_mode")}"
        val keepsALog: Boolean get() = text("PRAGMA journal_mode") == "wal"

        fun emptyTheLog() = erasing.emptyTheLog()

        /**
         * Android's own SQLite overwrites what is removed without being asked (the last test of this class). A
         * phone's maker, or the iPhone, may ship one that does not: the erasing is tested from there, so that what
         * removes the words is its own asking.
         */
        fun asASqliteThatOverwritesNothingByItself() {
            ask("PRAGMA secure_delete = OFF")
            assertEquals("0", text("PRAGMA secure_delete"))
        }

        /** A note is written, as the repository writes one. */
        fun write(words: List<String>) = database.notesQueries.insertNote(2, 255, 255, words.joinToString(" "), 1, 1)

        /** Its words are changed, as the repository changes them. */
        fun change(words: List<String>) = database.transaction {
            erasing.overwriteWhatIsRemoved()
            database.notesQueries.changeNote(words.joinToString(" "), 2, 2, 255, 255)
        }

        /** It is deleted, as the repository deletes one. */
        fun delete() {
            database.transaction {
                erasing.overwriteWhatIsRemoved()
                database.notesQueries.deleteNote(2, 255, 255)
            }
            erasing.emptyTheLog()
        }

        /** The [words] found in any file of the database as the disk holds it now, with nothing closed. */
        fun found(words: List<String>): List<String> = found(words, files())

        fun files(): List<File> =
            file.parentFile?.listFiles { found -> found.name.startsWith(file.name) }.orEmpty().sortedBy { it.name }

        fun count(sql: String): Long? = ask(sql)?.toLongOrNull()

        fun text(sql: String): String? = ask(sql)

        fun ask(sql: String): String? = driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) },
            parameters = 0,
        ).value

        fun close() = driver.close()
    }

    /**
     * Runs [body] over a database as the app opens it, then over one for each way SQLite keeps a journal. Each says
     * which journal SQLite reports, so a failure names it.
     */
    private fun inEachJournal(body: (Opened) -> Unit) {
        val all = listOf(opened("app.db") { name -> UserDatabaseFile(context, name).driver() }) +
            JOURNALS.map { journal ->
                val opened = opened("$journal.db") { name ->
                    AndroidSqliteDriver(UserDatabase.Schema, context, name, callback = WithJournal(journal))
                }
                assertEquals(journal, opened.text("PRAGMA journal_mode"), "The database did not take the journal.")
                opened
            }
        all.forEach { opened ->
            try {
                body(opened)
            } finally {
                opened.close()
            }
        }
    }

    private fun opened(name: String, open: (String) -> SqlDriver): Opened {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name).also { it.parentFile?.mkdirs() }
        val made = Opened(name, open(name), file)
        // The file is made at the first use.
        made.database.preferencesQueries.get("none").executeAsOneOrNull()
        return made
    }

    /**
     * A database told which journal to keep while it is configured, as Android's documents say a log of writes is
     * asked for. The others are asked of SQLite itself, as a phone's maker sets one for every database.
     */
    private class WithJournal(private val journal: String) : AndroidSqliteDriver.Callback(UserDatabase.Schema) {
        override fun onConfigure(db: SupportSQLiteDatabase) {
            if (journal == "wal") {
                db.enableWriteAheadLogging()
            } else {
                db.query("PRAGMA journal_mode = $journal").use { it.moveToFirst() }
            }
        }
    }

    /**
     * Which of [words] stand in [files], as text in any of the forms SQLite writes text in. A long note is cut over
     * several pages, so it is looked for word by word: a word that falls on a cut is missed, the others are not.
     */
    private fun found(words: List<String>, files: List<File>): List<String> {
        val held = files.map { it.readBytes() }
        return words.filter { word ->
            FORMS.any { form ->
                val bytes = word.toByteArray(form)
                held.any { it.holds(bytes) }
            }
        }
    }

    private fun ByteArray.holds(part: ByteArray): Boolean {
        if (part.isEmpty() || part.size > size) return false
        val first = part[0]
        for (start in 0..size - part.size) {
            if (this[start] != first) continue
            var same = 1
            while (same < part.size && this[start + same] == part[same]) same++
            if (same == part.size) return true
        }
        return false
    }

    private companion object {
        val FORMS = listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE)

        /** Every journal SQLite has. Android's own default is `truncate`, and `wal` where an app asks for a log. */
        val JOURNALS = listOf("delete", "truncate", "persist", "memory", "off", "wal")

        /**
         * A note's first form, and a longer one of about 2,000 characters, the most a note holds: long enough to
         * spill onto a page of its own. Each word is found nowhere else in the database, and they are not the
         * Quran's.
         */
        val FIRST: List<String> = (1..12).map { "أولى$it" }
        val LONGER: List<String> = (100..320).map { "ثانية$it" }

        /** More than this many of the longer note's words are found wherever its bytes are. */
        const val MOST = 150
    }
}
