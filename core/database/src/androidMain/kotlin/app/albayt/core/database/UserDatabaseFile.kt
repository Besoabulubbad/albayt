package app.albayt.core.database

import android.content.Context
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.IOException

/**
 * The person's database as the app opens it, and what becomes of its file (docs/testing/README.md, "Changing what
 * the app keeps"; docs/specs/errors.md, rows A1 and A2).
 *
 * - **The first time** the file is made at today's schema.
 * - **An older version's file** is carried forward by the migrations, inside one transaction.
 * - **A newer version's file** is refused and left as it is. The app runs over a database in memory, so that
 *   everything it does at its start is done over nothing, and says so ([KeptNews.Newer]).
 * - **A damaged file is never deleted for being damaged.** Android's own answer is to delete it and begin empty. Here
 *   it is set aside, a new one is made, and every row that still reads is brought into it ([readBack]). When some of
 *   it did not read, the person is told, and the damaged file stays on the phone under a dated name. One that was read
 *   whole holds nothing the new file does not, and goes.
 * - **A note the person deletes leaves the files set aside too** ([forgetSetAside]): they may hold its words, and
 *   nothing can take them out of a file that does not open.
 */
internal class UserDatabaseFile(private val context: Context, private val name: String = USER_DATABASE) : KeptFile {

    private val file: File = context.getDatabasePath(name)

    /** The damaged file until it has been read; then it has a dated name. */
    private val damaged = File(file.path + DAMAGED)

    /** What the damaged file gave, kept until the person is told of it. */
    private val word = File(file.path + WORD)

    private val said = MutableStateFlow(toldBefore())

    override val news: StateFlow<KeptNews?> = said.asStateFlow()

    override fun told() {
        if (said.value == KeptNews.Newer) return
        word.delete()
        said.value = null
    }

    override fun forgetSetAside() {
        file.parentFile?.listFiles { one -> one.name.startsWith(damaged.name) && one != word }?.forEach(File::delete)
    }

    fun driver(): SqlDriver = UserDatabaseDriver { onDisk() }

    /** Opens the file; or a place in memory, when the file is a newer version's. */
    private fun onDisk(): SupportSQLiteOpenHelper {
        val helper = helper(name)
        return try {
            helper.apply { writableDatabase }
        } catch (_: NewerUserDatabaseException) {
            helper.close()
            said.value = KeptNews.Newer
            helper(name = null)
        } catch (unopened: SQLiteException) {
            helper.close()
            throw if (noRoom()) SQLiteFullException("no room for a file") else unopened
        }
    }

    /**
     * Whether the phone has no room for a file of its own. SQLite cannot always say so: on a phone that is full to
     * the last byte the folder itself cannot be made, and what it says is that there is no such file (found on an
     * emulator whose storage was filled, 31 December 2026).
     */
    private fun noRoom(): Boolean = context.dataDir.usableSpace < LEAST_ROOM

    private fun helper(name: String?): SupportSQLiteOpenHelper = FrameworkSQLiteOpenHelperFactory().create(
        SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(Opening()).build(),
    )

    private inner class Opening : AndroidSqliteDriver.Callback(UserDatabase.Schema) {
        // The platform's own answer is also to refuse; this one says what happened in the app's words. Nothing is
        // written before it: the open helper asks this inside a transaction that it then abandons.
        override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int): Unit =
            throw NewerUserDatabaseException(found = oldVersion, known = newVersion)

        override fun onCorruption(db: SupportSQLiteDatabase) {
            try {
                if (db.isOpen) db.close()
            } catch (_: SQLiteException) {
                // It is being left; what matters is the file.
            }
            setAside()
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            if (db.path != file.path || !damaged.exists()) return
            // Its word was written, and the phone stopped before the file had its dated name.
            if (word.exists()) return keepAside()
            when (readBack(damaged, db)) {
                ReadBack.Whole -> damaged.forms().forEach(File::delete)
                ReadBack.Part -> say(KeptNews.MendedInPart)
                ReadBack.Nothing -> say(KeptNews.Lost)
            }
        }
    }

    private fun say(news: KeptNews) {
        word.writeText(news.name)
        keepAside()
        said.value = news
    }

    private fun keepAside() {
        val dated = File(damaged.path + "-" + System.currentTimeMillis())
        damaged.forms().zip(dated.forms()).forEach { (from, to) -> from.renameTo(to) }
    }

    private fun toldBefore(): KeptNews? = try {
        word.takeIf(File::exists)?.readText()?.let { kept -> KeptNews.entries.firstOrNull { it.name == kept } }
    } catch (_: IOException) {
        null
    }

    /**
     * Moves the damaged file from the place the database is opened at. What stands beside it goes first: a log left
     * behind would be read as the new file's own.
     *
     * One that was set aside and is not read yet stays: the file made after it is still empty, for nothing is asked of
     * a new file before the old one has been read into it.
     */
    private fun setAside() {
        if (damaged.exists() && !word.exists()) {
            file.forms().forEach(File::delete)
            return
        }
        if (damaged.exists()) keepAside()
        file.forms().zip(damaged.forms()).forEach { (from, to) -> from.renameTo(to) }
    }

    /** The database at this path with what SQLite keeps beside it, the database itself last. */
    private fun File.forms(): List<File> = BESIDE.map { File(path + it) } + this

    private companion object {
        /** Less than a new file with its tables and the journal beside it take. */
        const val LEAST_ROOM = 256L * 1024
        const val DAMAGED = ".damaged"
        const val WORD = ".damaged-word"
        val BESIDE = listOf("-wal", "-shm", "-journal")
    }
}
