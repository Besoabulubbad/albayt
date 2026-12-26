package app.albayt.core.realtime

import app.albayt.core.live.AccountNumber
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import kotlinx.coroutines.flow.StateFlow

/**
 * A person as the owner's page shows them (O2 to O4). [fullName] is there only for one who may see full names (an
 * owner, a «مشرف أول») and [email] only for an owner; either is also null when the provider gave none, and a null
 * [email] before an owner's eyes is an email its person hid.
 *
 * [canBe] are the roles the one who asked may give this person now, by the rules: a screen draws those choices and
 * no others, and with none it does not open the person's page.
 */
data class PersonRow(
    val face: Face,
    val number: AccountNumber,
    val role: Role,
    val since: LocalDay,
    val fullName: String?,
    val email: String?,
    val canBe: Set<Role>,
)

/**
 * One line of the record of changes (O5). A face is null when its account was deleted since: the line stays and
 * the name does not.
 *
 * [byService]: nobody gave this role in the app. The service itself did, from the owners' list, which is how an
 * owner is made ("the server only, never the app", ADR 0040). [by] is then null, and no account was deleted.
 */
data class RecordLine(val change: RoleChange, val by: Face?, val of: Face?, val byService: Boolean = false)

data class PartRow(val id: PartId, val access: PartAccess)

/**
 * [open] are the parts of the app that are open for this person now (ADR 0040): for someone signed out, those open
 * for everyone. The rest is what the person's role holds of the owner's page: [record] and [parts] are null for a
 * person who may not read them.
 */
data class HouseState(
    val open: Set<PartId> = emptySet(),
    val finds: Boolean = false,
    val browses: Boolean = false,
    val record: List<RecordLine>? = null,
    val parts: List<PartRow>? = null,
)

/**
 * Roles and the owner's page («إدارة البيت»): finding accounts, giving and taking a role, the record of changes,
 * and what is open for whom. The service decides every one of them; [state] only says what to show or hide.
 */
interface House {
    val state: StateFlow<HouseState>

    /** The list of everyone (O2). The owners' alone. */
    suspend fun everyone(): Answer<List<PersonRow>, HouseRefusal>

    /**
     * Finds people by the name people see, the full name, the account number or the whole email (O3). An owner's,
     * and a «مشرف أول»'s, who has no list.
     */
    suspend fun find(words: String): Answer<List<PersonRow>, HouseRefusal>

    /**
     * Gives [of] the role [to]; taking a role away is giving [Role.Member]. It takes effect at once, also in the
     * middle of a live, and is written in the record.
     */
    suspend fun setRole(of: PersonId, to: Role): Answer<RoleChange, RoleRefusal>

    /** Closes a part, or opens it for the people named or for everyone (O4, O6). */
    suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal>
}
