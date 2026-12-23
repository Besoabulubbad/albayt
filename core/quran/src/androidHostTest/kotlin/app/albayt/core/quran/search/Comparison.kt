package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import app.albayt.core.model.WordRange
import app.albayt.core.quran.MushafAlignment

/**
 * Every way the engine's answer can differ from the oracle's, and every rule a result must keep on its own
 * (docs/specs/search-rules.md §5, §7). Returns the problems found; empty means the two agree exactly.
 */
internal object Comparison {

    fun problems(
        query: String,
        engine: Found,
        oracle: Found,
        sources: QuranSources = QuranSources.instance,
    ): List<String> {
        val out = mutableListOf<String>()
        out += invariants(query, engine, sources)
        val e = engine.toMap()
        val o = oracle.toMap()
        (o.keys - e.keys).sortedWith(MUSHAF).forEach { out += "«$query»: engine misses ${it.text()} (oracle ${o[it]})" }
        (e.keys - o.keys).sortedWith(MUSHAF).forEach { out += "«$query»: engine adds ${it.text()} (${e[it]})" }
        (e.keys intersect o.keys).sortedWith(MUSHAF).forEach { key ->
            if (e[key] != o[key]) out += "«$query» ${key.text()}: engine highlights ${e[key]}, oracle ${o[key]}"
        }
        return out
    }

    /** Rules any result keeps, whatever the oracle says. */
    fun invariants(query: String, found: Found, sources: QuranSources = QuranSources.instance): List<String> {
        val out = mutableListOf<String>()
        val byKey = sources.ayahs.associateBy { it.key }
        val keys = found.map { it.first }
        if (keys.toSet().size != keys.size) out += "«$query»: an ayah is listed twice"
        if (keys != keys.sortedWith(MUSHAF)) out += "«$query»: results are not in Mushaf order"
        found.forEach { (key, ranges) ->
            val ayah = byKey[key] ?: return@forEach run { out += "«$query»: ${key.text()} does not exist" }
            if (ranges.isEmpty()) out += "«$query» ${key.text()}: listed with nothing highlighted"
            ranges.forEach { r ->
                if (r.first < 1 || r.last > ayah.tokens.size || r.first > r.last) {
                    out += "«$query» ${key.text()}: range $r outside its ${ayah.tokens.size} words"
                } else {
                    runCatching { MushafAlignment.mushafPositions(WordRange(key, r.first, r.last), ayah.tokens) }
                        .onFailure { out += "«$query» ${key.text()}: $r has no Mushaf words" }
                }
            }
        }
        return out
    }

    val MUSHAF: Comparator<AyahKey> = compareBy({ it.surah }, { it.ayah })

    private fun AyahKey.text() = "$surah:$ayah"
}
