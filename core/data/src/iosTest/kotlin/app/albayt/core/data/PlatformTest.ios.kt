package app.albayt.core.data

import app.albayt.core.database.UserDatabase
import app.cash.sqldelight.driver.native.inMemoryDriver

actual abstract class PlatformTest actual constructor()

internal actual fun inMemoryUserDatabase(): UserDatabase = UserDatabase(inMemoryDriver(UserDatabase.Schema))
