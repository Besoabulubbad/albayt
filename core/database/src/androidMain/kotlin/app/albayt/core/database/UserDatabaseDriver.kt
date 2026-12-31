package app.albayt.core.database

import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * SQLDelight's driver for the person's database. The library's own runs each statement; this one stands around it for
 * what the library leaves out, read in its source (2.4.1):
 *
 * - **A file found damaged while the app runs is closed and set aside** ([UserDatabaseFile]), and the library's driver
 *   goes on asking the closed one until the app ends. Here the next question opens the new file. A question outside a
 *   transaction is asked once more by itself, so the page that asked shows what was read back.
 * - **A transaction that cannot be begun or ended** (a full phone) leaves the library's driver believing, on that
 *   thread, that one is still open: what is written next there is written outside any, and no page is told. Here a
 *   transaction is over when it ended, however it ended.
 *
 * Who listens to a table is kept here, so that nobody has to ask anew when the file under them is another.
 */
@Suppress("TooManyFunctions") // SqlDriver's own
internal class UserDatabaseDriver(private val open: () -> SupportSQLiteOpenHelper) : SqlDriver {

    private class Opened(val helper: SupportSQLiteOpenHelper) {
        val database: SupportSQLiteDatabase = helper.writableDatabase
        val statements = AndroidSqliteDriver(database)
    }

    private val lock = Any()
    private var now: Opened? = null
    private var unopened: Unopened? = null
    private val listeners = linkedMapOf<String, MutableSet<Query.Listener>>()
    private val transactions = ThreadLocal<Running?>()

    /** A file that did not open, and [at] when, by the clock that only goes on. */
    private class Unopened(val why: Exception, val at: Long)

    /**
     * The file as it is opened now, or opened anew. The app's first questions are many and come at once, and each
     * try at a file that does not open takes the platform half a second and more: whoever asked while one try was
     * made is given its answer, and does not make another.
     */
    private fun opened(): Opened {
        val asked = System.nanoTime()
        return synchronized(lock) {
            now ?: run {
                unopened?.takeIf { it.at - asked > 0 }?.let { throw it.why }
                try {
                    Opened(open()).also { now = it }
                } catch (failed: Exception) {
                    unopened = Unopened(failed, at = System.nanoTime())
                    throw failed
                }
            }
        }
    }

    /** The next question opens the file anew. */
    private fun leave(opened: Opened) {
        synchronized(lock) { if (now === opened) now = null }
        try {
            opened.helper.close()
        } catch (_: SQLiteException) {
            // It is being left, and is not asked again.
        }
    }

    /** Where this thread's transaction runs, or the file as it is now. */
    private fun here(): Opened = transactions.get()?.over ?: opened()

    private fun <T> asked(question: (Opened) -> T): T {
        val opened = here()
        return try {
            question(opened)
        } catch (damaged: SQLiteDatabaseCorruptException) {
            leave(opened)
            if (transactions.get() != null) throw damaged
            question(opened())
        }
    }

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> = asked { it.statements.executeQuery(identifier, sql, mapper, parameters, binders) }

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> = asked { it.statements.execute(identifier, sql, parameters, binders) }

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val enclosing = transactions.get()
        val over = enclosing?.over ?: opened().also { it.database.beginTransactionNonExclusive() }
        return QueryResult.Value(Running(enclosing, over).also(transactions::set))
    }

    override fun currentTransaction(): Transacter.Transaction? = transactions.get()

    private inner class Running(override val enclosingTransaction: Running?, val over: Opened) :
        Transacter.Transaction() {

        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            transactions.set(enclosingTransaction)
            if (enclosingTransaction != null) return QueryResult.Unit
            try {
                if (successful) over.database.setTransactionSuccessful()
                over.database.endTransaction()
            } catch (unended: SQLiteException) {
                // SQLite may have undone it by itself or may hold it half open: this connection is not used again.
                leave(over)
                // What was not wanted is not there, which is all that undoing asks; why it failed is already known.
                if (successful) throw unended
            } catch (closed: IllegalStateException) {
                // The file was found damaged inside this transaction, and is closed.
                if (successful) throw closed
            }
            return QueryResult.Unit
        }
    }

    override fun addListener(vararg queryKeys: String, listener: Query.Listener) = synchronized(listeners) {
        queryKeys.forEach { listeners.getOrPut(it) { linkedSetOf() }.add(listener) }
    }

    override fun removeListener(vararg queryKeys: String, listener: Query.Listener) = synchronized(listeners) {
        queryKeys.forEach { listeners[it]?.remove(listener) }
    }

    override fun notifyListeners(vararg queryKeys: String) {
        val told = synchronized(listeners) { queryKeys.flatMapTo(linkedSetOf()) { listeners[it].orEmpty() } }
        told.forEach(Query.Listener::queryResultsChanged)
    }

    override fun close() = synchronized(lock) {
        now?.helper?.close()
        now = null
    }
}
