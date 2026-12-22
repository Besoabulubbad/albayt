package app.qurancommunity.core.audio

/** The surahs' names from the bundled text, for what the system shows: the player's title and the downloads. */
fun interface SurahNames {
    /** «البقرة», or null when it cannot be read. */
    suspend fun of(surah: Int): String?
}
