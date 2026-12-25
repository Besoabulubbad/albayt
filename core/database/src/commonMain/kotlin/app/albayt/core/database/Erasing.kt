package app.albayt.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver

/**
 * What makes words a person removed leave the database's files, and not only its tables (docs/testing/README.md,
 * "Changing what the app keeps"; the stage-3 map, point 15). SQLite, left to itself, takes a deleted row out of its
 * table and leaves the row's bytes where they were, in the page's unused room or on a page set free, until something
 * else is written over them; and where it keeps a log of recent writes beside the file (`-wal`), the pages as they
 * were stay in that log until it is next reset.
 *
 * A repository that removes or rewrites a person's own words calls [overwriteWhatIsRemoved] inside the transaction
 * that does it, and [emptyTheLog] once that transaction is over.
 */
interface Erasing {
    /**
     * From here on, on the connection this transaction writes with, what a row leaves behind when it is deleted or
     * rewritten is overwritten with zeros, on the pages it stood on and on any page it sets free (SQLite's
     * `secure_delete`). It is asked for with each such transaction, not once at the opening, since Android may close
     * an idle connection and open another without telling the app.
     *
     * The cost is in the transaction that removes: the pages set free are written, where they would only have been
     * listed as free. For a note that is at most a page or two.
     */
    fun overwriteWhatIsRemoved()

    /**
     * The log of recent writes is written into the database and cut to nothing (`wal_checkpoint(TRUNCATE)`), so no
     * earlier form of a page is left in it. Called outside a transaction. Where the database keeps no such log it
     * does nothing; where another reader holds the log for a moment it is tried again, and then left to the next
     * time.
     *
     * The cost is one writing of the log's pages into the file and one sync, at the moment a person deletes a note.
     */
    fun emptyTheLog()
}

internal class SqliteErasing(private val driver: SqlDriver) : Erasing {

    override fun overwriteWhatIsRemoved() {
        ask("PRAGMA secure_delete = ON")
    }

    override fun emptyTheLog() {
        repeat(TRIES) { if (ask("PRAGMA wal_checkpoint(TRUNCATE)") != BUSY) return }
    }

    /**
     * Both are statements that answer with a row, so they are asked as queries: Android refuses to run one as a
     * plain statement. The first number of the answer is given back.
     */
    private fun ask(sql: String): Long? = driver.executeQuery(
        identifier = null,
        sql = sql,
        mapper = { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) else null) },
        parameters = 0,
    ).value

    private companion object {
        /** The first number of a checkpoint's answer when a reader kept it from finishing. */
        const val BUSY = 1L
        const val TRIES = 3
    }
}
