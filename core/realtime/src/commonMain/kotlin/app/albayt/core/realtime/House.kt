package app.albayt.core.realtime

import app.albayt.core.live.AccountNumber
import app.albayt.core.live.Announcement
import app.albayt.core.live.AnnouncementRefusal
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.LocalDay
import app.albayt.core.live.PartAccess
import app.albayt.core.live.PartChange
import app.albayt.core.live.PartId
import app.albayt.core.live.PersonId
import app.albayt.core.live.QuestionSubject
import app.albayt.core.live.Role
import app.albayt.core.live.RoleChange
import app.albayt.core.live.RoleRefusal
import app.albayt.core.live.SubjectDraft
import app.albayt.core.live.SubjectsRefusal
import app.albayt.core.live.TellingRefusal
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

/**
 * One line of the record that is about a part of the app (O5, O6): who opened or closed what, and for whom. A face
 * is null when its account was deleted since; [of] is also null where the part's own state changed, which is about
 * no one person ([PartChange.of]).
 */
data class PartLine(val change: PartChange, val by: Face?, val of: Face?)

data class PartRow(val id: PartId, val access: PartAccess)

/**
 * [open] are the parts of the app that are open for this person now (ADR 0040), and null while the service has not
 * said: in a build with no service, or for a phone nobody is signed in on where its side asks nothing. [line] is the
 * announcement everyone is shown now (O8), or null while there is none.
 *
 * The rest is what the person's role holds of the owner's page, and each is null for a person who may not read it:
 * [record] (a role given or taken) and [opened] (a part opened or closed), which together are the record of
 * changes; [parts]; the question [subjects] as the owner sets them; and the [announcement] as it is kept, shown or
 * not.
 *
 * **Not known yet is not "none".** A service always has a part and two subjects at least, so for a person who may
 * read them an empty [parts] or [subjects], and a null [announcement], say that the service has not answered this
 * phone yet ([House.refresh] asks it).
 */
data class HouseState(
    val open: Set<PartId>? = null,
    val finds: Boolean = false,
    val browses: Boolean = false,
    val record: List<RecordLine>? = null,
    val parts: List<PartRow>? = null,
    val opened: List<PartLine>? = null,
    val subjects: List<QuestionSubject>? = null,
    val announcement: Announcement? = null,
    val line: String? = null,
)

/**
 * Roles and the owner's page («إدارة البيت»): finding accounts, giving and taking a role, the record of changes,
 * what is open for whom, the question subjects and the announcement line. The service decides every one of them;
 * [state] only says what to show or hide.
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

    /**
     * Closes a part, or opens it for the people named or for everyone (O6). What it is so already is done, and
     * writes nothing; a change is a line of the record ([HouseState.opened]).
     */
    suspend fun setPart(part: PartId, access: PartAccess): Answer<Unit, HouseRefusal>

    /**
     * One person's switch (O4, «مفتوح له»): opens [part] for [person] by name, or closes it for them. Everyone
     * else the part is open for stays as they were, whoever else is changing it at that moment. On a closed part
     * it opens the part for that person alone; on a part open for everyone it is refused.
     */
    suspend fun setPartFor(part: PartId, person: PersonId, open: Boolean): Answer<Unit, HouseRefusal>

    /** The people [part] is open for by name (the list «غيّرهم» opens, O6), as the asker may see them. */
    suspend fun chosen(part: PartId): Answer<List<PersonRow>, HouseRefusal>

    /**
     * Makes the question subjects [to] (O7): adding, renaming, reordering and removing are each a list that
     * differs from the one before. [read] is the list the page that asks was showing: when someone else changed
     * the subjects since, nothing is written and the answer says so. It answers the subjects as they are kept.
     */
    suspend fun setSubjects(
        read: List<QuestionSubject>,
        to: List<SubjectDraft>,
    ): Answer<List<QuestionSubject>, SubjectsRefusal>

    /** Writes the announcement line and shows or hides it (O8). It answers the line as it is kept. */
    suspend fun setAnnouncement(text: String, shown: Boolean): Answer<Announcement, AnnouncementRefusal>

    /**
     * Sends the line that is shown to the phones of everyone signed in, as a notification: once for the same words,
     * and one line a day. [read] is the line the page that asks was showing. It answers the line as it is kept.
     */
    suspend fun tellLine(read: String): Answer<Announcement, TellingRefusal>

    /**
     * Asks the service again what this person's role holds of the house: [state] has it before the answer. A
     * side of the seam whose state follows the service by itself has nothing to ask, and answers done.
     */
    suspend fun refresh(): Answer<Unit, HouseRefusal>
}
