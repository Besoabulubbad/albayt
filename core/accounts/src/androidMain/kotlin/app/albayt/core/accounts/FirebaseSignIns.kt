package app.albayt.core.accounts

import app.albayt.core.common.Cause
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume

/**
 * Firebase Authentication as the session uses it (ADR 0054, ADR 0057;
 * https://firebase.google.com/docs/auth/android/google-signin): the provider's word is handed to Firebase, which
 * checks it with Google; Firebase keeps the sign-in on the phone between starts and renews its pass by itself.
 *
 * [auth] is asked for only when something here is used, so for a person who never signed in and is not signing in,
 * nothing of the library runs. No listener is set on it and nothing of it is handed to any other library: the
 * counting library is never given who is signed in (ADR 0054; `AccountsAndCountsTest`).
 *
 * A failure is told by its kind, and its words, which may hold an address, are dropped:
 * - Firebase could not reach its servers: no connection if the phone says it has none, else a connection lost;
 * - the person behind the pass was deleted or closed, or the pass can no longer be renewed: the sign-in is no more;
 * - Firebase refused (too many requests, a word it does not take, the provider not switched on): the service;
 * - anything else: a fault the app did not foresee.
 */
internal class FirebaseSignIns(
    make: () -> FirebaseAuth,
    private val connected: suspend () -> Boolean,
    private val said: (String) -> Unit = {},
) : SignIns {

    private val auth by lazy(make)

    override val kept: String? get() = auth.currentUser?.uid

    override suspend fun enter(idToken: String): Entered {
        val (id, failed) = suspendCancellableCoroutine { waiting ->
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(here) { task ->
                    waiting.resume(task.takeIf { it.isSuccessful }?.result?.user?.uid to task.exception)
                }
        }
        return when {
            id != null -> Entered.As(id)
            else -> Entered.Failed(causeOf(failed, "sign-in"))
        }
    }

    override suspend fun pass(renew: Boolean): Pass {
        val user = auth.currentUser ?: return Pass.Ended
        val (result, failed) = suspendCancellableCoroutine { waiting ->
            user.getIdToken(renew)
                .addOnCompleteListener(here) { task ->
                    waiting.resume(task.takeIf { it.isSuccessful }?.result to task.exception)
                }
        }
        val word = result?.token
        return when {
            word != null -> Pass.Held(word, result.claims[ROLE] as? String)
            failed.saysTheSignInIsOver() -> Pass.Ended
            else -> Pass.Failed(causeOf(failed, "pass"))
        }
    }

    override fun leave() = auth.signOut()

    /**
     * Firebase's own error for it: "the current user's account has been disabled, deleted, or its credentials are
     * no longer valid" (`FirebaseUser.getIdToken`). The emulator suite does not give that error for a deleted
     * sign-in: its library reports "an internal error" and names the server's code only in the error's words
     * (found by trying, 26 December 2026). So the server's four fixed codes for a sign-in that is over are read
     * there too, and nothing else of those words is.
     */
    private fun Exception?.saysTheSignInIsOver(): Boolean =
        this is FirebaseAuthInvalidUserException ||
            (this is FirebaseException && OVER.any { code -> message?.contains(code) == true })

    private suspend fun causeOf(failed: Exception?, what: String): Cause {
        // The kind alone: the error's class, and Firebase's own fixed code where it has one.
        said("$what: ${failed?.javaClass?.simpleName} ${(failed as? FirebaseAuthException)?.errorCode.orEmpty()}")
        return when (failed) {
            is FirebaseNetworkException -> if (connected()) Cause.Lost else Cause.Offline
            is FirebaseTooManyRequestsException, is FirebaseAuthException -> Cause.Service
            else -> Cause.Unexpected
        }
    }

    private companion object {
        /** The claim the functions set (`firebase/functions/src/accounts/house.ts`, `claim`). */
        const val ROLE = "role"

        /** The token service's codes for "this sign-in can no longer be renewed". */
        val OVER = listOf("INVALID_REFRESH_TOKEN", "TOKEN_EXPIRED", "USER_NOT_FOUND", "USER_DISABLED")

        /** The answer is taken on whichever thread Firebase finishes on, and handed to the one that waits. */
        val here = Executor { it.run() }
    }
}
