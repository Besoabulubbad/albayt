package app.albayt.core.quran

import app.albayt.core.common.DispatcherProvider
import app.albayt.core.model.AyahKey
import app.albayt.core.quran.db.QuranQueries
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One ayah prepared for search and study: its content words in search form (also joined, with where each starts),
 * its divisions, and per Mushaf word its root, lemma and the content words it is written as ([groups]).
 */
internal data class IndexedAyah(
    val key: AyahKey,
    /** The content words exactly as shipped (with their marks). */
    val tokens: List<String>,
    val words: List<String>,
    val text: String,
    val starts: IntArray,
    val quarter: Int,
    val meccan: Boolean,
    val roots: List<String?>,
    val lemmas: List<String?>,
    /** Per Mushaf word: its form's name with its marks, as the study tells two forms apart. */
    val forms: List<String?>,
    val groups: List<IntRange>,
    /** Per Mushaf word: the word as the Mushaf draws it (Digital Khatt), a second drawing for search. */
    val mushafTexts: List<String>,
    /** Per Mushaf word: how the Mushaf writes its stem (prefixes and suffixes off), and that shape's letters. */
    val shapes: List<String>,
    val shapeKeys: List<String>,
    /** Per Mushaf word: its stem as the data writes it; null where the data says none. */
    val stems: List<String?>,
) {
    val juz: Int get() = quarter / QUARTERS_PER_JUZ + 1
    val hizb: Int get() = quarter / QUARTERS_PER_HIZB + 1

    private companion object {
        const val QUARTERS_PER_HIZB = 4
        const val QUARTERS_PER_JUZ = 8
    }
}

/** The whole text prepared once, in memory, and shared by search and study. */
internal class QuranTextIndex(
    private val provider: QuranDatabaseProvider,
    private val dispatchers: DispatcherProvider,
) {
    private val mutex = Mutex()
    private var ayahs: List<IndexedAyah>? = null
    private var shapes: MushafShapes? = null
    private var byKey: Map<AyahKey, IndexedAyah>? = null

    /** Every ayah in Mushaf order; built on first use. */
    suspend fun ayahs(): List<IndexedAyah> = mutex.withLock { ayahs ?: build().also { ayahs = it } }

    /** How the Mushaf writes every word, read on first use: only the study asks for it. */
    suspend fun shapes(): MushafShapes {
        val all = ayahs()
        return mutex.withLock { shapes ?: withContext(dispatchers.default) { MushafShapes(all) }.also { shapes = it } }
    }

    suspend fun ayah(key: AyahKey): IndexedAyah? {
        val all = ayahs()
        return mutex.withLock { (byKey ?: all.associateBy { it.key }.also { byKey = it })[key] }
    }

    private suspend fun build(): List<IndexedAyah> = withContext(dispatchers.io) {
        val queries = provider.get().quranQueries
        val rows = queries.allAyahs().executeAsList()
        val basmala = rows.first().simple.split(' ')
        val quarters = queries.quarters().executeAsList().map { AyahKey(it.surah.toInt(), it.ayah.toInt()) }
        val meccan = queries.surahs { number, _, _, place, _, _ -> number.toInt() to (place == "meccan") }
            .executeAsList().toMap()
        // The text is prepared while the Mushaf's words are read: each takes about as long as the other.
        val prepared = async(dispatchers.default) {
            rows.map { row ->
                val key = AyahKey(row.surah.toInt(), row.ayah.toInt())
                PreparedText(key, QuranText.words(key, row.simple, basmala))
            }
        }
        val words = wordsByAyah(queries)
        var quarter = 0
        prepared.await().map { text ->
            while (quarter + 1 < quarters.size && !text.key.isBefore(quarters[quarter + 1])) quarter++
            indexed(text, words[text.key].orEmpty(), quarter, meccan.getValue(text.key.surah))
        }
    }

    private fun indexed(text: PreparedText, words: List<IndexedWord>, quarter: Int, meccan: Boolean) = IndexedAyah(
        key = text.key,
        tokens = text.tokens,
        words = text.forms,
        text = text.forms.joinToString(" "),
        starts = text.starts,
        quarter = quarter,
        meccan = meccan,
        roots = words.map { it.root },
        lemmas = words.map { it.lemma },
        forms = words.map { it.form },
        groups = text.groups,
        mushafTexts = words.map { it.text },
        shapes = words.map { it.stem?.text ?: it.text },
        shapeKeys = words.map { it.stem?.letters ?: QuranText.skeleton(it.text) },
        stems = words.map { it.stem?.text },
    )

    /** What an ayah's own text gives: its content words in search form, where each starts, and the Mushaf's words. */
    private class PreparedText(val key: AyahKey, val tokens: List<String>) {
        val forms = tokens.map(QuranText::searchForm)
        val starts = IntArray(forms.size).also { starts ->
            for (i in 1 until forms.size) starts[i] = starts[i - 1] + forms[i - 1].length + 1
        }
        val groups = MushafAlignment.groups(key, tokens)
    }

    /** Every Mushaf word with its root, lemma and stem, each of which is prepared once and shared by its words. */
    private fun wordsByAyah(queries: QuranQueries): Map<AyahKey, List<IndexedWord>> {
        val roots = queries.allRoots { id, letters -> id to rootForm(letters) }.executeAsList().toMap()
        val lemmas = queries.allLemmas { id, text, clean -> id to Lemma(formName(text), lemmaForm(clean)) }
            .executeAsList().toMap()
        val stems = queries.allStems { id, text -> id to Stem(text, QuranText.skeleton(text)) }.executeAsList().toMap()
        val byAyah = HashMap<AyahKey, MutableList<IndexedWord>>()
        var last: AyahKey? = null
        var inAyah = mutableListOf<IndexedWord>()
        queries.allWords { surah, ayah, text, root, lemma, stem ->
            val key = last?.takeIf { it.surah == surah.toInt() && it.ayah == ayah.toInt() }
                ?: AyahKey(surah.toInt(), ayah.toInt()).also { new ->
                    last = new
                    inAyah = byAyah.getOrPut(new) { mutableListOf() }
                }
            inAyah += IndexedWord(text, root?.let(roots::get), lemma?.let(lemmas::get), stem?.let(stems::get))
            key
        }.executeAsList()
        return byAyah
    }

    /** A Mushaf word as search reads it: [root] and [lemma] in their search forms. */
    private class IndexedWord(val text: String, val root: String?, named: Lemma?, val stem: Stem?) {
        val lemma = named?.letters
        val form = named?.name
    }

    private class Lemma(val name: String, val letters: String)

    private class Stem(val text: String, val letters: String)
}

/** A lemma for comparison, without spaces as the query is joined: QUL writes a few lemmas as two words («بعد ما»). */
private fun lemmaForm(clean: String): String = QuranText.searchForm(clean).filterNot(Char::isWhitespace)

internal fun AyahKey.isBefore(other: AyahKey): Boolean =
    surah < other.surah || (surah == other.surah && ayah < other.ayah)
