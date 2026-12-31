package app.albayt.core.update

import app.albayt.core.common.AppClock
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

// What the cycle works over in its tests: the places, the phone and Android's installer, each made to answer as told.

/** A published place: it answers with [latest], at once or when the answer it [hold]s is given. */
internal class Place(var latest: AppRelease? = null) : ReleaseFeed {
    private var held: CompletableDeferred<AppRelease?>? = null
    var asked = 0

    /** Whether the place is reached and answers with something that is not its file. */
    var unwell = false

    fun hold() = CompletableDeferred<AppRelease?>().also { held = it }

    override suspend fun latest(): FeedAnswer {
        asked++
        val named = held?.also { held = null }?.await() ?: latest
        return when {
            unwell -> FeedAnswer.NotTheFile
            named == null -> FeedAnswer.NoConnection
            else -> FeedAnswer.Named(named)
        }
    }
}

/** Each version's own address: it names that version and no other, unless [answersWith] says otherwise. */
internal class Own : VersionPlace {
    var versions = emptyList<AppRelease>()
    var answersWith: AppRelease? = null
    val asked = mutableListOf<Int>()

    override suspend fun version(code: Int): AppRelease? {
        asked += code
        return answersWith ?: versions.firstOrNull { it.version.code == code }
    }
}

internal class FixedClock(var instant: Instant) : AppClock {
    override val timeZone: TimeZone = TimeZone.UTC
    override fun now(): Instant = instant
}

internal class Memory : UpdateMemory {
    private var known: AppRelease? = null
    private var early = false

    /** How many times what was known was read. */
    var read = 0
    override suspend fun known(): AppRelease? {
        read++
        return known
    }
    override suspend fun early(): Boolean = early
    override suspend fun remember(release: AppRelease, early: Boolean) {
        known = release
        this.early = early
    }
    override suspend fun forget() {
        known = null
        early = false
    }
}

/** The phone's storage: [here] is the checked file it holds; a fetch ends as [fetches] says, or when let go. */
internal class Phone : AppFile {
    var here: AppRelease? = null
    var kept: AppRelease? = null
    var passes = true
    var fetches = ArrayDeque<Fetched>()
    var fetched = 0
    val checked = mutableListOf<AppRelease>()
    private var held: CompletableDeferred<Fetched>? = null
    private var report: (Float) -> Unit = {}

    fun holdFetch() = CompletableDeferred<Fetched>().also { held = it }
    fun progress(fraction: Float) = report(fraction)

    override suspend fun ready(release: AppRelease): Boolean = here == release

    override suspend fun fetch(release: AppRelease, progress: (Float) -> Unit): Fetched {
        report = progress
        fetched++
        return held?.await() ?: fetches.removeFirstOrNull() ?: Fetched.Whole
    }

    /** While set, the fetched file cannot be read to be checked: it throws this. */
    var breaks: Exception? = null

    override suspend fun check(release: AppRelease): Boolean {
        breaks?.let { throw it }
        checked += release
        if (passes) here = release
        return passes
    }

    override suspend fun clear(keep: AppRelease?) {
        kept = keep
        if (here != keep) here = null
    }
}

/** Android's installer: each hand-over waits for its end, as the real one waits for the person's answer. */
internal class FakeInstaller : Installer {
    var allowed = true
    var after = AfterInstall.OpensAgain
    var permissionOpened = 0
    var takenBack = 0
    val installed = mutableListOf<AppRelease>()
    private var waiting = CompletableDeferred<InstallEnd>()

    fun end(end: InstallEnd) = waiting.complete(end)

    override fun allowed() = allowed
    override fun after() = after
    override fun openPermission() {
        permissionOpened++
    }
    override suspend fun install(release: AppRelease): InstallEnd {
        installed += release
        waiting = CompletableDeferred()
        try {
            return waiting.await()
        } catch (e: CancellationException) {
            takenBack++
            throw e
        }
    }
}
