package app.albayt.core.model

/** «حسب الصيغة»: the places whose [words] are of these forms: one, or as many as the phrase that was searched. */
data class FoundForm(val words: List<StudyWord>, val places: List<WordRange>)

/** «حسب الرسم»: the places whose own [letters] the Mushaf writes so. */
data class FoundShape(val letters: String, val places: List<WordRange>)

/** The same places looked at in two more ways, each with the most places first, then by letters. */
data class FoundGroups(val forms: List<FoundForm>, val shapes: List<FoundShape>)

/** A way the Mushaf writes a word that was typed otherwise, with how many [places] it has. */
data class MushafWriting(val letters: String, val places: Int)
