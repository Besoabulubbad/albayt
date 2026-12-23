package app.albayt.core.data

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.UserDatabase
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * «وقتك مع القرآن» (docs/specs/screens.md §3): seconds with Quran text or recitation, per local day. The reader and
 * the player add time as it is spent; the week strip reads it. On the device only.
 */
interface ReadingTimeRepository {
    /** Seconds per day from [from] to [to] inclusive; days with no time are absent. */
    fun days(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Long>>

    /** Adds [seconds] to [day]. */
    suspend fun add(day: LocalDate, seconds: Long)
}

internal class LocalReadingTimeRepository(
    private val database: UserDatabase,
    private val dispatchers: DispatcherProvider,
) : ReadingTimeRepository {

    private val queries get() = database.readingTimeQueries

    override fun days(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Long>> =
        queries.between(from.toString(), to.toString()).asFlow().mapToList(dispatchers.io)
            .map { rows -> rows.associate { LocalDate.parse(it.day) to it.seconds } }

    override suspend fun add(day: LocalDate, seconds: Long) {
        require(seconds >= 0) { "Time only adds up" }
        withContext(dispatchers.io) {
            database.transaction {
                queries.insertDay(day.toString())
                queries.addSeconds(seconds, day.toString())
            }
        }
    }
}
