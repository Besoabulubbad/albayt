package app.albayt.core.quran

import app.albayt.core.model.AyahKey
import app.albayt.core.model.SharedRun
import app.albayt.core.model.SimilarAyah
import app.albayt.core.model.SimilarAyahs
import app.albayt.core.model.StudyWord
import app.albayt.core.model.WordPlaces
import app.albayt.core.model.WordRange

/**
 * The runs of four words or more that ayahs share (docs/specs/search-rules.md §12), from [phrases]: each run with all
 * its places in the Mushaf's order, as the database's build found them.
 */
internal class SharedRuns(phrases: List<List<WordRange>>) {

    private class Run(val places: List<WordRange>) {
        val words = places.first().let { it.last - it.first + 1 }
        val ayahs = places.groupBy { it.key }
    }

    private val runs = phrases.map(::Run)
    private val inAyah: Map<AyahKey, List<Run>> =
        runs.flatMap { run -> run.ayahs.keys.map { it to run } }.groupBy({ it.first }, { it.second })
    private val byPlace: Map<WordRange, Run> =
        runs.flatMap { run -> run.places.map { it to run } }.toMap()

    /** Every run, the longest first, then by where it first stands. */
    val all: List<SharedRun> = runs
        .sortedWith(compareByDescending<Run> { it.words }.thenBy(IN_ORDER) { it.places.first() })
        .map { SharedRun(StudyWord.Run(it.places.first()), it.ayahs.size) }

    fun placesOf(run: StudyWord.Run): WordPlaces? = byPlace[run.at]?.let { WordPlaces(run, it.places) }

    /** The ayahs that share a run with [key], the longest run first, then the Mushaf's order; none for none. */
    fun like(key: AyahKey): SimilarAyahs {
        val own = inAyah[key].orEmpty()
        val others = own.flatMap { run -> (run.ayahs - key).map { (other, places) -> other to (run to places) } }
            .groupBy({ it.first }, { it.second })
            .map { (other, shared) ->
                SimilarAyah(other, shared.maxOf { it.first.words }, together(shared.flatMap { it.second }))
            }
        return SimilarAyahs(
            shared = together(own.flatMap { it.ayahs.getValue(key) }),
            ayahs = others.sortedWith(
                compareByDescending(SimilarAyah::longest).thenBy { it.key.surah }.thenBy { it.key.ayah },
            ),
        )
    }

    /** Places of one ayah as they are lit: those that meet or stand over one another are one. */
    private fun together(places: List<WordRange>): List<WordRange> {
        val lit = mutableListOf<WordRange>()
        places.sortedWith(IN_ORDER).forEach { place ->
            val last = lit.lastOrNull()
            if (last != null && place.first <= last.last + 1) {
                lit[lit.lastIndex] = last.copy(last = maxOf(last.last, place.last))
            } else {
                lit += place
            }
        }
        return lit
    }

    private companion object {
        val IN_ORDER = compareBy<WordRange>({ it.key.surah }, { it.key.ayah }, { it.first }, { it.last })
    }
}
