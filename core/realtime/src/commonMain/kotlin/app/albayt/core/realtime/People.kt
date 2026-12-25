package app.albayt.core.realtime

import app.albayt.core.live.AccountNumber
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role

/**
 * A person as anyone may see them: the name they chose and the number of their picture. [name] is null for an
 * account whose person has not chosen one yet (A4b), and [picture] for one with no picture, who is drawn as a
 * letter.
 */
data class Face(val id: PersonId, val name: String?, val picture: Int?)

/**
 * An account as its own person has it (ADR 0054): "the name the person chose, the number of their picture (one of
 * 36, or none), the eight-digit account number, and the day it was made", with the role the service gave. Nothing
 * else is kept that the screens do not show.
 */
data class Account(
    val id: PersonId,
    val number: AccountNumber,
    /** The name people see. Null until it is chosen, on the page that follows a first sign-in (A4b). */
    val name: String?,
    /** One of the thirty-six, by its number, or null. */
    val picture: Int?,
    val role: Role,
    /** The day the account was made («عضو منذ»). */
    val since: LocalDay,
) {
    val face: Face get() = Face(id, name, picture)
}
