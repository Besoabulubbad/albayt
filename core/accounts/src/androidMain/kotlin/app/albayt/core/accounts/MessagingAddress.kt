package app.albayt.core.accounts

import app.albayt.core.common.Cause
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import java.util.concurrent.Executor
import kotlin.coroutines.resume

/**
 * This phone at Firebase Cloud Messaging (ADR 0054;
 * https://firebase.google.com/docs/cloud-messaging/android/get-started, read for firebase-messaging 26.0.3). A phone
 * is reached by its install's own id: "App instances are targeted using
 * the Firebase Installation ID (FID) once they are registered with FCM." So the phone is registered first
 * (`FirebaseMessaging.register`, which the app's manifest turns on with `firebase_messaging_installation_id_enabled`),
 * and the id is then read from Firebase's installations.
 *
 * It is the one place the app reads that id for anything but forgetting an install's counts (ADR 0048), and it is
 * read only when an address is to be given: for a signed-in person who lets the app notify. It is handed to the
 * function `account` and to nothing else.
 *
 * A failure is told by its kind, and its words are dropped:
 * - the phone says it has no connection: no connection;
 * - the messaging service could not be reached or refused: the service;
 * - anything else, among them a phone whose Google Play services cannot register this way: a fault the app did not
 *   foresee. Such a phone is not told of anything, and the seam says so.
 */
internal class MessagingAddress(
    private val messaging: () -> FirebaseMessaging,
    private val installs: () -> FirebaseInstallations,
    private val connected: suspend () -> Boolean,
    private val said: (String) -> Unit = {},
) : PhoneAddress {

    override suspend fun now(): Reached {
        val registered = attempt<Unit>("register") { done ->
            messaging().register().addOnCompleteListener(here) { task -> done(Unit, task.exception) }
        }
        if (registered.failed != null) return Reached.Failed(registered.failed)
        val id = attempt<String>("install") { done ->
            installs().id.addOnCompleteListener(here) { task ->
                done(task.takeIf { it.isSuccessful }?.result, task.exception)
            }
        }
        return when {
            id.failed != null -> Reached.Failed(id.failed)
            id.value.isNullOrBlank() -> Reached.Failed(Cause.Unexpected)
            else -> Reached.At(id.value)
        }
    }

    private class Attempt<T>(val value: T?, val failed: Cause?)

    /** One of Firebase's calls, awaited: [ask] sets it going and says what came of it. */
    @Suppress("TooGenericExceptionCaught") // Firebase's own call may throw before it gives a task
    private suspend fun <T> attempt(what: String, ask: (done: (T?, Exception?) -> Unit) -> Unit): Attempt<T> {
        val (value, thrown) = try {
            suspendCancellableCoroutine<Pair<T?, Exception?>> { waiting ->
                ask { value, failed -> waiting.resume(value to failed) }
            }
        } catch (e: RuntimeException) {
            null to e
        }
        if (thrown == null) return Attempt(value, null)
        // The kind alone: the error's class.
        said("address, $what: ${thrown.javaClass.simpleName}")
        return Attempt(
            null,
            when {
                !connected() -> Cause.Offline
                thrown is IOException || thrown.cause is IOException -> Cause.Service
                else -> Cause.Unexpected
            },
        )
    }

    private companion object {
        /** The answer is taken on whichever thread Firebase finishes on, and handed to the one that waits. */
        val here = Executor { it.run() }
    }
}
