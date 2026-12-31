package app.albayt.feature.account

import app.albayt.core.common.Problem
import app.albayt.core.live.RequestState
import app.albayt.core.live.Role
import app.albayt.core.navigation.AppNavKey
import app.albayt.core.realtime.SignInProvider
import app.albayt.core.ui.UiEffect
import app.albayt.core.ui.UiIntent
import app.albayt.core.ui.UiState
import kotlinx.datetime.LocalDate

/** Whom حسابي is shown to, as the session says it (docs/specs/realtime.md). */
sealed interface AccountWho {
    /**
     * Nobody is signed in. [ways] are the ways to sign in this build has, in the order the board draws them. With
     * none, which is every published build until the service exists, the page is the visitor's as it has been:
     * nothing on it speaks of an account.
     *
     * [onTrial]: the ways in are being tried, and are offered to this person because they asked for the app's early
     * versions. The row «دخول» says so in one line under it.
     */
    data class Visitor(val ways: List<SignInProvider> = emptyList(), val onTrial: Boolean = false) : AccountWho

    /**
     * A signed-in person (A1, A1b): what the account's head shows. [name] is null until it is chosen, on the sheet
     * that follows a first sign-in (A4b). [number] is the account's eight digits, as the service wrote them.
     */
    data class Member(
        val name: String?,
        val picture: Int?,
        val role: Role,
        val number: String,
        val since: LocalDate,
    ) : AccountWho
}

/**
 * The sheet «الدخول» (A4). [busy] is the way a sign-in is under way with: the provider's own sheet is in front, or
 * its answer is being checked. [failed] is why the last one could not be made, with the way it was tried
 * ([failedWith]), which «أعد المحاولة» tries again. A sheet the person closed at the provider is nothing: neither is
 * set. [noneHere]: the way that was tried cannot be shown on this phone, which has no Google services; the sheet
 * then has no way in, and says so with «حسنًا» (the answers, round 5).
 */
data class SignInSheet(
    val ways: List<SignInProvider>,
    val busy: SignInProvider? = null,
    val failed: Problem? = null,
    val failedWith: SignInProvider? = null,
    val noneHere: Boolean = false,
)

/**
 * The sheet a name is chosen on: after a first sign-in ([first]; A4b), or from «عدّل». [text] is what the field
 * holds. [refused], the service did not take the name, for its length; it holds until the next key. [saving], the
 * name is on its way. [failed] is why it could not be kept; the words stay in the field.
 */
data class NameSheet(
    val first: Boolean,
    val text: String,
    val refused: Boolean = false,
    val saving: Boolean = false,
    val failed: Problem? = null,
)

/** The question before خروج. [busy] once it was answered with yes; [failed] is why the phone could not sign out. */
data class LeaveSheet(val busy: Boolean = false, val failed: Problem? = null)

/**
 * The question before «احذف حسابي». [busy] once it was answered with yes; [failed] is why the account could not be
 * deleted, and it is still there. [refused]: the service does not delete this account, because its person is an
 * owner of the house (the rules' `AnOwnerStays`); the sheet says so and offers nothing to try again.
 */
data class DeleteSheet(val busy: Boolean = false, val failed: Problem? = null, val refused: Boolean = false)

/**
 * The row of حسابي that leads to the person's request to become a reciter (ADR 0054). A member with no request is
 * offered to ask; a person who has one, answered or not, is shown where it stands. Nobody else has the row.
 */
sealed interface RecitingRow {
    /** «اطلب أن تتلو». */
    data object Ask : RecitingRow

    /** «طلبك أن تتلو», with where it stands. */
    data class Mine(val state: RequestState) : RecitingRow
}

/**
 * حسابي (design v10 A1, A1b; A4, A4b and the «عدّل» sheet over it). At most one sheet is open: [signIn], [naming],
 * [leaving] or [deleting]. [copied] says that the account's number was just copied. [reciting] is the row of the
 * request to recite, for a person who has one.
 */
data class AccountUiState(
    val who: AccountWho,
    val signIn: SignInSheet? = null,
    val naming: NameSheet? = null,
    val leaving: LeaveSheet? = null,
    val deleting: DeleteSheet? = null,
    val copied: Boolean = false,
    val reciting: RecitingRow? = null,
) : UiState

sealed interface AccountIntent : UiIntent {
    data object Back : AccountIntent
    data object OpenSettings : AccountIntent
    data object OpenAbout : AccountIntent
    data object OpenRules : AccountIntent

    /** «ما نحفظه عنك», from the sign-in sheet's last line. */
    data object OpenWhatWeKeep : AccountIntent

    /** The row «اطلب أن تتلو», or «طلبك أن تتلو». */
    data object OpenReciting : AccountIntent

    /** A press on the head's circle, or on the row «صورتك» of the «عدّل» sheet (A1c). */
    data object OpenPicture : AccountIntent

    /** The row «دخول» of a visitor's page. */
    data object AskSignIn : AccountIntent

    /** «تابع بحساب Google», «تابع بحساب Apple». */
    data class SignIn(val with: SignInProvider) : AccountIntent

    /** «أعد المحاولة» in the sign-in sheet: the way that failed, again. */
    data object RetrySignIn : AccountIntent
    data object CloseSignIn : AccountIntent

    /** «عدّل». */
    data object Edit : AccountIntent
    data class NameTyped(val text: String) : AccountIntent

    /** «تابع» (A4b), «احفظ» («عدّل»), the keyboard's own key, and «أعد المحاولة» after a failure. */
    data object SaveName : AccountIntent

    /** The name's sheet is left without a name being kept. After a first sign-in that leaves حسابي. */
    data object CloseName : AccountIntent

    /** A press on the number's line. */
    data object CopyNumber : AccountIntent

    /** The line that says the number was copied has been shown its time. */
    data object CopiedShown : AccountIntent

    /** The row خروج. */
    data object AskLeave : AccountIntent

    /** The question's answer; yes again after a failure is «أعد المحاولة». */
    data class AnswerLeave(val leave: Boolean) : AccountIntent

    /** The row «احذف حسابي». */
    data object AskDelete : AccountIntent

    /** The question's answer; yes again after a failure is «أعد المحاولة». */
    data class AnswerDelete(val delete: Boolean) : AccountIntent
}

sealed interface AccountEffect : UiEffect {
    data object Back : AccountEffect
    data class Open(val key: AppNavKey) : AccountEffect

    /** Put [text] where the phone keeps what was copied. */
    data class Copy(val text: String) : AccountEffect
}
