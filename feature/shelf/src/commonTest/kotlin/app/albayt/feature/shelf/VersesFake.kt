package app.albayt.feature.shelf

import app.albayt.core.common.AppResult
import app.albayt.core.data.SearchHistoryRepository
import app.albayt.core.domain.SearchQuranText
import app.albayt.core.model.Surah
import app.albayt.core.quran.GroupedResults
import app.albayt.core.quran.Jump
import app.albayt.core.quran.ManualQuery
import app.albayt.core.quran.ManualResult
import app.albayt.core.quran.QuranReader
import app.albayt.core.quran.QuranSearch
import app.albayt.core.quran.Reference
import app.albayt.core.quran.ReferenceWords
import app.albayt.core.quran.SearchQuery
import app.albayt.core.quran.SearchResult
import app.albayt.core.quran.SearchScope
import app.albayt.core.quran.SearchStep
import app.albayt.core.quran.SmartResult
import app.albayt.core.testing.TestDispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** The ayahs as the app draws them: the real use case over [quran], with a search that is never asked. */
internal fun verses(quran: QuranReader) = SearchQuranText(NoSearch, quran, NoSearches, TestDispatcherProvider())

private object NoSearches : SearchHistoryRepository {
    override fun recent(): Flow<List<SearchQuery>> = flowOf(emptyList())
    override suspend fun record(query: SearchQuery) = Unit
    override suspend fun remove(query: SearchQuery) = Unit
    override suspend fun clear() = Unit
}

private object NoSearch : QuranSearch {
    override suspend fun prepare() = Unit
    override suspend fun words(query: String, limit: Int): AppResult<SearchResult> = error("unused")
    override suspend fun jump(text: String, pageWords: Set<String>, surahWords: Set<String>): AppResult<Jump?> =
        error("unused")
    override suspend fun advanced(query: SearchQuery, limit: Int): AppResult<GroupedResults> = error("unused")
    override suspend fun surahs(query: String): AppResult<List<Surah>> = error("unused")
    override suspend fun smart(
        text: String,
        scope: SearchScope,
        typing: Boolean,
        everyCount: Boolean,
        at: SearchStep?,
    ) = AppResult.Success(SmartResult.NOTHING)
    override suspend fun manual(query: ManualQuery): AppResult<ManualResult> = error("unused")
    override suspend fun reference(text: String, words: ReferenceWords): AppResult<Reference?> = error("unused")
}
