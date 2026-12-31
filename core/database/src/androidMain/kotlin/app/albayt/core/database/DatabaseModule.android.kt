package app.albayt.core.database

import android.content.Context
import org.koin.core.module.Module
import org.koin.dsl.module

actual val databaseModule: Module = module {
    userDatabase { UserDatabaseFile(get<Context>()).let { it.driver() to it } }
}
