package app.albayt.feature.live

import app.albayt.core.domain.LiveVerse
import app.albayt.core.domain.ReaderPage
import app.albayt.core.model.Ayah
import app.albayt.core.model.AyahKey
import app.albayt.core.model.MushafLine
import app.albayt.core.model.MushafPage
import app.albayt.core.model.QuranWord
import app.albayt.core.model.RevelationPlace
import app.albayt.core.model.Surah
import app.albayt.core.quran.PlainVerse

/**
 * Four ayahs that follow each other, البقرة 142 to 145, for the live's pictures and for the tests that lay its page
 * out, as the bundled data holds them: the Tanzil simple text (written here a few words to a line, and joined by
 * the one space that stands between two words) and the Mushaf's words, with the page each is printed on.
 *
 * They were written here by a script that read them from the repository's own sources (`core/quran/sources`),
 * after it had read ayah 5 of الفاتحة the same way and found it letter for letter what the shelf's pictures hold
 * (`ShelfSamples`): nothing was typed. They are the ayahs the stand-in's scripted live begins at. The pictures draw
 * them in Digital Khatt: the pages' own fonts are never in the repository (ADR 0013).
 */
internal object LiveSamples {
    val ayah142 = ayah(
        surah = 2,
        number = 142,
        page = 22,
        simple = listOf(
            "۞ سَيَقُولُ السُّفَهَاءُ مِنَ النَّاسِ مَا وَلَّاهُمْ عَن",
            "قِبْلَتِهِمُ الَّتِي كَانُوا عَلَيْهَا ۚ قُل لِّلَّهِ الْمَشْرِقُ",
            "وَالْمَغْرِبُ ۚ يَهْدِي مَن يَشَاءُ إِلَىٰ صِرَاطٍ مُّسْتَقِيمٍ",
        ).joinToString(" "),
        words = listOf(
            "۞سَيَقُولُ",
            "ٱلسُّفَهَآءُ",
            "مِنَ",
            "ٱلنَّاسِ",
            "مَا",
            "وَلَّىٰهُمْ",
            "عَن",
            "قِبْلَتِهِمُ",
            "ٱلَّتِي",
            "كَانُوا۟",
            "عَلَيْهَاۚ",
            "قُل",
            "لِّلَّهِ",
            "ٱلْمَشْرِقُ",
            "وَٱلْمَغْرِبُۚ",
            "يَهْدِي",
            "مَن",
            "يَشَآءُ",
            "إِلَىٰ",
            "صِرَٰطࣲ",
            "مُّسْتَقِيمࣲ",
            "۝١٤٢",
        ),
    )
    val ayah143 = ayah(
        surah = 2,
        number = 143,
        page = 22,
        simple = listOf(
            "وَكَذَٰلِكَ جَعَلْنَاكُمْ أُمَّةً وَسَطًا لِّتَكُونُوا شُهَدَاءَ عَلَى النَّاسِ",
            "وَيَكُونَ الرَّسُولُ عَلَيْكُمْ شَهِيدًا ۗ وَمَا جَعَلْنَا الْقِبْلَةَ",
            "الَّتِي كُنتَ عَلَيْهَا إِلَّا لِنَعْلَمَ مَن يَتَّبِعُ الرَّسُولَ",
            "مِمَّن يَنقَلِبُ عَلَىٰ عَقِبَيْهِ ۚ وَإِن كَانَتْ لَكَبِيرَةً",
            "إِلَّا عَلَى الَّذِينَ هَدَى اللَّهُ ۗ وَمَا كَانَ",
            "اللَّهُ لِيُضِيعَ إِيمَانَكُمْ ۚ إِنَّ اللَّهَ بِالنَّاسِ لَرَءُوفٌ",
            "رَّحِيمٌ",
        ).joinToString(" "),
        words = listOf(
            "وَكَذَٰلِكَ",
            "جَعَلْنَٰكُمْ",
            "أُمَّةࣰ",
            "وَسَطࣰا",
            "لِّتَكُونُوا۟",
            "شُهَدَآءَ",
            "عَلَى",
            "ٱلنَّاسِ",
            "وَيَكُونَ",
            "ٱلرَّسُولُ",
            "عَلَيْكُمْ",
            "شَهِيدࣰاۗ",
            "وَمَا",
            "جَعَلْنَا",
            "ٱلْقِبْلَةَ",
            "ٱلَّتِي",
            "كُنتَ",
            "عَلَيْهَآ",
            "إِلَّا",
            "لِنَعْلَمَ",
            "مَن",
            "يَتَّبِعُ",
            "ٱلرَّسُولَ",
            "مِمَّن",
            "يَنقَلِبُ",
            "عَلَىٰ",
            "عَقِبَيْهِۚ",
            "وَإِن",
            "كَانَتْ",
            "لَكَبِيرَةً",
            "إِلَّا",
            "عَلَى",
            "ٱلَّذِينَ",
            "هَدَى",
            "ٱللَّهُۗ",
            "وَمَا",
            "كَانَ",
            "ٱللَّهُ",
            "لِيُضِيعَ",
            "إِيمَٰنَكُمْۚ",
            "إِنَّ",
            "ٱللَّهَ",
            "بِٱلنَّاسِ",
            "لَرَءُوفࣱ",
            "رَّحِيمࣱ",
            "۝١٤٣",
        ),
    )
    val ayah144 = ayah(
        surah = 2,
        number = 144,
        page = 22,
        simple = listOf(
            "قَدْ نَرَىٰ تَقَلُّبَ وَجْهِكَ فِي السَّمَاءِ ۖ فَلَنُوَلِّيَنَّكَ",
            "قِبْلَةً تَرْضَاهَا ۚ فَوَلِّ وَجْهَكَ شَطْرَ الْمَسْجِدِ الْحَرَامِ",
            "ۚ وَحَيْثُ مَا كُنتُمْ فَوَلُّوا وُجُوهَكُمْ شَطْرَهُ ۗ",
            "وَإِنَّ الَّذِينَ أُوتُوا الْكِتَابَ لَيَعْلَمُونَ أَنَّهُ الْحَقُّ مِن",
            "رَّبِّهِمْ ۗ وَمَا اللَّهُ بِغَافِلٍ عَمَّا يَعْمَلُونَ",
        ).joinToString(" "),
        words = listOf(
            "قَدْ",
            "نَرَىٰ",
            "تَقَلُّبَ",
            "وَجْهِكَ",
            "فِي",
            "ٱلسَّمَآءِۖ",
            "فَلَنُوَلِّيَنَّكَ",
            "قِبْلَةࣰ",
            "تَرْضَىٰهَاۚ",
            "فَوَلِّ",
            "وَجْهَكَ",
            "شَطْرَ",
            "ٱلْمَسْجِدِ",
            "ٱلْحَرَامِۚ",
            "وَحَيْثُ",
            "مَا",
            "كُنتُمْ",
            "فَوَلُّوا۟",
            "وُجُوهَكُمْ",
            "شَطْرَهُۥۗ",
            "وَإِنَّ",
            "ٱلَّذِينَ",
            "أُوتُوا۟",
            "ٱلْكِتَٰبَ",
            "لَيَعْلَمُونَ",
            "أَنَّهُ",
            "ٱلْحَقُّ",
            "مِن",
            "رَّبِّهِمْۗ",
            "وَمَا",
            "ٱللَّهُ",
            "بِغَٰفِلٍ",
            "عَمَّا",
            "يَعْمَلُونَ",
            "۝١٤٤",
        ),
    )
    val ayah145 = ayah(
        surah = 2,
        number = 145,
        page = 22,
        simple = listOf(
            "وَلَئِنْ أَتَيْتَ الَّذِينَ أُوتُوا الْكِتَابَ بِكُلِّ آيَةٍ مَّا",
            "تَبِعُوا قِبْلَتَكَ ۚ وَمَا أَنتَ بِتَابِعٍ قِبْلَتَهُمْ ۚ",
            "وَمَا بَعْضُهُم بِتَابِعٍ قِبْلَةَ بَعْضٍ ۚ وَلَئِنِ اتَّبَعْتَ",
            "أَهْوَاءَهُم مِّن بَعْدِ مَا جَاءَكَ مِنَ الْعِلْمِ ۙ",
            "إِنَّكَ إِذًا لَّمِنَ الظَّالِمِينَ",
        ).joinToString(" "),
        words = listOf(
            "وَلَئِنْ",
            "أَتَيْتَ",
            "ٱلَّذِينَ",
            "أُوتُوا۟",
            "ٱلْكِتَٰبَ",
            "بِكُلِّ",
            "ءَايَةࣲ",
            "مَّا",
            "تَبِعُوا۟",
            "قِبْلَتَكَۚ",
            "وَمَآ",
            "أَنتَ",
            "بِتَابِعࣲ",
            "قِبْلَتَهُمْۚ",
            "وَمَا",
            "بَعْضُهُم",
            "بِتَابِعࣲ",
            "قِبْلَةَ",
            "بَعْضࣲۚ",
            "وَلَئِنِ",
            "ٱتَّبَعْتَ",
            "أَهْوَآءَهُم",
            "مِّنۢ",
            "بَعْدِ",
            "مَا",
            "جَآءَكَ",
            "مِنَ",
            "ٱلْعِلْمِ",
            "إِنَّكَ",
            "إِذࣰا",
            "لَّمِنَ",
            "ٱلظَّٰلِمِينَ",
            "۝١٤٥",
        ),
    )

    /** The four as a live's page holds them, in the Mushaf's order, as if they were the whole of it. */
    val verses: List<LiveVerse> = listOf(ayah142, ayah143, ayah144, ayah145).mapIndexed { i, ayah -> verse(ayah, i) }

    /** The wheel on the [band]th of the four with the reciter on the [reciter]th: moved by the person, if not his. */
    fun wheel(band: Int, reciter: Int = band, fixed: FixedWhy? = null) = PlaceShown.At(
        band = verses[band],
        reciter = verses[reciter],
        onHand = VersesOnHand(verses.lastIndex, verses.associateBy { it.place }),
        held = band != reciter,
        fixed = fixed,
    )

    /**
     * The Mushaf page these four are the whole of, line by line as it is printed (page 22), for the pictures of the
     * reciter's page: how many words each of its fifteen lines holds was read from the built database, and the words
     * are the ones above, which are that page's word for word (read against it on 27 December 2026).
     */
    val page22: ReaderPage = run {
        val words = listOf(ayah142, ayah143, ayah144, ayah145).flatMap { it.words }
        var first = 0
        val lines = WORDS_ON_A_LINE.mapIndexed { index, count ->
            MushafLine.Words(index + 1, centered = false, words.subList(first, first + count)).also { first += count }
        }
        check(first == words.size) { "the page's lines do not hold its words" }
        ReaderPage(MushafPage(22, lines), albaqara, juz = 2, hizb = 3, quarter = 1, emptyMap(), emptyList())
    }

    val albaqara get() = Surah(2, "البقرة", 286, RevelationPlace.Medinan, 87, 2)

    private val WORDS_ON_A_LINE get() = listOf(10, 10, 7, 8, 10, 10, 10, 9, 7, 9, 10, 9, 10, 8, 9)

    private fun ayah(surah: Int, number: Int, page: Int, simple: String, words: List<String>): Ayah {
        val key = AyahKey(surah, number)
        val mushaf = words.mapIndexed { i, text ->
            QuranWord(i, key, i + 1, "", text, isAyahEnd = i == words.lastIndex)
        }
        return Ayah(key, page, mushaf, simple)
    }

    private fun verse(ayah: Ayah, place: Int): LiveVerse {
        val marked = PlainVerse.of(ayah.key, ayah.tanzilText, emptyList(), ranges = emptyList())
        return LiveVerse(ayah, "البقرة", juz = 2, spoken = marked.words.joinToString(" "), place = place)
    }
}
