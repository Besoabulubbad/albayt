package app.albayt.core.localization

/** The words of the app's English that keep their capital wherever they stand in a line. */
internal object EnglishNames {

    private val words: Set<String> = setOf(
        "I", "Allah", "Quran", "Mushaf", "Albayt", "Albayt’s", "Dhikr", "Wi-Fi", "Bluetooth", "Google",
        "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
        "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November",
        "December",
        "Muharram", "Safar", "Rabi", "Jumada", "Rajab", "Shaban", "Ramadan", "Shawwal", "Dhu",
        "Mercury", "Venus", "Mars", "Jupiter", "Saturn",
    )

    private val surahs: Set<String> by lazy { SurahsInLatin.values.map(::firstWord).toSet() }

    /** Whether [text] begins with a name, or with a word that has a capital inside it ("MB", "YouTube"). */
    fun begins(text: String): Boolean {
        val word = firstWord(text)
        return word in words || word in surahs || word.drop(1).any { it.isUpperCase() }
    }

    private fun firstWord(text: String): String = text.takeWhile { it.isLetter() || it == '-' || it == '’' }
}
