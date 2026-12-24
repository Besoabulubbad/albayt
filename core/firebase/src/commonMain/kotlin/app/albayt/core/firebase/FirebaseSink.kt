package app.albayt.core.firebase

import app.albayt.core.analytics.AnalyticsSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the app asks of Firebase's counting and crash reports, so the rules around them are tested without it. */
internal interface Counting {
    fun log(name: String, params: Map<String, Any>)
    fun setProperty(name: String, value: String)

    /** Whether crash reports are being collected, as Firebase remembers it from the last time it was told. */
    val crashReportsOn: Boolean

    /** Usage counts and crash reports together: the switch covers both (ADR 0039). */
    fun setEnabled(enabled: Boolean)

    /** Deletes the crash reports that wait on the phone, unsent. */
    fun dropCrashReports()

    /**
     * Drops what is waiting on the phone, counts and crash reports, and gives up the install's random number, so
     * that what it sent before can be asked to be deleted. [taken] gets that number, or null if there was none.
     */
    fun forget(taken: (install: String?) -> Unit)
}

/** The installs whose deletion is still to be asked for, kept on the phone until the request is answered. */
internal interface WaitingInstalls {
    /** True from the moment the switch is turned off until the phone has forgotten, so a cut is finished later. */
    var owed: Boolean
    fun all(): Set<String>
    fun add(install: String)
    fun remove(install: String)
}

/**
 * Sends the app's events to Firebase, under the switch (ADR 0039, ADR 0048).
 *
 * When the person turns the switch off, the phone forgets at once: what was waiting is dropped and the install's
 * random number is given up. That number is then sent once to our function, which asks Firebase to delete what the
 * install sent before. If the function cannot be reached, the number waits on the phone and is sent the next time
 * the app starts; once the request is answered the number is dropped for good.
 *
 * Crash reports are held to the same switch. Firebase keeps a crash on the phone while its collection is off and
 * would send it once turned on; so whatever waits is deleted each time the app finds the switch off, and before
 * collection is turned on from off. A crash that happens while the switch is off is therefore never sent.
 */
internal class FirebaseSink(
    private val counting: Counting,
    private val waiting: WaitingInstalls,
    private val forget: suspend (install: String) -> Boolean,
    private val scope: CoroutineScope,
) : AnalyticsSink {

    init {
        // The app closed between the switch and the forgetting: it is finished now.
        if (waiting.owed) forget() else askForWaiting()
    }

    override fun log(name: String, params: Map<String, Any>) = counting.log(name, params)

    override fun setUserProperty(name: String, value: String) = counting.setProperty(name, value)

    override fun setCollectionEnabled(enabled: Boolean) {
        if (!enabled || !counting.crashReportsOn) counting.dropCrashReports()
        counting.setEnabled(enabled)
    }

    override fun forgetThisPhone() {
        waiting.owed = true
        forget()
    }

    private fun forget() = counting.forget { install ->
        if (install != null && InstallForgetter.looksLikeAnInstall(install)) waiting.add(install)
        waiting.owed = false
        askForWaiting()
    }

    private fun askForWaiting() {
        waiting.all().forEach { install ->
            scope.launch { if (forget(install)) waiting.remove(install) }
        }
    }
}
