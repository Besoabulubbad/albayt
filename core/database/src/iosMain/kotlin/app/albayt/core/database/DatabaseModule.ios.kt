package app.albayt.core.database

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import org.koin.core.module.Module
import org.koin.dsl.module

actual val databaseModule: Module = module {
    userDatabase { NativeSqliteDriver(UserDatabase.Schema, USER_DATABASE) to NothingToSay }
}
