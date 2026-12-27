package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.HouseRefusal
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.realtime.HouseState
import app.albayt.core.realtime.RequestsState
import app.albayt.core.realtime.SessionState
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * When a change was made, in the phone's own time: its [day] and [time], with [today] beside them so that a page can
 * say «اليوم» and «أمس».
 */
data class ChangeTime(val day: LocalDate, val time: LocalTime, val today: LocalDate)

/**
 * A person as a line of «إدارة البيت» names them. The name is always the one the person chose, as they wrote it: it
 * is never put into a grammatical case, and no line follows a person's gender (the owner, 26 December 2026).
 */
sealed interface PersonName {
    data class Chosen(val name: String) : PersonName

    /** An account whose person has not chosen a name yet (A4b). */
    data object NotChosen : PersonName

    /** An account that was deleted since: the record keeps its line, without the name. */
    data object Deleted : PersonName

    /**
     * Nobody: the service itself, which names an owner from its own list and writes so in the record («المشرف العام
     * يُسمّى على الخادم ، لا من التطبيق»). It stands only where a line says who gave.
     */
    data object TheService : PersonName
}

/** What the one who asks is shown of a person's sign-in email (ADR 0040, ADR 0054: only an owner reads it). */
sealed interface PersonEmail {
    /** The asker is no owner: nothing of an email is drawn, not even that there is one. */
    data object NotShown : PersonEmail

    /** Before an owner's eyes, an email its person hid from the app: «بريد مخفي». */
    data object Hidden : PersonEmail
    data class Address(val text: String) : PersonEmail
}

/** How many accounts there are, for the row «الحسابات والأدوار» (O2). */
sealed interface AccountsCount {
    data object Asking : AccountsCount
    data class Known(val count: Int) : AccountsCount

    /** It could not be asked: the row says why, and the page behind it says it in full with «أعد المحاولة». */
    data class Unknown(val problem: Problem) : AccountsCount
}

/**
 * «إدارة البيت» (design v10 O2): the accounts and what is open; the question subjects, the radio's stations and the
 * announcement line; and the record of changes.
 *
 * - [closed]: the page is not this person's to see, in the rules' own reason. Nothing else of it is drawn.
 * - [lastChange]: when the newest line of the record was written; null while the record is empty.
 * - [requests]: how many requests to become a reciter wait for an answer (ADR 0054); null in a build whose service
 *   keeps none, where the row is not drawn.
 * - [parts], [subjects] (how many) and [announced] (whether the line is shown) are what the phone last knew of what
 *   the owner sets: empty and null while the service has not said. [unasked]: it could not be asked, and a row with
 *   nothing known says so.
 */
data class HouseUiState(
    val closed: HouseRefusal? = null,
    val accounts: AccountsCount = AccountsCount.Asking,
    val lastChange: ChangeTime? = null,
    val requests: Int? = null,
    val parts: List<PartShown> = emptyList(),
    val subjects: Int? = null,
    val announced: Boolean? = null,
    val unasked: Boolean = false,
) : UiState

sealed interface HouseIntent : UiIntent {
    data object Back : HouseIntent

    /** The page came to the front, at first or on the way back from one of its rows. */
    data object Shown : HouseIntent
    data object OpenAccounts : HouseIntent
    data object OpenRecord : HouseIntent

    /** «طلبات التلاوة». */
    data object OpenRequests : HouseIntent

    /** «ما هو مفتوح». */
    data object OpenParts : HouseIntent

    /** «مواضيع الأسئلة». */
    data object OpenSubjects : HouseIntent

    /** «محطات الإذاعة» and «سطر الإعلان»: one page holds the two (O8). */
    data object OpenAir : HouseIntent
}

sealed interface HouseEffect : UiEffect {
    data object Back : HouseEffect
    data class Open(val key: AppNavKey) : HouseEffect
}

/**
 * Why a page of «إدارة البيت» is closed to the person on this phone, or null when it is theirs. [allowed] is what the
 * seam's own state says their role holds of the page ([HouseState.finds], [HouseState.browses]): the app only shows
 * or hides, and the service decides each request.
 */
internal fun closedFor(session: SessionState, allowed: Boolean): HouseRefusal? = when {
    allowed -> null
    session is SessionState.SignedIn -> HouseRefusal.NotForYourRole
    else -> HouseRefusal.NeedsAccount
}

/**
 * How many requests to become a reciter wait for an answer, for a person who answers them; null for anyone else,
 * and in a build whose service keeps none.
 */
internal fun waiting(state: RequestsState): Int? = state.toAnswer?.count { it.request.state.open }
