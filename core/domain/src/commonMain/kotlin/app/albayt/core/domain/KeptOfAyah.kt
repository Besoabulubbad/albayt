package app.albayt.core.domain

import app.albayt.core.model.AyahKey
import app.albayt.core.model.Finding
import app.albayt.core.model.NotePlace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A study that holds an ayah, by its [name], and the names of its [sections] the ayah stands in. */
data class StudyHolding(val id: String, val name: String, val sections: List<String>)

/**
 * Everything a person wrote or kept about one ayah (design v10 Q8c): the first line of their [note] on it, the
 * [studies] that hold it, the last worked on first, and the [findings] that rest on it, the last changed first.
 */
data class AyahKept(
    val note: String? = null,
    val studies: List<StudyHolding> = emptyList(),
    val findings: List<Finding> = emptyList(),
) {
    val isEmpty: Boolean get() = note == null && studies.isEmpty() && findings.isEmpty()
}

/** «في دراساتي» of an ayah, live. */
class KeptOfAyah(
    private val notes: Notes,
    private val actions: AyahActions,
    private val parts: StudyParts,
    private val findings: Findings,
) {
    fun of(key: AyahKey): Flow<AyahKept> = combine(
        notes.firstLine(NotePlace(key.surah, key.ayah, key.ayah)),
        actions.studies(),
        actions.holding(listOf(key)),
        parts.sections(),
        findings.restingOn(key),
    ) { note, studies, holding, sections, resting ->
        AyahKept(
            note = note,
            studies = studies.filter { it.id in holding }.map { study ->
                val standsIn = sections[study.id].orEmpty().filter { key in it.ayahs }
                StudyHolding(study.id, study.name.orEmpty(), standsIn.map { it.name })
            },
            findings = resting,
        )
    }
}
