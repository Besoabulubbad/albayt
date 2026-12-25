package app.albayt.core.database

import app.cash.sqldelight.db.SqlDriver
import org.koin.core.module.Module
import org.koin.core.scope.Scope

/** Koin module: the [UserDatabase] on the platform's SQLite driver, and the [Erasing] that goes with it. */
expect val databaseModule: Module

internal const val USER_DATABASE = "user.db"

/** The person's database as it is opened once for the app: its tables, and the driver they are read through. */
internal class OpenedUserDatabase(driver: SqlDriver) {
    val database: UserDatabase = UserDatabase(driver)
    val erasing: Erasing = SqliteErasing(driver)
}

/** What both platforms give: the one opened database, its tables and its erasing. [open] makes the driver. */
internal fun Module.userDatabase(open: Scope.() -> SqlDriver) {
    single { OpenedUserDatabase(open()) }
    single { get<OpenedUserDatabase>().database }
    single { get<OpenedUserDatabase>().erasing }
}

/**
 * The database on the phone was made by a newer version of the app than this one: a newer version was installed and
 * an older one put back over it, or a newer version's backup was restored. This version does not know what the newer
 * one keeps, so it opens nothing and changes nothing. The file stays as it is, and the newer version reads it again
 * (docs/testing/README.md, "Changing what the app keeps").
 */
class NewerUserDatabaseException(val found: Int, val known: Int) : IllegalStateException(
    "The database on this phone is at version $found, and this version of the app knows up to $known. " +
        "Nothing was changed. Install the newer version of the app to read it.",
)
