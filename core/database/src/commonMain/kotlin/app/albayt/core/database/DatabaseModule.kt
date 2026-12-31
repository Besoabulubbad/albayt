package app.albayt.core.database

import app.cash.sqldelight.db.SqlDriver
import org.koin.core.module.Module
import org.koin.core.scope.Scope

/** Koin module: the [UserDatabase] on the platform's SQLite driver, and the [Erasing] that goes with it. */
expect val databaseModule: Module

internal const val USER_DATABASE = "user.db"

/**
 * The person's database as it is opened once for the app: its tables, and the erasing that goes through the same
 * driver. It is known to the app's wiring by this face only: the driver is made inside the module, and is no part of
 * the graph.
 */
internal interface OpenedUserDatabase {
    val database: UserDatabase
    val erasing: Erasing
    val file: KeptFile
}

private class OpenedThrough(driver: SqlDriver, override val file: KeptFile) : OpenedUserDatabase {
    override val database: UserDatabase = UserDatabase(driver)
    override val erasing: Erasing = SqliteErasing(driver, file)
}

/**
 * What both platforms give: the one opened database, its tables, its erasing, and what is to be said of its file.
 * [open] makes the driver and the file it is over.
 */
internal fun Module.userDatabase(open: Scope.() -> Pair<SqlDriver, KeptFile>) {
    single<OpenedUserDatabase> { open().let { (driver, file) -> OpenedThrough(driver, file) } }
    single { get<OpenedUserDatabase>().file }
    single { get<OpenedUserDatabase>().database }
    single { get<OpenedUserDatabase>().erasing }
}

/**
 * The database on the phone was made by a newer version of the app than this one: a newer version was installed and
 * an older one put back over it, or a newer version's backup was restored. This version does not know what the newer
 * one keeps, so it opens nothing and changes nothing. The file stays as it is, and the newer version reads it again
 * (docs/testing/README.md, "Changing what the app keeps"). The app's driver meets it and says so ([KeptNews.Newer]).
 */
class NewerUserDatabaseException(val found: Int, val known: Int) : IllegalStateException(
    "The database on this phone is at version $found, and this version of the app knows up to $known. " +
        "Nothing was changed. Install the newer version of the app to read it.",
)
