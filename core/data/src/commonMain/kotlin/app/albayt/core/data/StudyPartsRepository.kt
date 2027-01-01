package app.albayt.core.data

import app.albayt.core.common.AppClock
import app.albayt.core.common.DispatcherProvider
import app.albayt.core.database.Erasing
import app.albayt.core.database.UserDatabase
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * What a person orders a study with (design v10 Q9 to Q9b), kept on the device: its question, its sections with the
 * ayahs in each, and its ties to other studies. What a name or a question may hold is the caller's rule. Every change
 * is work on the study, and marks it as last worked on now; a tie marks both.
 */
@Suppress("TooManyFunctions") // one function for each thing done to a study's question, its sections and its ties
interface StudyPartsRepository {
    /** The study's question; null while it has none. */
    fun question(studyId: String): Flow<String?>

    /** Keeps [words] as the study's question, or, with null, takes the question away. */
    suspend fun ask(studyId: String, words: String?)

    /** Every section of every study, each study's in the order they were made. */
    fun sections(): Flow<List<StudySection>>

    /** Makes a section of the study, last, and returns its id. */
    suspend fun newSection(studyId: String, name: String): String
    suspend fun renameSection(sectionId: String, name: String)

    /** The section goes; its ayahs stay in the study. */
    suspend fun deleteSection(sectionId: String)

    /**
     * Puts [key] in the section, or takes it out of it. An ayah the study does not hold is put in the study with it,
     * last; taking one out of a section leaves it in the study.
     */
    suspend fun file(sectionId: String, key: AyahKey, filed: Boolean)

    /** [key] stands in no section of the study, and stays in the study. */
    suspend fun unfile(studyId: String, key: AyahKey)

    /** The studies tied to this one, from either side, in the order they were tied. */
    fun tied(studyId: String): Flow<List<TiedStudy>>

    /** Ties two studies, or undoes their tie. */
    suspend fun tie(studyId: String, otherId: String, tied: Boolean)
}

@OptIn(ExperimentalUuidApi::class)
internal class LocalStudyPartsRepository(
    private val database: UserDatabase,
    private val erasing: Erasing,
    private val clock: AppClock,
    private val dispatchers: DispatcherProvider,
) : StudyPartsRepository {

    private val queries get() = database.studyPartsQueries

    override fun question(studyId: String): Flow<String?> =
        queries.questionOf(studyId).asFlow().mapToOneOrNull(dispatchers.io)

    override suspend fun ask(studyId: String, words: String?) {
        val removed = write { at ->
            val asked = queries.questionOf(studyId).executeAsOneOrNull()
            if (asked == words) return@write false
            // The words it had are overwritten where they stood.
            erasing.overwriteWhatIsRemoved()
            if (words == null) queries.deleteQuestion(studyId) else queries.putQuestion(studyId, words, at)
            worked(at, studyId)
            words == null
        }
        if (removed) erasing.emptyTheLog()
    }

    override fun sections(): Flow<List<StudySection>> = combine(
        queries.sections().asFlow().mapToList(dispatchers.io),
        queries.filed().asFlow().mapToList(dispatchers.io),
    ) { sections, filed ->
        val ayahs = filed.groupBy({ it.section_id }) { AyahKey(it.surah.toInt(), it.ayah.toInt()) }
        sections.map { StudySection(it.id, it.study_id, it.name, ayahs[it.id].orEmpty().toSet()) }
    }

    override suspend fun newSection(studyId: String, name: String): String = write { at ->
        val id = Uuid.random().toString()
        queries.insertSection(id, studyId, name, queries.nextSectionPosition(studyId).executeAsOne(), at)
        worked(at, studyId)
        id
    }

    override suspend fun renameSection(sectionId: String, name: String) = write { at ->
        queries.studyOfSection(sectionId).executeAsOneOrNull()?.let { study ->
            erasing.overwriteWhatIsRemoved()
            queries.renameSection(name, sectionId)
            worked(at, study)
        }
        Unit
    }

    override suspend fun deleteSection(sectionId: String) {
        write { at ->
            queries.studyOfSection(sectionId).executeAsOneOrNull()?.let { study ->
                erasing.overwriteWhatIsRemoved()
                queries.deleteAyahsOfSection(sectionId)
                queries.deleteSection(sectionId)
                worked(at, study)
            }
        }
        erasing.emptyTheLog()
    }

    override suspend fun file(sectionId: String, key: AyahKey, filed: Boolean) = write { at ->
        queries.studyOfSection(sectionId).executeAsOneOrNull()?.let { study ->
            val (surah, ayah) = key.surah.toLong() to key.ayah.toLong()
            if (filed) {
                val collected = database.collectionsQueries
                if (study !in collected.membership(surah, ayah).executeAsList()) {
                    val last = collected.nextVersePosition(study).executeAsOne()
                    collected.putVerse(study, surah, ayah, null, null, last, at, at)
                }
                queries.file(sectionId, surah, ayah, at)
            } else {
                queries.takeOut(sectionId, surah, ayah)
            }
            worked(at, study)
        }
        Unit
    }

    override suspend fun unfile(studyId: String, key: AyahKey) = write { at ->
        queries.takeOutOfStudy(key.surah.toLong(), key.ayah.toLong(), studyId)
        worked(at, studyId)
    }

    override fun tied(studyId: String): Flow<List<TiedStudy>> =
        queries.tiedTo(studyId).asFlow().mapToList(dispatchers.io).map { rows ->
            rows.map { TiedStudy(it.id, it.name.orEmpty()) }
        }

    override suspend fun tie(studyId: String, otherId: String, tied: Boolean) = write { at ->
        // One row for two studies, whichever of them it was tied from.
        val (first, second) = listOf(studyId, otherId).sorted()
        if (first != second) {
            if (tied) queries.tie(first, second, at) else queries.untie(first, second)
            worked(at, studyId)
            worked(at, otherId)
        }
    }

    private fun worked(at: Long, studyId: String) {
        database.collectionsQueries.touchCollection(at, studyId)
    }

    /** Every write is one transaction, off the main thread, at one moment. */
    private suspend fun <T> write(block: (Long) -> T): T = withContext(dispatchers.io) {
        database.transactionWithResult { block(clock.now().toEpochMilliseconds()) }
    }
}
