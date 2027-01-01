package app.albayt.core.quran

import app.albayt.core.quran.QuranText.isCombining

/**
 * «الرسم» (docs/specs/search-rules.md §11; design v10, STUDY.md §5.2): a word's letters as the Mushaf writes them, with
 * every mark taken off. Nothing is made alike here: ٱ is not ا, ت is not ة, and «صلوة» is not «صلات».
 *
 * A shape is one character to a letter. A hamza that the Mushaf sets over no letter is kept as [LONE_HAMZA] alone;
 * [drawn] gives it the stroke it is drawn on, for whoever reads the shape, and [read] takes the stroke off again.
 */
internal object WrittenShapes {

    /**
     * The whole shape of a [word]. The Mushaf's text sets most hamzas as marks of their own; a hamza belongs to the
     * letters, so it stays, and over a letter it is that letter as a keyboard types it (أ إ ؤ ئ).
     */
    fun whole(word: String): String = buildString(word.length) {
        var seated = false
        for (c in word) {
            when {
                c == HAMZA_ABOVE || c == HAMZA_BELOW -> {
                    val joined = if (seated) SEATS[last() to c] else null
                    if (joined != null) {
                        this[lastIndex] = joined
                    } else {
                        append(LONE_HAMZA)
                    }
                    seated = false
                }
                c == TATWEEL -> seated = false
                isLetter(c) -> {
                    append(c)
                    seated = true
                }
            }
        }
    }

    private fun isLetter(c: Char) = !isCombining(c) && c !in NO_LETTERS

    /**
     * The word's own letters, without what is attached to it: its [stem]'s letters, read where they stand in the
     * [whole] shape, so that they are the Mushaf's. A word whose stem the data does not say, or says of another word,
     * is its own shape.
     */
    fun core(whole: String, stem: String?): String {
        if (stem == null) return whole
        val letters = whole(stem)
        return within(whole, letters) ?: within(whole, letters.replace("ى", "")) ?: whole
    }

    private fun within(whole: String, letters: String): String? {
        val at = if (letters.isEmpty()) -1 else alike(whole).indexOf(alike(letters))
        return if (at < 0) null else whole.substring(at, at + letters.length)
    }

    /** The stems write ٱ as ا, ي as ى and every hamza as a letter: here they only say where in the word they stand. */
    private fun alike(shape: String): String =
        shape.replace('ٱ', 'ا').replace('ى', 'ي').replace(LONE_HAMZA, 'ء')

    /** A [shape] as it is shown. */
    fun drawn(shape: String): String = shape.replace(LONE_HAMZA.toString(), "$TATWEEL$LONE_HAMZA")

    /** The shape that is shown so. */
    fun read(drawn: String): String = drawn.replace("$TATWEEL$LONE_HAMZA", LONE_HAMZA.toString())

    /** A shape by what one typed word may mean: every alif, and every hamza by itself, alike. */
    fun loose(shape: String): String =
        shape.map { if (it in ALIFS) 'ا' else if (it == LONE_HAMZA) 'ء' else it }.joinToString("")

    /**
     * Whether the [typed] shape is the last letters of [shape], each the same. A bare ا stands for any alif, and a ء
     * for the hamza the Mushaf sets over no letter.
     */
    fun ends(typed: String, shape: String): Boolean {
        val from = shape.length - typed.length
        return from >= 0 && typed.indices.all { i ->
            val own = shape[from + i]
            typed[i] == own || (typed[i] == 'ا' && own in ALIFS) || (typed[i] == 'ء' && own == LONE_HAMZA)
        }
    }

    private const val TATWEEL = 'ـ'
    private const val HAMZA_ABOVE = '\u0654'
    private const val HAMZA_BELOW = '\u0655'
    private const val LONE_HAMZA = HAMZA_ABOVE
    private const val ALIFS = "اٱأإآ"

    /**
     * What stands in the text and is no letter of a word: the small waw and the small ya that are read after one, the
     * signs of a quarter and of a sajda, and the space inside «إل ياسين», one printed word.
     */
    private const val NO_LETTERS = "\u06E5\u06E6\u06DE\u06E9 "

    private val SEATS = mapOf(
        ('ا' to HAMZA_ABOVE) to 'أ',
        ('ا' to HAMZA_BELOW) to 'إ',
        ('و' to HAMZA_ABOVE) to 'ؤ',
        ('ي' to HAMZA_ABOVE) to 'ئ',
        ('ى' to HAMZA_ABOVE) to 'ئ',
    )
}
