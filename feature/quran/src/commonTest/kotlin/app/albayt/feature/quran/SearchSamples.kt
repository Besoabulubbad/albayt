package app.albayt.feature.quran

import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.LitWords
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.QuranWord
import app.albayt.core.model.WordRange
import app.albayt.core.quran.PlainVerse

/**
 * Three ayahs of الفاتحة for the search's pictures, as the bundled data holds them: the Tanzil simple text and the
 * Mushaf's words were copied from the database by a script, not typed. The pictures draw them in Digital Khatt: the
 * pages' own fonts are never in the repository (ADR 0013).
 */
internal object SearchSamples {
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

    /** الفاتحة ٢, its first word matched. */
    val one: FoundAyah = found(ayah2, 1..1)

    /** The same ayah with a phrase of two words matched, and a longer ayah with two matches apart. */
    val several: List<FoundAyah> = listOf(found(ayah2, 1..2), found(ayah5, 2..2), found(ayah7, 4..4, 7..7))

    /** الفاتحة ٢ with nothing matched, as a typed place has it. */
    val plain: FoundAyah = found(ayah2)

    private fun ayah(number: Int, page: Int, simple: String, words: List<String>): Ayah {
        val key = AyahKey(1, number)
        val mushaf = words.mapIndexed { i, text ->
            QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex)
        }
        return Ayah(key, page, mushaf, simple)
    }

    /** [ayah] found with the words of [ranges] (1-based) matched. In الفاتحة a word of the text is a Mushaf word. */
    private fun found(ayah: Ayah, vararg ranges: IntRange): FoundAyah {
        val matched = ranges.map { WordRange(ayah.key, it.first, it.last) }
        val marked = PlainVerse.of(ayah.key, ayah.tanzilText, emptyList(), matched)
        val mushaf = ranges.flatMap { range -> range.map { it - 1 } }.toSet()
        val bare = marked.withoutMarks()
        return FoundAyah(ayah, "الفاتحة", mushaf, LitWords(marked.words, marked.lit), LitWords(bare.words, bare.lit))
    }
}
