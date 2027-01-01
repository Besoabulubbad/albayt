package app.albayt.core.ui

import app.albayt.core.model.Ayah

/**
 * [ayahs] as the app gives them away as text, whole and in order (docs/guides/copy-and-accessibility.md §1): their
 * words from the text, between the brackets that hold a verse in print, and under them [reference] in square ones. The
 * mark with an ayah's number stays where it parts one ayah from the next; after a single ayah it would only say again
 * what the reference says.
 */
fun verseQuote(ayahs: List<Ayah>, reference: String): String {
    val alone = ayahs.size == 1
    val words = ayahs.flatMap { it.words }.filterNot { alone && it.isAyahEnd }.joinToString(" ") { it.text }
    return "$VERSE_OPENS $words $VERSE_CLOSES\n[$reference]"
}

/** «﴿» and «﴾» by their codes: Unicode does not turn them with the text, so the opening one is the "right" one. */
private const val VERSE_OPENS = '\uFD3F'
private const val VERSE_CLOSES = '\uFD3E'
