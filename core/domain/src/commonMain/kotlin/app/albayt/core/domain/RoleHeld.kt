package app.albayt.core.domain

import app.albayt.core.analytics.Analytics
import app.albayt.core.data.UsageStore
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState

/**
 * "People who hold a role are never counted" (tracking plan, rule 6; ADR 0039): an owner, a moderator and a reciter
 * are few and known, so their events would point at a person. This is where the session's answer reaches the
 * counting.
 *
 * The last answer is kept on the phone, beside the usage switch's own kept "off" (the map of stage 5, point 22,
 * proposed and taken): the app starts from it ([UsageStore.heldRole], read where the counting is made), so a person
 * who holds a role is not counted before the service has answered, with no connection, or after the app was closed.
 * Either saying "holds a role" stops the counting.
 *
 * - A role given stops the counting first, and is then kept: a phone too full to keep it still does not count.
 * - A role lost, or a sign-out, is kept first, and the counting starts again only once it is kept, and only if the
 *   person's own switch is on, which is the counting's to know.
 * - While a sign-in is under way nothing is known, and the last answer stands.
 */
class RoleHeld(
    private val session: Session,
    private val analytics: Analytics,
    private val store: UsageStore,
) {

    /** Follows the session for as long as it is collected: the app does, from its start to its end. */
    suspend fun follow() {
        session.state.collect { state ->
            when (state) {
                is SessionState.SignedIn -> said(state.account.role.holdsARole)
                is SessionState.SignedOut -> said(false)
                is SessionState.SigningIn -> Unit
            }
        }
    }

    private fun said(holds: Boolean) {
        if (holds) {
            analytics.setHoldsRole(true)
            store.setHeldRole(true)
        } else if (store.setHeldRole(false)) {
            analytics.setHoldsRole(false)
        }
    }
}
