package app.albayt.core.model

import kotlin.time.Instant

/**
 * A section of a study (design v10 Q9b): the name the person gave it, and the ayahs that stand in it. An ayah may
 * stand in several, and only while it is in the study [studyId].
 */
data class StudySection(val id: String, val studyId: String, val name: String, val ayahs: Set<AyahKey>)

/** A study another is tied to (design v10 Q9, «دراسات متصلة»), by its id and its name. */
data class TiedStudy(val id: String, val name: String)

/**
 * What a person concluded in a study, as a list says it (design v10 Q9c): its [words], the day they last changed, how
 * many [ayahs] it rests on, and how many [wordings] it had before. [study] is the name of the study [studyId].
 */
data class Finding(
    val id: String,
    val studyId: String,
    val study: String,
    val words: String,
    val changedAt: Instant,
    val ayahs: Int,
    val wordings: Int,
)

/** An ayah a finding rests on, with the one printed word of it that is meant ([word]); null where none was chosen. */
data class RestingAyah(val key: AyahKey, val word: WordRange? = null)

/** Words a finding had: when they were written, and when others took their place. */
data class EarlierWording(val id: String, val words: String, val wordedAt: Instant, val replacedAt: Instant)

/** A finding opened (design v10 Q9d): its words, what it rests on in the person's order, and its [earlier] wordings. */
data class KeptFinding(
    val id: String,
    val studyId: String,
    val words: String,
    val writtenAt: Instant,
    val changedAt: Instant,
    val ayahs: List<RestingAyah> = emptyList(),
    val earlier: List<EarlierWording> = emptyList(),
)

/** What a person wrote on a root (design v10 C4), by its letters: one note for a root. */
data class RootNote(val root: String, val words: String, val writtenAt: Instant, val changedAt: Instant)
