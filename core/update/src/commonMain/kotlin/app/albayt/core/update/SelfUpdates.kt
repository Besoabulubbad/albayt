package app.albayt.core.update

import app.albayt.core.common.AppClock
import app.albayt.core.platform.AfterInstall
import app.albayt.core.platform.AppRelease
import app.albayt.core.platform.AppUpdates
import app.albayt.core.platform.AppVersion
import app.albayt.core.platform.CheckOutcome
import app.albayt.core.platform.InstallStart
import app.albayt.core.platform.LastCheck
import app.albayt.core.platform.UpdateFailure
import app.albayt.core.platform.UpdateState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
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
 *
 * What is on offer only moves forward: an answer that names an older version than the one on offer changes nothing,
 * so a place that answers late never takes an offer back. One thing does take it back (ADR 0043): the person leaves
 * the earlier place, and the version on offer was heard of only there.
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
    private val early = ports.early
    private val own = ports.own
    private val memory = ports.memory
    private val file = ports.file
    private val installer = ports.installer

    private val current = MutableStateFlow<UpdateState>(UpdateState.UpToDate)
    override val state: StateFlow<UpdateState> = current.asStateFlow()

    private val asking = MutableStateFlow(false)
    override val checking: StateFlow<Boolean> = asking.asStateFlow()

    private val asked = MutableStateFlow<LastCheck?>(null)
    override val lastCheck: StateFlow<LastCheck?> = asked.asStateFlow()

    private val wanted = MutableStateFlow(false)
    override val installAsked: StateFlow<Boolean> = wanted.asStateFlow()

    private val handing = MutableStateFlow(false)
    override val installing: StateFlow<Boolean> = handing.asStateFlow()

    private val after = MutableStateFlow(AfterInstall.StaysClosed)
    override val afterInstall: StateFlow<AfterInstall> = after.asStateFlow()

    private val turn = Mutex()
    private var fetching: Job? = null
    private var handOver: Job? = null

    /** What was known before this start is read once, by whoever needs it first: a check, or [askInstall]. */
    private val restoring = Mutex()
    private var restored = false

    /** Whether the version on offer was heard of only in the earlier place. */
    private var heardEarly = false

    /**
     * What was known before this start, once, before the first answer from the place: a version found earlier is
     * shown again (so a required update holds offline), and the file of a version that is now installed is deleted.
     */
    private suspend fun restore() = restoring.withLock {
        if (restored) return@withLock
        restored = true
        val known = memory.known()
        if (known == null || known.version.code <= running.code) {
            file.clear(keep = null)
        } else {
            heardEarly = memory.early()
            show(known)
        }
    }

    override suspend fun check(): CheckOutcome = check(told = null)

    /**
     * The same check for a phone that was [told] of a version (ADR 0049). The word may come before the fixed
     * addresses name that version where this phone asks; then the version's own address is asked.
     */
    suspend fun check(told: Told?): CheckOutcome = turn.withLock {
        asking.value = true
        try {
            learn(told).also { asked.value = LastCheck(clock.now(), it.cause) }
        } finally {
            asking.value = false
        }
    }

    private suspend fun learn(told: Told?): CheckOutcome {
        restore()
        val chosen = early != null && early.chosen()
        // The person left the earlier place: a version heard of only there is no longer offered to them.
        if (heardEarly && !chosen) withdraw()
        val said = ask(chosen).orOwn(told, chosen)
        val latest = said.newest
        val shown = (current.value as? UpdateState.Found)?.release
        return when {
            latest == null -> if (said.unwell) CheckOutcome.Unwell else CheckOutcome.Unreachable
            // A version this phone's Android cannot run is never offered, and never locks the app: the running
            // version is the last one for this phone.
            latest.version.code <= running.code || latest.minSdk > android -> nothingNew(shown)
            // A version already found keeps its place in the cycle: a check does not restart a download.
            shown == latest -> {
                // The place everyone asks has it now too: it stays on offer whichever places the person asks.
                if (heardEarly && !said.early) keep(latest, early = false)
                CheckOutcome.Known
            }
            // What is on offer only moves forward: a place that answers late does not bring an older version back.
            shown != null && shown.version.code > latest.version.code -> CheckOutcome.Known
            else -> {
                keep(latest, said.early)
                fetching?.cancel()
                handOver?.cancel()
                show(latest)
                CheckOutcome.Found
            }
        }
    }

    private fun nothingNew(shown: AppRelease?) = if (shown == null) CheckOutcome.UpToDate else CheckOutcome.Known

    /**
     * What the places said: the [newest] version among their answers, and whether only the earlier place has it.
     * [unwell] when one of them was reached and did not answer with its file.
     */
    private class Said(val newest: AppRelease?, val early: Boolean, val unwell: Boolean = false)

    private val FeedAnswer?.release: AppRelease? get() = (this as? FeedAnswer.Named)?.release

    /** Asks the place everyone asks, and the earlier one too while the person has [chosen] early versions. */
    private suspend fun ask(chosen: Boolean): Said {
        val first = feed.latest()
        val second = if (chosen) early?.feed?.latest() else null
        val everyone = first.release
        val ahead = second.release
        return when {
            ahead == null -> Said(
                newest = everyone,
                early = false,
                unwell = FeedAnswer.NotTheFile in listOf(first, second),
            )
            // The place everyone asks did not answer: until it does, the version counts as heard only here.
            everyone == null -> Said(ahead, early = true)
            else -> Said(
                // A version made required in one place is required whichever place the app heard of it from.
                newest = (if (ahead.version.code > everyone.version.code) ahead else everyone)
                    .copy(lowestAllowed = maxOf(ahead.lowestAllowed, everyone.lowestAllowed)),
                early = ahead.version.code > everyone.version.code,
            )
        }
    }

    /**
     * What the version's own address says, when the places name less than the phone was [told] of. The word sent to
     * whoever chose early versions says nothing to a person who has left them.
     */
    private suspend fun Said.orOwn(told: Told?, chosen: Boolean): Said {
        val behind = told != null && (newest?.version?.code ?: 0) < told.code && (told.everyone || chosen)
        val named = if (behind) own?.version(told.code) else null
        if (named == null || named.version.code != told?.code) return this
        val lowest = maxOf(named.lowestAllowed, newest?.lowestAllowed ?: 0)
        return Said(named.copy(lowestAllowed = lowest), early = !told.everyone)
    }

    private suspend fun keep(release: AppRelease, early: Boolean) {
        memory.remember(release, early)
        heardEarly = early
    }

    /** Nothing is on offer any more: its download and its question are stopped, and what was kept of it is deleted. */
    private suspend fun withdraw() {
        fetching?.cancel()
        handOver?.cancel()
        memory.forget()
        heardEarly = false
        file.clear(keep = null)
        current.value = UpdateState.UpToDate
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
            Fetched.Service -> failed(release, UpdateFailure.Service)
            Fetched.NotTheFile -> failed(release, UpdateFailure.BadFile)
            Fetched.NotWritten -> failed(release, UpdateFailure.Unexpected)
            // The file is here: it is offered only if it is the published one, signed by us.
            Fetched.Whole -> when {
                file.check(release) -> UpdateState.Ready(release, required(release))
                else -> failed(release, UpdateFailure.BadFile)
            }
        }
    }

    override fun install(): InstallStart {
        val release = toInstall() ?: return InstallStart.NotReady
        if (!installer.allowed()) return InstallStart.NeedsPermission
        // An install the phone blocked is tried again as any other: the line says what is under way.
        current.value = UpdateState.Ready(release, required(release))
        // «ثبّت» again starts over: a question the person left unanswered is taken back first.
        handOver?.cancel()
        // Said at once, before Android has done anything: the screens answer the press without waiting for it, and
        // say what becomes of the app while there is still an app to say it.
        readAfterInstall()
        handing.value = true
        lateinit var mine: Job
        mine = scope.launch(start = CoroutineStart.LAZY) {
            try {
                when (installer.install(release)) {
                    InstallEnd.Declined -> Unit
                    InstallEnd.NoSpace -> if (shows(release)) current.value = failed(release, UpdateFailure.NoSpace)
                    InstallEnd.Blocked -> if (shows(release)) current.value = failed(release, UpdateFailure.Blocked)
                    // The file is the published one and stays: fetching it again would end the same way.
                    InstallEnd.Refused, InstallEnd.NotHandedOver ->
                        if (shows(release)) current.value = failed(release, UpdateFailure.Unexpected)
                }
            } finally {
                // Unless a newer «ثبّت» has taken this one's place, the hand-over is over.
                if (handOver === mine) handing.value = false
            }
        }
        handOver = mine
        mine.start()
        return InstallStart.Started
    }

    /**
     * The version whose checked file is here to be installed: the one that is ready, or the one whose install the
     * phone blocked, whose file was kept for this.
     */
    private fun toInstall(): AppRelease? = when (val found = current.value) {
        is UpdateState.Ready -> found.release
        is UpdateState.Failed -> found.release.takeIf { found.failure == UpdateFailure.Blocked }
        else -> null
    }

    override fun openInstallPermission() = installer.openPermission()

    /**
     * Reads what becomes of the app after an install ([afterInstall]): when «ثبّت» is pressed, and each time the
     * person comes to one of the app's screens, since they may have come from the phone's own settings or question.
     */
    fun readAfterInstall() {
        after.value = installer.after()
    }

    /**
     * The net under the update's scope took what nothing caught (docs/specs/errors.md, version 1). The update has no
     * screen of its own, so its state says it: a download or a hand-over that was under way, or a file that waited
     * to be installed, stands as failed for a cause the app did not expect, and «أعد المحاولة» starts again from
     * what is already here. With nothing on offer there is nothing to say.
     */
    fun unexpected() {
        val found = current.value as? UpdateState.Found ?: return
        if (found is UpdateState.Downloading || found is UpdateState.Ready) {
            current.value = failed(found.release, UpdateFailure.Unexpected)
        }
    }

    /**
     * «ثبّت» on the notification (U6), which opens the app: the app's screens are told ([installAsked]) and install as
     * their own «ثبّت» does. In a process that has just started, what was known before it is read first. The screens
     * are told only while a checked file is here, so a request never waits for a download that ends later.
     */
    fun askInstall() {
        scope.launch {
            restore()
            if (toInstall() != null) wanted.value = true
        }
    }

    override fun installTaken() {
        wanted.value = false
    }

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
