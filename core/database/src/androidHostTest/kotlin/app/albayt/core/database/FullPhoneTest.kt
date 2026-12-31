package app.albayt.core.database

import android.content.Context
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteFullException
import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * A phone with no room refuses a write, says so, and nothing kept before it is lost; and once there is room again the
 * same press works, and the pages are told (docs/specs/errors.md, version 6). SQLite is told that its file may not
 * grow, and answers as it does on a full phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullPhoneTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    @Test
    fun a_write_with_no_room_is_refused_whole_and_works_once_there_is_room() {
        context.deleteDatabase(USER_DATABASE)
        val driver = UserDatabaseFile(context).driver()
        val database = UserDatabase(driver)
        fun note(at: Long, words: String) = database.transaction {
            database.notesQueries.insertNote(1, at, at, words, 1, 1)
        }

        // Inside a transaction, so that it is said to the one connection that writes.
        fun mayGrow(pages: Long) = database.transaction {
            driver.executeQuery(null, "PRAGMA max_page_count = $pages", { QueryResult.Value(it.next().value) }, 0)
        }

        note(1, "الأولى")
        var told = 0
        database.notesQueries.notes().addListener(Query.Listener { told++ })
        repeat(3) {
            // Said anew each time: SQLite ends such a transaction by itself, and the driver opens the file afresh.
            mayGrow(1)
            assertFailsWith<SQLiteFullException> { note(2, "طويلة ".repeat(10_000)) }
        }
        assertNull(driver.currentTransaction(), "no transaction is left behind")
        assertEquals(listOf("الأولى"), database.notesQueries.notes().executeAsList().map { it.words })
        assertEquals(0, told)

        mayGrow(100_000)
        note(2, "طويلة ".repeat(10_000))
        assertEquals(2, database.notesQueries.notes().executeAsList().size)
        assertEquals(1, told, "the pages are told of what was kept after it")
        driver.close()
    }

    @Test
    fun a_file_that_does_not_open_is_tried_once_for_all_who_wait_and_again_for_who_asks_later() {
        val tries = AtomicInteger()
        val waiting = CountDownLatch(ASKING)
        val driver = UserDatabaseDriver {
            tries.incrementAndGet()
            // Until everyone has asked, and a moment more for the last of them to stand and wait.
            waiting.await()
            Thread.sleep(200)
            throw SQLiteCantOpenDatabaseException("unable to open database file")
        }
        val answers = List(ASKING) {
            CompletableFuture.supplyAsync(
                {
                    waiting.countDown()
                    runCatching { driver.newTransaction() }.exceptionOrNull()
                },
                { asking -> thread { asking.run() } },
            )
        }.map { it.get() }
        assertEquals(1, tries.get())
        answers.forEach { assertIs<SQLiteCantOpenDatabaseException>(it) }
        assertFailsWith<SQLiteCantOpenDatabaseException> { driver.newTransaction() }
        assertEquals(2, tries.get(), "«أعد المحاولة» is a try of its own")
    }

    private companion object {
        const val ASKING = 6
    }
}
