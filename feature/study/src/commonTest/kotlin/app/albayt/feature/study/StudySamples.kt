package app.albayt.feature.study

import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.LitWords
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.QuranWord
import app.albayt.core.model.WordRange
import app.albayt.core.quran.PlainVerse

/**
 * Ayahs of الفاتحة for the study's pictures, as the bundled data holds them: the Tanzil simple text and the Mushaf's
 * words of ayahs 2, 5 and 7 are the ones the search's pictures use (`SearchSamples` in `:feature:quran`), copied
 * from there by a script, not typed; ayah 6 was copied the same way from the same sources (`core/quran/sources`),
 * by a script that first found ayah 5 here letter for letter. The pictures draw them in Digital Khatt: the pages'
 * own fonts are never in the repository (ADR 0013).
 */
internal object StudySamples {
    private val ayah2 = ayah(
        number = 2,
        page = 1,
        simple = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
        words = listOf(
            "ٱلْحَمْدُ",
            "لِلَّهِ",
            "رَبِّ",
            "ٱلْعَٰلَمِينَ",
            "۝٢",
        ),
    )
    private val ayah5 = ayah(
        number = 5,
        page = 1,
        simple = "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
        words = listOf(
            "إِيَّاكَ",
            "نَعْبُدُ",
            "وَإِيَّاكَ",
            "نَسْتَعِينُ",
            "۝٥",
        ),
    )
    private val ayah6 = ayah(
        number = 6,
        page = 1,
        simple = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
        words = listOf(
            "ٱهْدِنَا",
            "ٱلصِّرَٰطَ",
            "ٱلْمُسْتَقِيمَ",
            "۝٦",
        ),
    )
    private val ayah7 = ayah(
        number = 7,
        page = 1,
        simple = "صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ",
        words = listOf(
            "صِرَٰطَ",
            "ٱلَّذِينَ",
            "أَنْعَمْتَ",
            "عَلَيْهِمْ",
            "غَيْرِ",
            "ٱلْمَغْضُوبِ",
            "عَلَيْهِمْ",
            "وَلَا",
            "ٱلضَّآلِّينَ",
            "۝٧",
        ),
    )

    /** الفاتحة ٢، ٥، ٦ and ٧, each whole, with the content words of [lit] lit. */
    fun two(vararg lit: Int) = found(ayah2, lit)
    fun five(vararg lit: Int) = found(ayah5, lit)
    fun six(vararg lit: Int) = found(ayah6, lit)
    fun seven(vararg lit: Int) = found(ayah7, lit)

    private fun ayah(number: Int, page: Int, simple: String, words: List<String>): Ayah {
        val key = AyahKey(1, number)
        val mushaf = words.mapIndexed { i, text ->
            QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex)
        }
        return Ayah(key, page, mushaf, simple)
    }

    private fun found(ayah: Ayah, lit: IntArray): FoundAyah {
        val ranges = lit.map { WordRange(ayah.key, it, it) }
        val marked = PlainVerse.of(ayah.key, ayah.tanzilText, emptyList(), ranges = ranges)
        val bare = marked.withoutMarks()
        val words = LitWords(marked.words, marked.lit)
        return FoundAyah(ayah, "الفاتحة", lit.map { it - 1 }.toSet(), words, LitWords(bare.words, bare.lit))
    }
}
