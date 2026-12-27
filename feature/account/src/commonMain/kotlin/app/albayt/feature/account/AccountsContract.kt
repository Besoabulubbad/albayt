package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.live.Role
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState

/** The chips over the list of everyone (O3): «الكل», «مشرفون عامّون», «مشرفون», «قرّاء», «أعضاء». */
enum class RoleFilter {
    All,
    Owners,
    Moderators,
    Reciters,
    Members,
    ;

    /** Whether a person who holds [role] is under this chip. «مشرفون» are the «مشرف» and the «مشرف أول». */
    fun holds(role: Role): Boolean = when (this) {
        All -> true
        Owners -> role.isOwner
        Moderators -> role == Role.Moderator || role == Role.SeniorModerator
        Reciters -> role == Role.Reciter
        Members -> role == Role.Member
    }
}

/**
 * One person of the list, as the one who asks may see them. [number] is the account's eight digits, as the service
 * wrote them. [fullName] is null when the provider gave none. [opens]: the row leads to the person's page; for a
 * «مشرف أول» that is only a person whose role is his to change (O4's caption).
 */
data class PersonLine(
    val number: String,
    val name: PersonName,
    val picture: Int?,
    val role: Role,
    val fullName: String?,
    val email: PersonEmail,
    val opens: Boolean,
)

/** The people under the field. */
sealed interface People {
    /** A «مشرف أول» who has typed nothing: he has no list, and nothing is listed. */
    data object Idle : People

    /** The service is being asked, and nothing was found before to show meanwhile. */
    data object Asking : People

    /** What the service gave, in its order. Empty: a search that found nobody. */
    data class Found(val all: List<PersonLine>) : People

    /** It could not be asked, by one of the nine causes. */
    data class Failed(val problem: Problem) : People
}

/**
 * The accounts (design v10 O3 for an owner, O3b for a «مشرف أول»).
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [browses]: an owner, who has the list of everyone, its chips and the sign-in emails. Otherwise the page is the
 *   «مشرف أول»'s: a field, and only the people who match what is typed in it.
 * - [words] is what the field holds; [filter] the chosen chip.
 */
data class AccountsUiState(
    val closed: HouseRefusal? = null,
    val browses: Boolean = false,
    val words: String = "",
    val filter: RoleFilter = RoleFilter.All,
    val people: People = People.Idle,
) : UiState {
    /** The people the chosen chip leaves of those found, or null while there is no list. */
    val listed: List<PersonLine>? get() = (people as? People.Found)?.all?.filter { filter.holds(it.role) }
}

sealed interface AccountsIntent : UiIntent {
    data object Back : AccountsIntent

    /** The page came to the front, at first or on the way back from a person's page. */
    data object Shown : AccountsIntent
    data class Typed(val words: String) : AccountsIntent

    /** The keyboard's own search key: asked at once. */
    data object Search : AccountsIntent
    data class Filter(val filter: RoleFilter) : AccountsIntent

    /** A press on a person's row, by the account's number. */
    data class Open(val number: String) : AccountsIntent

    /** «أعد المحاولة». */
    data object Retry : AccountsIntent
}

sealed interface AccountsEffect : UiEffect {
    data object Back : AccountsEffect
    data class Open(val key: AppNavKey) : AccountsEffect
}
