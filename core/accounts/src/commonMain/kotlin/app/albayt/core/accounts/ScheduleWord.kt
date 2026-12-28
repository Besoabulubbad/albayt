package app.albayt.core.accounts

import app.albayt.core.realtime.Account
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.launch

/**
 * The service's word that the lives' schedule moved (ADR 0054, amended a third time; docs/specs/realtime.md, "A page
 * that shows the lives follows them"): the phone listens for it while somebody is signed in, and asks for the
 * schedule at once when it comes, so that an open page follows a live that another person set, began or ended.
 *
 * - **It holds nothing:** its kind, and not which live, what of it, who or when. What is so now is asked of the
 *   service, as the person who is signed in.
 * - **It is listened for only while somebody is signed in** ([follow]): asked for at a sign-in, at each start with
 *   somebody signed in, and again when the messaging service gives the phone a new number ([renewed]); given up at a
 *   sign-out, with a deleted account, and when the service no longer knows the person. A word that comes all the same
 *   to a phone nobody is signed in on is given up again there, and nothing is asked for it.
 * - **It has nothing to do with the notices** ([NoticesOnFirebase]): nothing is shown for it, so neither their switch
 *   nor the phone's leave to notify is asked, and no address of the phone is given to anyone for it.
 * - **It is heeded only while the app is in front.** Behind, the return to the app asks by itself.
 * - **Words that come together ask twice at most,** one after the other: a word that comes while the service is being
 *   asked may tell of something its answer does not have yet, so it is asked once more when that answer came.
 *
 * It may be late or lost, and nothing waits for it: the pages go on asking with each minute they stand.
 *
 * [me] is who is signed in, or null; [ask] asks the service for the schedule and nothing else; [inTurn] runs what it
 * is given while nobody signs in or out.
 */
internal class ScheduleWord(
    private val me: () -> Account?,
    private val hearing: Hearing,
    private val ask: suspend () -> Unit,
    private val inTurn: suspend (() -> Unit) -> Unit,
    private val scope: CoroutineScope,
) {
    /** Whether this process asked to listen: a phone nobody ever signed in on asks the messaging service nothing. */
    private var listens = false

    private val waiting = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch { waiting.consumeEach { ask() } }
    }

    /** Who is signed in changed, or was read at a start. */
    fun follow(account: Account?) {
        val somebody = account != null
        if (somebody == listens) return
        listens = somebody
        if (somebody) hearing.subject.listen() else hearing.subject.stop()
    }

    /** The messaging service gave the phone a new number, and what the one before listened to went with it. */
    fun renewed() {
        if (me() != null) hearing.subject.listen()
    }

    /** A word arrived from the messaging service. True when it is this one, whatever is then done with it. */
    fun told(data: Map<String, String>): Boolean {
        if (data[NoticesOnFirebase.KIND] != MOVED) return false
        when {
            // A sign-out whose giving up has not reached the messaging service yet. Somebody may be signing in now.
            me() == null -> scope.launch { inTurn { if (me() == null) hearing.subject.stop() } }
            hearing.inFront() -> waiting.trySend(Unit)
        }
        return true
    }

    private companion object {
        /** The kind of the one word that is sent to a subject (`firebase/functions/src/accounts/house.ts`, `Moved`). */
        const val MOVED = "lives-moved"
    }
}
