package app.albayt.core.update

import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease

/**
 * The things the cycle works over, so every rule of it is tested without a phone. [feed] is the place everyone
 * asks; [early], when there is one, is the earlier place (ADR 0043).
 */
class UpdatePorts(
    val feed: ReleaseFeed,
    val memory: UpdateMemory,
    val file: AppFile,
    val installer: Installer,
    val early: EarlyPlace? = null,
)

/**
 * The earlier place (ADR 0043): every tried version is published there before it becomes the newest for everyone.
 * It is asked, together with the place everyone asks, only while the person has [chosen] early versions.
 */
class EarlyPlace(val feed: ReleaseFeed, val chosen: suspend () -> Boolean)

/** Asks a published place for its small file. Null when it cannot be reached or is no file. */
fun interface ReleaseFeed {
    suspend fun latest(): AppRelease?
}

/** What the app remembers of the last version it learned of, so a required update holds offline and after a restart. */
interface UpdateMemory {
    suspend fun known(): AppRelease?

    /** Whether the known version was heard of only in the earlier place (ADR 0043). */
    suspend fun early(): Boolean

    suspend fun remember(release: AppRelease, early: Boolean = false)

    /** Nothing is known any more: the version that was found is no longer on offer. */
    suspend fun forget()
}

/** How a download ended. */
enum class Fetched { Whole, NoConnection, NoSpace }

/** The app file on this phone. */
interface AppFile {
    /** Whether [release]'s file is here, whole and checked: it is kept under the version's own name only then. */
    suspend fun ready(release: AppRelease): Boolean

    /** Fetches [release]'s file, going on from the bytes already here, and reports the [progress] from 0 to 1. */
    suspend fun fetch(release: AppRelease, progress: (Float) -> Unit): Fetched

    /**
     * Checks the fetched file: its size and SHA-256 are the published ones, and it is signed by the same key as the app
     * that is running. A file that passes is kept as ready; one that fails is deleted.
     */
    suspend fun check(release: AppRelease): Boolean

    /** Deletes every file that is not [keep]'s. */
    suspend fun clear(keep: AppRelease?)
}

/** How a hand-over to the installer ended when it did not replace the app. */
enum class InstallEnd {
    /** The person said no, or Android stopped it for its own reasons: the checked file stays ready. */
    Declined,

    /** The phone has no room for it. */
    NoSpace,

    /** Android would not take the file. It is fetched anew. */
    Refused,
}

/** Android's own installer. */
interface Installer {
    /** Whether Android already lets this app ask to install. */
    fun allowed(): Boolean

    /** Opens the system's screen where the person allows it. */
    fun openPermission()

    /** What becomes of the app once an install has replaced it, on this phone as it stands now. */
    fun after(): AfterInstall

    /**
     * Hands [release]'s checked file to the installer, which asks the person and then replaces the app. A finished
     * install ends the app, so this returns only when the app was not replaced. Cancelled, it takes the file back.
     */
    suspend fun install(release: AppRelease): InstallEnd
}
