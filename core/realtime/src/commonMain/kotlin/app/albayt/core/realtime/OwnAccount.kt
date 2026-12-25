package app.albayt.core.realtime

import app.albayt.core.live.AccountRefusal
import app.albayt.core.live.PersonId
import kotlinx.coroutines.flow.StateFlow

/** [account] is null while nobody is signed in. [blocked] is the list «المحجوبون», kept with the account. */
data class OwnAccountState(val account: Account?, val blocked: List<Face> = emptyList())

/**
 * The signed-in person's own account: the name people see, the picture's number, and the account number, which is
 * read and never changed. A change of role by someone else arrives here by itself.
 */
interface OwnAccount {
    val state: StateFlow<OwnAccountState>

    /** Chooses or changes the name people see. It is kept without the spaces around it. */
    suspend fun setName(name: String): Answer<Account, AccountRefusal>

    /** Chooses a picture by its number, or none. */
    suspend fun setPicture(picture: Int?): Answer<Account, AccountRefusal>

    /** Takes a person off the list of those this account blocked. Blocking is asked inside a live. */
    suspend fun unblock(person: PersonId): Answer<Unit, AccountRefusal>
}
