package app.albayt.app.shared

import android.database.sqlite.SQLiteDatabase
import java.util.IdentityHashMap

/**
 * How many statements SQLite ran, in every database this process has open, since it was last asked: the Quran's and
 * the person's own.
 *
 * Android keeps, for each connection to a database, a count of its operations and the last twenty of them. They are
 * read here from the inside of the test's Android (Robolectric's), which a phone does not allow: this counts on this
 * machine only. Preparing a statement is an operation too and is left out, so a read counts once. Where a connection
 * did more than twenty operations between two readings, the ones no longer kept are counted as half statements,
 * half preparing.
 *
 * [sinceLast] is null when Android's own fields are not as this was written for (another version of Android): the
 * count is then not read, and nothing fails.
 */
internal class SqliteStatements {
    private val seen = IdentityHashMap<Any, Int>()

    fun sinceLast(): Int? = runCatching { connections().sumOf(::newOn) }.getOrNull()

    private fun newOn(connection: Any): Int {
        val log = checkNotNull(connection.read("mRecentOperations"))
        val now = log.read("mGeneration") as Int
        val before = seen.put(connection, now) ?: 0
        val new = now - before
        if (new <= 0) return 0
        val kept = (log.read("mOperations") as Array<*>).filterNotNull().filter { operation ->
            (operation.read("mCookie") as Int ushr GENERATION_SHIFT) in before until now
        }
        val run = kept.count { it.read("mKind") != PREPARE }
        return run + (new - kept.size).coerceAtLeast(0) / 2
    }

    /** Every connection of every open database: the ones at rest and the ones in use. */
    private fun connections(): List<Any> {
        val databases = SQLiteDatabase::class.java.getDeclaredMethod("getActiveDatabases")
            .apply { isAccessible = true }
            .invoke(null) as List<*>
        return databases.filterNotNull().flatMap { database ->
            val pool = database.read("mConnectionPoolLocked") ?: return@flatMap emptyList()
            synchronized(checkNotNull(pool.read("mLock"))) {
                listOfNotNull(pool.read("mAvailablePrimaryConnection")) +
                    (pool.read("mAvailableNonPrimaryConnections") as List<*>).filterNotNull() +
                    (pool.read("mAcquiredConnections") as Map<*, *>).keys.filterNotNull()
            }
        }
    }

    private fun Any.read(field: String): Any? {
        var type: Class<*>? = javaClass
        while (type != null) {
            val found = type.declaredFields.firstOrNull { it.name == field }
            if (found != null) {
                found.isAccessible = true
                return found.get(this)
            }
            type = type.superclass
        }
        error("${javaClass.name} has no $field")
    }

    private companion object {
        /** Android numbers an operation by the count of those before it, moved up past its place among the kept. */
        const val GENERATION_SHIFT = 8
        const val PREPARE = "prepare"
    }
}
