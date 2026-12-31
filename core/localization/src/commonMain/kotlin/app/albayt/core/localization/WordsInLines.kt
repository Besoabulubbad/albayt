package app.albayt.core.localization

/*
 * How words that can stand alone are written inside a line, and names and people's own words beside the app's. Arabic
 * has no capitals and its names are the data's own, so in Arabic all of these give back what they were given.
 */

/**
 * [text], which can stand alone, as it is written inside a line: "one place" for "One place". A name keeps its capital
 * ([EnglishNames]), and so does everything that is isolated.
 */
fun AppFormatter.within(text: String): String = when {
    isArabic || EnglishNames.begins(text) -> text
    else -> text.replaceFirstChar { it.lowercase() }
}

/** [text], which is written to stand inside a line, as the line's beginning: "The moderator’s role was given". */
fun AppFormatter.opening(text: String): String = if (isArabic) text else text.replaceFirstChar { it.uppercase() }

/** A place by its name in the letters of the language: «عمّان» / "Amman". */
fun AppFormatter.place(name: String, latinName: String): String = if (isArabic) name else latinName

/** [place] for the middle of a line, where its capital is kept. */
fun AppFormatter.placeWithin(name: String, latinName: String): String = if (isArabic) name else isolate(latinName)

/**
 * What a person wrote (a note, an answer), shown as it is: where its letters run the other way than the page's it is
 * isolated, so that its full stop stands at its own end.
 */
fun AppFormatter.written(text: String): String {
    val arabic = text.firstOrNull { it.isLetter() }?.let { it in ARABIC_LETTERS } ?: return text
    return if (arabic == isArabic) text else isolate(text)
}

private val AppFormatter.isArabic: Boolean get() = language == AppLanguage.Arabic

private val ARABIC_LETTERS = '\u0590'..'\u08FF'
