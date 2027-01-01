package app.albayt.core.quran

import app.albayt.core.common.AppResult
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.common.map
import app.albayt.core.common.runCatchingApp
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.StudySearch
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * An ayah an advanced search found, with what is lit in it ([match]). Where a second word stands in the ayah before or
 * after («في آيتين متتاليتين»), [beside] holds that ayah with its own light, to be drawn with this one.
 */
data class StudyMatch(val match: AyahMatch, val beside: List<AyahMatch> = emptyList())

/**
 * What an advanced search found: its [ayahs] in the Mushaf's order, and its [places], which are counted, grouped and
 * walked: those of the first word, and of every word tied to it by «أي منهما». [dropped] are typed words past the
 * limit.
 */
data class StudyFound(
    val ayahs: List<StudyMatch>,
    val places: List<WordRange>,
    val dropped: List<String> = emptyList(),
) {
    companion object {
        val NOTHING = StudyFound(emptyList(), emptyList())
    }
}

/** «بحث متقدم» for whoever studies (docs/specs/search-rules.md §11; design v10 Q7): each word by its own conditions. */
interface StudySearches {
    suspend fun find(search: StudySearch): AppResult<StudyFound>

    /** [places] by their forms and by how the Mushaf writes them. */
    suspend fun groups(places: List<WordRange>): AppResult<FoundGroups>

    /** How the Mushaf writes the places that [text] finds as it was typed, the most frequent first. */
    suspend fun writings(text: String): AppResult<List<MushafWriting>>
}

internal class IndexedStudySearches(
    private val search: IndexedQuranSearch,
    private val index: QuranTextIndex,
    private val dispatchers: DispatcherProvider,
) : StudySearches {

    private val lock = Mutex()
    private var made: StudySearchEngine? = null

    /** Made on first use over the words the simple search already holds, and kept for the app's life. */
    private suspend fun engine(): StudySearchEngine {
        val vocabulary = search.vocabulary()
        val shapes = index.shapes()
        return lock.withLock { made ?: StudySearchEngine(vocabulary, shapes).also { made = it } }
    }

    override suspend fun find(search: StudySearch) = ask { find(search) }

    override suspend fun groups(places: List<WordRange>) = ask { groups(places) }

    override suspend fun writings(text: String) = ask { writings(text) }

    private suspend fun <T> ask(question: StudySearchEngine.() -> T): AppResult<T> =
        withContext(dispatchers.default) { runCatchingApp { engine().question() } }
}

/** [study], which also gives the places of a kept search ([StudyWord.Search]), as its search finds them today. */
internal class StudyWithSearches(private val study: QuranStudy, private val searches: StudySearches) :
    QuranStudy by study {
    override suspend fun placesOf(word: StudyWord): AppResult<WordPlaces> =
        if (word is StudyWord.Search) {
            searches.find(word.search).map { WordPlaces(word, it.places) }
        } else {
            study.placesOf(word)
        }
}
