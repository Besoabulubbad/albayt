package app.albayt.core.update

import app.albayt.core.common.net
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * What the new version does once Android has put it in the old one's place (docs/specs/screens/shell.md, "After the
 * install"). Android ends the app for its update; on some phones it is open again by itself, and on others it stays
 * closed ([WayBack]). Where it stays closed the new version says that the update is done, in the update's
 * notification, and a tap opens the app.
 *
 * Two things tell it that it is the new version, and whichever comes first sees to it, once:
 * - **Android's word** ([told]), which [UpdatedReceiver] is handed;
 * - **its own look, as its process starts** ([atStart]). On Android 17 the system may stop the app a second time as it
 *   replaces it. That throws away the screen it had just opened again, and its word with it, and leaves a process with
 *   no screen that nobody told anything (found on the owner's phone, 27 December 2026: the second stop came a
 *   hundredth of a second after the screen, and he was left before a closed app with nothing said).
 */
internal class AfterTheUpdate(private val parts: UpdateParts, private val way: WayBack) {

    // Under the net: a look that fails is reported, and does not end the app.
    private val scope = CoroutineScope(parts.dispatchers.default + net())

    /**
     * Android told the new version that it replaced the old one. What the person is to be told is said before this
     * returns, where the app is known to stay closed. The job is what is left, for which Android keeps the process;
     * null when the app has seen to it by itself.
     *
     * After an update the person asked for with «ثبّت», the notice comes up over the screen. After any other (a
     * developer's install over the app) it waits in the shade, and nothing opens in front of them.
     */
    fun told(): Job? {
        if (!parts.seesToUpdate.compareAndSet(false, true)) return null
        val asked = way.updatedItself()
        if (asked && way.mayComeBack) {
            way.openItself()
            return scope.launch {
                delay(SETTLES)
                sayIfClosed()
            }
        }
        parts.notifications.done(parts.updates.running, over = asked)
        return scope.launch { lookAgain() }
    }

    /**
     * The app's process has started. Nothing is done for an ordinary start, nor after an install that was not the
     * app's own: Android's word is enough there. Android is given a moment to send it first.
     */
    fun atStart(): Job = scope.launch {
        delay(SETTLES)
        if (!way.justUpdatedItself() || parts.notifications.saysDone()) return@launch
        if (parts.seesToUpdate.compareAndSet(false, true)) sayIfClosed()
    }

    /**
     * Nothing is said while a screen of the app is on its way, so that no notice flashes over it. Android is asked
     * whether one is. When none is, or it does not come in time, the notice is the way back.
     */
    private suspend fun sayIfClosed() {
        val front = parts.notifications.inFront
        withTimeoutOrNull(COMES_BACK) {
            while (!front.value && way.screenComes()) delay(LOOKS)
        }
        if (front.value) return
        parts.notifications.done(parts.updates.running, over = true)
        lookAgain()
    }

    /**
     * Android may still be taking away the notifications of the app it replaced, the new version's notice with them:
     * the notice is looked at once more.
     */
    private suspend fun lookAgain() {
        delay(LOOK_AGAIN)
        parts.notifications.doneStill()
    }

    private companion object {
        /**
         * Android starts the screen it opens again within a fifth of a second, and may take it back a hundredth of a
         * second later; a word of its own follows the start at once. After this the app can tell which it was.
         */
        val SETTLES = 1.seconds

        /** How long a screen that is on its way is waited for: a slow phone is still drawing its first one. */
        val COMES_BACK = 4.seconds

        val LOOKS = 200.milliseconds

        /**
         * How long after the notice it is looked at again. Android's own clearing came up to 1.3 seconds after the
         * process started, on an emulator kept busy; a receiver may hold its process for ten seconds.
         */
        val LOOK_AGAIN = 3.seconds
    }
}
