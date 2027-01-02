package app.albayt.core.quran

import app.albayt.core.model.AyahKey

/**
 * Read-time normalisation of the Tanzil text (the file itself is never changed, ADR 0004). Content word ranges count
 * these words: the ayah's tokens without pause marks (ۚ ۖ …, ۞) and, in the first ayah of a surah other than al-Fatiha
 * and at-Tawba, without the leading basmala.
 */
object QuranText {

    private const val TATWEEL = 'ـ'
    private const val RUB_EL_HIZB = '۞'
    private val quranicMarks = 'ۖ'..'ۭ'
    private const val BASMALA_WORDS = 4

    /** Al-Fatiha (whose basmala is its first ayah) and at-Tawba (which has none). */
    private val SURAHS_WITHOUT_BASMALA_LINE = setOf(1, 9)

    /** The ayah's words as the content counts them, each exactly as shipped. */
    fun words(key: AyahKey, tanzilText: String, basmala: List<String>): List<String> {
        val tokens = tanzilText.split(' ').filter { token -> token.isNotEmpty() && !token.all(::isMarkOnly) }
        val opensWithBasmala = key.ayah == 1 && key.surah !in SURAHS_WITHOUT_BASMALA_LINE &&
            tokens.size > BASMALA_WORDS &&
            tokens.take(BASMALA_WORDS).map(::skeleton) == basmala.map(::skeleton)
        return if (opensWithBasmala) tokens.drop(BASMALA_WORDS) else tokens
    }

    /**
     * The letters only: vowel and other combining marks, tatweel and Quranic annotation marks removed. Two writings of
     * the same words with different marks (مِنْ / مِن) share a skeleton; different letters never do.
     */
    fun skeleton(text: String): String = buildString(text.length) {
        for (c in text) if (isLetter(c)) append(c)
    }

    /**
     * The form search compares (docs/specs/screens.md §11): the [skeleton] with letter forms unified, so a reader
     * typing without hamza or with a plain alef still finds the word: أ إ آ ٱ → ا، ى → ي، ة → ه، ؤ → و، ئ → ي, and a
     * standalone ء dropped. Applied the same way to the text and to the query.
     */
    fun searchForm(text: String): String = buildString(text.length) {
        for (c in text) {
            if (!isLetter(c)) continue
            when (c) {
                'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                'ى', 'ئ' -> append('ي')
                'ة' -> append('ه')
                'ؤ' -> append('و')
                'ء' -> Unit
                else -> append(c)
            }
        }
    }

    /**
     * The forms a text word can be found by (docs/specs/search-rules.md §2): its [searchForm], and, when it carries
     * the small alif, the same with that alif read as ا, so «هذا» and «هاذا» both find «هٰذا».
     * Over a ى the small alif is how that letter is read, and no letter more: «إلى» is not «إليا».
     */
    fun searchVariants(word: String): List<String> {
        val plain = searchForm(word)
        val read = word.replace("ى$SMALL_ALIF", "ى")
        if (SMALL_ALIF !in read) return listOf(plain)
        return listOf(plain, searchForm(read.replace(SMALL_ALIF, 'ا'))).distinct()
    }

    /**
     * The word with its marks, for «طابق التشكيل» (search-rules §6): tatweel and Quranic annotation marks removed,
     * and each run of combining marks in code-point order, so the same marks typed in another order still match.
     */
    fun markedForm(word: String): String {
        val kept = word.filter { it != TATWEEL && !isMarkOnly(it) }
        val out = StringBuilder()
        var i = 0
        while (i < kept.length) {
            if (isCombining(kept[i])) {
                val start = i
                while (i < kept.length && isCombining(kept[i])) i++
                if (i - start == 1) {
                    out.append(kept[start])
                } else {
                    kept.substring(start, i).toCharArray().sorted().forEach(out::append)
                }
            } else {
                out.append(kept[i++])
            }
        }
        return out.toString()
    }

    private const val SMALL_ALIF = 'ٰ'

    /** The combining marks below U+0900, which holds every mark of the text: [Char.category] is slow to ask. */
    private val combining = BooleanArray(0x900) { it.toChar().category == CharCategory.NON_SPACING_MARK }

    /** Whether [c] is a mark on the letter before it (tashkeel, the small alif), not a letter. */
    fun isCombining(c: Char): Boolean =
        if (c.code < combining.size) combining[c.code] else c.category == CharCategory.NON_SPACING_MARK

    private fun isLetter(c: Char): Boolean = !isCombining(c) && c != TATWEEL && !isMarkOnly(c)

    private fun isMarkOnly(c: Char): Boolean = c in quranicMarks || c == RUB_EL_HIZB
}
