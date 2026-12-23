package app.albayt.core.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.UserDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Small values kept on the device, by key: the تذكرة shuffle bag, the last visit, later the chosen city and the
 * reminders. Never synced; never sent anywhere.
 */
interface PreferencesRepository {
    fun observe(key: String): Flow<String?>

    suspend fun get(key: String): String? = observe(key).first()

    suspend fun put(key: String, value: String)

    suspend fun remove(key: String)
}

internal class LocalPreferencesRepository(
    private val database: UserDatabase,
    private val dispatchers: DispatcherProvider,
) : PreferencesRepository {

    private val queries get() = database.preferencesQueries

    override fun observe(key: String): Flow<String?> = queries.get(key).asFlow().mapToOneOrNull(dispatchers.io)

    override suspend fun put(key: String, value: String) {
        withContext(dispatchers.io) { queries.put(key, value) }
    }

    override suspend fun remove(key: String) {
        withContext(dispatchers.io) { queries.remove(key) }
    }
}
