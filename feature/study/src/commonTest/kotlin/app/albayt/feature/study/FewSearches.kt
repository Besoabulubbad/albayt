package app.albayt.feature.study

import app.albayt.core.common.AppError
import app.albayt.core.common.AppResult
import app.albayt.core.model.FoundGroups
import app.albayt.core.model.MushafWriting
import app.albayt.core.model.StudySearch
import app.albayt.core.model.WordRange
import app.albayt.core.quran.AyahMatch
import app.albayt.core.quran.StudyFound
import app.albayt.core.quran.StudyMatch
import app.albayt.core.quran.StudySearches

/** An advanced search that finds what [finds] says, and remembers what it was [asked]. */
internal class FewSearches(
    private val groups: FoundGroups = FoundGroups(emptyList(), emptyList()),
    private val writings: List<MushafWriting> = emptyList(),
    private val finds: (StudySearch) -> StudyFound = { StudyFound.NOTHING },
) : StudySearches {
    /** While set, nothing can be read. */
    var broken = false
    val asked = mutableListOf<StudySearch>()

    private fun <T> read(value: () -> T): AppResult<T> =
        if (broken) AppResult.Failure(AppError.Unexpected()) else AppResult.Success(value())

    override suspend fun find(search: StudySearch): AppResult<StudyFound> = read {
        asked += search
        finds(search)
    }

    override suspend fun groups(places: List<WordRange>): AppResult<FoundGroups> = read { groups }
    override suspend fun writings(text: String): AppResult<List<MushafWriting>> = read { writings }
}

/** The ayahs of [places], each once with its own places, and nothing beside them. */
internal fun foundAt(places: List<WordRange>) =
    StudyFound(places.groupBy { it.key }.map { (key, at) -> StudyMatch(AyahMatch(key, at), emptyList()) }, places)
