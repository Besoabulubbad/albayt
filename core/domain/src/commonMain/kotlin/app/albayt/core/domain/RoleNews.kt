package app.albayt.core.domain

import app.albayt.core.common.KeptApart
import app.albayt.core.common.Problems
import app.albayt.core.live.Role
import app.albayt.core.realtime.Account
import app.albayt.core.realtime.Session
import app.albayt.core.realtime.SessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A role that is another than the one its person was last told of: they held [was], and hold [now]. */
data class RoleChanged(val was: Role, val now: Role)

/**
 * The one line that says a role was given or taken (design v10 H1e): "one line under the main page's head the next
 * time they open the app", until its person has read it.
 *
 * There is no message to wait for. The phone keeps the role its person was last told of, and the line is due while
 * the session says another: so it is there after a role given while the app was closed, stays until «تمّ» is pressed
 * however often the app is opened, and is gone by itself if the role returned to what it was before it was read.
 *
 * - **The first time an account is seen on this phone nothing is said:** what it holds is what it holds, and the
 *   phone cannot know when it was given. So a person signing in on another phone is not told again of a role they
 *   have had for months.
 * - **What is kept is one account's,** with the role: another person who signs in is not told of the last one's,
 *   and a sign-out forgets it. It is kept apart from the person's database, beside the word that stops the counting
 *   ([RoleHeld]), in what no backup takes along.
 * - **What cannot be read is as if nothing was kept:** the role is then what it is, and nothing is said.
 */
class RoleNews(private val session: Session, private val apart: KeptApart) {

    private val changed = MutableStateFlow<RoleChanged?>(null)

    /** The change its person has not read yet, or null. */
    val line: StateFlow<RoleChanged?> = changed

    /** Follows the session for as long as it is collected: the app does, from its start to its end. */
    suspend fun follow() {
        session.state.collect { state ->
            when (state) {
                is SessionState.SignedIn -> changed.value = said(state.account)
                is SessionState.SignedOut -> {
                    changed.value = null
                    apart.put(TOLD, null)
                }
                is SessionState.SigningIn -> Unit
            }
        }
    }

    /** «تمّ»: the line was read, and does not return. */
    fun read() {
        (session.state.value as? SessionState.SignedIn)?.let { keep(it.account) }
        changed.value = null
    }

    private fun said(account: Account): RoleChanged? {
        val told = told()?.takeIf { it.first == account.id.value }?.second
        if (told == null) {
            keep(account)
            return null
        }
        return RoleChanged(told, account.role.asTold()).takeIf { it.was != it.now }
    }

    private fun keep(account: Account) = apart.put(TOLD, "${account.role.asTold().name} ${account.id.value}")

    /** Whose role was told, and which; null where nothing was kept, or nothing that can be read. */
    private fun told(): Pair<String, Role>? = try {
        apart.get(TOLD)?.split(' ', limit = 2)?.takeIf { it.size == 2 }?.let { (role, person) ->
            Role.entries.firstOrNull { it.name == role }?.let { person to it }
        }
    } catch (unreadable: Exception) {
        Problems.caught(unreadable)
        null
    }

    /** The first owner is an owner to anyone who reads of it (O4c): which of the owners is first is not news. */
    private fun Role.asTold(): Role = if (this == Role.TopOwner) Role.Owner else this

    private companion object {
        const val TOLD = "role.told"
    }
}
