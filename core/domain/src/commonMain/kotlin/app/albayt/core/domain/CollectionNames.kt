package app.albayt.core.domain

/**
 * The rules of the name a person gives a collection (docs/specs/screens.md, "«علامة» and «أضف إلى مجموعة»"):
 * something in it shows, it is at most [MAX_LENGTH] characters, and no two collections share one.
 */
object CollectionNames {
    /** The most characters a name has. The design gives no number (docs/design-requests.md, "Decided, not asked"). */
    const val MAX_LENGTH = 40

    /**
     * [text] as the field holds it while it is typed: its first [MAX_LENGTH] characters, and never half of a
     * character that is written as two.
     */
    fun typed(text: String): String {
        if (text.length <= MAX_LENGTH) return text
        val cut = if (text[MAX_LENGTH - 1].isHighSurrogate()) MAX_LENGTH - 1 else MAX_LENGTH
        return text.substring(0, cut)
    }

    /**
     * The name as it is kept: without the spaces around it, and with one space where several were typed. Null when
     * nothing in it shows (it is empty, or only spaces and marks that draw nothing).
     */
    fun kept(text: String): String? {
        val words = text.map { if (it.isWhitespace()) ' ' else it }.joinToString("").split(' ')
        return words.filter { it.isNotEmpty() }.joinToString(" ").takeIf { name -> name.any(::shows) }
    }

    /** Whether two names are one name: as they are kept, letter for letter, whatever the case of Latin letters. */
    fun same(first: String, second: String): Boolean {
        val one = kept(first) ?: return false
        return one.equals(kept(second), ignoreCase = true)
    }

    private fun shows(char: Char): Boolean =
        !char.isWhitespace() && char.category != CharCategory.FORMAT && char.category != CharCategory.CONTROL
}
