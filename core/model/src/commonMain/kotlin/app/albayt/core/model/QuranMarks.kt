package app.albayt.core.model

/**
 * The signs the printed Mushaf writes among an ayah's words that are not of its words: where a reciter may or must
 * pause, where a quarter of a hizb begins, and where it marks a prostration. The verse data holds each on a word, and
 * a page draws the word with them. This reads them for what a screen reader is told of an ayah (the design's answers,
 * round 4, point 7); it changes nothing of the data, and nothing here is drawn.
 *
 * Where they stand, over the whole Mushaf: the quarter's sign is the first character of an ayah's first word (199
 * ayahs); the prostration's sign is the last character of an ayah's last word (15 ayahs); the pause marks end a word.
 */
object QuranMarks {

    /** The sign at the start of a quarter of a hizb. */
    const val QUARTER = '\u06DE'

    /** The sign of a prostration, as the print marks it; whether it is owed is a ruling, and is not said. */
    const val SAJDA = '\u06E9'

    /** The small high letters over a word's end: صلى, قلى, م, لا, ج and the three dots. */
    private val pauses = '\u06D6'..'\u06DB'

    /**
     * The small high seen. After a word's last letter it is a short pause without a breath (five words). Over a صاد
     * inside a word it says how the letter is read (two words), and is of the word.
     */
    private const val SEEN = '\u06DC'

    /** The marks written on a letter: the vowel marks, the dagger alif, and the Quranic marks. */
    private fun isMark(c: Char): Boolean = c in '\u064B'..'\u065F' || c == '\u0670' || c in '\u06D6'..'\u06ED'

    /** Whether [word], an ayah's first word, carries the sign of a quarter's start. */
    fun startsQuarter(word: String): Boolean = QUARTER in word

    /** Whether [word] carries the print's sign of a prostration. */
    fun marksSajda(word: String): Boolean = SAJDA in word

    /**
     * [word] as it is read out: its own letters and their marks in their order, without the pause marks and the two
     * signs. They guide a reciter's voice and the eye; read aloud they break the ayah. No letter and no mark of a
     * letter's reading is taken out.
     */
    fun spoken(word: String): String {
        if (word.none { isSign(it) || it == SEEN }) return word
        val lastLetter = word.indexOfLast { !isMark(it) }
        return buildString(word.length) {
            word.forEachIndexed { index, c ->
                val passedOver = isSign(c) || (c == SEEN && index > lastLetter)
                if (!passedOver) append(c)
            }
        }
    }

    /** A pause letter, or one of the two signs: never of a word's reading, wherever it stands. */
    private fun isSign(c: Char): Boolean = c in pauses || c == QUARTER || c == SAJDA
}
