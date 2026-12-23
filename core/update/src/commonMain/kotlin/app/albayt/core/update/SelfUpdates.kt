package app.albayt.core.update

import app.albayt.core.common.AppClock
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The app's own update, the whole cycle (ADR 0041): it learns of a version from the small file, remembers it,
 * fetches the app file, checks it, and hands it to Android's installer. Nothing is ever offered to the installer
 * that did not pass [AppFile.check].
 *
 * A version below the lowest still allowed makes the update required. That is known from the remembered file too, so
 * it holds offline and after a restart; a place that cannot be reached never lowers what is known.
 */
class SelfUpdates(
    override val running: AppVersion,
    ports: UpdatePorts,
    private val scope: CoroutineScope,
    private val clock: AppClock,
    /** This phone's Android level. A version that needs a later one is not for this phone. */
    private val android: Int = Int.MAX_VALUE,
) : AppUpdates {

    override val supported: Boolean = true

    private val feed = ports.feed
    private val memory = ports.memory
    private val file = ports.file
    private val installer = ports.installer

    private val current = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
    override val state: StateFlow<UpdateState> = current.asStateFlow()

    private val asking = MutableStateFlow(false)
    override val checking: StateFlow<Boolean> = asking.asStateFlow()

    private val asked = MutableStateFlow<LastCheck?>(null)
    override val lastCheck: StateFlow<LastCheck?> = asked.asStateFlow()

    private val turn = Mutex()
    private var fetching: Job? = null
    private var installing: Job? = null
    private var restored = false

    /**
     * What was known before this start, once, before the first answer from the place: a version found earlier is
     * shown again (so a required update holds offline), and the file of a version that is now installed is deleted.
     */
    private suspend fun restore() {
        if (restored) return
        restored = true
        val known = memory.known()
        if (known == null || known.version.code <= running.code) {
            file.clear(keep = null)
        } else {
            show(known)
        }
    }

    override suspend fun check(): CheckOutcome = turn.withLock {
        asking.value = true
        try {
            learn().also { asked.value = LastCheck(clock.now(), reached = it != CheckOutcome.Unreachable) }
        } finally {
            asking.value = false
        }
    }

    private suspend fun learn(): CheckOutcome {
        restore()
        val latest = feed.latest()
        return when {
            latest == null -> CheckOutcome.Unreachable
            // A version this phone's Android cannot run is never offered, and never locks the app: the running
            // version is the last one for this phone.
            latest.version.code <= running.code || latest.minSdk > android -> CheckOutcome.UpToDate
            // A version already found keeps its place in the cycle: a check does not restart a download.
            shows(latest) -> CheckOutcome.Known
            else -> {
                memory.remember(latest)
                fetching?.cancel()
                show(latest)
                CheckOutcome.Found
            }
        }
    }

    override fun download() {
        val found = current.value as? UpdateState.Found ?: return
        if (found is UpdateState.Downloading || found is UpdateState.Ready) return
        val release = found.release
        current.value = UpdateState.Downloading(release, found.required, fraction = 0f)
        fetching = scope.launch {
            // A checked file that is already here (an install had no room) is not fetched again.
            val next = if (file.ready(release)) UpdateState.Ready(release, required(release)) else fetched(release)
            if (shows(release)) current.value = next
        }
    }

    private suspend fun fetched(release: AppRelease): UpdateState {
        val fetched = file.fetch(release) { fraction ->
            // Only while this download is the one on show: a newer version may have taken its place.
            val now = current.value
            if (now is UpdateState.Downloading && now.release == release) current.value = now.copy(fraction = fraction)
        }
        return when (fetched) {
            Fetched.NoConnection -> failed(release, UpdateFailure.NoConnection)
            Fetched.NoSpace -> failed(release, UpdateFailure.NoSpace)
            // The file is here: it is offered only if it is the published one, signed by us.
            Fetched.Whole -> when {
                file.check(release) -> UpdateState.Ready(release, required(release))
                else -> failed(release, UpdateFailure.BadFile)
            }
        }
    }

    override fun install(): InstallStart {
        val ready = current.value as? UpdateState.Ready ?: return InstallStart.NotReady
        if (!installer.allowed()) return InstallStart.NeedsPermission
        val release = ready.release
        // «ثبّت» again starts over: a question the person left unanswered is taken back first.
        installing?.cancel()
        installing = scope.launch {
            when (installer.install(release)) {
                InstallEnd.Declined -> Unit
                InstallEnd.NoSpace -> if (shows(release)) current.value = failed(release, UpdateFailure.NoSpace)
                InstallEnd.Refused -> {
                    file.clear(keep = null)
                    if (shows(release)) current.value = failed(release, UpdateFailure.BadFile)
                }
            }
        }
        return InstallStart.Started
    }

    override fun openInstallPermission() = installer.openPermission()

    /** A found version: ready if its checked file is already here, else waiting to be fetched. */
    private suspend fun show(release: AppRelease) {
        file.clear(keep = release)
        current.value = if (file.ready(release)) {
            UpdateState.Ready(release, required(release))
        } else {
            UpdateState.Available(release, required(release))
        }
    }

    private fun failed(release: AppRelease, failure: UpdateFailure) =
        UpdateState.Failed(release, required(release), failure)

    /** Whether [release] is still the version on show: a newer one may have taken its place. */
    private fun shows(release: AppRelease): Boolean = (current.value as? UpdateState.Found)?.release == release

    private fun required(release: AppRelease): Boolean = running.code < release.lowestAllowed
}
