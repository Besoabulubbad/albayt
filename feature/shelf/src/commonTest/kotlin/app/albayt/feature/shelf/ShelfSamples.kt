package app.albayt.feature.shelf

import app.albayt.core.domain.FoundAyah
import app.albayt.core.domain.LitWords
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.QuranWord
import app.albayt.core.quran.PlainVerse

/**
 * Three ayahs of الفاتحة for the shelf's pictures, as the bundled data holds them: the Tanzil simple text and the
 * Mushaf's words are the ones the search's pictures use (`SearchSamples` in `:feature:quran`), copied from there by
 * a script, not typed. The pictures draw them in Digital Khatt: the pages' own fonts are never in the repository
 * (ADR 0013).
 */
internal object ShelfSamples {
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

    /** The three ayahs as a collection holds them: whole, with nothing lit. */
    val verses: List<FoundAyah> = listOf(found(ayah2), found(ayah5), found(ayah7))

    private fun ayah(number: Int, page: Int, simple: String, words: List<String>): Ayah {
        val key = AyahKey(1, number)
        val mushaf = words.mapIndexed { i, text ->
            QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex)
        }
        return Ayah(key, page, mushaf, simple)
    }

    private fun found(ayah: Ayah): FoundAyah {
        val marked = PlainVerse.of(ayah.key, ayah.tanzilText, emptyList(), ranges = emptyList())
        val bare = marked.withoutMarks()
        val words = LitWords(marked.words, marked.lit)
        return FoundAyah(ayah, "الفاتحة", emptySet(), words, LitWords(bare.words, bare.lit))
    }
}
