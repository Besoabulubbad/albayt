package app.albayt.core.audio

import app.albayt.core.localization.AppFormatter
import app.albayt.core.localization.spokenLanguage

/** The surahs' names from the bundled text, for what the system shows: the player's title and the downloads. */
fun interface SurahNames {
    /** «البقرة», or null when it cannot be read. */
    suspend fun of(surah: Int): String?
}

/** The title the phone shows for a [surah] that is heard, in the app's language; its number when it has no name. */
internal suspend fun SurahNames.title(surah: Int): String =
    of(surah)?.let(AppFormatter(spokenLanguage())::surah) ?: "$surah"
