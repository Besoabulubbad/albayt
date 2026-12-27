package app.albayt.feature.live

import app.albayt.core.domain.PlaceInMushaf
import app.albayt.core.live.Ayah
import app.albayt.core.live.LiveView
import app.albayt.core.live.SubjectId
import app.albayt.core.realtime.Subject

/** How many asked under one subject. */
data class SubjectCount(val subject: Subject, val count: Int)

/**
 * What the listeners asked (design v10 S6): the ayahs in the order they stand in the list, the most asked first, and
 * how many asked under each subject over all of them. Counts and nothing else: who asked never leaves the service.
 */
data class Questions(val ayahs: List<AskedAyah> = emptyList(), val subjects: List<SubjectCount> = emptyList()) {
    val count: Int get() = ayahs.sumOf { it.count }

    /** The ayahs asked about under [subject], the most asked under it first; all of them for null. */
    fun under(subject: SubjectId?): List<AskedAyah> = if (subject == null) {
        ayahs
    } else {
        ayahs.filter { it.under(subject) > 0 }.sortedByDescending { it.under(subject) }
    }

    /** The first ayah of the list that has not been shown yet; null once all were. */
    fun next(subject: SubjectId?): AskedAyah? = under(subject).firstOrNull { !it.wasShown }
}

/** An ayah that was asked about: where it is, how many asked under each subject, and whether it has been shown. */
data class AskedAyah(
    val ayah: Ayah,
    val place: PlaceInMushaf,
    val subjects: List<SubjectCount>,
    val wasShown: Boolean = false,
) {
    val count: Int get() = subjects.sumOf { it.count }

    fun under(subject: SubjectId): Int = subjects.firstOrNull { it.subject.id == subject }?.count ?: 0
}

/**
 * The questions of a live as its reciter is sent them, with the [names] of its subjects and where each ayah is
 * ([places]). An ayah whose place is not read yet is not in the list: nothing is said of an address.
 */
internal fun LiveView.asked(names: List<Subject>, places: Map<Ayah, PlaceInMushaf?>): Questions {
    val order = compareByDescending<AskedAyah> { it.count }.thenBy { it.ayah.surah }.thenBy { it.ayah.ayah }
    val ayahs = running?.questions.orEmpty().mapNotNull { (ayah, counts) ->
        val place = places[ayah] ?: return@mapNotNull null
        AskedAyah(ayah, place, counts.named(names), wasShown = ayah in shown)
    }.filter { it.count > 0 }
    val all = ayahs.flatMap { it.subjects }.groupBy({ it.subject }, { it.count }).map { (subject, counts) ->
        SubjectCount(subject, counts.sum())
    }
    return Questions(ayahs.sortedWith(order), all.sortedByDescending { it.count })
}

/** The most asked first; of two asked as often, in the order the live has its subjects. */
private fun Map<SubjectId, Int>.named(names: List<Subject>): List<SubjectCount> =
    names.mapNotNull { subject -> this[subject.id]?.let { SubjectCount(subject, it) } }.sortedByDescending { it.count }
