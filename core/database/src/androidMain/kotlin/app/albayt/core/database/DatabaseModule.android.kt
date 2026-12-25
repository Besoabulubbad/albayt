package app.albayt.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

actual val databaseModule: Module = module {
    single { UserDatabase(userDatabaseDriver(get())) }
}

/**
 * The person's database as the app opens it. The file is made at today's schema the first time; a file an older
 * version made is carried forward by the migrations, inside one transaction; a file a newer version made is refused
 * ([NewerUserDatabaseException]) and left as it is.
 */
internal fun userDatabaseDriver(context: Context, name: String = USER_DATABASE): SqlDriver =
    AndroidSqliteDriver(UserDatabase.Schema, context, name, callback = UserDatabaseCallback())

private class UserDatabaseCallback : AndroidSqliteDriver.Callback(UserDatabase.Schema) {
    // The platform's own answer is also to refuse; this one says what happened in the app's words. Nothing is
    // written before it: the open helper asks this inside a transaction that it then abandons.
    override fun onDowngrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int): Unit =
        throw NewerUserDatabaseException(found = oldVersion, known = newVersion)
}
