package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafPage
import app.albayt.core.model.MushafPosition
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The reader's place (docs/specs/screens.md §4): the Mushaf remembers its last page and ayah. Save a position when the
 * reader reads (a page turned, an ayah played), never on a jump, so «عُد إلى قراءتك» can lead back.
 *
 * The daily reading was to keep a place of its own here, a hizb's. Design v10 ended it before any handed-out version
 * wrote one (ADR 0036): nothing reads or writes it, and the table keeps its column.
 */
interface ReadingRepository {
    fun mushafPosition(): Flow<MushafPosition?>
    suspend fun saveMushafPosition(position: MushafPosition)

    /** «آخر الصفحات»: the last [RECENT_PAGES] pages opened, newest first. */
    fun recentPages(): Flow<List<Int>>
    suspend fun pageOpened(page: Int)

    companion object {
        const val RECENT_PAGES = 10
    }
}

internal class LocalReadingRepository(
    private val database: UserDatabase,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : ReadingRepository {

    private val queries get() = database.readingQueries

    override fun mushafPosition(): Flow<MushafPosition?> =
        queries.position(MUSHAF).asFlow().mapToOneOrNull(dispatchers.io).map { row ->
            row?.let { MushafPosition(it.page.toInt(), AyahKey(it.surah.toInt(), it.ayah.toInt())) }
        }

    override suspend fun saveMushafPosition(position: MushafPosition) {
        requirePage(position.page)
        write { save(position.page, position.ayah) }
    }

    override fun recentPages(): Flow<List<Int>> =
        queries.recentPages(ReadingRepository.RECENT_PAGES.toLong()).asFlow().mapToList(dispatchers.io)
            .map { pages -> pages.map { it.toInt() } }

    override suspend fun pageOpened(page: Int) {
        requirePage(page)
        write {
            queries.openPage(page.toLong(), now())
            queries.trimRecentPages(ReadingRepository.RECENT_PAGES.toLong())
        }
    }

    private fun save(page: Int, ayah: AyahKey) =
        queries.savePosition(MUSHAF, null, page.toLong(), ayah.surah.toLong(), ayah.ayah.toLong(), now())

    private fun requirePage(page: Int) = require(page in 1..MushafPage.COUNT) { "Page $page is not 1..604" }

    private fun now(): Long = clock.now().toEpochMilliseconds()

    private suspend fun write(block: () -> Unit) = withContext(dispatchers.io) {
        database.transaction { block() }
    }

    private companion object {
        const val MUSHAF = "mushaf"
    }
}
