package app.albayt.core.update

import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease

/**
 * The things the cycle works over, so every rule of it is tested without a phone. [feed] is the place everyone
 * asks; [early], when there is one, is the earlier place (ADR 0043); [own], when there is one, is where a version
 * stands under its own name, asked only when the phone was told of that version (ADR 0049).
 */
class UpdatePorts(
    val feed: ReleaseFeed,
    val memory: UpdateMemory,
    val file: AppFile,
    val installer: Installer,
    val early: EarlyPlace? = null,
    val own: VersionPlace? = null,
)

/**
 * The earlier place (ADR 0043): every tried version is published there before it becomes the newest for everyone.
 * It is asked, together with the place everyone asks, only while the person has [chosen] early versions.
 */
class EarlyPlace(val feed: ReleaseFeed, val chosen: suspend () -> Boolean)

/** Asks a published place for its small file. */
fun interface ReleaseFeed {
    suspend fun latest(): FeedAnswer
}

/** What a published place answered when it was asked for its small file. */
sealed interface FeedAnswer {
    /** The file, and the version it names. */
    data class Named(val release: AppRelease) : FeedAnswer

    /** The place could not be reached: the phone has no connection, or it was lost. */
    data object NoConnection : FeedAnswer

    /** The place answered, and not with the file: an error of its own, or something that is not it. */
    data object NotTheFile : FeedAnswer
}

/**
 * Where each version's small file stands under the version's own name (ADR 0049). The fixed addresses change what
 * they name when a version is published, and are served from many places that do not change at the same moment; a
 * version's own address never names another, so it is right from the first second. Null when it cannot be reached.
 */
fun interface VersionPlace {
    suspend fun version(code: Int): AppRelease?
}

/** The word that the version numbered [code] is published (ADR 0049): to [everyone], or only to early versions. */
data class Told(val code: Int, val everyone: Boolean)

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
enum class Fetched {
    /** Every byte of the file is here, not yet checked. */
    Whole,

    /** The place could not be reached, or the connection ended before the file did. What came is kept. */
    NoConnection,

    /** The phone has no room for the file, before it starts or while it is written. */
    NoSpace,

    /** The place answered, and not with the file: a refusal or an error of its own. What came before is kept. */
    Service,

    /** More bytes came than were published: this is not the file. What came is deleted. */
    NotTheFile,

    /** What came could not be written, on a phone that has room: nothing the app foresaw. */
    NotWritten,
}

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
    /** The person said no, or Android gave up without saying more: the checked file stays ready. */
    Declined,

    /** The phone has no room for it. */
    NoSpace,

    /** The phone's own rules, or a service that guards it, blocked the install. The checked file stays. */
    Blocked,

    /**
     * Android will not put this file in the app's place: it conflicts with what is installed, or does not fit the
     * phone. The file passed its checks, so it is the published one, and fetching it again would bring the same.
     */
    Refused,

    /** The file could not be given to Android's installer, on a phone that has room. The checked file stays. */
    NotHandedOver,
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
