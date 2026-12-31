package app.albayt.core.database

import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.security.MessageDigest

/**
 * A schema a published version made on people's phones, kept in the tree as SQLDelight wrote it from that version's
 * sources. The file's name is the schema's version; a folder names a second form of the same version.
 */
internal class KeptSchema(val path: String, val file: File) {
    val version: Int = file.nameWithoutExtension.toInt()
    val sha256: String get() = file.sha256()
    override fun toString() = path
}

internal val keptSchemaFolder = File("src/commonMain/sqldelight/databases").absoluteFile

/** Every kept schema in the tree, found the way SQLDelight's own check finds them, oldest first. */
internal fun keptSchemas(): List<KeptSchema> = keptSchemaFolder.walk()
    .filter { it.isFile && it.extension == "db" }
    .map { KeptSchema(it.relativeTo(keptSchemaFolder).invariantSeparatorsPath, it) }
    .sortedWith(compareBy<KeptSchema> { it.version }.thenBy { it.path })
    .toList()

/**
 * What a database is made of, as SQLite itself reports it, one line a part: each table with its columns in their
 * order (type, whether it may be empty, its default, its place in the key), its indices and its references to other
 * tables, then each view and trigger. Comments and spacing are not part of it, and neither is the table Android adds
 * for itself. Two databases made of the same things give the same words.
 */
internal fun structureOf(file: File): String = file.read { db ->
    val made = db.rows(
        "SELECT type, name, sql FROM sqlite_master WHERE name NOT LIKE 'sqlite_%' AND name <> '$ANDROIDS_OWN' " +
            "ORDER BY name",
    )
    buildList {
        made.filter { it[0] == "table" }.forEach { (_, table, sql) ->
            add("table $table ${plain(sql).substringAfterLast(')').trim()}".trim())
            // cid, name, type, notnull, dflt_value, pk, hidden
            db.rows("PRAGMA table_xinfo('$table')").forEach { c ->
                add("  column ${c[0]} ${c[1]} ${c[2]} notnull=${c[3]} default=${c[4]} key=${c[5]} hidden=${c[6]}")
            }
            // seq, name, unique, origin, partial; and of each of its columns: seqno, cid, name, desc, coll, key
            db.rows("PRAGMA index_list('$table')").sortedBy { it[1] }.forEach { i ->
                val index = i[1]
                val columns = db.rows("PRAGMA index_xinfo('$index')").filter { it[KEY_COLUMN] == "1" }
                    .joinToString { "${it[2]} desc=${it[3]} ${it[4]}" }
                // An index the schema names carries its own words too: what it leaves out, or what it computes.
                val words = made.firstOrNull { it[0] == "index" && it[1] == index }?.let { " as ${plain(it[2])}" }
                add("  index $index unique=${i[2]} origin=${i[3]} partial=${i[4]} ($columns)${words.orEmpty()}")
            }
            db.rows("PRAGMA foreign_key_list('$table')").forEach { add("  reference ${it.drop(2).joinToString(" ")}") }
        }
        made.filter { it[0] == "view" || it[0] == "trigger" }.forEach { (type, name, sql) ->
            add("$type $name as ${plain(sql)}")
        }
    }.joinToString("\n")
}

/** Every row of every table of the person's own, one line a row, in an order that does not depend on the file. */
internal fun contentOf(file: File): String = file.read { db ->
    db.rows("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' ORDER BY name")
        .map { it[0] }
        .filter { it != ANDROIDS_OWN }
        .flatMap { table -> db.rows("SELECT * FROM \"$table\"").map { row -> "$table: $row" }.sorted() }
        .joinToString("\n")
}

/** The version SQLite keeps in the file's head: the schema's version, as the app's driver set it. */
internal fun versionOf(file: File): Int = file.read { it.version }

internal fun <T> File.read(block: (SQLiteDatabase) -> T): T =
    SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READONLY).use(block)

internal fun <T> File.write(block: (SQLiteDatabase) -> T): T =
    SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READWRITE).use(block)

internal fun File.sha256(): String = MessageDigest.getInstance("SHA-256").digest(readBytes()).toHex()

internal fun SQLiteDatabase.rows(sql: String): List<List<String>> = rawQuery(sql, null).use { cursor ->
    buildList {
        while (cursor.moveToNext()) {
            add(List(cursor.columnCount) { i -> if (cursor.isNull(i)) "null" else cursor.getString(i) })
        }
    }
}

private fun plain(sql: String): String = sql
    .replace(Regex("--[^\n]*"), " ")
    .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

private fun ByteArray.toHex(): String = joinToString("") { byte -> "%02x".format(byte) }

// Android keeps the phone's language in a table of its own, in every database it opens.
private const val ANDROIDS_OWN = "android_metadata"
private const val KEY_COLUMN = 5
