package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.live.RoleRefusal
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate

/**
 * A person as their page shows them to the one who asks (O4, O4c). [fullName] is null when the provider gave none.
 *
 * - [choices] are the roles drawn as options, in the board's order: the one the person holds and those the asker
 *   may give them now, as the service said. Empty where there is nothing to choose: an owner's page, and the page
 *   of a person whose role is not the asker's to change.
 * - [removesOwnership]: the asker may take ownership from this owner, which only the top owner may (O4c).
 */
data class PersonShown(
    val name: PersonName,
    val picture: Int?,
    val role: Role,
    val fullName: String?,
    val email: PersonEmail,
    val number: String,
    val since: LocalDate,
    val choices: List<Role> = emptyList(),
    val removesOwnership: Boolean = false,
)

/**
 * A part of the app on a person's page («مفتوح له», O4): whom it is open for now, and whether this person has it by
 * name ([theirs]). One that is open for everyone has no switch: there is nothing to choose.
 */
data class PersonPart(val part: AppPart, val to: OpenFor, val theirs: Boolean)

/** What stands under the bar of a person's page. */
sealed interface PersonBody {
    /** The service is being asked who this is. */
    data object Asking : PersonBody

    /** It could not be asked, by one of the nine causes. */
    data class Failed(val problem: Problem) : PersonBody

    /** There is no such account: it was deleted, or the page was opened for a number nobody has. */
    data object Gone : PersonBody
    data class Shown(val person: PersonShown) : PersonBody
}

/**
 * The one question before a role is taken away or lowered (O4b), and before ownership is taken (O4c): the person
 * holds [from] and would hold [to]. [busy] once it was answered with yes; [failed] is why it could not be asked.
 */
data class RoleQuestion(val from: Role, val to: Role, val busy: Boolean = false, val failed: Problem? = null)

/** A role that was just given, with the one held [before] it: what the line with «تراجع» says and undoes. */
data class RoleGiven(val role: Role, val before: Role)

/**
 * «حساب» (design v10 O4, O4b, O4c).
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [question] is the sheet over the page. [saving], a role given with no question is on its way.
 * - [failed] is why the last change could not be asked, said under the options with «أعد المحاولة»; [refused] is
 *   why the service would not make it, in the rules' own reason.
 * - [changedElsewhere]: someone else gave or took this person's role while the page was open; it shows the role as
 *   it is now and says so.
 * - [given] is the line with «تراجع» that stands for five seconds after a role was given.
 * - [parts] are the parts of the app an owner may open for this person by name (O4, «مفتوح له»); empty for a
 *   «مشرف أول», and while the service has not said what is open. [partSaid] is what became of the last switch.
 */
data class PersonUiState(
    val closed: HouseRefusal? = null,
    val body: PersonBody = PersonBody.Asking,
    val question: RoleQuestion? = null,
    val saving: Boolean = false,
    val failed: Problem? = null,
    val refused: RoleRefusal? = null,
    val changedElsewhere: Boolean = false,
    val given: RoleGiven? = null,
    val parts: List<PersonPart> = emptyList(),
    val partSaid: PartSaid? = null,
) : UiState

sealed interface PersonIntent : UiIntent {
    data object Back : PersonIntent

    /** «أعد المحاولة» where the person could not be asked for. */
    data object Retry : PersonIntent

    /** A press on one of the roles. */
    data class Choose(val role: Role) : PersonIntent

    /** «أزل الإشراف العام». */
    data object AskRemoveOwnership : PersonIntent

    /** The question's answer; yes again after a failure is «أعد المحاولة». */
    data class Answer(val take: Boolean) : PersonIntent

    /** «أعد المحاولة» under the options: the change that could not be asked, again. */
    data object RetryChange : PersonIntent

    /** «تراجع» in the line that says a role was given. */
    data object Undo : PersonIntent

    /** That line has been shown its five seconds. */
    data object GivenShown : PersonIntent

    /** What is asked of the parts of the app (O4, «مفتوح له»). */
    sealed interface OfAPart : PersonIntent

    /** A part's switch, turned to [open]. */
    data class SwitchPart(val part: AppPart, val open: Boolean) : OfAPart

    /** «أعد المحاولة» under the switches: the one that could not be asked, again. */
    data object RetryPart : OfAPart
}

sealed interface PersonEffect : UiEffect {
    data object Back : PersonEffect
}

/** The four roles a person's page offers, in the order the board draws them (O4). Owners are named on the server. */
internal val roleChoices = listOf(Role.Member, Role.Reciter, Role.Moderator, Role.SeniorModerator)

/**
 * Whether giving [to] to a person who holds [from] takes something away from them, which is asked about first
 * (O4b: "one question before a role is taken away or lowered"). A person holds one role, so every change away from
 * a role takes it, but for a «مشرف» made «مشرف أول», who keeps everything a moderator does. Giving a role to a
 * member takes nothing.
 */
internal fun takesAway(from: Role, to: Role): Boolean =
    from.holdsARole && from != to && !(from == Role.Moderator && to == Role.SeniorModerator)
