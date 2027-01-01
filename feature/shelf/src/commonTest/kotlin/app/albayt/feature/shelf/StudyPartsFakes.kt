package app.albayt.feature.shelf

import app.albayt.core.common.AppError
import app.albayt.core.common.AppFailure
import app.albayt.core.data.FindingsRepository
import app.albayt.core.data.RootNotesRepository
import app.albayt.core.data.StudyPartsRepository
import app.albayt.core.model.AyahKey
import app.albayt.core.model.EarlierWording
import app.albayt.core.model.Finding
import app.albayt.core.model.KeptFinding
import app.albayt.core.model.RestingAyah
import app.albayt.core.model.RootNote
import app.albayt.core.model.StudySection
import app.albayt.core.model.TiedStudy
import app.albayt.core.model.WordRange
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

/**
 * What a person orders a study with, in memory, by the rules of the real one (`StudyPartsRepositoryTest`): sections
 * are "s1", "s2"… in the order made, and an ayah filed in one is put in its study by [collect].
 */
internal class StudyPartsInMemory(
    private val studies: () -> Map<String, String> = { emptyMap() },
    private val collect: suspend (String, AyahKey) -> Unit = { _, _ -> },
) : StudyPartsRepository {
    private val questions = MutableStateFlow(emptyMap<String, String>())
    private val all = MutableStateFlow(emptyList<StudySection>())
    private val ties = MutableStateFlow(emptyList<Set<String>>())
    private var made = 0

    /** While set, nothing can be written. */
    var full = false

    private fun room() {
        if (full) throw AppFailure(AppError.NoRoom)
    }

    override fun question(studyId: String): Flow<String?> = questions.map { it[studyId] }

    override suspend fun ask(studyId: String, words: String?) {
        room()
        questions.value = if (words == null) questions.value - studyId else questions.value + (studyId to words)
    }

    override fun sections(): Flow<List<StudySection>> = all

    override suspend fun newSection(studyId: String, name: String): String {
        room()
        val id = "s${++made}"
        all.value += StudySection(id, studyId, name, emptySet())
        return id
    }

    override suspend fun renameSection(sectionId: String, name: String) = change(sectionId) { copy(name = name) }

    override suspend fun deleteSection(sectionId: String) {
        room()
        all.value = all.value.filterNot { it.id == sectionId }
    }

    override suspend fun file(sectionId: String, key: AyahKey, filed: Boolean) {
        if (filed) all.value.firstOrNull { it.id == sectionId }?.let { collect(it.studyId, key) }
        change(sectionId) { copy(ayahs = if (filed) ayahs + key else ayahs - key) }
    }

    override suspend fun unfile(studyId: String, key: AyahKey) {
        room()
        all.value = all.value.map { if (it.studyId == studyId) it.copy(ayahs = it.ayahs - key) else it }
    }

    override fun tied(studyId: String): Flow<List<TiedStudy>> = ties.map { all ->
        all.filter { studyId in it }.map { tie ->
            val other = (tie - studyId).single()
            TiedStudy(other, studies()[other].orEmpty())
        }
    }

    override suspend fun tie(studyId: String, otherId: String, tied: Boolean) {
        room()
        val tie = setOf(studyId, otherId)
        ties.value = if (tied) ties.value - setOf(tie) + setOf(tie) else ties.value - setOf(tie)
    }

    private fun change(sectionId: String, change: StudySection.() -> StudySection) {
        room()
        all.value = all.value.map { if (it.id == sectionId) it.change() else it }
    }
}

/** The person's findings in memory, by the rules of the real ones (`FindingsRepositoryTest`), at the moment [now]. */
internal class FindingsInMemory(
    var now: Instant = Instant.fromEpochMilliseconds(0),
    private val studies: () -> Map<String, String> = { emptyMap() },
) : FindingsRepository {
    private val kept = MutableStateFlow(emptyList<KeptFinding>())

    /** While set, nothing can be written. */
    var full = false

    override fun findings(): Flow<List<Finding>> = kept.map { all ->
        all.sortedByDescending { it.changedAt }.map {
            val study = studies()[it.studyId].orEmpty()
            Finding(it.id, it.studyId, study, it.words, it.changedAt, it.ayahs.size, it.earlier.size)
        }
    }

    override fun restingOn(key: AyahKey): Flow<Set<String>> =
        kept.map { all -> all.filter { one -> one.ayahs.any { it.key == key } }.mapTo(HashSet()) { it.id } }

    override fun finding(id: String): Flow<KeptFinding?> = kept.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun put(id: String, studyId: String, words: String, visit: String): Boolean {
        if (full) throw AppFailure(AppError.NoRoom)
        val had = kept.value.firstOrNull { it.id == id }
        if (had == null) {
            kept.value += KeptFinding(id, studyId, words, now, now)
            return true
        }
        if (had.words == words) return false
        val before = had.earlier.firstOrNull { it.id == visit }
        val next = when {
            before?.words == words ->
                had.copy(words = words, changedAt = before.wordedAt, earlier = had.earlier - before)
            before == null && visit != id && had.words.isNotEmpty() -> had.copy(
                words = words,
                changedAt = now,
                earlier = listOf(EarlierWording(visit, had.words, had.changedAt, now)) + had.earlier,
            )
            else -> had.copy(words = words, changedAt = now)
        }
        kept.value = kept.value.map { if (it.id == id) next else it }
        return true
    }

    override suspend fun restOn(id: String, studyId: String, keys: List<AyahKey>) {
        if (kept.value.none { it.id == id }) put(id, studyId, "", id)
        change(id) { copy(ayahs = ayahs + keys.filterNot { key -> ayahs.any { it.key == key } }.map(::RestingAyah)) }
    }

    override suspend fun mean(id: String, key: AyahKey, word: WordRange?) =
        change(id) { copy(ayahs = ayahs.map { if (it.key == key) it.copy(word = word) else it }) }

    override suspend fun lift(id: String, key: AyahKey) = change(id) { copy(ayahs = ayahs.filterNot { it.key == key }) }

    override suspend fun delete(id: String) {
        if (full) throw AppFailure(AppError.NoRoom)
        kept.value = kept.value.filterNot { it.id == id }
    }

    private fun change(id: String, change: KeptFinding.() -> KeptFinding) {
        if (full) throw AppFailure(AppError.NoRoom)
        kept.value = kept.value.map { if (it.id == id) it.change() else it }
    }
}

/** What a person wrote on roots, in memory, by the rules of the real one (`RootNotesRepositoryTest`). */
internal class RootNotesInMemory(var now: Instant = Instant.fromEpochMilliseconds(0)) : RootNotesRepository {
    private val kept = MutableStateFlow(emptyMap<String, RootNote>())

    /** While set, nothing can be written. */
    var full = false

    override fun note(root: String): Flow<RootNote?> = kept.map { it[root] }

    override suspend fun put(root: String, words: String): Boolean {
        if (full) throw AppFailure(AppError.NoRoom)
        val had = kept.value[root]
        if (had?.words != words) kept.value += root to RootNote(root, words, had?.writtenAt ?: now, now)
        return had != null
    }

    override suspend fun delete(root: String): Boolean {
        if (full) throw AppFailure(AppError.NoRoom)
        return (root in kept.value).also { kept.value -= root }
    }
}
