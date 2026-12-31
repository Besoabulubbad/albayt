package app.albayt.core.database

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

/** What a damaged file gave back. */
internal enum class ReadBack { Whole, Part, Nothing }

/**
 * Brings every row that still reads in the [damaged] file into [into], the new one, in one transaction: all that was
 * read is there, or nothing is and the file is read again at the next opening (a full phone).
 *
 * A database is damaged in a page or two, and the rest of it reads. Each table is walked by its rows' numbers, in
 * the order they lie. Where the walk meets a page that does not read, the rows after it are asked for one by one
 * until one answers, and the walk goes on from there. Nothing is made up: a row comes whole or not at all.
 */
internal fun readBack(damaged: File, into: SupportSQLiteDatabase): ReadBack {
    val from = opened(damaged) ?: return ReadBack.Nothing
    var whole = true
    var rows = 0
    into.beginTransaction()
    try {
        from.use { db ->
            into.names("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")
                .filterNot { it == ANDROIDS_TABLE }
                .forEach { table ->
                    val known = into.names("SELECT name FROM pragma_table_info('$table')")
                    val walked = TableWalk(db, table, known).into { row -> into.put(table, row) }
                    rows += walked.rows
                    whole = whole && walked.whole
                }
        }
        into.setTransactionSuccessful()
    } finally {
        into.endTransaction()
    }
    return when {
        whole -> ReadBack.Whole
        rows > 0 -> ReadBack.Part
        else -> ReadBack.Nothing
    }
}

/** The damaged file, opened to be read; its damage is this file's to meet, so nothing is done about it by itself. */
private fun opened(damaged: File): SQLiteDatabase? = try {
    SQLiteDatabase.openDatabase(damaged.path, null, SQLiteDatabase.OPEN_READWRITE) { }
} catch (_: SQLiteException) {
    null
}

private fun SupportSQLiteDatabase.names(sql: String): List<String> = query(sql).use { found ->
    buildList { while (found.moveToNext()) add(found.getString(0)) }
}

/** A row that is there already stays as it is. */
private fun SupportSQLiteDatabase.put(table: String, row: Map<String, Any?>) {
    val columns = row.keys.joinToString { "\"$it\"" }
    execSQL(
        "INSERT OR IGNORE INTO $table ($columns) VALUES (${row.keys.joinToString { "?" }})",
        row.values.toTypedArray(),
    )
}

private class Walked(val rows: Int, val whole: Boolean)

/** One table of a damaged file, walked by the numbers SQLite gives its rows. */
private class TableWalk(private val db: SQLiteDatabase, private val table: String, private val known: List<String>) {

    fun into(put: (Map<String, Any?>) -> Unit): Walked {
        // An older file may lack a column, or a table the new one has: what is not there is not missing.
        val columns = reading { db.names("SELECT name FROM pragma_table_info('$table')") }
            ?: return Walked(rows = 0, whole = false)
        val shared = known.filter { it in columns }
        return if (shared.isEmpty()) Walked(rows = 0, whole = true) else walk(shared, put)
    }

    private fun walk(columns: List<String>, put: (Map<String, Any?>) -> Unit): Walked {
        var rows = 0
        var whole = true
        var at: Long? = 0L
        while (at != null) {
            val from = at
            val next = reading { rowsAfter(from, columns, MANY) } ?: reading { rowsAfter(from, columns, limit = 1) }
            // A page that does not read: the walk goes on from the first row past it that answers, if one does.
            if (next == null) whole = false
            val read = next ?: listOfNotNull(beyond(from, columns))
            read.forEach { put(it.second) }
            rows += read.size
            at = read.lastOrNull()?.first
        }
        return Walked(rows, whole)
    }

    private fun rowsAfter(at: Long, columns: List<String>, limit: Int) =
        rows(columns, "rowid > $at ORDER BY rowid LIMIT $limit")

    /** The first row past [at] that reads when it is asked for by its number. */
    private fun beyond(at: Long, columns: List<String>): Pair<Long, Map<String, Any?>>? =
        (at + 1..at + FAR).firstNotNullOfOrNull { number ->
            reading { rows(columns, "rowid = $number") }?.firstOrNull()
        }

    private fun rows(columns: List<String>, which: String): List<Pair<Long, Map<String, Any?>>> {
        val wanted = columns.joinToString { "\"$it\"" }
        return db.rawQuery("SELECT rowid, $wanted FROM $table NOT INDEXED WHERE $which", null).use { found ->
            buildList {
                while (found.moveToNext()) {
                    add(found.getLong(0) to columns.withIndex().associate { (i, name) -> name to found.value(i + 1) })
                }
            }
        }
    }

    /** What [read] gives, or null where the file does not read. */
    private fun <T> reading(read: () -> T): T? = try {
        read()
    } catch (_: SQLiteException) {
        null
    }

    private companion object {
        /** How many rows are asked for at a time where the file reads. */
        const val MANY = 64

        /** How far past a page that does not read a row is looked for: more than a page of any table here holds. */
        const val FAR = 20_000L
    }
}

private fun SQLiteDatabase.names(sql: String): List<String> = rawQuery(sql, null).use { found ->
    buildList { while (found.moveToNext()) add(found.getString(0)) }
}

private fun Cursor.value(column: Int): Any? = when (getType(column)) {
    Cursor.FIELD_TYPE_NULL -> null
    Cursor.FIELD_TYPE_INTEGER -> getLong(column)
    Cursor.FIELD_TYPE_FLOAT -> getDouble(column)
    Cursor.FIELD_TYPE_BLOB -> getBlob(column)
    else -> getString(column)
}

/** The table Android adds to every database for itself. */
private const val ANDROIDS_TABLE = "android_metadata"
