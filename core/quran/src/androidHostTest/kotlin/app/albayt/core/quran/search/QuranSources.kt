package app.albayt.core.quran.search

import app.albayt.core.model.AyahKey
import app.albayt.core.quran.MushafAlignment
import org.sqlite.JDBC
import java.io.File
import java.util.Properties

/**
 * The Quran as the search oracle sees it, read straight from the raw files in `core/quran/sources` (not from the built
 * `quran.db`), so a fault in the database build shows up as a disagreement too. Written from docs/specs/search-rules.md
 * §1 without calling the engine's code; only [MushafAlignment], proven on its own by MushafAlignmentTest, is shared.
 */
internal class QuranSources private constructor(val ayahs: List<OracleAyah>) {

    /**
     * One ayah: its content words as shipped ([tokens]), the Mushaf words they are written as ([groups], 0-based
     * content indices), and per Mushaf word (0-based) its root and lemma as the source writes them.
     */
    @Suppress("LongParameterList") // a plain record of one ayah's data, built in one place
    class OracleAyah(
        val key: AyahKey,
        val tokens: List<String>,
        val groups: List<IntRange>,
        val roots: Map<Int, String>,
        val lemmas: Map<Int, String>,
        /** The same lemmas by their names, with their marks. */
        val names: Map<Int, String>,
        /** Per Mushaf word (0-based): the word as the Mushaf draws it (Digital Khatt). */
        val mushaf: Map<Int, String>,
        /** Per Mushaf word (0-based): its stem, as the source writes it. */
        val stems: Map<Int, String>,
        val quarter: Int,
        val meccan: Boolean,
    ) {
        val juz: Int get() = quarter / QUARTERS_PER_JUZ + 1
        val hizb: Int get() = quarter / QUARTERS_PER_HIZB + 1
    }

    companion object {
        private const val QUARTERS_PER_HIZB = 4
        private const val QUARTERS_PER_JUZ = 8
        private const val BASMALA_WORDS = 4
        private val PAUSE_MARKS = 'ۖ'..'ۭ'

        /** Loaded once for the whole test run: reading and joining the files takes a few seconds. */
        val instance: QuranSources by lazy { load() }

        private fun load(): QuranSources {
            val dir = generateSequence(File("").absoluteFile) { it.parentFile }
                .map { File(it, "core/quran/sources") }
                .first { it.isDirectory }
            val lines = File(dir, "quran-simple.txt").readLines()
                .map { it.split('|') }
                .filter { it.size == 3 && it[0].toIntOrNull() != null }
            val basmala = lines.first()[2].split(' ').map(OracleText::normalise)
            val mushaf = links(File(dir, "digital-khatt-v2.db"), "SELECT text, location FROM words")
            val rawRoots = links(
                File(dir, "word-root.db"),
                "SELECT r.arabic_trilateral, w.word_location FROM root_words w JOIN roots r ON r.id = w.root_id",
            )
            val rawLemmas = links(
                File(dir, "word-lemma.db"),
                "SELECT l.id || '|' || l.text_clean || '|' || l.text, w.word_location " +
                    "FROM lemma_words w JOIN lemmas l ON l.id = w.lemma_id",
            )
            val stems = links(
                File(dir, "word-stem.db"),
                "SELECT s.text, w.word_location FROM stem_words w JOIN stems s ON s.id = w.stem_id",
            )
            val (roots, lemmas, names) = OracleRepair(mushaf, rawRoots, rawLemmas, stems).links()
            val js = File(dir, "quran-data.js").readText()
            val quarterStarts = Regex("""\[(\d+),\s*(\d+)]""")
                .findAll(js.substringAfter("QuranData.HizbQaurter = [").substringBefore("];"))
                .map { it.groupValues[1].toInt() to it.groupValues[2].toInt() }
                .filter { (surah, _) -> surah <= AyahKey.SURAH_COUNT } // Tanzil ends the list with [115, 1]
                .map { (surah, ayah) -> AyahKey(surah, ayah) }.toList()
            val types = Regex("""'(Meccan|Medinan)'""")
                .findAll(js.substringAfter("QuranData.Sura = [").substringBefore("];"))
                .map { it.groupValues[1] == "Meccan" }.toList()

            var quarter = 0
            val ayahs = lines.map { (s, a, text) ->
                val key = AyahKey(s.toInt(), a.toInt())
                while (quarter + 1 < quarterStarts.size && !before(key, quarterStarts[quarter + 1])) quarter++
                var tokens = text.split(' ').filter { t -> t.isNotEmpty() && !t.all { it in PAUSE_MARKS } }
                val opensWithBasmala = key.ayah == 1 && key.surah != 1 && key.surah != 9 &&
                    tokens.size > BASMALA_WORDS && tokens.take(BASMALA_WORDS).map(OracleText::normalise) == basmala
                if (opensWithBasmala) tokens = tokens.drop(BASMALA_WORDS)
                val groups = MushafAlignment.groups(key, tokens)
                OracleAyah(
                    key = key,
                    tokens = tokens,
                    groups = groups,
                    roots = roots[key].orEmpty().filterKeys { it < groups.size },
                    lemmas = lemmas[key].orEmpty().filterKeys { it < groups.size },
                    names = names[key].orEmpty().filterKeys { it < groups.size },
                    mushaf = mushaf[key].orEmpty().filterKeys { it < groups.size },
                    stems = stems[key].orEmpty().filterKeys { it < groups.size },
                    quarter = quarter,
                    meccan = types[key.surah - 1],
                )
            }
            return QuranSources(ayahs)
        }

        /** value per (ayah, 0-based Mushaf word) from a QUL `…_words(id, "surah:ayah:word")` table. */
        private fun links(file: File, sql: String): Map<AyahKey, Map<Int, String>> {
            val pairs = JDBC().connect("jdbc:sqlite:${file.absolutePath}", Properties()).use { connection ->
                connection.createStatement().executeQuery(sql).use { rows ->
                    generateSequence { if (rows.next()) rows.getString(1) to rows.getString(2) else null }.toList()
                }
            }
            val result = HashMap<AyahKey, HashMap<Int, String>>()
            pairs.forEach { (value, location) ->
                val (s, a, w) = location.split(':').map(String::toInt)
                result.getOrPut(AyahKey(s, a)) { HashMap() }[w - 1] = value
            }
            return result
        }

        private fun before(a: AyahKey, b: AyahKey) = a.surah < b.surah || (a.surah == b.surah && a.ayah < b.ayah)
    }
}

/** The oracle's own normalisation, written from docs/specs/search-rules.md §2 (today's engine: small alif dropped). */
internal object OracleText {
    private const val TATWEEL = 'ـ'
    private val ANNOTATION = 'ۖ'..'ۭ'

    fun normalise(text: String): String {
        val out = StringBuilder()
        for (c in text) {
            val isMark = Character.getType(c) == Character.NON_SPACING_MARK.toInt()
            if (isMark || c == TATWEEL || c in ANNOTATION) continue
            when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> out.append('ا')
                'ى', 'ئ' -> out.append('ي')
                'ة' -> out.append('ه')
                'ؤ' -> out.append('و')
                'ء' -> Unit
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /** The query's words: split on any whitespace, normalised, empties dropped. */
    fun queryWords(query: String): List<String> =
        query.trim().split(Regex("\\s+")).map(::normalise).filter { it.isNotEmpty() }
}
