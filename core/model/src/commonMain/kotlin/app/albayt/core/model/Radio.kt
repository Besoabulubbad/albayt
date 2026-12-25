package app.albayt.core.model

/**
 * What a station recites (design v10 R1): the surah on air and the one after it, by their numbers. After the last
 * surah of a station's loop comes its first. Never an ayah: the radio shows, and counts, nothing finer than the surah.
 */
data class RadioOnAir(val surah: Int, val next: Int)

/**
 * The radio as it plays (design v10 R1, W2c, E3). A station is on air whether or not anyone listens; this is what
 * this phone does with it. There is no pause: the radio is [Off], or the wish to hear it holds ([active]).
 *
 * A station is named by its own code, the one it was started with.
 */
sealed interface RadioState {

    /** Nothing plays: it was never started, the person stopped it, or another sound began and it gave way. */
    data object Off : RadioState

    /**
     * The wish to hear the station holds and no sound comes yet: from the tap until the first sound, and again
     * whenever the sound stops to fetch more or the next surah's file is on its way. [onAir] is null until the
     * station's own schedule is known.
     */
    data class Loading(val station: String, val onAir: RadioOnAir? = null) : RadioState

    /** The station is heard. */
    data class Playing(val station: String, val onAir: RadioOnAir) : RadioState

    /** The station, or its sound, could not be fetched, and not for lack of a connection. Nothing plays. */
    data class Failed(val station: String) : RadioState

    /** There is no connection, and what the station needs is not on the phone. Nothing plays. */
    data class NoConnection(val station: String) : RadioState

    /** Whether the wish to hear a station holds: its sound comes, or is on its way. */
    val active: Boolean get() = this is Loading || this is Playing
}
