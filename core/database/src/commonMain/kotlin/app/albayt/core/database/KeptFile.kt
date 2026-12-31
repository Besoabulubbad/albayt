package app.albayt.core.database

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the person has to be told of the file their own things are kept in. */
enum class KeptNews {
    /**
     * A newer version of the app made the file. Nothing in it is read or changed; the app runs over an empty place
     * that it forgets, so that the update can be reached.
     */
    Newer,

    /** The file was damaged. It was read as far as it reads, and some of it may be missing. */
    MendedInPart,

    /** The file was damaged and nothing in it could be read. */
    Lost,
}

/**
 * The file the person's own things are kept in, as the app found it when it opened it (docs/specs/errors.md,
 * version 6): what has to be said of it, if anything. A damaged file whose every row was read back is mended
 * without a word: nothing is missing.
 */
interface KeptFile {
    /** What is to be said, once the file has been opened; null when there is nothing. It stays until it is [told]. */
    val news: StateFlow<KeptNews?>

    /** The person was told what became of a damaged file. The file itself stays where it was set aside. */
    fun told()

    /** Deletes every damaged file that was set aside: a note the person deletes may still be in one ([Erasing]). */
    fun forgetSetAside()
}

/** Where a platform does not look for either yet. */
internal object NothingToSay : KeptFile {
    override val news: StateFlow<KeptNews?> = MutableStateFlow(null)
    override fun told() = Unit
    override fun forgetSetAside() = Unit
}
