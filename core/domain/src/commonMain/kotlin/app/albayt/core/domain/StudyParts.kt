package app.albayt.core.domain

import app.albayt.core.data.StudyPartsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.albayt.core.model.VerseCollection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The rules of a study's question: a note's, and shorter. */
object StudyQuestion {
    val LIMIT = WordsLimit(most = 500)
}

/**
 * What a person orders a study with (design v10 Q9 to Q9b, Q3d; docs/specs/screens/study.md): the question it asks,
 * which it may be without; its sections, each a name over some of its ayahs; and its ties to their other studies. A
 * section's name has the rules of a study's ([CollectionNames]), and no two sections of one study share one.
 */
class StudyParts(private val parts: StudyPartsRepository, private val actions: AyahActions) {

    fun question(studyId: String): Flow<String?> = parts.question(studyId)

    /** Keeps [text] as the study's question; one in which nothing shows takes the question away. */
    suspend fun ask(studyId: String, text: String) = parts.ask(studyId, StudyQuestion.LIMIT.kept(text))

    fun sections(studyId: String): Flow<List<StudySection>> =
        parts.sections().map { all -> all.filter { it.studyId == studyId } }

    /** Every study's sections, by the study's id. */
    fun sections(): Flow<Map<String, List<StudySection>>> = parts.sections().map { all -> all.groupBy { it.studyId } }

    /** «قسم جديد»: makes a section, with [key] in it if one is given. False when the name cannot be used. */
    suspend fun newSection(studyId: String, name: String, key: AyahKey? = null): Boolean {
        val kept = usable(studyId, name, except = null) ?: return false
        val id = parts.newSection(studyId, kept)
        if (key != null) parts.file(id, key, filed = true)
        return true
    }

    /** Gives the section the name [name], and says whether it could. */
    suspend fun renameSection(section: StudySection, name: String): Boolean {
        val kept = usable(section.studyId, name, except = section.id) ?: return false
        parts.renameSection(section.id, kept)
        return true
    }

    private suspend fun usable(studyId: String, name: String, except: String?): String? {
        val kept = CollectionNames.kept(name) ?: return null
        val others = sections(studyId).first().filterNot { it.id == except }
        return kept.takeIf { others.none { CollectionNames.same(it.name, kept) } }
    }

    /** The section goes; its ayahs stay in the study. */
    suspend fun deleteSection(sectionId: String) = parts.deleteSection(sectionId)

    /** Puts [key] in the section, and in its study where it was not; or takes it out of the section alone. */
    suspend fun file(sectionId: String, key: AyahKey, filed: Boolean) = parts.file(sectionId, key, filed)

    /** «بلا قسم»: [key] stands in no section of the study. */
    suspend fun unfile(studyId: String, key: AyahKey) = parts.unfile(studyId, key)

    fun tied(studyId: String): Flow<List<TiedStudy>> = parts.tied(studyId)

    /** The person's other studies, the last worked on first, each with whether it is tied to this one. */
    fun others(studyId: String): Flow<List<Pair<VerseCollection, Boolean>>> =
        combine(actions.studies(), parts.tied(studyId)) { all, tied ->
            val ids = tied.mapTo(HashSet()) { it.id }
            all.filterNot { it.id == studyId }.map { it to (it.id in ids) }
        }

    suspend fun tie(studyId: String, otherId: String, tied: Boolean) = parts.tie(studyId, otherId, tied)
}
