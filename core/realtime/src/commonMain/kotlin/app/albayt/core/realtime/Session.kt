package app.albayt.core.realtime

import app.albayt.core.live.AccountRefusal
import kotlinx.coroutines.flow.StateFlow

/** Whose sign-in an account is made with. There is no password of ours and no phone number (ADR 0054). */
enum class SignInProvider { Google, Apple }

sealed interface SessionState {
    /**
     * Nobody is signed in. [offered] are the ways to sign in that this build has: a screen draws a button for each
     * and none besides, and with none it draws no way in at all, since "the app says only what is true of its
     * build" (ADR 0048).
     *
     * [onTrial]: the ways in are being tried, and are offered to this person because they asked for the app's
     * early versions. A screen that offers them says so in one line (docs/specs/screens/account.md, "Who is
     * offered the way in").
     *
     * [noneHere]: the build has a way in and this phone cannot show it (Google's services are not on it), found
     * when the person tried. The sheet «الدخول» then says so in one sentence, in the place of the way's button
     * (the answers, round 5); [offered] is empty from then on in this run of the app.
     */
    data class SignedOut(
        val offered: Set<SignInProvider>,
        val onTrial: Boolean = false,
        val noneHere: Boolean = false,
    ) : SessionState

    /** The provider's own sheet is in front, or its answer is being checked. */
    data class SigningIn(val with: SignInProvider) : SessionState

    /**
     * [account] as the service last gave it. An implementation that keeps a sign-in across starts begins here,
     * with the account as the phone last had it, and never in [SignedOut] first: a person who holds a role holds
     * it from the first moment, with or without a connection.
     *
     * [firstName] is the first name the provider gave, for the field of A4b to start with; it is null once a name
     * is chosen, and when the provider gave none.
     */
    data class SignedIn(val account: Account, val firstName: String? = null) : SessionState
}

enum class SessionRefusal {
    /** This build does not offer that way in. */
    NotOffered,

    /** The person closed the provider's sheet. Nothing happened and nothing is said. */
    Cancelled,

    AlreadySignedIn,
    NotSignedIn,
}

/** Who is signed in on this phone. */
interface Session {
    val state: StateFlow<SessionState>

    /**
     * Signs in with [with], from the first press to an account: the provider's own sheet, its answer checked by
     * the service, and the account made at a first sign-in. It answers when all of that is over.
     */
    suspend fun signIn(with: SignInProvider): Answer<Account, SessionRefusal>

    /**
     * «خروج». What came from the service is forgotten by this phone; what is the phone's own (the shelf, the
     * notes, the city) is not the account's and stays. A live being heard goes on as a visitor's listening.
     */
    suspend fun signOut(): Answer<Unit, SessionRefusal>

    /**
     * «احذف حسابي»: the record, what is kept under it and the sign-in itself, at once (ADR 0054). The phone is
     * signed out when it is done.
     */
    suspend fun deleteAccount(): Answer<Unit, AccountRefusal>
}
