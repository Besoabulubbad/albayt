package app.albayt.core.model

/** What a phone that listens to a live beside the rest of the app is told of it: its card, its dock, its notice. */
sealed interface HeardNow {
    /** Its sound is on its way. */
    data object Joining : HeardNow

    /** The recitation is heard, at [at] where the service has a place; never one the phone found by itself. */
    data class Reciting(val at: HeardPlace?) : HeardNow

    data object Break : HeardNow

    /** The reciter's connection dropped, and the live waits for its return. */
    data object ReciterAway : HeardNow

    /** This phone's own connection dropped, and it is on its way back. */
    data object Returning : HeardNow

    /** Whether something is heard now: where it is, the four bars of a sound or the on-air dot stand by the line. */
    val isSounding: Boolean get() = this is Reciting || this == Break
}

/** An ayah's address as a line names it: its surah's name, from the bundled text, and its number. */
data class HeardPlace(val surah: String, val ayah: Int)
