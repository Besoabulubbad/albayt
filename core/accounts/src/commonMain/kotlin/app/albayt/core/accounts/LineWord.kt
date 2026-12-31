package app.albayt.core.accounts

import app.albayt.core.live.ToldLine
import app.albayt.core.realtime.Account
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The service's word that an owner sent the announcement line to the phones (ADR 0054, amended a fourth time;
 * docs/specs/realtime.md, "The announcement line, as a notification"). It comes on the subject the phone listens to
 * while somebody is signed in ([ScheduleWord]).
 *
 * - **It holds nothing:** its kind, and not the line. The line is asked of the service as the person who is signed
 *   in, so a line hidden or changed since it was sent is not shown.
 * - **It is shown as «إعلانات البيت»,** to a phone somebody is signed in on, whose person left the notices on and
 *   which lets the app notify; in front or behind alike.
 * - **A line is shown once on a phone,** however often its word comes.
 *
 * A word that is lost, or comes while the service cannot be asked, shows nothing: the line stands in ذِكر all the same.
 *
 * [me] is who is signed in, or null; [ask] asks the service for the line that was sent.
 */
internal class LineWord(
    private val me: () -> Account?,
    private val kept: KeptSession,
    private val board: NoticeBoard,
    private val ask: suspend () -> ToldLine?,
    private val scope: CoroutineScope,
) {
    private val gate = Mutex()

    /** A word arrived from the messaging service. True when it is this one, whatever is then done with it. */
    fun told(data: Map<String, String>): Boolean {
        if (data[NoticesOnFirebase.KIND] != TOLD) return false
        val who = me()?.takeIf { !kept.noticesOff }
        if (who != null) scope.launch { gate.withLock { show(who) } }
        return true
    }

    private suspend fun show(who: Account) {
        val line = ask() ?: return
        val still = me()?.id == who.id && !kept.noticesOff
        if (!still || line.at.ms <= kept.lineShown) return
        kept.lineShown = line.at.ms
        board.show(Notice.Line(line.text))
    }

    private companion object {
        /** The kind of the word (`firebase/functions/src/accounts/house.ts`, `LineTold`). */
        const val TOLD = "line-told"
    }
}
