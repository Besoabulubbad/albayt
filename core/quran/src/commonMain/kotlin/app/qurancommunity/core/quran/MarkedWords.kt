package app.qurancommunity.core.quran

/**
 * «طابق التشكيل» (search-rules §6): the Quran's words by their letters, each with its marks. What was typed is checked
 * and what was left out is not, so «ملك» finds «مَلِك» and «مُلْك», and «مُلك» only «مُلْك».
 */
internal class MarkedWords {

    /** By letters, every alif as ا: the drawings written so, each with its places. */
    private val byLetters = HashMap<String, HashMap<String, Places>>()

    /** Adds a word drawn [marked] (`QuranText.markedForm`) at [place]. */
    fun add(marked: String, place: Long) =
        byLetters.getOrPut(letters(marked)) { HashMap() }.add(marked, place)

    /** The words [raw] fits; with [partial], also those that go on after it. */
    fun matching(raw: String, partial: Boolean): Set<Long> {
        val typed = parse(QuranText.markedForm(raw))
        if (typed.isEmpty()) return emptySet()
        val letters = typed.joinToString("") { it.plain.toString() }
        val drawings = if (partial) {
            byLetters.filterKeys { it.startsWith(letters) }.values
        } else {
            listOfNotNull(byLetters[letters])
        }
        val found = LinkedHashSet<Long>()
        drawings.forEach { drawing ->
            drawing.forEach { (marked, places) ->
                val word = parse(marked)
                if (typed.indices.all { typed[it].fits(word[it]) }) places.addTo(found)
            }
        }
        return found
    }

    private fun letters(marked: String) = marked.filterNot(QuranText::isCombining).map(::plain).joinToString("")

    private fun parse(marked: String): List<Letter> {
        val out = mutableListOf<Letter>()
        marked.forEach { c -> if (QuranText.isCombining(c)) out.lastOrNull()?.marks?.add(c) else out += Letter(c) }
        return out
    }

    private class Letter(val letter: Char) {
        val marks = mutableSetOf<Char>()
        val plain = plain(letter)

        /** Whether this typed letter asks for nothing [text] does not have. */
        fun fits(text: Letter): Boolean {
            val sameLetter = letter == text.letter || letter == ALIF
            val sukunOnNone = marks.singleOrNull() == SUKUN && text.marks.none { it in VOWELS }
            return sameLetter && (sukunOnNone || text.marks.containsAll(marks))
        }
    }

    private companion object {
        const val ALIF = 'ا'
        const val SUKUN = '\u0652'

        /** Tanween, fatha, damma, kasra and shadda. */
        val VOWELS = '\u064B'..'\u0651'

        fun plain(letter: Char) = if (letter in "أإآٱ") ALIF else letter
    }
}
